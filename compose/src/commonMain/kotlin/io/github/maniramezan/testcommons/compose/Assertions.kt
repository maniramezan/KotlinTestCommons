package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The minimum touch target from the Material accessibility guidelines. */
public val MinimumTouchTargetSize: Dp = 48.dp

/**
 * Asserts the node is at least [minSize] wide and tall.
 *
 * @param minSize The minimum width and height.
 * @return This interaction, for chaining.
 */
public fun SemanticsNodeInteraction.assertMinimumTouchTarget(
    minSize: Dp = MinimumTouchTargetSize,
): SemanticsNodeInteraction = assertWidthIsAtLeast(minSize).assertHeightIsAtLeast(minSize)
