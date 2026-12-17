# 0001 — Kotlin Multiplatform com UI nativa (Compose e SwiftUI)

**Status:** aceita

## Contexto

O app precisa rodar em Android e iOS e mostrar domínio de KMP sem abrir mão do que cada plataforma faz melhor. A regra de negócio (montar e ler BR Code, validar chave, CRC, valor) é idêntica nas duas e é exatamente o tipo de código que dá problema quando escrito duas vezes: um CRC certo no Android e errado no iOS gera cobrança que um banco aceita e outro recusa.

## Decisão

- **Lógica compartilhada em Kotlin** no módulo `shared` (domínio, casos de uso, persistência, DI e ViewModels).
- **UI nativa em cada plataforma**: Jetpack Compose com Material 3 no `androidApp`, SwiftUI no `iosApp`.
- O iOS consome o `shared` como framework estático `Shared`, gerado pelo Gradle (`embedAndSignAppleFrameworkForXcode`) numa fase de script do Xcode.

```mermaid
flowchart LR
  subgraph shared [shared - Kotlin]
    D[Domínio: TLV, CRC16, chaves, Money]
    U[GeneratePixCode]
    R[(SQLDelight)]
    VM[ViewModels + StateObserver]
  end
  A[androidApp - Compose] --> VM
  I[iosApp - SwiftUI] -->|Shared.framework| VM
  VM --> U --> D
  U --> R
```

## Alternativas consideradas

- **Compose Multiplatform no iOS**: uma UI só, menos código. Descartei porque o objetivo é comprovar Swift/SwiftUI também, e porque teclado, `Form`, `TabView`, área de transferência e acessibilidade ficam mais naturais com SwiftUI. Para um app de duas ou três telas, o custo de manter duas UIs é baixo.
- **Só a regra de negócio compartilhada (sem ViewModel no shared)**: cada plataforma teria seu ViewModel. Duplica a orquestração da tela (erros por campo, guarda de duplo toque, mensagens), que também é regra e também tem teste.
- **Dois apps nativos sem KMP**: duplicaria o CRC, o parser e os validadores, justamente o que precisa ser byte a byte igual.

## Consequências

- Uma correção no parser vale para as duas plataformas, com um conjunto de testes só.
- O time iOS precisa do JDK e do Gradle para compilar o app (a fase de script chama o Gradle). Documentado no README.
- A interface Kotlin vista pelo Swift passa por Objective-C: enums viram classes, `sealed` perde a exaustividade e `suspend` vira callback. Por isso os estados de tela são classes simples com strings e listas ([ADR 0008](0008-viewmodel-e-stateflow-no-swift.md)).
