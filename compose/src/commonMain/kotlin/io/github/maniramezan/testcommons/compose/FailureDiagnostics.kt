package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.printToString

/**
 * Runs [block] and, when it throws, hands [onFailure] the semantics tree and a screenshot taken while the
 * failing screen is still showing, then rethrows the original error.
 *
 * Compose's own failure handlers run after the UI is torn down, and Compose Multiplatform does not run
 * them at all, so this is the portable way to save what the screen looked like:
 *
 * ```kotlin
 * @Test fun checkout() = runComposeUiTest {
 *     setContent { CheckoutScreen() }
 *     withFailureDiagnostics(onFailure = { report -> artifacts.save("checkout", report) }) {
 *         onNodeWithTag("pay").performClick()
 *         waitForText("Paid")
 *     }
 * }
 * ```
 *
 * When [onFailure] itself throws, that error is added to the original as suppressed.
 *
 * @param T The block's result type.
 * @param onFailure Receives the report, for example to write the tree and screenshot to a test-output folder.
 * @param block The test steps to watch.
 * @return The block's result.
 * @throws Throwable whatever [block] throws, after [onFailure] has run.
 */
public fun <T> SemanticsNodeInteractionsProvider.withFailureDiagnostics(
    onFailure: (UiFailureReport) -> Unit,
    block: () -> T,
): T {
    try {
        return block()
    } catch (error: Throwable) {
        val tree = runCatching { onAllNodes(isRoot(), useUnmergedTree = true).printToString(maxDepth = Int.MAX_VALUE) }
            .getOrElse { "Semantics tree unavailable: ${it.message}" }
        val screenshot = runCatching { onAllNodes(isRoot()).onFirst().captureToPng() }.getOrNull()
        runCatching { onFailure(UiFailureReport(error, tree, screenshot)) }.onFailure(error::addSuppressed)
        throw error
    }
}
