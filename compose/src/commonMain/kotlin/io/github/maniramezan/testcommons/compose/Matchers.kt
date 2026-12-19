package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onNodeWithContentDescription

/**
 * Matches nodes whose test tag starts with [prefix], such as every keyed row built from one
 * automation identifier.
 *
 * @param prefix The tag prefix.
 * @return The matcher.
 */
public fun hasTestTagStartingWith(prefix: String): SemanticsMatcher =
    SemanticsMatcher("TestTag starts with '$prefix'") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

/**
 * Finds the node whose content description is exactly [label], case-sensitively.
 *
 * Use it for icon buttons and images, where a partial match would hide a missing label.
 *
 * @param label The exact content description.
 * @param useUnmergedTree Whether to search the unmerged semantics tree.
 * @return The node interaction.
 */
public fun SemanticsNodeInteractionsProvider.onNodeWithRequiredContentDescription(
    label: String,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction =
    onNodeWithContentDescription(label, substring = false, ignoreCase = false, useUnmergedTree = useUnmergedTree)

/**
 * Matches nodes whose accessibility role is [role], such as every `Role.Checkbox` in a settings list.
 *
 * Compose's finders have no role matcher; the role is what screen readers announce, so it separates a
 * toggle from a plain clickable row that shows the same text.
 *
 * @param role The role to match.
 * @return The matcher.
 */
public fun hasRole(role: Role): SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

/**
 * Matches nodes that report an input error, such as a text field set with `Modifier.semantics { error(...) }`.
 *
 * @param description The exact error description to require, or `null` to match any error.
 * @return The matcher.
 */
public fun hasError(description: String? = null): SemanticsMatcher =
    if (description == null) {
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
    } else {
        SemanticsMatcher.expectValue(SemanticsProperties.Error, description)
    }
