package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFailsWith

class AssertionsTest {
    @Test
    fun checksTheMinimumTouchTarget() =
        runComposeUiTest {
            setContent {
                Column {
                    Box(Modifier.size(48.dp).testTag("large"))
                    Box(Modifier.size(40.dp).testTag("small"))
                }
            }
            onNodeWithTag("large").assertMinimumTouchTarget()
            assertFailsWith<AssertionError> { onNodeWithTag("small").assertMinimumTouchTarget() }
            onNodeWithTag("small").assertMinimumTouchTarget(minSize = 40.dp)
        }
}
