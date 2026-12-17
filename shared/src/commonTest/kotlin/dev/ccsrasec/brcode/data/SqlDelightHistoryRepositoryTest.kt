package dev.ccsrasec.brcode.data

import app.cash.turbine.test
import dev.ccsrasec.brcode.core.Outcome
import dev.ccsrasec.brcode.domain.history.HistoryRepository
import dev.ccsrasec.brcode.domain.history.NewHistoryEntry
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.support.Fixtures
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SqlDelightHistoryRepositoryTest {
    private val driver = createTestDriver()
    private val dispatcher = StandardTestDispatcher()
    private val repository = SqlDelightHistoryRepository(createDatabase(driver), dispatcher)

    @AfterTest
    fun tearDown() = driver.close()

    private fun entry(
        payload: String,
        createdAt: Long,
        amount: Money? = Money(1_000),
    ) = NewHistoryEntry(payload, PixKey(PixKeyType.EMAIL, Fixtures.EMAIL), "FULANO", "RECIFE", amount, null, createdAt)

    @Test
    fun `lists newest first and maps every column`() =
        runTest(dispatcher) {
            repository.save(entry("A", createdAt = 1))
            repository.save(entry("B", createdAt = 2, amount = null))

            repository.observeAll().test {
                val items = awaitItem()
                assertEquals(listOf("B", "A"), items.map { it.payload })
                assertNull(items[0].amount)
                assertEquals(Money(1_000), items[1].amount)
                assertEquals(PixKey(PixKeyType.EMAIL, Fixtures.EMAIL), items[1].key)
                assertEquals(1L, items[1].createdAtEpochMillis)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `same payload moves to the top instead of duplicating`() =
        runTest(dispatcher) {
            repository.save(entry("A", createdAt = 1))
            repository.save(entry("B", createdAt = 2))
            repository.save(entry("A", createdAt = 3))

            repository.observeAll().test {
                val items = awaitItem()
                assertEquals(listOf("A", "B"), items.map { it.payload })
                assertEquals(3L, items.first().createdAtEpochMillis)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `keeps only the most recent entries up to the limit`() =
        runTest(dispatcher) {
            val total = HistoryRepository.LIMIT + 3
            (1..total).forEach { repository.save(entry("P$it", createdAt = it)) }

            repository.observeAll().test {
                val items = awaitItem()
                assertEquals(HistoryRepository.LIMIT.toInt(), items.size)
                assertEquals("P$total", items.first().payload)
                assertEquals("P4", items.last().payload)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `delete and clear`() =
        runTest(dispatcher) {
            repository.save(entry("A", createdAt = 1))
            repository.save(entry("B", createdAt = 2))

            repository.observeAll().test {
                val first = awaitItem()
                assertIs<Outcome.Success<Unit>>(repository.delete(first.first { it.payload == "A" }.id))
                assertEquals(listOf("B"), awaitItem().map { it.payload })
                assertIs<Outcome.Success<Unit>>(repository.clear())
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `write errors become a typed failure`() =
        runTest(dispatcher) {
            driver.close()
            assertIs<Outcome.Failure<*>>(repository.save(entry("A", createdAt = 1)))
        }
}
