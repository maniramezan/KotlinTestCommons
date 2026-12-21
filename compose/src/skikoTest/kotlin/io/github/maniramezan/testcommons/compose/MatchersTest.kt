package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFailsWith

class MatchersTest {
    @Test
    fun matchesTagPrefixes() =
        runComposeUiTest {
            setContent {
                Column {
                    Box(Modifier.size(48.dp).testTag("app.row.1"))
                    Box(Modifier.size(48.dp).testTag("app.row.2"))
                    Box(Modifier.size(48.dp).testTag("app.rows"))
                }
            }
            onAllNodes(hasTestTagStartingWith("app.row.")).assertCountEquals(2)
            onAllNodes(hasTestTag("none") or hasTestTagStartingWith("x")).assertCountEquals(0)
        }

    @Test
    fun findsOnlyTheExactContentDescription() =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(40.dp).semantics { contentDescription = "Close dialog" })
            }
            onNodeWithRequiredContentDescription("Close dialog").assertIsDisplayed()
            onNodeWithRequiredContentDescription("Close dialog", useUnmergedTree = true).assertIsDisplayed()
            assertFailsWith<AssertionError> { onNodeWithRequiredContentDescription("close dialog").assertIsDisplayed() }
            assertFailsWith<AssertionError> { onNodeWithRequiredContentDescription("Close").assertIsDisplayed() }
        }

    @Test
    fun matchesRoles() =
        runComposeUiTest {
            setContent {
                Column {
                    Box(Modifier.size(48.dp).toggleable(value = true, role = Role.Switch) {}.testTag("switch"))
                    Box(Modifier.size(48.dp).toggleable(value = false, role = Role.Checkbox) {}.testTag("checkbox"))
                    Box(Modifier.size(48.dp).testTag("plain"))
                }
            }
            onAllNodes(hasRole(Role.Switch)).assertCountEquals(1)
            onAllNodes(hasRole(Role.Checkbox) and hasTestTag("checkbox")).assertCountEquals(1)
            onAllNodes(hasRole(Role.Button)).assertCountEquals(0)
        }

    @Test
    fun matchesErrors() =
        runComposeUiTest {
            setContent {
                Column {
                    Box(Modifier.size(48.dp).semantics { error("Required") }.testTag("email"))
                    Box(Modifier.size(48.dp).semantics { error("Too short") }.testTag("password"))
                    Box(Modifier.size(48.dp).testTag("name"))
                }
            }
            onAllNodes(hasError()).assertCountEquals(2)
            onAllNodes(hasError("Required") and hasTestTag("email")).assertCountEquals(1)
            onAllNodes(hasError("Missing")).assertCountEquals(0)
        }
}
