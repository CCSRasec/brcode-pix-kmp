package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.domain.emv.BrCodeEncoder
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.domain.pix.StaticPix
import dev.ccsrasec.brcode.support.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrCodeEncoderTest {
    @Test
    fun `matches payload computed by an independent implementation`() {
        val pix =
            StaticPix(
                key = PixKey(PixKeyType.EMAIL, Fixtures.EMAIL),
                merchantName = "FULANO DE TAL",
                merchantCity = "SAO PAULO",
                amount = Money(1_050),
                txid = "PEDIDO123",
            )
        assertEquals(Fixtures.EMAIL_PAYLOAD, BrCodeEncoder.encode(pix))
    }

    @Test
    fun `without amount and txid omits field 54 and uses three asterisks`() {
        val pix =
            StaticPix(
                key = PixKey(PixKeyType.RANDOM, Fixtures.RANDOM_KEY),
                merchantName = "LOJA FICTICIA",
                merchantCity = "CURITIBA",
            )
        val payload = BrCodeEncoder.encode(pix)
        assertEquals(Fixtures.RANDOM_KEY_PAYLOAD, payload)
        assertFalse(payload.contains("5303986" + "54"))
        assertTrue(payload.contains("62070503***"))
    }

    @Test
    fun `longest key still fits the merchant account template`() {
        val local = "a".repeat(77 - "@example.com".length)
        val pix =
            StaticPix(
                key = PixKey(PixKeyType.EMAIL, "$local@example.com"),
                merchantName = "A".repeat(25),
                merchantCity = "B".repeat(15),
            )
        assertTrue(BrCodeEncoder.encode(pix).contains("2699" + "0014br.gov.bcb.pix0177"))
    }
}
