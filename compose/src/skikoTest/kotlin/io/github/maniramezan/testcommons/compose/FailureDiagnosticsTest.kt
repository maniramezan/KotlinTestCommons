package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class FailureDiagnosticsTest {
    @Test
    fun returnsTheResultWithoutReportingWhenTheBlockPasses() =
        runComposeUiTest {
            setContent { BasicText("Ready") }
            var reports = 0
            val result =
                withFailureDiagnostics(onFailure = { reports++ }) { waitForText("Ready").fetchSemanticsNode().id }
            assertEquals(0, reports)
            assertEquals(waitForText("Ready").fetchSemanticsNode().id, result)
        }

    @Test
    fun reportsTheTreeAndAScreenshotThenRethrows() =
        runComposeUiTest {
            setContent { Box(Modifier.size(20.dp).testTag("checkout")) }
            var report: UiFailureReport? = null
            val thrown = assertFailsWith<AssertionError> {
                withFailureDiagnostics(onFailure = { report = it }) {
                    onNodeWithTag("missing").assertExists()
                }
            }
            val captured = assertNotNull(report)
            assertSame(thrown, captured.error)
            assertContains(captured.semanticsTree, "checkout")
            val png = assertNotNull(captured.screenshot)
            assertContentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), png.copyOf(4))
        }

    @Test
    fun keepsTheOriginalErrorWhenReportingFails() =
        runComposeUiTest {
            setContent { BasicText("Ready") }
            val original = IllegalStateException("step failed")
            val thrown = assertFailsWith<IllegalStateException> {
                withFailureDiagnostics(onFailure = { error("sink failed") }) { throw original }
            }
            assertSame(original, thrown)
            assertEquals("sink failed", thrown.suppressedExceptions.single().message)
        }

    @Test
    fun reportsWithoutAScreenshotWhenTheRootIsEmpty() =
        runComposeUiTest {
            var report: UiFailureReport? = null
            assertFailsWith<IllegalStateException> {
                withFailureDiagnostics(onFailure = { report = it }) { error("before setContent") }
            }
            val captured = assertNotNull(report)
            assertNull(captured.screenshot)
            assertContains(captured.semanticsTree, "Node #")
        }

    @Test
    fun saysWhyTheTreeIsUnavailable() {
        val unreadable = object : SemanticsNodeInteractionsProvider {
            override fun onNode(matcher: SemanticsMatcher, useUnmergedTree: Boolean) = error("no tree")

            override fun onAllNodes(matcher: SemanticsMatcher, useUnmergedTree: Boolean) = error("no tree")
        }
        var report: UiFailureReport? = null
        assertFailsWith<IllegalStateException> {
            unreadable.withFailureDiagnostics(onFailure = { report = it }) { error("step failed") }
        }
        val captured = assertNotNull(report)
        assertEquals("Semantics tree unavailable: no tree", captured.semanticsTree)
        assertNull(captured.screenshot)
    }
}
