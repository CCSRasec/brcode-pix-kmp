package dev.ccsrasec.brcode.domain.pix

import dev.ccsrasec.brcode.domain.money.Money

/** Cobrança estática já validada e normalizada; pronta para virar payload. */
data class StaticPix(
    val key: PixKey,
    val merchantName: String,
    val merchantCity: String,
    val amount: Money? = null,
    val txid: String? = null,
)
