package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider

/**
 * Counts semantics-tree fetches made through [delegate].
 *
 * Every fetch runs the query's matcher once on each node of the tree, so it sees the single root exactly
 * once: counting root evaluations counts fetches.
 */
internal class FetchCountingProvider(private val delegate: SemanticsNodeInteractionsProvider) :
    SemanticsNodeInteractionsProvider {
    var fetches = 0
        private set

    private fun counting(matcher: SemanticsMatcher) = SemanticsMatcher(matcher.description) { node ->
        if (node.isRoot) fetches++
        matcher.matches(node)
    }

    override fun onNode(matcher: SemanticsMatcher, useUnmergedTree: Boolean): SemanticsNodeInteraction =
        delegate.onNode(counting(matcher), useUnmergedTree)

    override fun onAllNodes(matcher: SemanticsMatcher, useUnmergedTree: Boolean): SemanticsNodeInteractionCollection =
        delegate.onAllNodes(counting(matcher), useUnmergedTree)

    /** Returns how many fetches [action] makes. */
    fun count(action: () -> Unit): Int {
        val before = fetches
        action()
        return fetches - before
    }
}

/** A wait that checks its condition once, so a test can count the fetches of a single poll. */
internal class SinglePoll {
    var satisfied: Boolean? = null
        private set

    val waitUntil: WaitUntil = { _, _, condition ->
        satisfied = condition()
        if (satisfied != true) throw PollFailed()
    }

    class PollFailed : RuntimeException()
}
