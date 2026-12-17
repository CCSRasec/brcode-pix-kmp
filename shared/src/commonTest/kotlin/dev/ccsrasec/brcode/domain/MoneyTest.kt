package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.money.MoneyError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MoneyTest {
    @Test
    fun `payload amount always has two decimals and dot separator`() {
        assertEquals("123.45", Money(12_345).toPayloadAmount())
        assertEquals("0.05", Money(5).toPayloadAmount())
        assertEquals("10.00", Money(1_000).toPayloadAmount())
        assertEquals("9999999999.99", Money.MAX.toPayloadAmount())
    }

    @Test
    fun `max fits the 13 chars of field 54`() {
        assertEquals(13, Money.MAX.toPayloadAmount().length)
    }

    @Test
    fun `brl format groups thousands`() {
        assertEquals("R$ 1.234.567,89", Money(123_456_789).formatBrl())
        assertEquals("R$ 0,07", Money(7).formatBrl())
        assertEquals("R$ 100,00", Money(10_000).formatBrl())
    }

    @Test
    fun `negative money is not allowed`() {
        assertFailsWith<IllegalArgumentException> { Money(-1) }
    }

    @Test
    fun `parses payload amounts with zero one or two decimals`() {
        assertEquals(Money(1_050), Money.fromPayloadAmount("10.50"))
        assertEquals(Money(1_050), Money.fromPayloadAmount("10.5"))
        assertEquals(Money(1_000), Money.fromPayloadAmount("10"))
        assertEquals(Money(1), Money.fromPayloadAmount("0.01"))
    }

    @Test
    fun `rejects malformed payload amounts`() {
        listOf("10,50", "10.505", ".50", "1e3", "-1.00", "", "12345678901.00").forEach {
            assertNull(Money.fromPayloadAmount(it), it)
        }
    }

    @Test
    fun `parses pt-BR user input`() {
        mapOf(
            "1.234,56" to 123_456L,
            "1234,56" to 123_456L,
            "12,5" to 1_250L,
            "12.50" to 1_250L,
            "12.5" to 1_250L,
            "1.234" to 123_400L,
            "R$ 10" to 1_000L,
            ",99" to 99L,
            "0,01" to 1L,
            "9.999.999.999,99" to 999_999_999_999L,
        ).forEach { (input, cents) ->
            assertEquals(Outcome.Success(Money(cents)), Money.parseUserInput(input), input)
        }
    }

    @Test
    fun `user input errors are typed and never rounded`() {
        assertEquals(Outcome.Failure(MoneyError.TooManyDecimals), Money.parseUserInput("10,555"))
        assertEquals(Outcome.Failure(MoneyError.Empty), Money.parseUserInput("  "))
        assertEquals(Outcome.Failure(MoneyError.Zero), Money.parseUserInput("0,00"))
        assertEquals(Outcome.Failure(MoneyError.TooLarge), Money.parseUserInput("10.000.000.000,00"))
        listOf("abc", "1,2,3", "1.23.4", "12,3.4", "-5", "12.34.56", ",").forEach {
            assertEquals(Outcome.Failure(MoneyError.InvalidFormat), Money.parseUserInput(it), it)
        }
    }
}
