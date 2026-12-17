package dev.ccsrasec.brcode.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import dev.ccsrasec.brcode.presentation.GenerateViewModel
import dev.ccsrasec.brcode.presentation.HistoryViewModel
import dev.ccsrasec.brcode.presentation.ReadViewModel
import org.koin.mp.KoinPlatform
import kotlin.reflect.KClass

/** Porta de entrada do Swift: sobe o Koin uma vez, no `init` do App. */
object IosAppGraph {
    private var started = false

    fun start() {
        if (started) return
        initKoin()
        started = true
    }
}

/**
 * Dono dos ViewModels de uma tela SwiftUI. No Android quem limpa o ViewModel é a Activity;
 * no iOS o wrapper Swift chama [clear] no `deinit`, o que cancela o `viewModelScope`.
 */
class IosViewModelStore {
    private val store = ViewModelStore()
    private val provider = ViewModelProvider.create(store, KoinViewModelFactory)

    fun generate(): GenerateViewModel = provider[GenerateViewModel::class]

    fun read(): ReadViewModel = provider[ReadViewModel::class]

    fun history(): HistoryViewModel = provider[HistoryViewModel::class]

    fun clear() = store.clear()
}

private object KoinViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(
        modelClass: KClass<T>,
        extras: CreationExtras,
    ): T = KoinPlatform.getKoin().get(modelClass)
}
