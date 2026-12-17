package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.emv.BrCodeEncoder
import dev.ccsrasec.brcode.domain.emv.BrCodeError
import dev.ccsrasec.brcode.domain.emv.BrCodeParser
import dev.ccsrasec.brcode.domain.emv.FieldProblem
import dev.ccsrasec.brcode.domain.emv.ParsedBrCode
import dev.ccsrasec.brcode.domain.emv.PointOfInitiation
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.domain.pix.StaticPix
import dev.ccsrasec.brcode.support.Fixtures
import dev.ccsrasec.brcode.support.Fixtures.staticBody
import dev.ccsrasec.brcode.support.Fixtures.tlv
import dev.ccsrasec.brcode.support.Fixtures.withCrc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class BrCodeParserTest {
    private fun parsed(payload: String): ParsedBrCode {
        val result = BrCodeParser.parse(payload)
        assertIs<Outcome.Success<ParsedBrCode>>(result, "esperava sucesso, veio $result")
        return result.value
    }

    private fun failure(payload: String): BrCodeError {
        val result = BrCodeParser.parse(payload)
        assertIs<Outcome.Failure<BrCodeError>>(result, "esperava erro, veio $result")
        return result.error
    }

    @Test
    fun `reads every field of a known payload`() {
        val code = parsed(Fixtures.EMAIL_PAYLOAD)
        assertEquals(Fixtures.EMAIL, code.key)
        assertEquals(PixKeyType.EMAIL, code.keyType)
        assertEquals("FULANO DE TAL", code.merchantName)
        assertEquals("SAO PAULO", code.merchantCity)
        assertEquals(Money(1_050), code.amount)
        assertEquals("PEDIDO123", code.txid)
        assertEquals(PointOfInitiation.NOT_INFORMED, code.pointOfInitiation)
        assertEquals("5CC9", code.crc)
        assertEquals(listOf("00", "26", "52", "53", "54", "58", "59", "60", "62", "63"), code.fields.map { it.id })
    }

    @Test
    fun `round trip for every key type`() {
        val keys =
            listOf(
                PixKey(PixKeyType.CPF, Fixtures.CPF),
                PixKey(PixKeyType.CNPJ, Fixtures.CNPJ_ALPHANUMERIC),
                PixKey(PixKeyType.EMAIL, Fixtures.EMAIL),
                PixKey(PixKeyType.PHONE, Fixtures.PHONE),
                PixKey(PixKeyType.RANDOM, Fixtures.RANDOM_KEY),
            )
        keys.forEach { key ->
            val pix = StaticPix(key, "LOJA FICTICIA", "NATAL", Money(99_999), "ABC123")
            val code = parsed(BrCodeEncoder.encode(pix))
            assertEquals(key.value, code.key)
            assertEquals(key.type, code.keyType)
            assertEquals(pix.amount, code.amount)
            assertEquals(pix.txid, code.txid)
        }
    }

    @Test
    fun `three asterisks become no txid and missing amount is open value`() {
        val code = parsed(Fixtures.RANDOM_KEY_PAYLOAD)
        assertNull(code.txid)
        assertNull(code.amount)
    }

    @Test
    fun `accepts optional fields uppercase gui and surrounding whitespace`() {
        val code = parsed("  ${Fixtures.PHONE_PAYLOAD_WITH_EXTRAS}\n")
        assertEquals(PointOfInitiation.SINGLE_USE, code.pointOfInitiation)
        assertEquals("CAFE", code.description)
        assertEquals(Money(123_450), code.amount)
        assertEquals(PixKeyType.PHONE, code.keyType)
    }

    @Test
    fun `accepts lowercase crc`() {
        val payload = Fixtures.EMAIL_PAYLOAD.dropLast(4) + "5cc9"
        assertEquals("5CC9", parsed(payload).crc)
    }

    @Test
    fun `pix account can live in another merchant account id`() {
        assertEquals(Fixtures.EMAIL, parsed(withCrc(staticBody(accountId = "27"))).key)
    }

    @Test
    fun `wrong crc is reported with both values`() {
        val tampered = Fixtures.EMAIL_PAYLOAD.replace("10.50", "99.50")
        val error = assertIs<BrCodeError.CrcMismatch>(failure(tampered))
        assertEquals("5CC9", error.found)
    }

    @Test
    fun `crc check runs before field validation`() {
        val body = staticBody().replace("5303986", "5303840")
        assertIs<BrCodeError.CrcMismatch>(failure(body + "6304" + "0000"))
        assertEquals(BrCodeError.InvalidField("53", FieldProblem.UNEXPECTED_VALUE), failure(withCrc(body)))
    }

    @Test
    fun `wrong length breaks the structure`() {
        val broken = Fixtures.EMAIL_PAYLOAD.replace("5913FULANO", "5940FULANO")
        assertIs<BrCodeError.Malformed>(failure(broken))
    }

    @Test
    fun `truncated payload is malformed or missing crc`() {
        assertIs<BrCodeError.Malformed>(failure(Fixtures.EMAIL_PAYLOAD.dropLast(2)))
        assertEquals(BrCodeError.MissingCrc, failure(staticBody()))
    }

    @Test
    fun `empty input`() {
        assertEquals(BrCodeError.Empty, failure("   "))
    }

    @Test
    fun `missing mandatory fields`() {
        assertEquals(BrCodeError.MissingField("59"), failure(withCrc(staticBody().replace("5913FULANO DE TAL", ""))))
        assertEquals(BrCodeError.MissingField("62"), failure(withCrc(staticBody().replace("62070503***", ""))))
        assertEquals(BrCodeError.MissingField("00"), failure(withCrc(staticBody().removePrefix("000201"))))
        val noTxid = staticBody().replace("62070503***", tlv("62", tlv("50", "X")))
        assertEquals(BrCodeError.MissingField("62.05"), failure(withCrc(noTxid)))
    }

    @Test
    fun `name and city over the limit`() {
        assertEquals(
            BrCodeError.InvalidField("59", FieldProblem.TOO_LONG),
            failure(withCrc(staticBody(name = "A".repeat(26)))),
        )
        assertEquals(
            BrCodeError.InvalidField("60", FieldProblem.TOO_LONG),
            failure(withCrc(staticBody(city = "B".repeat(16)))),
        )
        assertIs<Outcome.Success<*>>(BrCodeParser.parse(withCrc(staticBody(name = "A".repeat(25), city = "B".repeat(15)))))
    }

    @Test
    fun `txid over 25 chars and blank name`() {
        assertEquals(
            BrCodeError.InvalidField("62.05", FieldProblem.TOO_LONG),
            failure(withCrc(staticBody(txid = "T".repeat(26)))),
        )
        assertEquals(BrCodeError.InvalidField("59", FieldProblem.EMPTY), failure(withCrc(staticBody(name = "   "))))
    }

    @Test
    fun `invalid amount values`() {
        assertEquals(BrCodeError.InvalidField("54", FieldProblem.BAD_FORMAT), failure(withCrc(staticBody(amount = "10,50"))))
        assertEquals(BrCodeError.InvalidField("54", FieldProblem.BAD_FORMAT), failure(withCrc(staticBody(amount = "0.00"))))
    }

    @Test
    fun `fixed fields must have the standard values`() {
        assertEquals(
            BrCodeError.InvalidField("58", FieldProblem.UNEXPECTED_VALUE),
            failure(withCrc(staticBody().replace("5802BR", "5802US"))),
        )
        assertEquals(
            BrCodeError.InvalidField("00", FieldProblem.UNEXPECTED_VALUE),
            failure(withCrc(staticBody().replaceFirst("000201", "000202"))),
        )
        assertEquals(
            BrCodeError.InvalidField("01", FieldProblem.UNEXPECTED_VALUE),
            failure(withCrc(staticBody().replaceFirst("000201", "000201" + "010213"))),
        )
    }

    @Test
    fun `duplicate field`() {
        assertEquals(BrCodeError.DuplicateField("58"), failure(withCrc(staticBody(extra = "5802BR"))))
    }

    @Test
    fun `code without pix gui is not pix`() {
        val body = staticBody().replace("br.gov.bcb.pix", "br.gov.bcb.xyz")
        assertEquals(BrCodeError.NotPix, failure(withCrc(body)))
    }

    @Test
    fun `dynamic code with url is reported as unsupported`() {
        val account = tlv("00", "br.gov.bcb.pix") + tlv("25", "qr.example.com/v2/abc")
        val body = staticBody().replace(Regex("26\\d{2}0014br\\.gov\\.bcb\\.pix0118fulano@example\\.com"), tlv("26", account))
        assertEquals(BrCodeError.DynamicCodeNotSupported, failure(withCrc(body)))
    }

    @Test
    fun `pix account without key and without url`() {
        val body = staticBody().replace("0118fulano@example.com", "").replace("2640", "2618")
        assertEquals(BrCodeError.MissingField("26.01"), failure(withCrc(body)))
    }

    @Test
    fun `unknown key format is kept but not typed`() {
        assertNull(parsed(withCrc(staticBody(key = "chave-desconhecida"))).keyType)
    }
}
