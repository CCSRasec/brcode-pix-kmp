package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.emv.Tlv
import dev.ccsrasec.brcode.domain.emv.TlvError
import dev.ccsrasec.brcode.domain.emv.TlvField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TlvTest {
    @Test
    fun `encode pads length to two digits`() {
        assertEquals("0002AB", Tlv.encode("00", "AB"))
        assertEquals("5303986", Tlv.encode("53", "986"))
        assertEquals("6000", Tlv.encode("60", ""))
    }

    @Test
    fun `encode accepts 99 chars and rejects 100`() {
        assertEquals(103, Tlv.encode("26", "a".repeat(99)).length)
        assertFailsWith<IllegalArgumentException> { Tlv.encode("26", "a".repeat(100)) }
    }

    @Test
    fun `encode rejects non numeric id`() {
        assertFailsWith<IllegalArgumentException> { Tlv.encode("A1", "x") }
        assertFailsWith<IllegalArgumentException> { Tlv.encode("1", "x") }
    }

    @Test
    fun `decode reads sequential fields`() {
        val result = Tlv.decode("0002AB5303986")
        assertEquals(Outcome.Success(listOf(TlvField("00", "AB"), TlvField("53", "986"))), result)
    }

    @Test
    fun `decode reports truncated value with its position`() {
        assertEquals(Outcome.Failure(TlvError.Truncated(10)), Tlv.decode("0002AB5310986"))
    }

    @Test
    fun `decode reports truncated header`() {
        assertEquals(Outcome.Failure(TlvError.Truncated(6)), Tlv.decode("0002AB53"))
    }

    @Test
    fun `decode reports invalid id and length`() {
        assertEquals(Outcome.Failure(TlvError.InvalidId(0)), Tlv.decode("X002AB"))
        assertEquals(Outcome.Failure(TlvError.InvalidLength(2)), Tlv.decode("00A2AB"))
    }
}
