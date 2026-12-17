package dev.ccsrasec.brcode.domain.emv

import dev.ccsrasec.brcode.core.Outcome

data class TlvField(
    val id: String,
    val value: String,
) {
    val length: Int get() = value.length
}

sealed interface TlvError {
    val position: Int

    data class InvalidId(
        override val position: Int,
    ) : TlvError

    data class InvalidLength(
        override val position: Int,
    ) : TlvError

    data class Truncated(
        override val position: Int,
    ) : TlvError
}

/**
 * TLV do EMV QRCPS-MPM: ID com 2 dígitos, tamanho com 2 dígitos e o valor.
 * O tamanho é contado em caracteres; como o payload gerado é ASCII, coincide com bytes.
 */
object Tlv {
    const val MAX_VALUE_LENGTH = 99

    fun encode(
        id: String,
        value: String,
    ): String {
        require(id.length == 2 && id.all(Char::isAsciiDigit)) { "ID TLV inválido: $id" }
        require(value.length <= MAX_VALUE_LENGTH) { "Valor do campo $id passa de $MAX_VALUE_LENGTH caracteres" }
        return id + value.length.toString().padStart(2, '0') + value
    }

    fun decode(text: String): Outcome<List<TlvField>, TlvError> {
        val fields = mutableListOf<TlvField>()
        var cursor = 0
        while (cursor < text.length) {
            if (cursor + 4 > text.length) return Outcome.Failure(TlvError.Truncated(cursor))
            val id = text.substring(cursor, cursor + 2)
            if (!id.all(Char::isAsciiDigit)) return Outcome.Failure(TlvError.InvalidId(cursor))
            val lengthText = text.substring(cursor + 2, cursor + 4)
            if (!lengthText.all(Char::isAsciiDigit)) return Outcome.Failure(TlvError.InvalidLength(cursor + 2))
            val length = lengthText.toInt()
            val valueStart = cursor + 4
            val valueEnd = valueStart + length
            if (valueEnd > text.length) return Outcome.Failure(TlvError.Truncated(valueStart))
            fields += TlvField(id, text.substring(valueStart, valueEnd))
            cursor = valueEnd
        }
        return Outcome.Success(fields)
    }
}

internal fun Char.isAsciiDigit(): Boolean = this in '0'..'9'
