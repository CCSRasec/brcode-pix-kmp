import Shared
import SwiftUI

/// Liga um ViewModel do módulo `shared` ao SwiftUI.
///
/// O StateFlow chega pelo `StateObserver` (classe genérica do Kotlin, então o estado vem tipado).
/// Quando a tela sai da hierarquia, o `deinit` cancela a assinatura e limpa o `ViewModelStore`,
/// o que cancela o `viewModelScope`, o mesmo que a Activity faz no Android.
@MainActor
final class SharedViewModel<VM: AnyObject, State: AnyObject>: ObservableObject {
    let viewModel: VM
    @Published private(set) var state: State

    private let store: IosViewModelStore
    private var subscription: Subscription?

    init(
        create: (IosViewModelStore) -> VM,
        observer: (VM) -> StateObserver<State>
    ) {
        let store = IosViewModelStore()
        let viewModel = create(store)
        let stateObserver = observer(viewModel)
        self.store = store
        self.viewModel = viewModel
        self.state = stateObserver.current
        subscription = stateObserver.subscribe { [weak self] newState in
            MainActor.assumeIsolated { self?.state = newState }
        }
    }

    isolated deinit {
        subscription?.cancel()
        store.clear()
    }
}
