package io.github.maniramezan.testcommons.compose

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse

private val LocalThemeName = staticCompositionLocalOf { "none" }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemedComposeRuleTest {
    @get:Rule
    val composeRule = ThemedComposeRule(createAndroidComposeRule<ComponentActivity>()) { content ->
        CompositionLocalProvider(LocalThemeName provides "brand", content = content)
    }

    @Test
    fun themesContentAndReachesTheActivity() {
        composeRule.setContent { BasicText("Theme: ${LocalThemeName.current}") }
        composeRule.waitForText("Theme: brand")
        val activity: ComponentActivity = composeRule.delegate.activity
        assertFalse(activity.isFinishing)
    }
}
