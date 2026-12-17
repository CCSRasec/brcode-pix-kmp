package dev.ccsrasec.brcode.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

fun interface Subscription {
    fun cancel()
}

/**
 * Ponte de StateFlow para Swift. Classe genérica (e não função de extensão) porque o Objective-C
 * preserva o parâmetro de tipo em classes: no Swift o callback chega tipado como o estado da tela.
 */
class StateObserver<T : Any>(
    private val flow: StateFlow<T>,
) {
    val current: T get() = flow.value

    fun subscribe(onEach: (T) -> Unit): Subscription {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch { flow.collect { onEach(it) } }
        return Subscription { scope.cancel() }
    }
}
