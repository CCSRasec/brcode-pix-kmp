# 0010 — Estratégia de testes e pipeline

**Status:** aceita

## Contexto

O valor do app está no domínio: um CRC errado ou um DV aceito por engano gera cobrança inválida. Os testes precisam rodar rápido, sem emulador nem simulador (máquina compartilhada e CI gratuito), e precisam falhar quando a regra quebra, não só cobrir linhas.

## Decisão

- **`commonTest` com `kotlin.test`**, uma suíte só para todas as plataformas.
- **Alvo `jvm` no `shared` só para testes**: `:shared:jvmTest` roda a suíte inteira em segundos. A mesma suíte roda como `:shared:testDebugUnitTest` (Android).
- **Kotlin/Native**: `:shared:linkDebugTestIosSimulatorArm64` compila o binário de teste do iOS, o que garante que `commonTest` e o driver `inMemoryDriver` compilam para Native. Rodar `iosSimulatorArm64Test` exige um simulador ligado, então não faz parte da pipeline.
- **Vetores independentes**: CRC com o vetor de checagem do algoritmo e payloads calculados em Python, fora do app.
- **Repositório com SQLite real** (em memória, `JdbcSqliteDriver`), não com mock.
- **ViewModels** com `kotlinx-coroutines-test` e Turbine; `Dispatchers.Main` substituído por um dispatcher de teste.
- **Relógio injetado** (`AppClock`) e datas em epoch millis UTC.
- **Mutação manual** nas regras de negócio, registrada em [docs/testes.md](../testes.md).
- **Lint**: ktlint (Kotlin), Android lint com warnings como erro, `swift-format lint --strict` (Swift) e `allWarningsAsErrors` no compilador Kotlin; `SWIFT_TREAT_WARNINGS_AS_ERRORS` no Xcode.

### Pipeline

`scripts/ci.sh [android|ios]` é a fonte única. O GitHub Actions só chama o script:

| Job | Runner | Etapas |
|---|---|---|
| `android` | `ubuntu-latest` | ktlint → testes JVM/Android → Android lint → APK debug (artefatos: relatórios e APK) |
| `ios` | `macos-latest` | swift-format → framework `Shared` e binário de teste Native → `xcodebuild build` genérico de simulador, sem assinatura |

## Alternativas consideradas

- **Só `androidUnitTest`**: mais lento (sobe o Android Gradle Plugin para cada execução) e esconde o que é Kotlin puro.
- **Rodar os testes Native num simulador no CI**: possível no runner macOS, mas é o job mais lento e caro em minutos; o comportamento é o mesmo do JVM porque o código é `commonMain`. Fica como evolução.
- **Pitest/Stryker**: Pitest não entende `commonTest` de KMP diretamente; a mutação manual nos pontos críticos dá o mesmo sinal com custo menor.
- **Teste de UI (Compose UI Test / XCUITest)**: precisa de aparelho; as telas não têm regra própria.

## Consequências

- A suíte é a mesma nas duas plataformas, mas só a execução JVM/Android é automática.
- O job iOS depende do Xcode do runner suportar Swift 6.2+ (`isolated deinit`); usa o Xcode estável mais recente disponível.
