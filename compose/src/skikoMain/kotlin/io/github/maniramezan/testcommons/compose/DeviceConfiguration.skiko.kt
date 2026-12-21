package io.github.maniramezan.testcommons.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.max
import kotlin.math.min

/**
 * Provides the composition locals for the given settings: `LocalLayoutDirection`, `LocalDensity`, and
 * `LocalWindowInfo`. Compose's own overrides for these settings throw on the Skiko targets: desktop, iOS,
 * macOS, and the web.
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
): DeviceConfigurationOverride = combine(
    listOfNotNull(
        windowSize?.let { size ->
            DeviceConfigurationOverride { content -> ForcedSize(size) { ReportedWindowSize(size, content) } }
        },
        fontScale?.let { scale ->
            DeviceConfigurationOverride { content ->
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(density, scale), content = content)
            }
        },
        layoutDirection?.let { direction ->
            DeviceConfigurationOverride { content ->
                CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
            }
        },
        forcedSize?.let { size -> DeviceConfigurationOverride { content -> ForcedSize(size, content) } },
    ),
)

/**
 * Lays [content] out at exactly [size], lowering the density when the available space is smaller so the
 * content still fits, as Compose's Android `ForcedSize` override does.
 */
@Composable
private fun ForcedSize(size: DpSize, content: @Composable () -> Unit) {
    SubcomposeLayout { constraints ->
        val placeables = subcompose(Unit) {
            val outer = LocalDensity.current
            val maxWidth = constraints.maxWidth.toDp()
            val maxHeight = constraints.maxHeight.toDp()
            val scale = min(maxWidth / max(maxWidth, size.width), maxHeight / max(maxHeight, size.height))
            CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
                Layout(content) { measurables, _ ->
                    val fixed = Constraints.fixed(size.width.roundToPx(), size.height.roundToPx())
                    val children = measurables.map { it.measure(fixed) }
                    layout(fixed.maxWidth, fixed.maxHeight) { children.forEach { it.placeRelative(0, 0) } }
                }
            }
        }.map { it.measure(constraints) }
        layout(placeables.maxOf { it.width }, placeables.maxOf { it.height }) {
            placeables.forEach { it.placeRelative(0, 0) }
        }
    }
}

/** Reports [size] as the window's container size to [content]. */
@Composable
private fun ReportedWindowSize(size: DpSize, content: @Composable () -> Unit) {
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val reported = remember(window, density, size) {
        val pixels = with(density) { IntSize(size.width.roundToPx(), size.height.roundToPx()) }
        object : WindowInfo by window {
            override val containerDpSize: DpSize = size
            override val containerSize: IntSize = pixels
        }
    }
    CompositionLocalProvider(LocalWindowInfo provides reported, content = content)
}
