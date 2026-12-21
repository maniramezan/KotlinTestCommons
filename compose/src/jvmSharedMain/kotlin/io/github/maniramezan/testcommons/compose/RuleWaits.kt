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
 * The JUnit 4 rule counterpart of [androidx.compose.ui.test.ComposeUiTest.waitUntilDisplayed], with the same
 * semantics: the node must be at least partly on screen, and the returned interaction is pinned to it.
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
): SemanticsNodeInteraction = awaitDisplayed(this, { d, t, c -> waitUntil(d, t, c) }, matcher, timeout, useUnmergedTree)

/**
 * Waits until no node matching [matcher] is displayed.
 *
 * The JUnit 4 rule counterpart of [androidx.compose.ui.test.ComposeUiTest.waitUntilNotDisplayed]: absent,
 * unplaced, zero-sized, and off-screen nodes all count as not displayed.
 *
 * @param matcher Selects the nodes.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when a matching node is still displayed.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitUntilNotDisplayed(
    matcher: SemanticsMatcher,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
) {
    awaitNotDisplayed(this, { d, t, c -> waitUntil(d, t, c) }, matcher, timeout, useUnmergedTree)
}

/**
 * Waits until a node showing [text] is displayed and returns it.
 *
 * @param text The text to find.
 * @param substring Whether a partial match is enough.
 * @param ignoreCase Whether to ignore case when matching.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The first displayed node showing the text.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no matching node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitForText(
    text: String,
    substring: Boolean = false,
    ignoreCase: Boolean = false,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction =
    waitUntilDisplayed(hasText(text, substring = substring, ignoreCase = ignoreCase), timeout, useUnmergedTree)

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
 * @param description The content description to find.
 * @param substring Whether a partial match is enough.
 * @param ignoreCase Whether to ignore case when matching.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The first displayed node with the description.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no matching node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeTestRule.waitForContentDescription(
    description: String,
    substring: Boolean = false,
    ignoreCase: Boolean = false,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction = waitUntilDisplayed(
    hasContentDescription(description, substring = substring, ignoreCase = ignoreCase),
    timeout,
    useUnmergedTree,
)

/**
 * Waits until a node with any of [tags] is displayed, and returns the first of [tags], in argument
 * order, that has a displayed node.
 *
 * The JUnit 4 rule counterpart of [androidx.compose.ui.test.ComposeUiTest.waitForAnyTag]: a tagged node
 * that is composed but off screen, unplaced, or zero-sized does not end the wait.
 *
 * @param tags The candidate test tags; at least one.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree. Tags on children of a node
 *   that merges its descendants are only visible in the unmerged tree.
 * @return The first tag, in argument order, with a displayed node.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no tagged node is displayed in time.
 * @throws IllegalArgumentException when [tags] is empty or [timeout] is negative.
 */
public fun ComposeTestRule.waitForAnyTag(
    vararg tags: String,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): String = awaitAnyTag(this, { d, t, c -> waitUntil(d, t, c) }, tags.toList(), timeout, useUnmergedTree)
