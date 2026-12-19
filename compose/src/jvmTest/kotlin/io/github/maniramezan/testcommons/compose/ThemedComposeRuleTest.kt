package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertIs

private val LocalThemeName = staticCompositionLocalOf { "none" }

class ThemedComposeRuleTest {
    @get:Rule
    val composeRule: ThemedComposeRule<ComposeContentTestRule> = ThemedComposeRule { content ->
        CompositionLocalProvider(LocalThemeName provides "brand", content = content)
    }

    @Test
    fun wrapsEverySetContentInTheTheme() {
        composeRule.setContent { BasicText("Theme: ${LocalThemeName.current}") }
        composeRule.waitForText("Theme: brand")
    }

    @Test
    fun exposesTheWrappedRule() {
        assertIs<ComposeContentTestRule>(composeRule.delegate)
        composeRule.setContent { BasicText("Ready") }
        composeRule.delegate.waitForText("Ready")
    }
}
