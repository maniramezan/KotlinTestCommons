package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import kotlin.time.Duration

/**
 * Waits until a node matching [matcher] is displayed and returns it.
 *
 * The JUnit 4 rule counterpart of [androidx.compose.ui.test.ComposeUiTest.waitUntilDisplayed]. Unlike
 * `waitUntilAtLeastOneExists`, this requires the node to be visible on screen, not just present in the
 * semantics tree. When several nodes match, the first displayed one is returned.
 *
 * @param matcher Selects the node.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The displayed node.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitUntilDisplayed(
    matcher: SemanticsMatcher,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction = awaitDisplayed(this, { d, t, c ->
    waitUntil(d, t, c)
}, matcher, timeout, useUnmergedTree)

/**
 * Waits until no node matching [matcher] is displayed; nodes that exist off screen count as gone.
 *
 * @param matcher Selects the node.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when a node is still displayed.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitUntilGone(
    matcher: SemanticsMatcher,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
) {
    awaitGone(this, { d, t, c -> waitUntil(d, t, c) }, matcher, timeout, useUnmergedTree)
}

/**
 * Waits until a node showing [text] is displayed and returns it.
 *
 * @param text The text to find.
 * @param substring Whether a partial match is enough.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The displayed node.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no matching node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitForText(
    text: String,
    substring: Boolean = false,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction = waitUntilDisplayed(hasText(text, substring = substring), timeout, useUnmergedTree)

/**
 * Waits until a node with [tag] is displayed and returns it.
 *
 * @param tag The exact test tag.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The first displayed node with the tag.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no matching node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitForTag(
    tag: String,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction = waitUntilDisplayed(hasTestTag(tag), timeout, useUnmergedTree)

/**
 * Waits until a node with content description [description] is displayed and returns it.
 *
 * @param description The exact content description.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The displayed node.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no matching node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitForContentDescription(
    description: String,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction = waitUntilDisplayed(hasContentDescription(description), timeout, useUnmergedTree)

/**
 * Waits until a node with any of [tags] exists in the unmerged tree, and returns the first tag
 * found in argument order. Use it when a screen can land in one of several states. Off-screen
 * nodes count, so follow it with [waitForTag] when the state must also be visible.
 *
 * @param tags The candidate test tags.
 * @param timeout The nonnegative wait budget.
 * @return The tag that appeared.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no node with any of the tags exists in time.
 * @throws IllegalArgumentException when [tags] is empty or [timeout] is negative.
 */
public fun ComposeTestRule.waitForAnyTag(
    vararg tags: String,
    timeout: Duration = DefaultUiTimeout,
): String = awaitAnyTag(this, { d, t, c -> waitUntil(d, t, c) }, tags.toList(), timeout)
