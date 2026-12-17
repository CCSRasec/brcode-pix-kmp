# 0007 — Injeção de dependência com Koin

**Status:** aceita

## Contexto

O `shared` precisa montar o mesmo grafo (relógio, banco, repositório, caso de uso, ViewModels) em Android e iOS, trocando só o driver do banco e o dispatcher de IO.

## Decisão

- **Koin 4**, que é multiplataforma e não usa geração de código nem reflexão no iOS.
- `sharedModule` em `commonMain` declara tudo que é comum; `ViewModels` com `viewModelOf`.
- `platformModule` é `expect/actual`: cada plataforma entrega `SqlDriver` e o `CoroutineDispatcher` de IO (qualificador `io`).
- `initKoin { ... }` é chamado uma vez: no Android em `BrCodeApplication.onCreate` (com `androidContext`), no iOS em `IosAppGraph.shared.start()` no `init` do `App`.
- Android obtém os ViewModels com `koinViewModel()`; o iOS com `IosViewModelStore`, que usa `ViewModelProvider` com uma fábrica que resolve pelo Koin ([ADR 0008](0008-viewmodel-e-stateflow-no-swift.md)).
- **Testes não usam Koin**: constroem as classes com fakes pelo construtor. O Koin é só a cola da composição.

## Alternativas consideradas

- **DI manual (um `AppContainer`)**: funciona e é explícito; para este tamanho seria suficiente. Escolhi Koin porque é o padrão de fato em KMP e integra direto com o `ViewModel` do Android, o que é parte do que o projeto quer mostrar.
- **kotlin-inject / Metro (DI em tempo de compilação)**: erros de grafo aparecem no build, o que é melhor em projetos grandes, mas exige KSP ou plugin de compilador em todos os alvos.

## Consequências

- Erro de grafo aparece em tempo de execução. Mitigado por ser um grafo pequeno, exercitado ao abrir cada tela, e pelos builds de Android e iOS que sobem o app com o mesmo `initKoin`.
- O Swift chama uma única porta (`IosAppGraph`, `IosViewModelStore`) e não enxerga o Koin.
