package io.github.maniramezan.testcommons.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule

/**
 * A compose rule that wraps every `setContent` in the app's theme, replacing per-test
 * `setContent { AppTheme { ... } }` boilerplate.
 *
 * The rule keeps the wrapped rule's type, so a rule built on `createAndroidComposeRule<MyActivity>()`
 * still reaches its activity through [delegate]:
 *
 * ```kotlin
 * @get:Rule val composeRule = ThemedComposeRule(createAndroidComposeRule<MyActivity>()) { content ->
 *     AppTheme(content = content)
 * }
 *
 * @Test fun showsTitle() {
 *     composeRule.setContent { Title("Ready") }
 *     composeRule.waitForText("Ready")
 *     composeRule.delegate.activity.finish()
 * }
 * ```
 *
 * For shared `commonTest` code, which has no JUnit 4 rules, use `ComposeUiTest.setThemedContent`.
 *
 * @param R The type of the wrapped rule.
 * @property delegate The wrapped rule, which runs the test and receives the themed content.
 * @param theme Wraps test content, for example in the app theme or a dark-mode variant.
 */
public class ThemedComposeRule<out R : ComposeContentTestRule>(
    public val delegate: R,
    private val theme: @Composable (content: @Composable () -> Unit) -> Unit,
) : ComposeContentTestRule by delegate {
    override fun setContent(composable: @Composable () -> Unit) {
        delegate.setContent { theme(composable) }
    }
}

/**
 * Creates a [ThemedComposeRule] around `createComposeRule()`, for tests that need no particular activity.
 *
 * ```kotlin
 * @get:Rule val composeRule = ThemedComposeRule { content -> AppTheme(content = content) }
 * ```
 *
 * @param theme Wraps test content, for example in the app theme or a dark-mode variant.
 * @return The themed rule.
 */
public fun ThemedComposeRule(
    theme: @Composable (content: @Composable () -> Unit) -> Unit,
): ThemedComposeRule<ComposeContentTestRule> = ThemedComposeRule(createComposeRule(), theme)
