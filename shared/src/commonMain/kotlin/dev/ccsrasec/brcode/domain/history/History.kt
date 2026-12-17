package dev.ccsrasec.brcode.domain.history

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKey
import kotlinx.coroutines.flow.Flow

data class HistoryEntry(
    val id: Long,
    val payload: String,
    val key: PixKey,
    val merchantName: String,
    val merchantCity: String,
    val amount: Money?,
    val txid: String?,
    val createdAtEpochMillis: Long,
)

data class NewHistoryEntry(
    val payload: String,
    val key: PixKey,
    val merchantName: String,
    val merchantCity: String,
    val amount: Money?,
    val txid: String?,
    val createdAtEpochMillis: Long,
)

data class StorageError(
    val cause: Throwable,
)

interface HistoryRepository {
    /** Mais recente primeiro. */
    fun observeAll(): Flow<List<HistoryEntry>>

    /** Payload repetido não duplica: sobe para o topo com a data nova. Guarda no máximo [LIMIT] itens. */
    suspend fun save(entry: NewHistoryEntry): Outcome<Unit, StorageError>

    suspend fun delete(id: Long): Outcome<Unit, StorageError>

    suspend fun clear(): Outcome<Unit, StorageError>

    companion object {
        const val LIMIT = 50L
    }
}
