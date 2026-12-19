package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Each tag names a node whose displayed state the fixture fixes, and that state. */
internal val VisibilityExpectations: Map<String, Boolean> = mapOf(
    "onScreen" to true,
    "partlyOff" to true,
    "offScreen" to false,
    "touchingEdge" to false,
    "zeroSize" to false,
    "clipped" to false,
    "unplaced" to false,
)

/** Lays out one node per entry of [VisibilityExpectations]. */
@Composable
internal fun VisibilityFixture() {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.size(20.dp).testTag("onScreen"))
        Box(Modifier.align(Alignment.TopEnd).offset(x = 10.dp).size(20.dp).testTag("partlyOff"))
        Box(Modifier.offset(x = 10_000.dp).size(20.dp).testTag("offScreen"))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 20.dp).size(20.dp).testTag("touchingEdge"))
        Box(Modifier.size(0.dp).testTag("zeroSize"))
        Box(Modifier.offset(y = 100.dp).size(20.dp).clipToBounds()) {
            Box(Modifier.offset(x = 40.dp).size(20.dp).testTag("clipped"))
        }
        Layout(content = { Box(Modifier.size(20.dp).testTag("unplaced")) }) { measurables, constraints ->
            measurables.forEach { it.measure(constraints) }
            layout(20, 20) {}
        }
    }
}
