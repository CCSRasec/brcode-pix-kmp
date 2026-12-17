package dev.ccsrasec.brcode.support

import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.history.HistoryEntry
import dev.ccsrasec.brcode.domain.history.HistoryRepository
import dev.ccsrasec.brcode.domain.history.NewHistoryEntry
import dev.ccsrasec.brcode.domain.history.StorageError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

class FakeHistoryRepository : HistoryRepository {
    private val entries = MutableStateFlow<List<HistoryEntry>>(emptyList())
    private var nextId = 1L
    var failWrites = false
    var failObserve = false
    val saved = mutableListOf<NewHistoryEntry>()

    override fun observeAll(): Flow<List<HistoryEntry>> =
        if (failObserve) flow { throw IllegalStateException("banco indisponível") } else entries

    override suspend fun save(entry: NewHistoryEntry): Outcome<Unit, StorageError> =
        write {
            saved += entry
            val stored =
                HistoryEntry(
                    nextId++,
                    entry.payload,
                    entry.key,
                    entry.merchantName,
                    entry.merchantCity,
                    entry.amount,
                    entry.txid,
                    entry.createdAtEpochMillis,
                )
            entries.update { list -> listOf(stored) + list.filterNot { it.payload == entry.payload } }
        }

    override suspend fun delete(id: Long): Outcome<Unit, StorageError> = write { entries.update { list -> list.filterNot { it.id == id } } }

    override suspend fun clear(): Outcome<Unit, StorageError> = write { entries.value = emptyList() }

    private fun write(block: () -> Unit): Outcome<Unit, StorageError> {
        if (failWrites) return Outcome.Failure(StorageError(IllegalStateException("disco cheio")))
        block()
        return Outcome.Success(Unit)
    }
}
