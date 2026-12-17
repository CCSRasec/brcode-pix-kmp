package dev.ccsrasec.brcode.presentation

import app.cash.turbine.test
import dev.ccsrasec.brcode.core.AppClock
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.support.FakeHistoryRepository
import dev.ccsrasec.brcode.support.Fixtures
import dev.ccsrasec.brcode.support.MainDispatcherTest
import dev.ccsrasec.brcode.usecase.GeneratePixCode
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GenerateViewModelTest : MainDispatcherTest(StandardTestDispatcher()) {
    private val repository = FakeHistoryRepository()
    private val viewModel = GenerateViewModel(GeneratePixCode(repository, AppClock { 42 }))

    private fun fillValidForm() {
        viewModel.onKeyTypeChange(PixKeyType.EMAIL)
        viewModel.onKeyChange(Fixtures.EMAIL)
        viewModel.onMerchantNameChange("Fulano de Tal")
        viewModel.onMerchantCityChange("São Paulo")
        viewModel.onAmountChange("10,50")
        viewModel.onTxidChange("PEDIDO123")
    }

    @Test
    fun `generate shows loading then the payload`() =
        runTest(dispatcher) {
            fillValidForm()
            viewModel.state.test {
                assertNull(awaitItem().result)
                viewModel.generate()
                assertTrue(awaitItem().isGenerating)
                val done = awaitItem()
                assertFalse(done.isGenerating)
                val result = assertNotNull(done.result)
                assertEquals(Fixtures.EMAIL_PAYLOAD, result.payload)
                assertEquals("R$ 10,50", result.amountText)
                assertEquals("f***@example.com", result.maskedKey)
                assertEquals("PEDIDO123", result.txidText)
                assertTrue(result.savedToHistory)
            }
        }

    @Test
    fun `invalid form maps every error to a message`() =
        runTest(dispatcher) {
            viewModel.onKeyTypeChange(PixKeyType.CPF)
            viewModel.onKeyChange("123")
            viewModel.onAmountChange("abc")
            viewModel.onTxidChange("a-b")
            viewModel.generate()
            testScheduler.advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals("CPF deve ter 11 dígitos.", state.keyError)
            assertNotNull(state.merchantNameError)
            assertNotNull(state.merchantCityError)
            assertEquals("Valor inválido. Use, por exemplo, 1.234,56.", state.amountError)
            assertNotNull(state.txidError)
            assertNull(state.result)
            assertTrue(repository.saved.isEmpty())
        }

    @Test
    fun `editing a field clears only its error and the old result`() =
        runTest(dispatcher) {
            viewModel.generate()
            testScheduler.advanceUntilIdle()
            assertNotNull(viewModel.state.value.keyError)

            viewModel.onKeyChange(Fixtures.EMAIL)
            val state = viewModel.state.value
            assertNull(state.keyError)
            assertNotNull(state.merchantNameError)
        }

    @Test
    fun `changing key type clears key error and updates placeholder`() =
        runTest(dispatcher) {
            viewModel.generate()
            testScheduler.advanceUntilIdle()
            viewModel.onKeyTypeChange(PixKeyType.CNPJ)
            assertNull(viewModel.state.value.keyError)
            assertEquals("00.000.000/0000-00", viewModel.state.value.keyPlaceholder)
            assertEquals(5, viewModel.state.value.keyTypeOptions.size)
        }

    @Test
    fun `double tap generates only once`() =
        runTest(dispatcher) {
            fillValidForm()
            viewModel.generate()
            viewModel.generate()
            testScheduler.advanceUntilIdle()
            assertEquals(1, repository.saved.size)
        }

    @Test
    fun `history failure is surfaced but code is shown`() =
        runTest(dispatcher) {
            repository.failWrites = true
            fillValidForm()
            viewModel.generate()
            testScheduler.advanceUntilIdle()
            assertFalse(assertNotNull(viewModel.state.value.result).savedToHistory)
        }

    @Test
    fun `open amount label when amount is blank`() =
        runTest(dispatcher) {
            fillValidForm()
            viewModel.onAmountChange("")
            viewModel.onTxidChange("")
            viewModel.generate()
            testScheduler.advanceUntilIdle()
            val result = assertNotNull(viewModel.state.value.result)
            assertEquals(GenerateViewModel.AMOUNT_OPEN, result.amountText)
            assertEquals(GenerateViewModel.TXID_NONE, result.txidText)
            viewModel.clearResult()
            assertNull(viewModel.state.value.result)
        }
}
