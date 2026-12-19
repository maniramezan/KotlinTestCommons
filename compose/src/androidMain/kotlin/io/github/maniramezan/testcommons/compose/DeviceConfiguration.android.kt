package io.github.maniramezan.testcommons.compose

import android.os.Build
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.FontWeightAdjustment
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.RoundScreen
import androidx.compose.ui.test.Touchscreen
import androidx.compose.ui.test.UiMode
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection

/**
 * Combines Compose's Android overrides for the given settings, which also update the `Configuration`.
 *
 * @param layoutDirection The layout direction.
 * @param fontScale The font scale, such as `2f` for 200%.
 * @param forcedSize A size to lay the content out at, in dp.
 * @param windowSize A window size to report, in dp.
 * @return The combined override.
 */
public actual fun deviceConfiguration(
    layoutDirection: LayoutDirection?,
    fontScale: Float?,
    forcedSize: DpSize?,
    windowSize: DpSize?,
): DeviceConfigurationOverride = deviceConfiguration(
    layoutDirection = layoutDirection,
    fontScale = fontScale,
    forcedSize = forcedSize,
    windowSize = windowSize,
    locales = null,
)

/**
 * Combines the device settings a UI test most often varies into one override, with the Android-only
 * settings Compose supports; `null` leaves a setting unchanged.
 *
 * ```kotlin
 * composeRule.setContent {
 *     DeviceConfigurationOverride(deviceConfiguration(locales = LocaleList("fa"), darkMode = true, fontScale = 2f)) {
 *         AppTheme { Calendar() }
 *     }
 * }
 * ```
 *
 * Every setting goes through Compose's own `DeviceConfigurationOverride`, so `Configuration`-based
 * resources follow it. An explicit [layoutDirection] wins over the direction [locales] imply. For the
 * keyboard, navigation, and window-insets overrides, combine Compose's overrides with `then`.
 *
 * @param layoutDirection The layout direction; defaults to the locales' direction when `null`.
 * @param fontScale The font scale, such as `2f` for 200%.
 * @param forcedSize A size to lay the content out at, in dp, lowering the density when space is short.
 * @param windowSize A window size to report, in dp, which also forces the content to that size.
 * @param locales The locales to report, such as `LocaleList("fa-IR")`.
 * @param darkMode Whether the system is in dark mode.
 * @param fontWeightAdjustment The system's font weight adjustment, as in bold text settings; needs API 31.
 * @param roundScreen Whether the screen is round, as on some watches.
 * @param uiModeType One of the `Configuration.UI_MODE_TYPE_*` values, such as a car or a television.
 * @param touchscreen Whether the device has a touchscreen.
 * @return The combined override.
 * @throws IllegalStateException when [fontWeightAdjustment] is set below API 31.
 */
public fun deviceConfiguration(
    layoutDirection: LayoutDirection? = null,
    fontScale: Float? = null,
    forcedSize: DpSize? = null,
    windowSize: DpSize? = null,
    locales: LocaleList? = null,
    darkMode: Boolean? = null,
    fontWeightAdjustment: Int? = null,
    roundScreen: Boolean? = null,
    uiModeType: Int? = null,
    touchscreen: Boolean? = null,
): DeviceConfigurationOverride = combine(
    listOfNotNull(
        locales?.let { DeviceConfigurationOverride.Locales(it) },
        darkMode?.let { DeviceConfigurationOverride.DarkMode(it) },
        uiModeType?.let { DeviceConfigurationOverride.UiMode(it) },
        roundScreen?.let { DeviceConfigurationOverride.RoundScreen(it) },
        touchscreen?.let { DeviceConfigurationOverride.Touchscreen(it) },
        fontWeightAdjustment?.let { fontWeightOverride(it) },
        windowSize?.let { DeviceConfigurationOverride.WindowSize(it) },
        fontScale?.let { DeviceConfigurationOverride.FontScale(it) },
        layoutDirection?.let { DeviceConfigurationOverride.LayoutDirection(it) },
        forcedSize?.let { DeviceConfigurationOverride.ForcedSize(it) },
    ),
)

private fun fontWeightOverride(adjustment: Int): DeviceConfigurationOverride =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DeviceConfigurationOverride.FontWeightAdjustment(adjustment)
    } else {
        throw IllegalStateException("fontWeightAdjustment needs API 31 or later")
    }
