package dev.ccsrasec.brcode.domain.emv

/** IDs e valores fixos do BR Code (Manual de Padrões para Iniciação do Pix, BCB). */
object BrCodeSpec {
    const val PAYLOAD_FORMAT_INDICATOR = "00"
    const val POINT_OF_INITIATION = "01"
    const val MERCHANT_ACCOUNT_PIX = "26"
    const val MERCHANT_CATEGORY_CODE = "52"
    const val TRANSACTION_CURRENCY = "53"
    const val TRANSACTION_AMOUNT = "54"
    const val COUNTRY_CODE = "58"
    const val MERCHANT_NAME = "59"
    const val MERCHANT_CITY = "60"
    const val ADDITIONAL_DATA = "62"
    const val CRC = "63"

    const val GUI_SUBFIELD = "00"
    const val KEY_SUBFIELD = "01"
    const val DESCRIPTION_SUBFIELD = "02"
    const val URL_SUBFIELD = "25"
    const val TXID_SUBFIELD = "05"

    const val PAYLOAD_FORMAT_VALUE = "01"
    const val PIX_GUI = "br.gov.bcb.pix"
    const val MCC_NOT_INFORMED = "0000"
    const val CURRENCY_BRL = "986"
    const val COUNTRY_BR = "BR"
    const val REUSABLE = "11"
    const val SINGLE_USE = "12"

    /** Faixa de IDs reservada a "Merchant Account Information" no EMV. */
    val MERCHANT_ACCOUNT_RANGE = 26..51

    /** "6304": o CRC é calculado sobre o payload inteiro incluindo o próprio cabeçalho do campo 63. */
    const val CRC_HEADER = CRC + "04"

    fun fieldName(id: String): String =
        when (id) {
            PAYLOAD_FORMAT_INDICATOR -> {
                "Payload Format Indicator"
            }

            POINT_OF_INITIATION -> {
                "Point of Initiation Method"
            }

            MERCHANT_CATEGORY_CODE -> {
                "Merchant Category Code"
            }

            TRANSACTION_CURRENCY -> {
                "Transaction Currency"
            }

            TRANSACTION_AMOUNT -> {
                "Transaction Amount"
            }

            COUNTRY_CODE -> {
                "Country Code"
            }

            MERCHANT_NAME -> {
                "Merchant Name"
            }

            MERCHANT_CITY -> {
                "Merchant City"
            }

            ADDITIONAL_DATA -> {
                "Additional Data Field Template"
            }

            CRC -> {
                "CRC16"
            }

            else -> {
                when (id.toIntOrNull()) {
                    in MERCHANT_ACCOUNT_RANGE -> "Merchant Account Information"
                    in 80..99 -> "Unreserved Template"
                    else -> "Campo $id"
                }
            }
        }
}
