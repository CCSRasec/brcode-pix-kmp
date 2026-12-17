package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyError
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.domain.pix.PixKeyType.CNPJ
import dev.ccsrasec.brcode.domain.pix.PixKeyType.CPF
import dev.ccsrasec.brcode.domain.pix.PixKeyType.EMAIL
import dev.ccsrasec.brcode.domain.pix.PixKeyType.PHONE
import dev.ccsrasec.brcode.domain.pix.PixKeyType.RANDOM
import dev.ccsrasec.brcode.domain.pix.PixKeyValidator
import dev.ccsrasec.brcode.support.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PixKeyValidatorTest {
    private fun valid(
        type: PixKeyType,
        raw: String,
        expected: String,
    ) = assertEquals(Outcome.Success(PixKey(type, expected)), PixKeyValidator.validate(type, raw), raw)

    private fun invalid(
        type: PixKeyType,
        raw: String,
        error: PixKeyError,
    ) = assertEquals(Outcome.Failure(error), PixKeyValidator.validate(type, raw), raw)

    @Test
    fun `cpf accepts formatted and raw digits`() {
        valid(CPF, Fixtures.CPF_FORMATTED, Fixtures.CPF)
        valid(CPF, " ${Fixtures.CPF} ", Fixtures.CPF)
        valid(CPF, "98765432100", "98765432100")
    }

    @Test
    fun `cpf with zero remainder check digit`() {
        valid(CPF, "39053344705", "39053344705")
    }

    @Test
    fun `cpf rejects wrong check digits on each position`() {
        invalid(CPF, "12345678919", PixKeyError.InvalidCheckDigits(CPF))
        invalid(CPF, "12345678908", PixKeyError.InvalidCheckDigits(CPF))
    }

    @Test
    fun `cpf rejects repeated digits even when check digits match`() {
        invalid(CPF, "11111111111", PixKeyError.InvalidCheckDigits(CPF))
        invalid(CPF, "00000000000", PixKeyError.InvalidCheckDigits(CPF))
    }

    @Test
    fun `cpf rejects wrong size and letters`() {
        invalid(CPF, "1234567890", PixKeyError.InvalidFormat(CPF))
        invalid(CPF, "123456789012", PixKeyError.InvalidFormat(CPF))
        invalid(CPF, "1234567890a", PixKeyError.InvalidFormat(CPF))
    }

    @Test
    fun `cnpj numeric and alphanumeric`() {
        valid(CNPJ, Fixtures.CNPJ_FORMATTED, Fixtures.CNPJ)
        valid(CNPJ, "12.abc.345/01de-35", Fixtures.CNPJ_ALPHANUMERIC)
        invalid(CNPJ, "11222333000182", PixKeyError.InvalidCheckDigits(CNPJ))
        invalid(CNPJ, "11222333000191", PixKeyError.InvalidCheckDigits(CNPJ))
        invalid(CNPJ, "12ABC34501DE36", PixKeyError.InvalidCheckDigits(CNPJ))
        invalid(CNPJ, "00000000000000", PixKeyError.InvalidCheckDigits(CNPJ))
        invalid(CNPJ, "12ABC34501DEAB", PixKeyError.InvalidFormat(CNPJ))
        invalid(CNPJ, "1122233300018", PixKeyError.InvalidFormat(CNPJ))
    }

    @Test
    fun `email is lowercased and limited to 77 chars`() {
        valid(EMAIL, "Fulano@Example.COM", Fixtures.EMAIL)
        val local = "a".repeat(77 - "@example.com".length)
        valid(EMAIL, "$local@example.com", "$local@example.com")
        invalid(EMAIL, "a$local@example.com", PixKeyError.TooLong)
        invalid(EMAIL, "fulano.example.com", PixKeyError.InvalidFormat(EMAIL))
        invalid(EMAIL, "fulano@example", PixKeyError.InvalidFormat(EMAIL))
    }

    @Test
    fun `phone accepts local formats and adds country code`() {
        valid(PHONE, "(11) 98765-4321", Fixtures.PHONE)
        valid(PHONE, "+55 11 98765-4321", Fixtures.PHONE)
        valid(PHONE, "1132654321", "+551132654321")
    }

    @Test
    fun `phone rejects invalid ddd mobile prefix and foreign numbers`() {
        invalid(PHONE, "(01) 98765-4321", PixKeyError.InvalidFormat(PHONE))
        invalid(PHONE, "(11) 88765-4321", PixKeyError.InvalidFormat(PHONE))
        invalid(PHONE, "+1 415 555 0100", PixKeyError.InvalidFormat(PHONE))
        invalid(PHONE, "987654321", PixKeyError.InvalidFormat(PHONE))
    }

    @Test
    fun `landline must start with 2 to 5`() {
        valid(PHONE, "(11) 2265-4321", "+551122654321")
        valid(PHONE, "(11) 5265-4321", "+551152654321")
        invalid(PHONE, "(11) 6265-4321", PixKeyError.InvalidFormat(PHONE))
        invalid(PHONE, "(11) 1265-4321", PixKeyError.InvalidFormat(PHONE))
    }

    @Test
    fun `random key must be a uuid`() {
        valid(RANDOM, Fixtures.RANDOM_KEY.uppercase(), Fixtures.RANDOM_KEY)
        invalid(RANDOM, Fixtures.RANDOM_KEY.drop(1), PixKeyError.InvalidFormat(RANDOM))
        invalid(RANDOM, Fixtures.RANDOM_KEY.replace("-", ""), PixKeyError.InvalidFormat(RANDOM))
    }

    @Test
    fun `blank key is empty error for every type`() {
        PixKeyType.entries.forEach { invalid(it, "   ", PixKeyError.Empty) }
    }

    @Test
    fun `detects type of keys read from payloads`() {
        assertEquals(CPF, PixKeyValidator.detectType(Fixtures.CPF))
        assertEquals(CNPJ, PixKeyValidator.detectType(Fixtures.CNPJ))
        assertEquals(CNPJ, PixKeyValidator.detectType(Fixtures.CNPJ_ALPHANUMERIC))
        assertEquals(EMAIL, PixKeyValidator.detectType(Fixtures.EMAIL))
        assertEquals(PHONE, PixKeyValidator.detectType(Fixtures.PHONE))
        assertEquals(RANDOM, PixKeyValidator.detectType(Fixtures.RANDOM_KEY))
        assertNull(PixKeyValidator.detectType("12345678900"))
        assertNull(PixKeyValidator.detectType("qualquer-coisa"))
    }

    @Test
    fun `masks keys for lists`() {
        assertEquals("***.456.789-**", PixKey(CPF, Fixtures.CPF).masked())
        assertEquals("11.222.333/0001-81", PixKey(CNPJ, Fixtures.CNPJ).masked())
        assertEquals("f***@example.com", PixKey(EMAIL, Fixtures.EMAIL).masked())
        assertEquals("+55 11 ****-4321", PixKey(PHONE, Fixtures.PHONE).masked())
        assertEquals("123e4567-****-****-****-4000", PixKey(RANDOM, Fixtures.RANDOM_KEY).masked())
    }
}
