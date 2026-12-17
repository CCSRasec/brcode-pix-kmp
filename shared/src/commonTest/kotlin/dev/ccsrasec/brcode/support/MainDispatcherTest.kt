package dev.ccsrasec.brcode.support

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/** `viewModelScope` usa `Dispatchers.Main.immediate`; nos testes ele vira um dispatcher de teste. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTest(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) {
    @BeforeTest
    fun setUpMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDownMain() = Dispatchers.resetMain()
}
