# 0008 — ViewModel do androidx no `shared` e StateFlow observado pelo Swift

**Status:** aceita

## Contexto

Os ViewModels ficam no `shared` ([ADR 0002](0002-o-que-fica-no-shared.md)). No Android eles precisam do ciclo de vida da Activity; no iOS, alguém tem que cancelar o escopo quando a tela some. E o Swift não sabe coletar um `StateFlow`: pela ponte Objective-C, `Flow` vira um protocolo sem genéricos e `collect` é `suspend`.

## Decisão

### ViewModel

Os três ViewModels estendem `androidx.lifecycle.ViewModel` (artefato multiplataforma, 2.10) e usam `viewModelScope`. Estado em `MutableStateFlow` exposto como `StateFlow`; cada tela tem um `data class` de estado só com tipos simples (strings, booleanos, listas de classes simples).

- **Android**: `koinViewModel()` no Compose e `collectAsStateWithLifecycle()`.
- **iOS**: `IosViewModelStore` (em `iosMain`) cria os ViewModels com `ViewModelProvider.create(store, factory)` e expõe `clear()`. O wrapper Swift chama `clear()` no `isolated deinit`, o que cancela o `viewModelScope`, como a Activity faz no Android.

### StateFlow no Swift: `StateObserver<T>`

```kotlin
class StateObserver<T : Any>(private val flow: StateFlow<T>) {
    val current: T get() = flow.value
    fun subscribe(onEach: (T) -> Unit): Subscription
}
```

É uma **classe genérica** de propósito: o Objective-C preserva genéricos de classe, então no Swift o tipo chega como `StateObserver<GenerateUiState>` e o callback recebe o estado já tipado. A coleta roda em `Dispatchers.Main.immediate` e é cancelada por `Subscription.cancel()`.

No Swift, um único `ObservableObject` genérico liga tudo:

```swift
@MainActor
final class SharedViewModel<VM: AnyObject, State: AnyObject>: ObservableObject {
    @Published private(set) var state: State
    // init: cria o VM pelo IosViewModelStore, lê observer.current e assina subscribe
    isolated deinit { subscription?.cancel(); store.clear() }
}

@StateObject private var model = SharedViewModel(create: { $0.generate() }, observer: { $0.observer })
```

```mermaid
sequenceDiagram
  participant V as SwiftUI View
  participant S as SharedViewModel (Swift)
  participant O as StateObserver (Kotlin)
  participant VM as GenerateViewModel (Kotlin)
  V->>S: @StateObject init
  S->>VM: IosViewModelStore.generate()
  S->>O: subscribe { state in ... }
  V->>VM: viewModel.generate()
  VM-->>O: StateFlow emite
  O-->>S: onEach(GenerateUiState)
  S-->>V: @Published state
  V->>S: tela sai (deinit)
  S->>O: subscription.cancel()
  S->>VM: store.clear() → viewModelScope cancelado
```

## Alternativas consideradas

- **SKIE (Touchlab)**: converte `Flow` em `AsyncSequence` e `sealed` em `enum` Swift, bem mais confortável. Descartei porque o plugin é atrelado à versão exata do compilador Kotlin e costuma atrasar alguns dias ou semanas a cada versão nova; num repositório de portfólio, que precisa compilar daqui a um ano, uma dependência de compilador a menos pesa mais. A ponte própria tem 20 linhas e é testada.
- **KMP-NativeCoroutines**: mesma questão (plugin KSP + biblioteca Swift via SPM).
- **Swift Export (experimental no Kotlin 2.x)**: ainda não cobre coroutines.
- **ViewModel próprio, sem androidx**: evita a dependência, mas perde a integração direta com Compose e com o `ViewModelStore` do Android.

## Consequências

- O Swift lê enums Kotlin como classes (`PixKeyType.email`) e não tem `switch` exaustivo sobre `sealed`. Por isso os estados de tela não usam `sealed`: erro é uma `String?` por campo.
- Os ViewModels não dependem de nada do Android e rodam nos testes JVM com `Dispatchers.setMain`.
- `isolated deinit` exige Swift 6.2 ou mais novo (Xcode 26+).
