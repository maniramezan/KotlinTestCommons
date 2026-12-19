package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
    fun appliesEveryOverride() {
        var direction: LayoutDirection? = null
        var fontScale = 0f
        var dark = false
        var language = ""
        composeRule.setContent {
            val override = deviceConfiguration(
                locales = LocaleList("fa-IR"),
                layoutDirection = LayoutDirection.Rtl,
                fontScale = 2f,
                darkMode = true,
                size = DpSize(200.dp, 100.dp),
            )
            DeviceConfigurationOverride(override) {
                direction = LocalLayoutDirection.current
                fontScale = LocalDensity.current.fontScale
                dark = isSystemInDarkTheme()
                language = LocalConfiguration.current.locales[0].language
                Box(Modifier.fillMaxSize().testTag("content"))
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, direction)
        assertEquals(2f, fontScale)
        assertEquals(true, dark)
        assertEquals("fa", language)
        composeRule.onNodeWithTag("content").assertWidthIsEqualTo(200.dp).assertHeightIsEqualTo(100.dp)
    }

    @Test
    fun anEmptyConfigurationRendersTheContentUnchanged() {
        composeRule.setContent {
            DeviceConfigurationOverride(deviceConfiguration()) { BasicText("Unchanged") }
        }
        composeRule.waitForText("Unchanged")
    }
}
