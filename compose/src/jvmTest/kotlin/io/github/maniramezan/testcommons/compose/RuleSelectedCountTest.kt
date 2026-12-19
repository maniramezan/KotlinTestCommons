package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds

class RuleSelectedCountTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val inGrid = hasAnyAncestor(hasTestTag("grid"))

    @Test
    fun countsAndAssertsThroughTheRule() {
        composeRule.setContent {
            Column(Modifier.testTag("grid")) {
                Box(Modifier.size(24.dp).semantics { selected = true })
                Box(Modifier.size(24.dp).semantics { selected = false })
            }
        }
        assertEquals(1, composeRule.selectedCount(inGrid))
        composeRule.assertSelectedCount(inGrid, expected = 1)
        val failure = assertFailsWith<AssertionError> {
            composeRule.assertSelectedCount(inGrid, expected = 0, timeout = 100.milliseconds)
        }
        assertIs<ComposeTimeoutException>(failure.cause)
    }
}
