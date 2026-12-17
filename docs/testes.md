# Estratégia de testes

## Pirâmide

| Nível | Onde | O que cobre |
|---|---|---|
| Domínio | `shared/src/commonTest/.../domain` | CRC16 (vetor `123456789` → `0x29B1`, vazio, um byte, zero à esquerda), TLV (tamanho com 2 dígitos, limite de 99, posições de erro), `Money` (campo 54, máximo de 13 caracteres, pt-BR, erros sem arredondamento), CPF e CNPJ (numérico e alfanumérico, cada DV, dígitos repetidos, resto < 2), e-mail, celular e fixo, UUID, máscara, nome e cidade (acento, símbolos, corte sem espaço no fim), txid, encoder contra payloads calculados fora do app, parser (ida e volta para os 5 tipos de chave, CRC errado, CRC antes dos campos, tamanho errado, truncado, obrigatórios faltando, limites de 25/15/25, valor inválido ou zero, valores fixos, duplicados, GUI ausente, código dinâmico, conta Pix em outro ID) |
| Caso de uso | `.../usecase` | todos os erros de uma vez, campos opcionais, nada gravado quando inválido, falha no histórico não bloqueia o código, relógio injetado |
| Dados | `.../data` | SQLite real em memória: ordem, mapeamento de colunas, payload repetido sobe sem duplicar, limite de 50, apagar e limpar, erro de escrita vira `Failure` |
| Apresentação | `.../presentation` | sequência de estados com Turbine, mensagens por campo, editar um campo limpa só o erro dele, guarda de duplo toque, falha de histórico visível, leitura com resumo e campos TLV, histórico vazio/erro/apagar, `StateObserver` entrega o valor atual e para após `cancel()` |
| Android | `androidApp/src/test` | matriz do QR gerada com zxing decodifica de volta para o mesmo payload |

Os dados de teste são fictícios: documentos válidos só no dígito verificador, domínios reservados (`example.com`) e chaves inventadas. O encoder é comparado com payloads gerados em Python (`binascii.crc_hqx(payload, 0xFFFF)`), não com ele mesmo.

## Como rodar

```bash
./gradlew :shared:jvmTest                       # suíte inteira na JVM, em segundos
./gradlew :shared:testDebugUnitTest             # mesma suíte como Android unit test
./gradlew :androidApp:testDebugUnitTest         # teste do QR
./gradlew :shared:linkDebugTestIosSimulatorArm64  # compila a suíte para iOS (não executa)
scripts/ci.sh                                   # tudo: lint, testes e builds
```

Relatórios HTML em `shared/build/reports/tests/`.

`./gradlew :shared:iosSimulatorArm64Test` executa a suíte no Kotlin/Native, mas precisa de um simulador iOS ligado; por isso não está na pipeline.

## Resultado atual

- `:shared:jvmTest`: **89 testes**, 0 falhas.
- `:shared:testDebugUnitTest`: **89 testes**, 0 falhas.
- `:androidApp:testDebugUnitTest`: **1 teste**, 0 falhas.
- `:shared:linkDebugTestIosSimulatorArm64`: compila.

Não há relatório de cobertura: o foco foi a mutação manual abaixo, que diz mais sobre a força dos testes nas regras do que a porcentagem de linhas. Kover é o próximo passo se for preciso um número.

## Mutação manual

Para cada regra, quebrei o código de propósito, rodei só a classe de teste correspondente (`:shared:jvmTest --tests ...`) e desfiz a mudança, conferindo que o arquivo voltou idêntico.

| Ponto | Mutação | Resultado |
|---|---|---|
| `Crc16Ccitt` | condição do bit `0x8000` invertida | morta |
| `Crc16Ccitt` | valor inicial `0x0000` em vez de `0xFFFF` | morta |
| `PixKeyValidator` (CPF) | `rest < 2` → `rest <= 2` | morta |
| `PixKeyValidator` (CPF) | sem rejeitar dígitos repetidos | morta |
| `PixKeyValidator` (CNPJ) | só confere o primeiro DV | morta |
| `PixKeyValidator` (CNPJ) | letra vale o código ASCII cru (sem −48) | morta |
| `PixKeyValidator` (CNPJ) | pesos não reiniciam em 2 depois do 9 | morta |
| `PixKeyValidator` (celular) | fixo aceita prefixo 6–9 | **sobreviveu**; ganhou o teste "landline must start with 2 to 5" e passou a morrer |
| `Money` | centavos sem zero à esquerda (`10.5` em vez de `10.05`) | morta |
| `Money` | aceita 3 casas decimais | morta |
| `MerchantText` | `trimEnd` antes do corte (deixa espaço no fim) | morta |
| `BrCodeParser` | aceita valor zero no campo 54 | morta |
| `BrCodeParser` | limite do nome 25 → 26 | morta |
| `BrCodeParser` | ignora campos duplicados | morta |
| `BrCodeEncoder` | 62.05 vazio em vez de `***` | morta |
| `SqlDelightHistoryRepository` | não aplica o limite de 50 | morta |
| `GeneratePixCode` | segue com erro em valor/cidade/txid | morta |
| `GeneratePixCode` | `savedToHistory` sempre `true` | morta |
| `GenerateViewModel` | sem guarda de duplo toque | morta |
| `GenerateViewModel` | editar o campo não limpa o erro | morta |
| `HistoryViewModel` | erro de escrita não aparece | morta |

## O que ficou sem teste automatizado

- **Telas Compose e SwiftUI**: não têm regra própria (só leem o estado e chamam o ViewModel). Teste de UI exigiria emulador ou simulador.
- **QR no iOS** (Core Image): chamada direta à API do sistema; exigiria target de testes no Xcode e simulador.
- **`IosViewModelStore` e `IosAppGraph`**: compilam no framework e são exercitados ao abrir o app, sem teste automatizado.
- **Drivers `AndroidSqliteDriver` e `NativeSqliteDriver`**: o SQL e o repositório são testados com o driver JDBC; os drivers de plataforma são do SQLDelight.
