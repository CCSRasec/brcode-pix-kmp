package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.domain.emv.Crc16Ccitt
import kotlin.test.Test
import kotlin.test.assertEquals

class Crc16CcittTest {
    @Test
    fun `check value of CRC-16 CCITT-FALSE`() {
        assertEquals(0x29B1, Crc16Ccitt.compute("123456789".encodeToByteArray()))
    }

    @Test
    fun `empty input returns initial value`() {
        assertEquals(0xFFFF, Crc16Ccitt.compute(ByteArray(0)))
    }

    @Test
    fun `single byte vector`() {
        assertEquals(0xB915, Crc16Ccitt.compute("A".encodeToByteArray()))
    }

    @Test
    fun `hex is uppercase and padded to four chars`() {
        assertEquals("29B1", Crc16Ccitt.hex("123456789"))
        val padded = (0..2000).map { "x$it" }.first { Crc16Ccitt.compute(it.encodeToByteArray()) < 0x1000 }
        assertEquals(4, Crc16Ccitt.hex(padded).length)
        assertEquals('0', Crc16Ccitt.hex(padded).first())
    }
}
