package dev.ccsrasec.brcode.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.usecase.GeneratePixCode
import dev.ccsrasec.brcode.usecase.PixCodeForm
import dev.ccsrasec.brcode.usecase.PixFormErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KeyTypeOption(
    val type: PixKeyType,
    val label: String,
)

data class GeneratedCodeUi(
    val payload: String,
    val merchantName: String,
    val merchantCity: String,
    val maskedKey: String,
    val amountText: String,
    val txidText: String,
    val savedToHistory: Boolean,
)

data class GenerateUiState(
    val keyType: PixKeyType = PixKeyType.EMAIL,
    val key: String = "",
    val merchantName: String = "",
    val merchantCity: String = "",
    val amount: String = "",
    val txid: String = "",
    val keyError: String? = null,
    val merchantNameError: String? = null,
    val merchantCityError: String? = null,
    val amountError: String? = null,
    val txidError: String? = null,
    val isGenerating: Boolean = false,
    val result: GeneratedCodeUi? = null,
) {
    val keyTypeOptions: List<KeyTypeOption> = PixKeyType.entries.map { KeyTypeOption(it, Messages.keyTypeLabel(it)) }
    val keyPlaceholder: String get() = Messages.keyPlaceholder(keyType)
}

class GenerateViewModel(
    private val generatePixCode: GeneratePixCode,
) : ViewModel() {
    private val _state = MutableStateFlow(GenerateUiState())
    val state: StateFlow<GenerateUiState> = _state.asStateFlow()
    val observer: StateObserver<GenerateUiState> = StateObserver(state)

    fun onKeyTypeChange(type: PixKeyType) = _state.update { it.copy(keyType = type, keyError = null, result = null) }

    fun onKeyChange(value: String) = _state.update { it.copy(key = value, keyError = null, result = null) }

    fun onMerchantNameChange(value: String) = _state.update { it.copy(merchantName = value, merchantNameError = null, result = null) }

    fun onMerchantCityChange(value: String) = _state.update { it.copy(merchantCity = value, merchantCityError = null, result = null) }

    fun onAmountChange(value: String) = _state.update { it.copy(amount = value, amountError = null, result = null) }

    fun onTxidChange(value: String) = _state.update { it.copy(txid = value, txidError = null, result = null) }

    fun generate() {
        val current = _state.value
        if (current.isGenerating) return
        _state.update { it.copy(isGenerating = true) }
        viewModelScope.launch {
            val form =
                PixCodeForm(
                    keyType = current.keyType,
                    key = current.key,
                    merchantName = current.merchantName,
                    merchantCity = current.merchantCity,
                    amount = current.amount,
                    txid = current.txid,
                )
            when (val outcome = generatePixCode(form)) {
                is Outcome.Success -> {
                    val code = outcome.value
                    _state.update {
                        it.copy(
                            isGenerating = false,
                            result =
                                GeneratedCodeUi(
                                    payload = code.payload,
                                    merchantName = code.pix.merchantName,
                                    merchantCity = code.pix.merchantCity,
                                    maskedKey = code.pix.key.masked(),
                                    amountText = code.pix.amount?.formatBrl() ?: AMOUNT_OPEN,
                                    txidText = code.pix.txid ?: TXID_NONE,
                                    savedToHistory = code.savedToHistory,
                                ),
                        )
                    }
                }

                is Outcome.Failure -> {
                    _state.update { it.withErrors(outcome.error).copy(isGenerating = false, result = null) }
                }
            }
        }
    }

    fun clearResult() = _state.update { it.copy(result = null) }

    private fun GenerateUiState.withErrors(errors: PixFormErrors) =
        copy(
            keyError = errors.key?.let(Messages::of),
            merchantNameError = errors.merchantName?.let(Messages::ofName),
            merchantCityError = errors.merchantCity?.let(Messages::ofCity),
            amountError = errors.amount?.let(Messages::of),
            txidError = errors.txid?.let(Messages::of),
        )

    internal companion object {
        const val AMOUNT_OPEN = "Livre (quem paga digita)"
        const val TXID_NONE = "Sem identificador"
    }
}
