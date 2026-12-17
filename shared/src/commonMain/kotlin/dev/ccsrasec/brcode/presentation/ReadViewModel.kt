package dev.ccsrasec.brcode.presentation

import androidx.lifecycle.ViewModel
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.emv.BrCodeParser
import dev.ccsrasec.brcode.domain.emv.BrCodeSpec
import dev.ccsrasec.brcode.domain.emv.ParsedBrCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LabeledValue(
    val label: String,
    val value: String,
)

data class RawFieldUi(
    val id: String,
    val name: String,
    val length: Int,
    val value: String,
)

data class ReadUiState(
    val input: String = "",
    val summary: List<LabeledValue> = emptyList(),
    val rawFields: List<RawFieldUi> = emptyList(),
    val errorMessage: String? = null,
) {
    val hasResult: Boolean get() = summary.isNotEmpty()
}

/** Parse é síncrono e barato (payload de no máximo algumas centenas de caracteres): não há coroutine aqui. */
class ReadViewModel : ViewModel() {
    private val _state = MutableStateFlow(ReadUiState())
    val state: StateFlow<ReadUiState> = _state.asStateFlow()
    val observer: StateObserver<ReadUiState> = StateObserver(state)

    fun onInputChange(value: String) = _state.update { ReadUiState(input = value) }

    fun read() {
        val input = _state.value.input
        _state.update {
            when (val outcome = BrCodeParser.parse(input)) {
                is Outcome.Success -> ReadUiState(input, outcome.value.toSummary(), outcome.value.toRawFields())
                is Outcome.Failure -> ReadUiState(input, errorMessage = Messages.of(outcome.error))
            }
        }
    }

    fun clear() = _state.update { ReadUiState() }

    private fun ParsedBrCode.toSummary(): List<LabeledValue> =
        buildList {
            add(LabeledValue("Tipo de chave", keyType?.let(Messages::keyTypeLabel) ?: "Não reconhecido"))
            add(LabeledValue("Chave", key))
            add(LabeledValue("Recebedor", merchantName))
            add(LabeledValue("Cidade", merchantCity))
            add(LabeledValue("Valor", amount?.formatBrl() ?: GenerateViewModel.AMOUNT_OPEN))
            add(LabeledValue("Identificador", txid ?: GenerateViewModel.TXID_NONE))
            description?.let { add(LabeledValue("Descrição", it)) }
            add(LabeledValue("Uso", Messages.pointOfInitiation(pointOfInitiation)))
            add(LabeledValue("CRC16", "$crc (válido)"))
        }

    private fun ParsedBrCode.toRawFields(): List<RawFieldUi> =
        fields.map { RawFieldUi(it.id, BrCodeSpec.fieldName(it.id), it.length, it.value) }
}
