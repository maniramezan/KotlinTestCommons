package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class GoldenImageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var color by mutableStateOf(Color(0xFF336699))
    private var width by mutableStateOf(10.dp)

    @Test
    fun aCaptureMatchesItsOwnDecodedPng() {
        val golden = recordGolden()
        capture().assertMatchesGolden(golden)
    }

    @Test
    fun aColorChangeFailsUnlessTolerated() {
        val golden = recordGolden()
        color = Color(0xFF33669B)
        val changed = capture()
        val error = assertFailsWith<AssertionError> { changed.assertMatchesGolden(golden) }
        assertContains(error.message.orEmpty(), "(0, 0): expected #FF336699 but was #FF33669B")
        changed.assertMatchesGolden(golden, GoldenTolerance(maxChannelDifference = 2))
        changed.assertMatchesGolden(golden, GoldenTolerance(maxDifferentPixelRatio = 1.0))
    }

    @Test
    fun aSizeChangeFailsWhateverTheTolerance() {
        val golden = recordGolden()
        width = 12.dp
        val resized = capture()
        val error =
            assertFailsWith<AssertionError> {
                resized.assertMatchesGolden(golden, GoldenTolerance(255, 1.0))
            }
        assertContains(error.message.orEmpty(), "Image size does not match the golden")
    }

    private fun recordGolden() =
        composeRule.run {
            setContent { Box(Modifier.size(width, 6.dp).background(color).testTag("box")) }
            Image.makeFromEncoded(onNodeWithTag("box").captureToPng()).toComposeImageBitmap()
        }

    private fun capture() = composeRule.onNodeWithTag("box").captureToImage()
}
