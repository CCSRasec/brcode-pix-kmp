package dev.ccsrasec.brcode.domain.emv

import dev.ccsrasec.brcode.domain.pix.StaticPix
import dev.ccsrasec.brcode.domain.pix.Txid

object BrCodeEncoder {
    fun encode(pix: StaticPix): String {
        val merchantAccount =
            Tlv.encode(BrCodeSpec.GUI_SUBFIELD, BrCodeSpec.PIX_GUI) +
                Tlv.encode(BrCodeSpec.KEY_SUBFIELD, pix.key.value)
        val additionalData = Tlv.encode(BrCodeSpec.TXID_SUBFIELD, pix.txid ?: Txid.NOT_INFORMED)
        val body =
            buildString {
                append(Tlv.encode(BrCodeSpec.PAYLOAD_FORMAT_INDICATOR, BrCodeSpec.PAYLOAD_FORMAT_VALUE))
                append(Tlv.encode(BrCodeSpec.MERCHANT_ACCOUNT_PIX, merchantAccount))
                append(Tlv.encode(BrCodeSpec.MERCHANT_CATEGORY_CODE, BrCodeSpec.MCC_NOT_INFORMED))
                append(Tlv.encode(BrCodeSpec.TRANSACTION_CURRENCY, BrCodeSpec.CURRENCY_BRL))
                pix.amount?.let { append(Tlv.encode(BrCodeSpec.TRANSACTION_AMOUNT, it.toPayloadAmount())) }
                append(Tlv.encode(BrCodeSpec.COUNTRY_CODE, BrCodeSpec.COUNTRY_BR))
                append(Tlv.encode(BrCodeSpec.MERCHANT_NAME, pix.merchantName))
                append(Tlv.encode(BrCodeSpec.MERCHANT_CITY, pix.merchantCity))
                append(Tlv.encode(BrCodeSpec.ADDITIONAL_DATA, additionalData))
                append(BrCodeSpec.CRC_HEADER)
            }
        return body + Crc16Ccitt.hex(body)
    }
}
