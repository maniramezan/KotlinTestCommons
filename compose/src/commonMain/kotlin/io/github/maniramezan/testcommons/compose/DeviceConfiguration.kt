package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection

/**
 * Combines the device settings a UI test most often varies into one override; `null` leaves a setting
 * unchanged. Works on every target, including desktop, iOS, macOS, and the web, where Compose's own
 * overrides for these settings are not implemented.
 *
 * Apply it around the content under test, so one test covers right-to-left layouts, large text, and
 * small or large windows without changing the device:
 *
 * ```kotlin
 * setContent {
 *     DeviceConfigurationOverride(deviceConfiguration(layoutDirection = LayoutDirection.Rtl, fontScale = 2f)) {
 *         AppTheme { Calendar() }
 *     }
 * }
 * ```
 *
 * On Android it uses Compose's overrides, which also update the `Configuration` that resources read;
 * an Android overload adds locales, dark mode, and other platform settings. On every other target it
 * provides the matching composition locals, so it affects Compose content only.
 *
 * @param layoutDirection The layout direction.
 * @param fontScale The font scale, such as `2f` for 200%.
 * @param forcedSize A size to lay the content out at, in dp. When the space is smaller, the density is
 *   lowered so the content still fits.
 * @param windowSize A window size to report, in dp, which also forces the content to that size.
 *   Window size classes and other `LocalWindowInfo` readers see it.
 * @return The combined override.
 */
public expect fun deviceConfiguration(
    layoutDirection: LayoutDirection? = null,
    fontScale: Float? = null,
    forcedSize: DpSize? = null,
    windowSize: DpSize? = null,
): DeviceConfigurationOverride

/** Applies [overrides] from the outermost to the innermost, so a later override wins over an earlier one. */
internal fun combine(overrides: List<DeviceConfigurationOverride>): DeviceConfigurationOverride =
    overrides.fold(DeviceConfigurationOverride { content -> content() }) { combined, next -> combined then next }
