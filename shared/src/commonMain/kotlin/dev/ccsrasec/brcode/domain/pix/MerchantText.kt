package dev.ccsrasec.brcode.domain.pix

import dev.ccsrasec.brcode.core.Outcome

sealed interface MerchantTextError {
    data object Empty : MerchantTextError
}

/**
 * Nome (59) e cidade (60) saem só com A–Z, 0–9 e espaço. Acento e cedilha viram a letra base;
 * o resto é descartado. Assim qualquer app de banco lê o código, inclusive os que tratam o
 * payload como ASCII puro.
 */
object MerchantText {
    const val MAX_NAME_LENGTH = 25
    const val MAX_CITY_LENGTH = 15

    private val accents: Map<Char, Char> =
        buildMap {
            "ÁÀÂÃÄÅ".forEach { put(it, 'A') }
            "ÉÈÊË".forEach { put(it, 'E') }
            "ÍÌÎÏ".forEach { put(it, 'I') }
            "ÓÒÔÕÖ".forEach { put(it, 'O') }
            "ÚÙÛÜ".forEach { put(it, 'U') }
            put('Ç', 'C')
            put('Ñ', 'N')
            put('Ý', 'Y')
        }

    fun normalizeName(raw: String): Outcome<String, MerchantTextError> = normalize(raw, MAX_NAME_LENGTH)

    fun normalizeCity(raw: String): Outcome<String, MerchantTextError> = normalize(raw, MAX_CITY_LENGTH)

    internal fun normalize(
        raw: String,
        maxLength: Int,
    ): Outcome<String, MerchantTextError> {
        val cleaned =
            raw
                .uppercase()
                .map { accents[it] ?: it }
                .map { if (it in 'A'..'Z' || it in '0'..'9') it else ' ' }
                .joinToString("")
                .split(' ')
                .filter(String::isNotEmpty)
                .joinToString(" ")
                .take(maxLength)
                .trimEnd()
        return if (cleaned.isEmpty()) Outcome.Failure(MerchantTextError.Empty) else Outcome.Success(cleaned)
    }
}
