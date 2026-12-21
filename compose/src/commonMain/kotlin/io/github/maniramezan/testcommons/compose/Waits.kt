package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The default wait budget for UI helpers. */
public val DefaultUiTimeout: Duration = 5.seconds

/** A longer wait budget for network-backed screens or cold starts. */
public val LongUiTimeout: Duration = 15.seconds

/**
 * Waits until a node matching [matcher] is displayed and returns it.
 *
 * Unlike `waitUntilAtLeastOneExists`, this requires the node to be at least partly on screen, not
 * just present in the semantics tree. When several nodes match, the first displayed one in tree
 * order is returned, pinned to that node so later changes to other matches cannot redirect it.
 *
 * @param matcher Selects the node.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The displayed node.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no node is displayed in time.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeUiTest.waitUntilDisplayed(
    matcher: SemanticsMatcher,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction = awaitDisplayed(this, { d, t, c -> waitUntil(d, t, c) }, matcher, timeout, useUnmergedTree)

/**
 * Waits until no node matching [matcher] is displayed.
 *
 * A node counts as not displayed when it is absent, unplaced, zero-sized, or entirely off screen,
 * so a node scrolled out of view passes without leaving the tree.
 *
 * @param matcher Selects the nodes.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when a matching node is still displayed.
 * @throws IllegalArgumentException when [timeout] is negative.
 */
public fun ComposeUiTest.waitUntilNotDisplayed(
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
public fun ComposeUiTest.waitForText(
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
public fun ComposeUiTest.waitForTag(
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
public fun ComposeUiTest.waitForContentDescription(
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
 * order, that has a displayed node. Use it when a screen can land in one of several states.
 *
 * Like the other `waitFor` helpers, a node only counts when it is displayed: a tagged node that is
 * composed but off screen, unplaced, or zero-sized does not end the wait.
 *
 * @param tags The candidate test tags; at least one.
 * @param timeout The nonnegative wait budget.
 * @param useUnmergedTree Whether to search the unmerged semantics tree. Tags on children of a node
 *   that merges its descendants are only visible in the unmerged tree.
 * @return The first tag, in argument order, with a displayed node.
 * @throws androidx.compose.ui.test.ComposeTimeoutException when no tagged node is displayed in time.
 * @throws IllegalArgumentException when [tags] is empty or [timeout] is negative.
 */
public fun ComposeUiTest.waitForAnyTag(
    vararg tags: String,
    timeout: Duration = DefaultUiTimeout,
    useUnmergedTree: Boolean = false,
): String = awaitAnyTag(this, { d, t, c -> waitUntil(d, t, c) }, tags.toList(), timeout, useUnmergedTree)

internal typealias WaitUntil = (String, Long, () -> Boolean) -> Unit

internal fun awaitDisplayed(
    provider: SemanticsNodeInteractionsProvider,
    waitUntil: WaitUntil,
    matcher: SemanticsMatcher,
    timeout: Duration,
    useUnmergedTree: Boolean,
): SemanticsNodeInteraction {
    var displayed: SemanticsNodeInteraction? = null
    waitUntil("${matcher.description} is displayed", waitMillis(timeout)) {
        displayed = provider.firstDisplayed(matcher, useUnmergedTree)
        displayed != null
    }
    return checkNotNull(displayed)
}

internal fun awaitNotDisplayed(
    provider: SemanticsNodeInteractionsProvider,
    waitUntil: WaitUntil,
    matcher: SemanticsMatcher,
    timeout: Duration,
    useUnmergedTree: Boolean,
) {
    waitUntil("${matcher.description} is not displayed", waitMillis(timeout)) {
        provider.firstDisplayed(matcher, useUnmergedTree) == null
    }
}

internal fun awaitAnyTag(
    provider: SemanticsNodeInteractionsProvider,
    waitUntil: WaitUntil,
    tags: List<String>,
    timeout: Duration,
    useUnmergedTree: Boolean,
): String {
    require(tags.isNotEmpty()) { "Pass at least one tag" }
    val candidates = tags.toSet()
    val anyTag = SemanticsMatcher("TestTag is any of $tags") {
        it.config.getOrNull(SemanticsProperties.TestTag) in candidates
    }
    var found: String? = null
    waitUntil("any of $tags is displayed", waitMillis(timeout)) {
        val shown = provider.fetchAll(anyTag, useUnmergedTree)
            .filter { it.isVisibleOnScreen() }
            .mapNotNullTo(HashSet()) { it.config.getOrNull(SemanticsProperties.TestTag) }
        found = tags.firstOrNull { it in shown }
        found != null
    }
    return checkNotNull(found)
}

internal fun waitMillis(timeout: Duration): Long {
    require(!timeout.isNegative()) { "timeout must be nonnegative" }
    return timeout.inWholeMilliseconds
}

private fun SemanticsNodeInteractionsProvider.firstDisplayed(
    matcher: SemanticsMatcher,
    useUnmergedTree: Boolean,
): SemanticsNodeInteraction? {
    val node = fetchAll(matcher, useUnmergedTree).firstOrNull { it.isVisibleOnScreen() } ?: return null
    return onPinnedNode(node.id, useUnmergedTree)
}
