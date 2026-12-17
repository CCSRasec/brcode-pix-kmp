package dev.ccsrasec.brcode.presentation

import app.cash.turbine.test
import dev.ccsrasec.brcode.domain.history.NewHistoryEntry
import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKey
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.support.FakeHistoryRepository
import dev.ccsrasec.brcode.support.Fixtures
import dev.ccsrasec.brcode.support.MainDispatcherTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HistoryViewModelTest : MainDispatcherTest() {
    private val repository = FakeHistoryRepository()

    private suspend fun seed(
        payload: String,
        amount: Money?,
    ) = repository.save(NewHistoryEntry(payload, PixKey(PixKeyType.CPF, Fixtures.CPF), "FULANO", "RECIFE", amount, null, 7))

    @Test
    fun `empty repository shows empty state`() =
        runTest {
            val viewModel = HistoryViewModel(repository)
            assertTrue(viewModel.state.value.isEmpty)
        }

    @Test
    fun `items are masked and formatted`() =
        runTest {
            seed("P1", Money(250))
            seed("P2", null)
            val viewModel = HistoryViewModel(repository)
            val items = viewModel.state.value.items
            assertEquals(listOf("P2", "P1"), items.map { it.payload })
            assertEquals("***.456.789-**", items[0].maskedKey)
            assertEquals(GenerateViewModel.AMOUNT_OPEN, items[0].amountText)
            assertEquals("R$ 2,50", items[1].amountText)
            assertEquals(7L, items[1].createdAtEpochMillis)
        }

    @Test
    fun `delete and clear update the list`() =
        runTest {
            seed("P1", null)
            seed("P2", null)
            val viewModel = HistoryViewModel(repository)
            viewModel.state.test {
                val first = awaitItem()
                viewModel.delete(first.items.first { it.payload == "P1" }.id)
                assertEquals(listOf("P2"), awaitItem().items.map { it.payload })
                viewModel.clearAll()
                assertTrue(awaitItem().isEmpty)
            }
        }

    @Test
    fun `write failure shows message that can be dismissed`() =
        runTest {
            seed("P1", null)
            val viewModel = HistoryViewModel(repository)
            repository.failWrites = true
            viewModel.clearAll()
            assertEquals(HistoryViewModel.WRITE_ERROR, viewModel.state.value.errorMessage)
            assertEquals(1, viewModel.state.value.items.size)
            viewModel.dismissError()
            assertEquals(null, viewModel.state.value.errorMessage)
        }

    @Test
    fun `load failure is shown instead of empty`() =
        runTest {
            repository.failObserve = true
            val viewModel = HistoryViewModel(repository)
            assertEquals(HistoryViewModel.LOAD_ERROR, viewModel.state.value.errorMessage)
            assertEquals(false, viewModel.state.value.isEmpty)
        }
}
