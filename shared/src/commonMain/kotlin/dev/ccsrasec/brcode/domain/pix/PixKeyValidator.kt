package dev.ccsrasec.brcode.domain.pix

import dev.ccsrasec.brcode.core.Outcome

object PixKeyValidator {
    /** 99 do template 26 menos o GUI (18) e o cabeçalho do subcampo 01 (4). */
    const val MAX_KEY_LENGTH = 77

    private val emailPattern =
        Regex(
            "^[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$",
        )
    private val uuidPattern = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    private val phonePattern = Regex("""^\+55([1-9]{2})(9\d{8}|[2-5]\d{7})$""")
    private val cnpjPattern = Regex("^[0-9A-Z]{12}[0-9]{2}$")

    fun validate(
        type: PixKeyType,
        raw: String,
    ): Outcome<PixKey, PixKeyError> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return Outcome.Failure(PixKeyError.Empty)
        return when (type) {
            PixKeyType.CPF -> validateCpf(trimmed)
            PixKeyType.CNPJ -> validateCnpj(trimmed)
            PixKeyType.EMAIL -> validateEmail(trimmed)
            PixKeyType.PHONE -> validatePhone(trimmed)
            PixKeyType.RANDOM -> validateRandom(trimmed)
        }
    }

    /** Para códigos lidos: a chave vem sem o tipo, então inferimos pelo formato. */
    fun detectType(value: String): PixKeyType? =
        when {
            phonePattern.matches(value) -> PixKeyType.PHONE
            emailPattern.matches(value) -> PixKeyType.EMAIL
            uuidPattern.matches(value) -> PixKeyType.RANDOM
            value.length == 11 && value.all(Char::isDigit) && isValidCpf(value) -> PixKeyType.CPF
            cnpjPattern.matches(value) && isValidCnpj(value) -> PixKeyType.CNPJ
            else -> null
        }

    private fun validateCpf(raw: String): Outcome<PixKey, PixKeyError> {
        val digits = raw.filterNot { it == '.' || it == '-' || it == ' ' }
        if (digits.length != 11 || !digits.all { it in '0'..'9' }) {
            return Outcome.Failure(PixKeyError.InvalidFormat(PixKeyType.CPF))
        }
        if (!isValidCpf(digits)) return Outcome.Failure(PixKeyError.InvalidCheckDigits(PixKeyType.CPF))
        return Outcome.Success(PixKey(PixKeyType.CPF, digits))
    }

    /** Aceita o CNPJ alfanumérico (12 primeiros caracteres A–Z ou 0–9, DV numérico). */
    private fun validateCnpj(raw: String): Outcome<PixKey, PixKeyError> {
        val compact = raw.filterNot { it == '.' || it == '/' || it == '-' || it == ' ' }.uppercase()
        if (!cnpjPattern.matches(compact)) return Outcome.Failure(PixKeyError.InvalidFormat(PixKeyType.CNPJ))
        if (!isValidCnpj(compact)) return Outcome.Failure(PixKeyError.InvalidCheckDigits(PixKeyType.CNPJ))
        return Outcome.Success(PixKey(PixKeyType.CNPJ, compact))
    }

    private fun validateEmail(raw: String): Outcome<PixKey, PixKeyError> {
        val email = raw.lowercase()
        if (email.length > MAX_KEY_LENGTH) return Outcome.Failure(PixKeyError.TooLong)
        if (!emailPattern.matches(email)) return Outcome.Failure(PixKeyError.InvalidFormat(PixKeyType.EMAIL))
        return Outcome.Success(PixKey(PixKeyType.EMAIL, email))
    }

    private fun validatePhone(raw: String): Outcome<PixKey, PixKeyError> {
        val compact = raw.filterNot { it == ' ' || it == '(' || it == ')' || it == '-' }
        val normalized =
            when {
                compact.startsWith("+") -> compact
                compact.length in 10..11 -> "+55$compact"
                else -> compact
            }
        if (!phonePattern.matches(normalized)) return Outcome.Failure(PixKeyError.InvalidFormat(PixKeyType.PHONE))
        return Outcome.Success(PixKey(PixKeyType.PHONE, normalized))
    }

    private fun validateRandom(raw: String): Outcome<PixKey, PixKeyError> {
        val uuid = raw.lowercase()
        if (!uuidPattern.matches(uuid)) return Outcome.Failure(PixKeyError.InvalidFormat(PixKeyType.RANDOM))
        return Outcome.Success(PixKey(PixKeyType.RANDOM, uuid))
    }

    internal fun isValidCpf(digits: String): Boolean {
        if (digits.all { it == digits[0] }) return false
        val numbers = digits.map { it - '0' }
        val first = cpfCheckDigit(numbers.take(9))
        val second = cpfCheckDigit(numbers.take(9) + first)
        return numbers[9] == first && numbers[10] == second
    }

    private fun cpfCheckDigit(numbers: List<Int>): Int {
        val weightStart = numbers.size + 1
        val sum = numbers.withIndex().sumOf { (index, value) -> value * (weightStart - index) }
        val rest = sum % 11
        return if (rest < 2) 0 else 11 - rest
    }

    internal fun isValidCnpj(value: String): Boolean {
        if (value.all { it == value[0] }) return false
        val numbers = value.map { it.code - '0'.code }
        val first = cnpjCheckDigit(numbers.take(12))
        val second = cnpjCheckDigit(numbers.take(12) + first)
        return numbers[12] == first && numbers[13] == second
    }

    private fun cnpjCheckDigit(numbers: List<Int>): Int {
        val weights = (2..9).toList()
        val sum = numbers.reversed().withIndex().sumOf { (index, value) -> value * weights[index % weights.size] }
        val rest = sum % 11
        return if (rest < 2) 0 else 11 - rest
    }
}
