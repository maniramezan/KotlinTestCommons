package io.github.maniramezan.testcommons.compose

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DeviceConfigurationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appliesTheCommonOverridesThroughCompose() {
        var direction: LayoutDirection? = null
        var fontScale = 0f
        var configurationFontScale = 0f
        composeRule.setContent {
            DeviceConfigurationOverride(
                deviceConfiguration(
                    layoutDirection = LayoutDirection.Rtl,
                    fontScale = 2f,
                    forcedSize = DpSize(200.dp, 100.dp),
                ),
            ) {
                direction = LocalLayoutDirection.current
                fontScale = LocalDensity.current.fontScale
                configurationFontScale = LocalConfiguration.current.fontScale
                Box(Modifier.fillMaxSize().testTag("content"))
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, direction)
        assertEquals(2f, fontScale)
        assertEquals(2f, configurationFontScale)
        composeRule.onNodeWithTag("content").assertWidthIsEqualTo(200.dp).assertHeightIsEqualTo(100.dp)
    }

    @Test
    fun appliesTheAndroidOverrides() {
        var dark = false
        var language = ""
        var direction: LayoutDirection? = null
        var round = false
        var uiModeType = 0
        var touchscreen = -1
        var fontWeight = 0
        composeRule.setContent {
            val override = deviceConfiguration(
                locales = LocaleList("fa-IR"),
                layoutDirection = LayoutDirection.Ltr,
                darkMode = true,
                roundScreen = true,
                uiModeType = Configuration.UI_MODE_TYPE_TELEVISION,
                touchscreen = false,
                fontWeightAdjustment = 300,
            )
            DeviceConfigurationOverride(override) {
                val configuration = LocalConfiguration.current
                dark = isSystemInDarkTheme()
                language = configuration.locales[0].language
                direction = LocalLayoutDirection.current
                round = configuration.isScreenRound
                uiModeType = configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
                touchscreen = configuration.touchscreen
                fontWeight = configuration.fontWeightAdjustment
            }
        }
        composeRule.waitForIdle()
        assertEquals(true, dark)
        assertEquals("fa", language)
        assertEquals(LayoutDirection.Ltr, direction)
        assertEquals(true, round)
        assertEquals(Configuration.UI_MODE_TYPE_TELEVISION, uiModeType)
        assertEquals(Configuration.TOUCHSCREEN_NOTOUCH, touchscreen)
        assertEquals(300, fontWeight)
    }

    @Test
    fun reportsTheWindowSize() {
        var width = 0
        var reported = DpSize.Zero
        composeRule.setContent {
            DeviceConfigurationOverride(deviceConfiguration(windowSize = DpSize(320.dp, 640.dp))) {
                width = LocalConfiguration.current.screenWidthDp
                reported = LocalWindowInfo.current.containerDpSize
                Box(Modifier.fillMaxSize().testTag("content"))
            }
        }
        composeRule.waitForIdle()
        assertEquals(320, width)
        assertEquals(DpSize(320.dp, 640.dp), reported)
        composeRule.onNodeWithTag("content").assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(640.dp)
    }

    @Test
    fun anEmptyConfigurationRendersTheContentUnchanged() {
        composeRule.setContent {
            DeviceConfigurationOverride(deviceConfiguration()) { BasicText("Unchanged") }
        }
        composeRule.waitForText("Unchanged")
    }
}
