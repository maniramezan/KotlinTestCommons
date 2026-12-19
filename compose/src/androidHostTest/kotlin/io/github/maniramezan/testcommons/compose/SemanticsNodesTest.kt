package io.github.maniramezan.testcommons.compose

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SemanticsNodesTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun judgesFetchedNodesTheWayIsDisplayedDoes() {
        composeRule.setContent { VisibilityFixture() }
        for ((tag, expected) in VisibilityExpectations) {
            for (node in composeRule.fetchAll(hasTestTag(tag), useUnmergedTree = false)) {
                assertEquals(expected, node.isVisibleOnScreen(), tag)
                assertEquals(composeRule.onNodeWithTag(tag).isDisplayed(), node.isVisibleOnScreen(), tag)
            }
        }
    }

    @Test
    fun nothingIsDisplayedWhileTheHostingViewIsHidden() {
        composeRule.setContent { VisibilityFixture() }
        composeRule.runOnUiThread {
            composeRule.activity.findViewById<ViewGroup>(android.R.id.content).visibility = View.INVISIBLE
        }
        composeRule.waitForIdle()
        val node = composeRule.fetchAll(hasTestTag("onScreen"), useUnmergedTree = false).single()
        assertFalse(composeRule.onNodeWithTag("onScreen").isDisplayed())
        assertFalse(node.isVisibleOnScreen())
    }
}
