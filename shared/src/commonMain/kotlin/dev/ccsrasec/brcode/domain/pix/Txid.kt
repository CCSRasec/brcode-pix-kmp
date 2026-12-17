package dev.ccsrasec.brcode.domain.pix

import dev.ccsrasec.brcode.core.Outcome

sealed interface TxidError {
    data object TooLong : TxidError

    data object InvalidCharacters : TxidError
}

object Txid {
    const val MAX_LENGTH = 25

    /** Valor do subcampo 62.05 quando o recebedor não quer identificar a cobrança. */
    const val NOT_INFORMED = "***"

    private val allowed = Regex("^[A-Za-z0-9]+$")

    /** Vazio é válido e significa "sem identificador". Caracteres fora do padrão são erro, não são removidos. */
    fun validate(raw: String): Outcome<String?, TxidError> {
        val value = raw.trim()
        return when {
            value.isEmpty() -> Outcome.Success(null)
            value.length > MAX_LENGTH -> Outcome.Failure(TxidError.TooLong)
            !allowed.matches(value) -> Outcome.Failure(TxidError.InvalidCharacters)
            else -> Outcome.Success(value)
        }
    }
}
