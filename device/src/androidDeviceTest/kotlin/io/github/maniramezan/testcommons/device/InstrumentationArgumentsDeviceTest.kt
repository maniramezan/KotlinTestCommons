package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class InstrumentationArgumentsDeviceTest {
    @Test
    fun readsInstrumentationArguments() {
        assertNull(instrumentationArgument("testcommons.absent"))
    }
}
