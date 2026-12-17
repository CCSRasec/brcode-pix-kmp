# 0002 — O que fica no `shared` e o que fica na plataforma

**Status:** aceita

## Contexto

Com KMP dá para compartilhar quase tudo. Compartilhar demais deixa as UIs presas a abstrações estranhas; compartilhar de menos duplica regra. A linha precisa ser explícita.

## Decisão

| Camada | Onde | Por quê |
|---|---|---|
| Domínio (`domain/emv`, `domain/pix`, `domain/money`) | `commonMain` | Kotlin puro, sem dependência de plataforma; é o coração do app |
| Caso de uso (`GeneratePixCode`) | `commonMain` | Orquestra validação, montagem e gravação |
| Repositório e banco (`SqlDelightHistoryRepository`, `.sq`) | `commonMain` + driver por plataforma | SQL e mapeamento iguais; só o driver muda |
| ViewModels e estado de tela | `commonMain` | Erros por campo, guarda de duplo toque e textos iguais nas duas UIs |
| Textos de erro em pt-BR (`Messages`) | `commonMain` | A mesma mensagem nos dois apps, testada uma vez |
| DI (`sharedModule`) | `commonMain`; `platformModule` por `expect/actual` | Driver e dispatcher de IO são da plataforma |
| QR Code, área de transferência, data local, tema | plataforma | APIs nativas resolvem melhor ([ADR 0009](0009-qr-code-por-plataforma.md)) |

### Casos de uso só onde há orquestração

Só existe `GeneratePixCode`, porque ele junta cinco validações, o encoder, o relógio e o repositório. Ler um código é uma chamada a `BrCodeParser.parse` e listar o histórico é `repository.observeAll()`: uma classe `ReadPixCodeUseCase` que só repassa a chamada seria camada sem responsabilidade.

### Erros tipados

`Outcome<T, E>` (`Success`/`Failure`) com erros `sealed` por assunto: `PixKeyError`, `MoneyError`, `TxidError`, `MerchantTextError`, `BrCodeError`, `StorageError`. O nome não é `Result` para não sombrear o `kotlin.Result`. Exceção só existe em violação de contrato interno (`require` no `Tlv.encode`, `Money` negativo); erro de entrada do usuário nunca é exceção.

## Alternativas consideradas

- **Textos na plataforma (strings.xml / Localizable.strings)**: é o caminho certo para i18n. Descartei por ora porque o app é só pt-BR e manter três cópias das mensagens de erro do parser seria mais arriscado. Os erros continuam tipados; trocar `Messages` por recursos é localizado.
- **Formatar datas no shared**: exigiria `kotlinx-datetime` e fuso; a plataforma já formata epoch millis no locale do aparelho.

## Consequências

- O Swift só lê propriedades prontas (`keyError`, `amountText`, `summary`) e chama métodos. Nenhuma regra mora na UI.
- `Messages` é `internal`; as UIs recebem só strings.
