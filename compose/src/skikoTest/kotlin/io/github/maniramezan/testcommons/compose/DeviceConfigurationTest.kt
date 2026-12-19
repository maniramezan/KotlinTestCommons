package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceConfigurationTest {
    @Test
    fun appliesLayoutDirectionAndFontScale() =
        runComposeUiTest {
            var direction: LayoutDirection? = null
            var fontScale = 0f
            var density = 0f
            setContent {
                val outer = LocalDensity.current.density
                DeviceConfigurationOverride(
                    deviceConfiguration(layoutDirection = LayoutDirection.Rtl, fontScale = 2f),
                ) {
                    direction = LocalLayoutDirection.current
                    fontScale = LocalDensity.current.fontScale
                    density = LocalDensity.current.density / outer
                }
            }
            assertEquals(LayoutDirection.Rtl, direction)
            assertEquals(2f, fontScale)
            assertEquals(1f, density)
        }

    @Test
    fun forcesASizeAndShrinksTheDensityToFitIt() =
        runComposeUiTest {
            var rootWidth = 0
            var forced = DpSize.Zero
            var scale = 0f
            var fontScale = 0f
            setContent {
                val outer = LocalDensity.current
                rootWidth = LocalWindowInfo.current.containerSize.width
                forced = DpSize(with(outer) { rootWidth.toDp() } * 2, 100.dp)
                DeviceConfigurationOverride(deviceConfiguration(fontScale = 1.5f, forcedSize = forced)) {
                    scale = LocalDensity.current.density / outer.density
                    fontScale = LocalDensity.current.fontScale
                    Box(Modifier.fillMaxSize().testTag("content"))
                }
            }
            onNodeWithTag("content").assertWidthIsEqualTo(forced.width).assertHeightIsEqualTo(forced.height)
            assertEquals(rootWidth, onNodeWithTag("content").fetchSemanticsNode().size.width)
            assertEquals(0.5f, scale)
            assertEquals(1.5f, fontScale)
        }

    @Test
    fun reportsTheWindowSize() =
        runComposeUiTest {
            var dpSize = DpSize.Zero
            var pixels = IntSize.Zero
            setContent {
                DeviceConfigurationOverride(deviceConfiguration(windowSize = DpSize(320.dp, 200.dp))) {
                    dpSize = LocalWindowInfo.current.containerDpSize
                    pixels = LocalWindowInfo.current.containerSize
                    val expected = with(LocalDensity.current) { IntSize(320.dp.roundToPx(), 200.dp.roundToPx()) }
                    BasicText(if (pixels == expected) "Matches" else "Differs")
                    Box(Modifier.fillMaxSize().testTag("content"))
                }
            }
            assertEquals(DpSize(320.dp, 200.dp), dpSize)
            waitForText("Matches")
            onNodeWithTag("content").assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(200.dp)
        }

    @Test
    fun anEmptyConfigurationRendersTheContentUnchanged() =
        runComposeUiTest {
            setContent {
                DeviceConfigurationOverride(deviceConfiguration()) { BasicText("Unchanged") }
            }
            waitForText("Unchanged")
        }
}
