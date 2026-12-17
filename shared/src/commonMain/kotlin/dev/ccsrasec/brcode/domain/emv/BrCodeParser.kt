package dev.ccsrasec.brcode.domain.emv

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.MerchantText
import dev.ccsrasec.brcode.domain.pix.PixKeyValidator
import dev.ccsrasec.brcode.domain.pix.Txid

/**
 * Lê um BR Code estático. A ordem das checagens importa: estrutura TLV, depois CRC (um código
 * corrompido não deve gerar erro de campo enganoso), depois campos obrigatórios e valores.
 */
object BrCodeParser {
    private val mandatory =
        listOf(
            BrCodeSpec.PAYLOAD_FORMAT_INDICATOR,
            BrCodeSpec.MERCHANT_CATEGORY_CODE,
            BrCodeSpec.TRANSACTION_CURRENCY,
            BrCodeSpec.COUNTRY_CODE,
            BrCodeSpec.MERCHANT_NAME,
            BrCodeSpec.MERCHANT_CITY,
            BrCodeSpec.ADDITIONAL_DATA,
        )

    fun parse(input: String): Outcome<ParsedBrCode, BrCodeError> {
        val payload = input.trim()
        if (payload.isEmpty()) return Outcome.Failure(BrCodeError.Empty)

        val fields =
            when (val decoded = Tlv.decode(payload)) {
                is Outcome.Failure -> return Outcome.Failure(BrCodeError.Malformed(decoded.error.position))
                is Outcome.Success -> decoded.value
            }

        val crcField = fields.last()
        if (crcField.id != BrCodeSpec.CRC || crcField.length != 4) return Outcome.Failure(BrCodeError.MissingCrc)
        val expectedCrc = Crc16Ccitt.hex(payload.dropLast(4))
        if (!crcField.value.equals(expectedCrc, ignoreCase = true)) {
            return Outcome.Failure(BrCodeError.CrcMismatch(expected = expectedCrc, found = crcField.value.uppercase()))
        }

        fields
            .groupBy { it.id }
            .entries
            .firstOrNull { it.value.size > 1 }
            ?.let { return Outcome.Failure(BrCodeError.DuplicateField(it.key)) }
        val byId = fields.associateBy { it.id }

        if (fields.first().id != BrCodeSpec.PAYLOAD_FORMAT_INDICATOR) {
            return Outcome.Failure(BrCodeError.MissingField(BrCodeSpec.PAYLOAD_FORMAT_INDICATOR))
        }
        mandatory.firstOrNull { it !in byId }?.let { return Outcome.Failure(BrCodeError.MissingField(it)) }

        val fieldError = validateFixedFields(byId)
        if (fieldError != null) return Outcome.Failure(fieldError)

        val account =
            when (val found = findPixAccount(fields)) {
                is Outcome.Failure -> return found
                is Outcome.Success -> found.value
            }

        val name = byId.getValue(BrCodeSpec.MERCHANT_NAME).value
        val city = byId.getValue(BrCodeSpec.MERCHANT_CITY).value
        checkText(BrCodeSpec.MERCHANT_NAME, name, MerchantText.MAX_NAME_LENGTH)?.let { return Outcome.Failure(it) }
        checkText(BrCodeSpec.MERCHANT_CITY, city, MerchantText.MAX_CITY_LENGTH)?.let { return Outcome.Failure(it) }

        val amount =
            byId[BrCodeSpec.TRANSACTION_AMOUNT]?.let { field ->
                val money = Money.fromPayloadAmount(field.value)
                if (money == null || money.cents == 0L) {
                    return Outcome.Failure(BrCodeError.InvalidField(field.id, FieldProblem.BAD_FORMAT))
                }
                money
            }

        val txid =
            when (val result = parseTxid(byId.getValue(BrCodeSpec.ADDITIONAL_DATA))) {
                is Outcome.Failure -> return result
                is Outcome.Success -> result.value
            }

        val pointOfInitiation =
            when (byId[BrCodeSpec.POINT_OF_INITIATION]?.value) {
                null -> PointOfInitiation.NOT_INFORMED

                BrCodeSpec.REUSABLE -> PointOfInitiation.REUSABLE

                BrCodeSpec.SINGLE_USE -> PointOfInitiation.SINGLE_USE

                else -> return Outcome.Failure(
                    BrCodeError.InvalidField(BrCodeSpec.POINT_OF_INITIATION, FieldProblem.UNEXPECTED_VALUE),
                )
            }

        return Outcome.Success(
            ParsedBrCode(
                key = account.key,
                keyType = PixKeyValidator.detectType(account.key),
                merchantName = name,
                merchantCity = city,
                amount = amount,
                txid = txid,
                description = account.description,
                pointOfInitiation = pointOfInitiation,
                crc = crcField.value.uppercase(),
                fields = fields,
            ),
        )
    }

