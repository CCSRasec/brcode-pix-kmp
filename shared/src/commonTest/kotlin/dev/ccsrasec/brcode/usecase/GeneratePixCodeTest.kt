package dev.ccsrasec.brcode.usecase

import dev.ccsrasec.brcode.core.AppClock
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.emv.BrCodeParser
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.money.MoneyError
import dev.ccsrasec.brcode.domain.pix.MerchantTextError
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyError
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.domain.pix.TxidError
import dev.ccsrasec.brcode.support.FakeHistoryRepository
import dev.ccsrasec.brcode.support.Fixtures
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GeneratePixCodeTest {
    private val repository = FakeHistoryRepository()
    private val clock = AppClock { 1_765_000_000_000 }
    private val generate = GeneratePixCode(repository, clock)

    private val validForm =
        PixCodeForm(
            keyType = PixKeyType.CPF,
            key = Fixtures.CPF_FORMATTED,
            merchantName = "Fulano de Tál",
            merchantCity = "São Paulo",
            amount = "1.234,56",
            txid = "PEDIDO42",
        )

    @Test
    fun `valid form produces a payload that the parser accepts and saves it`() =
        runTest {
            val result = assertIs<Outcome.Success<GeneratedPixCode>>(generate(validForm)).value

            assertEquals(PixKey(PixKeyType.CPF, Fixtures.CPF), result.pix.key)
            assertEquals("FULANO DE TAL", result.pix.merchantName)
            assertEquals("SAO PAULO", result.pix.merchantCity)
            assertEquals(Money(123_456), result.pix.amount)
            assertTrue(result.savedToHistory)

            val parsed = assertIs<Outcome.Success<*>>(BrCodeParser.parse(result.payload))
            assertEquals(Fixtures.CPF, (parsed.value as dev.ccsrasec.brcode.domain.emv.ParsedBrCode).key)

            val saved = repository.saved.single()
            assertEquals(result.payload, saved.payload)
            assertEquals(1_765_000_000_000, saved.createdAtEpochMillis)
            assertEquals("PEDIDO42", saved.txid)
        }

    @Test
    fun `blank amount and txid mean open value and no identifier`() =
        runTest {
            val result = assertIs<Outcome.Success<GeneratedPixCode>>(generate(validForm.copy(amount = " ", txid = ""))).value
            assertEquals(null, result.pix.amount)
            assertEquals(null, result.pix.txid)
        }

    @Test
    fun `reports every invalid field at once and saves nothing`() =
        runTest {
            val form = PixCodeForm(PixKeyType.CPF, "12345678900", "!!", "", "10,555", "PED-1")
            val errors = assertIs<Outcome.Failure<PixFormErrors>>(generate(form)).error

            assertEquals(PixKeyError.InvalidCheckDigits(PixKeyType.CPF), errors.key)
            assertEquals(MerchantTextError.Empty, errors.merchantName)
            assertEquals(MerchantTextError.Empty, errors.merchantCity)
            assertEquals(MoneyError.TooManyDecimals, errors.amount)
            assertEquals(TxidError.InvalidCharacters, errors.txid)
            assertTrue(repository.saved.isEmpty())
        }

    @Test
    fun `single invalid field keeps the others clean`() =
        runTest {
            val errors = assertIs<Outcome.Failure<PixFormErrors>>(generate(validForm.copy(amount = "0"))).error
            assertEquals(PixFormErrors(amount = MoneyError.Zero), errors)
        }

    @Test
    fun `history failure does not block the code`() =
        runTest {
            repository.failWrites = true
            val result = assertIs<Outcome.Success<GeneratedPixCode>>(generate(validForm)).value
            assertFalse(result.savedToHistory)
            assertTrue(result.payload.startsWith("000201"))
        }
}
