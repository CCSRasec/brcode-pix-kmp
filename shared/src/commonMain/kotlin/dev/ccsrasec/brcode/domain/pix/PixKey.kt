package dev.ccsrasec.brcode.domain.pix

enum class PixKeyType { CPF, CNPJ, EMAIL, PHONE, RANDOM }

/** Chave já normalizada no formato que vai para o subcampo 26.01. */
data class PixKey(
    val type: PixKeyType,
    val value: String,
) {
    /** Versão para listas e telas de histórico: não expõe o CPF inteiro nem o e-mail completo. */
    fun masked(): String =
        when (type) {
            PixKeyType.CPF -> "***.${value.substring(3, 6)}.${value.substring(6, 9)}-**"
            PixKeyType.CNPJ -> formatCnpj(value)
            PixKeyType.EMAIL -> maskEmail(value)
            PixKeyType.PHONE -> "+55 ${value.substring(3, 5)} ****-${value.takeLast(4)}"
            PixKeyType.RANDOM -> value.take(8) + "-****-****-****-" + value.takeLast(4)
        }

    private fun formatCnpj(digits: String): String =
        "${digits.substring(0, 2)}.${digits.substring(2, 5)}.${digits.substring(5, 8)}/" +
            "${digits.substring(8, 12)}-${digits.substring(12, 14)}"

    private fun maskEmail(email: String): String {
        val at = email.indexOf('@')
        val user = email.substring(0, at)
        return user.first() + "***" + email.substring(at)
    }
}

sealed interface PixKeyError {
    data object Empty : PixKeyError

    data class InvalidFormat(
        val type: PixKeyType,
    ) : PixKeyError

    data class InvalidCheckDigits(
        val type: PixKeyType,
    ) : PixKeyError

    data object TooLong : PixKeyError
}
