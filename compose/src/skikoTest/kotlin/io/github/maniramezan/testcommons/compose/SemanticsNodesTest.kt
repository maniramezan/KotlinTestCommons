package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SemanticsNodesTest {
    @Test
    fun judgesFetchedNodesTheWayIsDisplayedDoes() =
        runComposeUiTest {
            setContent { VisibilityFixture() }
            for ((tag, expected) in VisibilityExpectations) {
                val nodes = fetchAll(hasTestTag(tag), useUnmergedTree = false)
                for (node in nodes) {
                    assertEquals(expected, node.isVisibleOnScreen(), tag)
                    assertEquals(onNodeWithTag(tag).isDisplayed(), node.isVisibleOnScreen(), tag)
                }
            }
        }

    @Test
    fun pinsANodeById() =
        runComposeUiTest {
            setContent { VisibilityFixture() }
            val id = onNodeWithTag("onScreen").fetchSemanticsNode().id
            assertEquals(id, onPinnedNode(id, useUnmergedTree = true).fetchSemanticsNode().id)
        }
}