    private fun validateFixedFields(byId: Map<String, TlvField>): BrCodeError? {
        val expected =
            mapOf(
                BrCodeSpec.PAYLOAD_FORMAT_INDICATOR to BrCodeSpec.PAYLOAD_FORMAT_VALUE,
                BrCodeSpec.TRANSACTION_CURRENCY to BrCodeSpec.CURRENCY_BRL,
                BrCodeSpec.COUNTRY_CODE to BrCodeSpec.COUNTRY_BR,
            )
        expected.forEach { (id, value) ->
            if (byId.getValue(id).value != value) return BrCodeError.InvalidField(id, FieldProblem.UNEXPECTED_VALUE)
        }
        val mcc = byId.getValue(BrCodeSpec.MERCHANT_CATEGORY_CODE).value
        if (mcc.length != 4 || !mcc.all(Char::isAsciiDigit)) {
            return BrCodeError.InvalidField(BrCodeSpec.MERCHANT_CATEGORY_CODE, FieldProblem.BAD_FORMAT)
        }
        return null
    }

    private class PixAccount(
        val key: String,
        val description: String?,
    )

    private fun findPixAccount(fields: List<TlvField>): Outcome<PixAccount, BrCodeError> {
        for (field in fields) {
            if (field.id.toInt() !in BrCodeSpec.MERCHANT_ACCOUNT_RANGE) continue
            val subfields = (Tlv.decode(field.value) as? Outcome.Success)?.value ?: continue
            val bySub = subfields.associateBy { it.id }
            val gui = bySub[BrCodeSpec.GUI_SUBFIELD]?.value ?: continue
            if (!gui.equals(BrCodeSpec.PIX_GUI, ignoreCase = true)) continue

            val key = bySub[BrCodeSpec.KEY_SUBFIELD]?.value
            if (key == null) {
                return if (BrCodeSpec.URL_SUBFIELD in bySub) {
                    Outcome.Failure(BrCodeError.DynamicCodeNotSupported)
                } else {
                    Outcome.Failure(BrCodeError.MissingField("${field.id}.${BrCodeSpec.KEY_SUBFIELD}"))
                }
            }
            if (key.isEmpty() || key.length > PixKeyValidator.MAX_KEY_LENGTH) {
                val problem = if (key.isEmpty()) FieldProblem.EMPTY else FieldProblem.TOO_LONG
                return Outcome.Failure(BrCodeError.InvalidField("${field.id}.${BrCodeSpec.KEY_SUBFIELD}", problem))
            }
            return Outcome.Success(PixAccount(key, bySub[BrCodeSpec.DESCRIPTION_SUBFIELD]?.value))
        }
        return Outcome.Failure(BrCodeError.NotPix)
    }

    private fun checkText(
        id: String,
        value: String,
        maxLength: Int,
    ): BrCodeError? =
        when {
            value.isBlank() -> BrCodeError.InvalidField(id, FieldProblem.EMPTY)
            value.length > maxLength -> BrCodeError.InvalidField(id, FieldProblem.TOO_LONG)
            else -> null
        }

    private fun parseTxid(field: TlvField): Outcome<String?, BrCodeError> {
        val txidId = "${field.id}.${BrCodeSpec.TXID_SUBFIELD}"
        val subfields =
            (Tlv.decode(field.value) as? Outcome.Success)?.value
                ?: return Outcome.Failure(BrCodeError.InvalidField(field.id, FieldProblem.BAD_FORMAT))
        val txid =
            subfields.firstOrNull { it.id == BrCodeSpec.TXID_SUBFIELD }?.value
                ?: return Outcome.Failure(BrCodeError.MissingField(txidId))
        return when {
            txid == Txid.NOT_INFORMED -> Outcome.Success(null)
            txid.isEmpty() -> Outcome.Failure(BrCodeError.InvalidField(txidId, FieldProblem.EMPTY))
            txid.length > Txid.MAX_LENGTH -> Outcome.Failure(BrCodeError.InvalidField(txidId, FieldProblem.TOO_LONG))
            else -> Outcome.Success(txid)
        }
    }
}
