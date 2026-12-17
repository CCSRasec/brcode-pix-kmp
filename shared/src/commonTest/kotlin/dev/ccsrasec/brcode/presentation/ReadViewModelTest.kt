package dev.ccsrasec.brcode.presentation

import app.cash.turbine.test
import dev.ccsrasec.brcode.support.Fixtures
import dev.ccsrasec.brcode.support.MainDispatcherTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReadViewModelTest : MainDispatcherTest() {
    private val viewModel = ReadViewModel()

    @Test
    fun `valid payload shows readable summary and raw fields`() =
        runTest {
            viewModel.state.test {
                awaitItem()
                viewModel.onInputChange(Fixtures.EMAIL_PAYLOAD)
                awaitItem()
                viewModel.read()
                val state = awaitItem()
                assertTrue(state.hasResult)
                assertNull(state.errorMessage)
                val summary = state.summary.associate { it.label to it.value }
                assertEquals("E-mail", summary["Tipo de chave"])
                assertEquals(Fixtures.EMAIL, summary["Chave"])
                assertEquals("R$ 10,50", summary["Valor"])
                assertEquals("PEDIDO123", summary["Identificador"])
                assertEquals("5CC9 (válido)", summary["CRC16"])
                assertEquals("Transaction Amount", state.rawFields.first { it.id == "54" }.name)
                assertEquals(5, state.rawFields.first { it.id == "54" }.length)
            }
        }

    @Test
    fun `invalid payload shows a typed message and no fields`() =
        runTest {
            viewModel.onInputChange(Fixtures.EMAIL_PAYLOAD.replace("10.50", "99.50"))
            viewModel.read()
            val state = viewModel.state.value
            assertFalse(state.hasResult)
            assertTrue(state.errorMessage!!.startsWith("CRC não confere"))
        }

    @Test
    fun `editing the input clears previous result`() =
        runTest {
            viewModel.onInputChange(Fixtures.EMAIL_PAYLOAD)
            viewModel.read()
            viewModel.onInputChange("x")
            assertFalse(viewModel.state.value.hasResult)
            assertEquals("x", viewModel.state.value.input)
            viewModel.clear()
            assertEquals("", viewModel.state.value.input)
        }

    @Test
    fun `missing field message names the field`() =
        runTest {
            viewModel.onInputChange(Fixtures.withCrc(Fixtures.staticBody().replace("6009SAO PAULO", "")))
            viewModel.read()
            assertEquals("Falta o campo obrigatório 60 (Merchant City).", viewModel.state.value.errorMessage)
        }
}
