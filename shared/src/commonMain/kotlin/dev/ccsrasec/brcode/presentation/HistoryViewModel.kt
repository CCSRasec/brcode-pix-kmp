package dev.ccsrasec.brcode.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.history.HistoryEntry
import dev.ccsrasec.brcode.domain.history.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryItemUi(
    val id: Long,
    val merchantName: String,
    val maskedKey: String,
    val amountText: String,
    val createdAtEpochMillis: Long,
    val payload: String,
)

data class HistoryUiState(
    val isLoading: Boolean = true,
    val items: List<HistoryItemUi> = emptyList(),
    val errorMessage: String? = null,
) {
    val isEmpty: Boolean get() = !isLoading && items.isEmpty() && errorMessage == null
}

class HistoryViewModel(
    private val repository: HistoryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()
    val observer: StateObserver<HistoryUiState> = StateObserver(state)

    init {
        viewModelScope.launch {
            repository
                .observeAll()
                .catch { _state.update { it.copy(isLoading = false, errorMessage = LOAD_ERROR) } }
                .collect { entries ->
                    _state.update { it.copy(isLoading = false, items = entries.map(::toUi), errorMessage = null) }
                }
        }
    }

    fun delete(id: Long) = write { repository.delete(id) }

    fun clearAll() = write { repository.clear() }

    fun dismissError() = _state.update { it.copy(errorMessage = null) }

    private fun write(block: suspend () -> Outcome<Unit, *>) {
        viewModelScope.launch {
            if (block() is Outcome.Failure) _state.update { it.copy(errorMessage = WRITE_ERROR) }
        }
    }

    private fun toUi(entry: HistoryEntry) =
        HistoryItemUi(
            id = entry.id,
            merchantName = entry.merchantName,
            maskedKey = entry.key.masked(),
            amountText = entry.amount?.formatBrl() ?: GenerateViewModel.AMOUNT_OPEN,
            createdAtEpochMillis = entry.createdAtEpochMillis,
            payload = entry.payload,
        )

    internal companion object {
        const val LOAD_ERROR = "Não foi possível carregar o histórico."
        const val WRITE_ERROR = "Não foi possível atualizar o histórico. Tente de novo."
    }
}
