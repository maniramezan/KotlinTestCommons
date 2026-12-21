package io.github.maniramezan.testcommons.device

import android.os.Bundle
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InstrumentationArgumentsTest {
    @Test
    fun forwardsOnlyNamedNonEmptyArguments() {
        val forwarded = mutableMapOf<String, String>()
        val arguments = Bundle().apply {
            putString("BASE_URL", "http://10.0.2.2:8080")
            putString("EMPTY", "")
            putString("OTHER", "x")
        }
        forwardArguments(arguments, setOf("BASE_URL", "EMPTY", "MISSING")) { name, value -> forwarded[name] = value }
        assertEquals(mapOf("BASE_URL" to "http://10.0.2.2:8080"), forwarded)
        forwardArguments(null, setOf("BASE_URL")) { _, _ -> error("unexpected") }
    }
}
