package dev.ccsrasec.brcode.domain

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.pix.MerchantText
import dev.ccsrasec.brcode.domain.pix.MerchantTextError
import dev.ccsrasec.brcode.domain.pix.Txid
import dev.ccsrasec.brcode.domain.pix.TxidError
import kotlin.test.Test
import kotlin.test.assertEquals

class MerchantTextAndTxidTest {
    @Test
    fun `removes accents uppercases and collapses spaces`() {
        assertEquals(Outcome.Success("JOAO DA CONCEICAO"), MerchantText.normalizeName("  João   da Conceição "))
        assertEquals(Outcome.Success("SAO PAULO"), MerchantText.normalizeCity("São Paulo"))
        assertEquals(Outcome.Success("ACUCAR CAFE 2"), MerchantText.normalizeName("Açúcar & Café #2"))
    }

    @Test
    fun `name is cut at 25 and city at 15 without trailing space`() {
        assertEquals(
            Outcome.Success("MERCADINHO FICTICIO DO BA"),
            MerchantText.normalizeName("Mercadinho Fictício do Bairro Novo"),
        )
        assertEquals(Outcome.Success("SAO JOSE DOS CA"), MerchantText.normalizeCity("São José dos Campos"))
        assertEquals(Outcome.Success("BELO HORIZONTE"), MerchantText.normalizeCity("Belo Horizonte Norte"))
        assertEquals(25, (MerchantText.normalizeName("a".repeat(40)) as Outcome.Success).value.length)
    }

    @Test
    fun `text without letters or digits is empty`() {
        assertEquals(Outcome.Failure(MerchantTextError.Empty), MerchantText.normalizeName(" -- !! "))
        assertEquals(Outcome.Failure(MerchantTextError.Empty), MerchantText.normalizeCity(""))
    }

    @Test
    fun `txid blank means not informed`() {
        assertEquals(Outcome.Success(null), Txid.validate("   "))
    }

    @Test
    fun `txid accepts 25 alphanumerics and rejects more or symbols`() {
        assertEquals(Outcome.Success("A".repeat(25)), Txid.validate("A".repeat(25)))
        assertEquals(Outcome.Failure(TxidError.TooLong), Txid.validate("A".repeat(26)))
        assertEquals(Outcome.Failure(TxidError.InvalidCharacters), Txid.validate("PEDIDO-1"))
        assertEquals(Outcome.Failure(TxidError.InvalidCharacters), Txid.validate("PEDIDOÇ"))
    }
}
