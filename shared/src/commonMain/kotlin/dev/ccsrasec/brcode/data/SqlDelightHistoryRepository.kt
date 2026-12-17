package dev.ccsrasec.brcode.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.data.db.BrCodeDatabase
import dev.ccsrasec.brcode.data.db.GeneratedCode
import dev.ccsrasec.brcode.domain.history.HistoryEntry
import dev.ccsrasec.brcode.domain.history.HistoryRepository
import dev.ccsrasec.brcode.domain.history.NewHistoryEntry
import dev.ccsrasec.brcode.domain.history.StorageError
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightHistoryRepository(
    database: BrCodeDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) : HistoryRepository {
    private val queries = database.generatedCodeQueries

    override fun observeAll(): Flow<List<HistoryEntry>> =
        queries
            .selectAll()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.mapNotNull(::toEntry) }

    override suspend fun save(entry: NewHistoryEntry): Outcome<Unit, StorageError> =
        write {
            queries.transaction {
                queries.upsert(
                    payload = entry.payload,
                    key_type = entry.key.type.name,
                    key_value = entry.key.value,
                    merchant_name = entry.merchantName,
                    merchant_city = entry.merchantCity,
                    amount_cents = entry.amount?.cents,
                    txid = entry.txid,
                    created_at = entry.createdAtEpochMillis,
                )
                queries.trimTo(HistoryRepository.LIMIT)
            }
        }

    override suspend fun delete(id: Long): Outcome<Unit, StorageError> = write { queries.deleteById(id) }

    override suspend fun clear(): Outcome<Unit, StorageError> = write { queries.deleteAll() }

    private suspend fun write(block: () -> Unit): Outcome<Unit, StorageError> =
        withContext(ioDispatcher) {
            try {
                block()
                Outcome.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Failure(StorageError(e))
            }
        }

    /** Linha com tipo de chave desconhecido (ex.: banco de uma versão futura) é ignorada, não derruba a lista. */
    private fun toEntry(row: GeneratedCode): HistoryEntry? {
        val type = PixKeyType.entries.firstOrNull { it.name == row.key_type } ?: return null
        return HistoryEntry(
            id = row.id,
            payload = row.payload,
            key = PixKey(type, row.key_value),
            merchantName = row.merchant_name,
            merchantCity = row.merchant_city,
            amount = row.amount_cents?.takeIf { it > 0 }?.let(Money::ofCents),
            txid = row.txid,
            createdAtEpochMillis = row.created_at,
        )
    }
}
