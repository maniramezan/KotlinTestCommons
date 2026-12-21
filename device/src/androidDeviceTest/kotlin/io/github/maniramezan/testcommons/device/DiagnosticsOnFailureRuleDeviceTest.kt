package io.github.maniramezan.testcommons.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import java.io.File
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class DiagnosticsOnFailureRuleDeviceTest {
    @get:Rule
    val fixture = FixtureRule()

    @Test
    fun diagnosticsAreWrittenOnFailure() {
        val directory = File(InstrumentationRegistry.getInstrumentation().context.cacheDir, "diagnostics-test")
        directory.deleteRecursively()
        val rule = DiagnosticsOnFailureRule(directory)
        val failing = object : Statement() {
            override fun evaluate(): Unit = throw IllegalStateException("boom")
        }
        val description = Description.createTestDescription(DiagnosticsOnFailureRuleDeviceTest::class.java, "fails[1]")
        assertFailsWith<IllegalStateException> { rule.apply(failing, description).evaluate() }
        assertTrue(File(directory, "DiagnosticsOnFailureRuleDeviceTest/fails_1_.png").length() > 0)
        assertTrue(File(directory, "DiagnosticsOnFailureRuleDeviceTest/fails_1_.xml").readText().contains("Save"))
    }
}
