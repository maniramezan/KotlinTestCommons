package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFailsWith

class TextInputTest {
    private val dot =
        ImageVector.Builder("dot", 8.dp, 8.dp, 8f, 8f).apply {
            path { moveTo(0f, 0f) }
        }.build()

    @Test
    fun choosesTheFieldAmongNodesSharingItsTag() =
        runComposeUiTest {
            setContent {
                var query by remember { mutableStateOf("") }
                Row {
                    Image(dot, contentDescription = "Search", modifier = Modifier.testTag("query"))
                    BasicTextField(query, { query = it }, Modifier.testTag("query"))
                }
            }
            onTextInputNode(hasTestTag("query")).performTextInput("milk")
            onTextInputNode(hasTestTag("query")).assertTextEquals("milk")
        }

    @Test
    fun aSingleNodeIsReturnedAsIs() =
        runComposeUiTest {
            setContent {
                var name by remember { mutableStateOf("") }
                BasicTextField(name, { name = it }, Modifier.testTag("name"))
            }
            onTextInputNode(hasTestTag("name"), useUnmergedTree = true).performTextInput("Ada")
            onTextInputNode(hasTestTag("name")).assertTextEquals("Ada")
        }

    @Test
    fun anyOtherMultipleMatchStaysAmbiguous() =
        runComposeUiTest {
            setContent {
                var first by remember { mutableStateOf("") }
                var second by remember { mutableStateOf("") }
                Column {
                    BasicTextField(first, { first = it }, Modifier.testTag("pair"))
                    BasicTextField(second, { second = it }, Modifier.testTag("pair"))
                    Box(Modifier.size(8.dp).testTag("box"))
                    Box(Modifier.size(8.dp).testTag("box"))
                }
            }
            assertFailsWith<AssertionError> { onTextInputNode(hasTestTag("pair")).performTextInput("x") }
            assertFailsWith<AssertionError> { onTextInputNode(hasTestTag("box")).performTextInput("x") }
        }
}
