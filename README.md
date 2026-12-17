# BR Code Toolkit — Pix copia e cola em Kotlin Multiplatform

[![CI](https://github.com/CCSRasec/brcode-pix-kmp/actions/workflows/ci.yml/badge.svg)](https://github.com/CCSRasec/brcode-pix-kmp/actions/workflows/ci.yml)

App Android e iOS que **gera e lê códigos Pix "copia e cola"** (BR Code estático, padrão EMV QRCPS-MPM publicado pelo Banco Central). Para gerar, valida a chave (CPF e CNPJ com dígitos verificadores, inclusive CNPJ alfanumérico, e-mail, celular e chave aleatória), normaliza nome e cidade, aceita valor e identificador opcionais, calcula o CRC16 e desenha o QR Code. Para ler, faz o parse TLV, confere CRC, campos obrigatórios e tamanhos, e mostra os campos de forma legível ou um erro específico. Os códigos gerados ficam num histórico local.

Competências que o projeto comprova: **Kotlin Multiplatform** com regra de negócio, persistência, DI e ViewModels compartilhados; **Jetpack Compose** (Material 3) e **SwiftUI** consumindo o mesmo módulo; ponte de `StateFlow` para Swift; **SQLDelight** multiplataforma; **Koin**; domínio de **meios de pagamento** (BR Code, CRC16, validação de documentos, dinheiro em centavos); testes com mutação manual; lint e CI.

## Telas

| Gerar | Ler | Histórico |
|---|---|---|
| Tipo de chave, chave, nome, cidade, valor e identificador opcionais. Erros por campo, todos de uma vez. Depois de gerar: QR Code, payload, resumo normalizado e "Copiar". | Cola o payload e lê. Mostra tipo de chave, recebedor, cidade, valor, identificador, uso, CRC e a lista crua de campos TLV, ou o erro (ex.: "CRC não confere"). | Códigos gerados, mais recente primeiro, com a chave mascarada. Tocar copia; apagar por item ou tudo. |

## Pré-requisitos

| Ferramenta | Versão usada |
|---|---|
| JDK | 17 ou mais novo (usei o JDK 21 do Android Studio) |
| Kotlin | 2.3.21 |
| Gradle | 8.14.4 (wrapper incluído) |
| Android Gradle Plugin | 8.13.2; `compileSdk`/`targetSdk` 36, `minSdk` 26 |
| Compose BOM | 2026.06.01 |
| Xcode | 26 ou mais novo (Swift 6.2+); desenvolvido no Xcode 27.0 / Swift 6.4 |
| iOS | 17.0 ou mais novo |

Bibliotecas principais: lifecycle-viewmodel (KMP) 2.10.0, Koin 4.2.2, SQLDelight 2.3.2, kotlinx-coroutines 1.10.2, zxing core 3.5.4, Turbine 1.2.1. Versões em [gradle/libs.versions.toml](gradle/libs.versions.toml).

Nenhuma chave, token ou serviço externo é necessário: o app funciona offline.

## Como rodar

### Android

```bash
./gradlew :androidApp:installDebug
```

Ou abra a pasta no Android Studio e rode a configuração `androidApp`. Se o Gradle reclamar do JDK, aponte `JAVA_HOME` para um JDK 17+ (o do Android Studio fica em `/Applications/Android Studio.app/Contents/jbr/Contents/Home`).

### iOS

```bash
open iosApp/iosApp.xcodeproj
```

Escolha um simulador e rode o esquema `iosApp`. A fase de script "Compile Kotlin framework" chama o Gradle (`:shared:embedAndSignAppleFrameworkForXcode`), então o JDK precisa estar instalado; se `JAVA_HOME` não estiver definido, o script usa o JDK do Android Studio. Para aparelho físico, escolha seu time em *Signing & Capabilities*.

O `.xcodeproj` é gerado por [scripts/generate-xcodeproj.rb](scripts/generate-xcodeproj.rb) (gem `xcodeproj`). Para mudar configuração de build, edite o script e rode `ruby scripts/generate-xcodeproj.rb`.

## Testes

```bash
./gradlew :shared:jvmTest
```

- **89 testes** no `shared` (domínio, caso de uso, repositório com SQLite em memória, ViewModels com Turbine), rodando na JVM e também como Android unit test; **1 teste** no `androidApp` (QR gerado e decodificado de volta).
- A suíte compila para iOS (`:shared:linkDebugTestIosSimulatorArm64`); executá-la no Kotlin/Native precisa de um simulador ligado.
- Regras de negócio validadas com **mutação manual**: 21 mutações, uma sobreviveu e virou teste novo.

Estratégia, casos de borda e tabela de mutações em [docs/testes.md](docs/testes.md).

## CI

**Local**, sem custo e sem depender do GitHub:

```bash
scripts/ci.sh            # tudo
scripts/ci.sh android    # ktlint, testes JVM/Android, Android lint, APK debug
scripts/ci.sh ios        # swift-format, framework Shared, binário de teste Native, xcodebuild genérico
```

**GitHub Actions** ([.github/workflows/ci.yml](.github/workflows/ci.yml)), em push na `main` e em pull requests, chama o mesmo script:

| Job | Runner | O que faz |
|---|---|---|
| `android` | `ubuntu-latest` | `scripts/ci.sh android`; publica relatórios de teste e lint e o APK debug como artefatos |
| `ios` | `macos-latest` | Xcode estável mais recente do runner; `scripts/ci.sh ios` |

Em repositório público, os runners padrão do GitHub não têm custo. O job iOS precisa de um Xcode com Swift 6.2 ou mais novo.

## Arquitetura

```mermaid
flowchart LR
  A[androidApp\nCompose + zxing] --> VM
  I[iosApp\nSwiftUI + Core Image] -->|Shared.framework\nStateObserver| VM
  subgraph shared [shared · Kotlin Multiplatform]
    VM[ViewModels] --> UC[GeneratePixCode]
    VM --> P[BrCodeParser]
    UC --> E[BrCodeEncoder · validadores · Money]
    UC --> R[(SQLDelight)]
  end
```

Camadas, fluxo de geração e ciclo de vida no iOS em [docs/arquitetura.md](docs/arquitetura.md).

## Decisões (ADRs)

| Tema | Resumo | ADR |
|---|---|---|
| Plataformas | KMP para a lógica, Compose e SwiftUI nativos | [0001](docs/adr/0001-kmp-com-ui-nativa.md) |
| Fronteira | Domínio, caso de uso, dados, ViewModels e textos no `shared`; QR e formatação de data na plataforma | [0002](docs/adr/0002-o-que-fica-no-shared.md) |
| Padrão | TLV e CRC16/CCITT-FALSE próprios; CRC validado antes dos campos | [0003](docs/adr/0003-tlv-e-crc16.md) |
| Validação | Tipo de chave escolhido, DV de CPF/CNPJ (alfanumérico), nome e cidade normalizados, txid sem remoção silenciosa | [0004](docs/adr/0004-validacao-de-chaves-e-textos.md) |
| Dinheiro | Centavos em `Long`; mais de 2 casas é erro, não arredondamento | [0005](docs/adr/0005-dinheiro-em-centavos.md) |
| Persistência | SQLDelight; sem duplicados, limite de 50, `Flow` reativo | [0006](docs/adr/0006-persistencia-com-sqldelight.md) |
| DI | Koin com `platformModule` por `expect/actual` | [0007](docs/adr/0007-di-com-koin.md) |
| Estado no iOS | ViewModel androidx KMP + `StateObserver<T>` genérico, sem SKIE | [0008](docs/adr/0008-viewmodel-e-stateflow-no-swift.md) |
| QR Code | zxing no Android, Core Image no iOS | [0009](docs/adr/0009-qr-code-por-plataforma.md) |
| Testes e CI | `commonTest` na JVM, vetores independentes, mutação manual, pipeline única | [0010](docs/adr/0010-estrategia-de-testes-e-ci.md) |

## Segurança e privacidade

- **Sem segredos e sem rede**: nenhuma chave, token ou endpoint. O app não pede permissão de internet.
- **Dados fictícios**: exemplos e testes usam documentos válidos só no dígito verificador, domínios reservados (`example.com`) e chaves inventadas.
- **Validação na entrada**: chave, valor, nome, cidade e txid são validados antes de montar o payload; nada vai para o código sem passar pelo domínio.
- **Leitura defensiva**: o parser não confia no texto colado: estrutura, CRC, duplicados, obrigatórios, valores fixos e tamanhos, com erro tipado em cada caso. Código dinâmico (com URL) não é seguido.
- **Histórico**: fica só no aparelho, fora do backup do Android (`allowBackup="false"` e regras de extração excluindo o banco). A lista mostra a chave mascarada. O banco não é cifrado porque guarda apenas códigos de cobrança que a própria pessoa gerou para divulgar ([ADR 0006](docs/adr/0006-persistencia-com-sqldelight.md)).
- **Logs**: o app não registra payload, chave nem valor.
- **Release Android**: R8 com `minify` e `shrinkResources`.

## Limitações conhecidas

- Só **código estático**. Código dinâmico (URL do PSP com payload assinado) é reconhecido e recusado com mensagem clara.
- A chave é validada no formato, **não no DICT**: uma chave bem formada pode não estar registrada.
- Tamanhos do TLV são contados em caracteres. Para o payload gerado (ASCII) é igual a bytes; códigos de terceiros com acento no nome podem divergir.
- Textos em pt-BR dentro do `shared` (`Messages`), sem arquivos de localização.
- Sem cobertura em porcentagem (Kover) e sem teste de UI; ver [docs/testes.md](docs/testes.md).
- Os fluxos de tela não têm teste automatizado: a pipeline valida com testes de unidade, lint e builds (APK debug e `xcodebuild` genérico de simulador).

## Evolução para produção

1. Código dinâmico: buscar e validar o JWS do PSP, com certificate pinning.
2. Leitura do QR pela câmera (CameraX + ML Kit / AVFoundation) e compartilhamento do QR como imagem.
3. Strings em recursos de cada plataforma (i18n) e máscara de valor em centavos nos campos.
4. Executar `iosSimulatorArm64Test` e testes de UI (Compose UI Test, XCUITest) no CI, e Kover para cobertura.
5. Distribuição: assinatura de release, Fastlane para TestFlight e Play Internal Testing.

## Uso de IA

Usei o Claude Code (Anthropic) como assistente para acelerar a escrita de código, testes e documentação. Ficaram comigo o escopo, as decisões de arquitetura e os trade-offs registrados nos ADRs e a revisão do que entrou no repositório. O que foi gerado foi validado com testes contra vetores calculados fora do app, mutação manual nas regras de negócio, lint estrito nas duas linguagens e builds reais de Android e iOS.

## Contribuições

Este é um projeto de portfólio pessoal e não aceita pull requests externos. Veja [CONTRIBUTING.md](CONTRIBUTING.md) e, para relatar vulnerabilidades, [SECURITY.md](SECURITY.md).

## Licença

[MIT](LICENSE) © 2026 Chrystian Cesar dos Santos
