package dev.ccsrasec.brcode.usecase

import dev.ccsrasec.brcode.core.AppClock
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.core.errorOrNull
import dev.ccsrasec.brcode.core.getOrNull
import dev.ccsrasec.brcode.domain.emv.BrCodeEncoder
import dev.ccsrasec.brcode.domain.history.HistoryRepository
import dev.ccsrasec.brcode.domain.history.NewHistoryEntry
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.money.MoneyError
import dev.ccsrasec.brcode.domain.pix.MerchantText
import dev.ccsrasec.brcode.domain.pix.MerchantTextError
import dev.ccsrasec.brcode.domain.pix.PixKeyError
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.domain.pix.PixKeyValidator
import dev.ccsrasec.brcode.domain.pix.StaticPix
import dev.ccsrasec.brcode.domain.pix.Txid
import dev.ccsrasec.brcode.domain.pix.TxidError

data class PixCodeForm(
    val keyType: PixKeyType,
    val key: String,
    val merchantName: String,
    val merchantCity: String,
    val amount: String = "",
    val txid: String = "",
)

data class PixFormErrors(
    val key: PixKeyError? = null,
    val merchantName: MerchantTextError? = null,
    val merchantCity: MerchantTextError? = null,
    val amount: MoneyError? = null,
    val txid: TxidError? = null,
)

data class GeneratedPixCode(
    val payload: String,
    val pix: StaticPix,
    val savedToHistory: Boolean,
)

/**
 * Valida o formulário inteiro (todos os erros de uma vez, não só o primeiro), monta o payload e
 * grava no histórico. Falha ao gravar não impede a cobrança: o código continua válido.
 */
class GeneratePixCode(
    private val repository: HistoryRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(form: PixCodeForm): Outcome<GeneratedPixCode, PixFormErrors> {
        val key = PixKeyValidator.validate(form.keyType, form.key)
        val name = MerchantText.normalizeName(form.merchantName)
        val city = MerchantText.normalizeCity(form.merchantCity)
        val amount = if (form.amount.isBlank()) Outcome.Success(null) else Money.parseUserInput(form.amount)
        val txid = Txid.validate(form.txid)

        val errors =
            PixFormErrors(
                key = key.errorOrNull(),
                merchantName = name.errorOrNull(),
                merchantCity = city.errorOrNull(),
                amount = amount.errorOrNull(),
                txid = txid.errorOrNull(),
            )
        if (errors != PixFormErrors()) return Outcome.Failure(errors)

        val pix =
            StaticPix(
                key = checkNotNull(key.getOrNull()),
                merchantName = checkNotNull(name.getOrNull()),
                merchantCity = checkNotNull(city.getOrNull()),
                amount = amount.getOrNull(),
                txid = txid.getOrNull(),
            )
        val payload = BrCodeEncoder.encode(pix)
        val saved =
            repository.save(
                NewHistoryEntry(
                    payload = payload,
                    key = pix.key,
                    merchantName = pix.merchantName,
                    merchantCity = pix.merchantCity,
                    amount = pix.amount,
                    txid = pix.txid,
                    createdAtEpochMillis = clock.nowEpochMillis(),
                ),
            )
        return Outcome.Success(GeneratedPixCode(payload, pix, savedToHistory = saved is Outcome.Success))
    }
}
