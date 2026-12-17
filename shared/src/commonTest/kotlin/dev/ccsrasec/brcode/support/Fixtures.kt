package dev.ccsrasec.brcode.support

import dev.ccsrasec.brcode.domain.emv.Crc16Ccitt

/** Dados 100% fictícios: documentos válidos só no dígito verificador, domínios reservados (RFC 2606). */
object Fixtures {
    const val CPF = "12345678909"
    const val CPF_FORMATTED = "123.456.789-09"
    const val CNPJ = "11222333000181"
    const val CNPJ_FORMATTED = "11.222.333/0001-81"
    const val CNPJ_ALPHANUMERIC = "12ABC34501DE35"
    const val EMAIL = "fulano@example.com"
    const val PHONE = "+5511987654321"
    const val RANDOM_KEY = "123e4567-e89b-42d3-a456-426614174000"

    /** Calculado fora do app (Python, `binascii.crc_hqx(payload, 0xFFFF)`), para não validar o encoder com ele mesmo. */
    const val EMAIL_PAYLOAD =
        "00020126400014br.gov.bcb.pix0118fulano@example.com520400005303986540510.505802BR" +
            "5913FULANO DE TAL6009SAO PAULO62130509PEDIDO12363045CC9"

    const val RANDOM_KEY_PAYLOAD =
        "00020126580014br.gov.bcb.pix0136123e4567-e89b-42d3-a456-4266141740005204000053039865802BR" +
            "5913LOJA FICTICIA6008CURITIBA62070503***63043FDF"

    /** Ponto de iniciação 12, GUI em maiúsculas, descrição (26.02), MCC preenchido e valor com uma casa. */
    const val PHONE_PAYLOAD_WITH_EXTRAS =
        "00020101021226440014BR.GOV.BCB.PIX0114+55119876543210204CAFE52045812530398654061234.55802BR" +
            "5915PADARIA EXEMPLO6006RECIFE62070503ABC630482A2"

    fun tlv(
        id: String,
        value: String,
    ): String = id + value.length.toString().padStart(2, '0') + value

    fun withCrc(bodyWithoutCrc: String): String {
        val body = bodyWithoutCrc + "6304"
        return body + Crc16Ccitt.hex(body)
    }

    fun staticBody(
        key: String = EMAIL,
        name: String = "FULANO DE TAL",
        city: String = "SAO PAULO",
        amount: String? = null,
        txid: String = "***",
        accountId: String = "26",
        extra: String = "",
    ): String =
        tlv("00", "01") +
            tlv(accountId, tlv("00", "br.gov.bcb.pix") + tlv("01", key)) +
            tlv("52", "0000") +
            tlv("53", "986") +
            (amount?.let { tlv("54", it) } ?: "") +
            tlv("58", "BR") +
            tlv("59", name) +
            tlv("60", city) +
            tlv("62", tlv("05", txid)) +
            extra
}
