package io.github.maniramezan.testcommons.junit

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertTrue

@ExtendWith(MainDispatcherExtension::class)
class MainDispatcherExtensionParameterTest {
    @Test
    fun resolvesTheInstalledDispatcherAsAParameter(dispatcher: TestDispatcher) =
        runTest(dispatcher) {
            var ran = false
            launch(Dispatchers.Main) { ran = true }
            testScheduler.advanceUntilIdle()
            assertTrue(ran)
        }
}
