package io.github.maniramezan.testcommons.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest

/**
 * Sets [content] wrapped in [theme], the `ComposeUiTest` counterpart of the JUnit 4 `ThemedComposeRule`.
 *
 * Use it in shared `commonTest` code, JUnit 5, and iOS, macOS, and web tests, where no JUnit 4 rule is
 * available. Keep the theme in one value so every test renders the same way:
 *
 * ```kotlin
 * val appTheme: @Composable (@Composable () -> Unit) -> Unit = { content -> AppTheme(content = content) }
 *
 * @Test fun showsTitle() = runComposeUiTest {
 *     setThemedContent(appTheme) { Title("Ready") }
 *     waitForText("Ready")
 * }
 * ```
 *
 * @param theme Wraps the content, for example in the app theme or a dark-mode variant.
 * @param content The content under test.
 */
public fun ComposeUiTest.setThemedContent(
    theme: @Composable (content: @Composable () -> Unit) -> Unit,
    content: @Composable () -> Unit,
) {
    setContent { theme(content) }
}
