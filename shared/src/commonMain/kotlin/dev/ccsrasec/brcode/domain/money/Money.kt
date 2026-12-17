package dev.ccsrasec.brcode.domain.money

import dev.ccsrasec.brcode.core.Outcome

/** Valor em centavos inteiros. Nunca passa por ponto flutuante. */
data class Money(
    val cents: Long,
) : Comparable<Money> {
    init {
        require(cents >= 0) { "Valor negativo não existe em cobrança Pix" }
    }

    /** Formato do campo 54 do BR Code: ponto como separador decimal, sempre duas casas. */
    fun toPayloadAmount(): String = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

    fun formatBrl(): String {
        val reais = (cents / 100).toString()
        val grouped =
            reais
                .reversed()
                .chunked(3)
                .joinToString(".")
                .reversed()
        return "R$ $grouped,${(cents % 100).toString().padStart(2, '0')}"
    }

    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)

    companion object {
        /** 13 caracteres no campo 54: "9999999999.99". */
        val MAX = Money(999_999_999_999)

        private val payloadPattern = Regex("""^(\d{1,10})(?:\.(\d{1,2}))?$""")

        fun ofCents(cents: Long): Money = Money(cents)

        fun fromPayloadAmount(text: String): Money? {
            val match = payloadPattern.matchEntire(text) ?: return null
            val (whole, fraction) = match.destructured
            return Money(whole.toLong() * 100 + fraction.padEnd(2, '0').toLong())
        }

        /**
         * Interpreta o que a pessoa digita em pt-BR: "1.234,56", "1234,56", "12,5" ou "12.50".
         * Vírgula é sempre decimal. Sem vírgula, um ponto seguido de 1 ou 2 dígitos no fim vira decimal;
         * qualquer outro ponto é separador de milhar. Mais de duas casas é erro, não arredondamento.
         */
        fun parseUserInput(text: String): Outcome<Money, MoneyError> {
            val compact = text.trim().removePrefix("R$").replace(" ", "")
            if (compact.isEmpty()) return Outcome.Failure(MoneyError.Empty)
            if (compact.any { it !in '0'..'9' && it != '.' && it != ',' }) {
                return Outcome.Failure(MoneyError.InvalidFormat)
            }
            val (wholePart, fractionPart) = splitDecimal(compact) ?: return Outcome.Failure(MoneyError.InvalidFormat)
            if (fractionPart.length > 2) return Outcome.Failure(MoneyError.TooManyDecimals)
            val wholeDigits = wholePart.replace(".", "")
            if (!isValidGrouping(wholePart) || (wholeDigits.isEmpty() && fractionPart.isEmpty())) {
                return Outcome.Failure(MoneyError.InvalidFormat)
            }
            if (wholeDigits.trimStart('0').length > 10) return Outcome.Failure(MoneyError.TooLarge)
            val cents = (wholeDigits.ifEmpty { "0" }.toLong()) * 100 + fractionPart.padEnd(2, '0').toLong()
            return when {
                cents == 0L -> Outcome.Failure(MoneyError.Zero)
                cents > MAX.cents -> Outcome.Failure(MoneyError.TooLarge)
                else -> Outcome.Success(Money(cents))
            }
        }

        private fun splitDecimal(text: String): Pair<String, String>? {
            if (text.count { it == ',' } > 1) return null
            val comma = text.indexOf(',')
            if (comma >= 0) {
                val fraction = text.substring(comma + 1)
                if (fraction.contains('.')) return null
                return text.substring(0, comma) to fraction
            }
            val lastDot = text.lastIndexOf('.')
            val digitsAfterDot = text.length - lastDot - 1
            return if (lastDot >= 0 && digitsAfterDot in 1..2 && text.count { it == '.' } == 1) {
                text.substring(0, lastDot) to text.substring(lastDot + 1)
            } else {
                text to ""
            }
        }

        private fun isValidGrouping(whole: String): Boolean {
            if (!whole.contains('.')) return true
            val groups = whole.split('.')
            return groups.first().length in 1..3 && groups.drop(1).all { it.length == 3 }
        }
    }
}

sealed interface MoneyError {
    data object Empty : MoneyError

    data object InvalidFormat : MoneyError

    data object TooManyDecimals : MoneyError

    data object Zero : MoneyError

    data object TooLarge : MoneyError
}
