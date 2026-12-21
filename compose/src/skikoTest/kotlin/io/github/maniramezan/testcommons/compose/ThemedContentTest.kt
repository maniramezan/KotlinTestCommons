package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

private val LocalThemeName = staticCompositionLocalOf { "none" }

private val brandTheme: @Composable (@Composable () -> Unit) -> Unit = { content ->
    CompositionLocalProvider(LocalThemeName provides "brand", content = content)
}

class ThemedContentTest {
    @Test
    fun wrapsTheContentInTheTheme() =
        runComposeUiTest {
            setThemedContent(brandTheme) { BasicText("Theme: ${LocalThemeName.current}") }
            waitForText("Theme: brand")
        }
}
