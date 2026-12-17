package dev.ccsrasec.brcode.presentation

import dev.ccsrasec.brcode.support.MainDispatcherTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class StateObserverTest : MainDispatcherTest() {
    @Test
    fun `delivers current value then updates until cancelled`() =
        runTest {
            val flow = MutableStateFlow(1)
            val observer = StateObserver(flow)
            val received = mutableListOf<Int>()

            val subscription = observer.subscribe { received += it }
            flow.value = 2
            subscription.cancel()
            flow.value = 3

            assertEquals(listOf(1, 2), received)
            assertEquals(3, observer.current)
        }
}
