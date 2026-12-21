package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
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
                val query = rememberTextFieldState()
                Row {
                    Image(dot, contentDescription = "Search", modifier = Modifier.testTag("query"))
                    BasicTextField(query, Modifier.testTag("query"))
                }
            }
            onTextInputNode(hasTestTag("query")).performTextInput("milk")
            onTextInputNode(hasTestTag("query")).assertTextEquals("milk")
        }

    @Test
    fun aSingleNodeIsReturnedAsIs() =
        runComposeUiTest {
            setContent {
                val name = rememberTextFieldState()
                BasicTextField(name, Modifier.testTag("name"))
            }
            onTextInputNode(hasTestTag("name"), useUnmergedTree = true).performTextInput("Ada")
            onTextInputNode(hasTestTag("name")).assertTextEquals("Ada")
        }

    @Test
    fun anyOtherMultipleMatchStaysAmbiguous() =
        runComposeUiTest {
            setContent {
                val first = rememberTextFieldState()
                val second = rememberTextFieldState()
                Column {
                    BasicTextField(first, Modifier.testTag("pair"))
                    BasicTextField(second, Modifier.testTag("pair"))
                    Box(Modifier.size(8.dp).testTag("box"))
                    Box(Modifier.size(8.dp).testTag("box"))
                }
            }
            assertFailsWith<AssertionError> { onTextInputNode(hasTestTag("pair")).performTextInput("x") }
            assertFailsWith<AssertionError> { onTextInputNode(hasTestTag("box")).performTextInput("x") }
        }

    @Test
    fun replaceTextVerifiedChecksTheResultingText() =
        runComposeUiTest {
            setContent {
                val plain = rememberTextFieldState()
                val digits = rememberTextFieldState()
                Column {
                    BasicTextField(plain, Modifier.testTag("plain"))
                    BasicTextField(
                        digits,
                        Modifier.testTag("digits"),
                        inputTransformation = InputTransformation {
                            replace(0, length, asCharSequence().filter(Char::isDigit))
                        },
                    )
                }
            }
            onNodeWithTag("plain").replaceTextVerified("hello").assertTextEquals("hello")
            onNodeWithTag("digits").replaceTextVerified("123")
            val failure = assertFailsWith<AssertionError> { onNodeWithTag("digits").replaceTextVerified("12a") }
            assertEquals("Expected the field to contain '12a' but it contains '12'", failure.message)
        }

    @Test
    fun choosingTheFieldFetchesOnce() =
        runComposeUiTest {
            setContent {
                Row {
                    Image(dot, contentDescription = "Search", modifier = Modifier.testTag("query"))
                    BasicTextField(rememberTextFieldState(), Modifier.testTag("query"))
                }
            }
            val provider = FetchCountingProvider(this)
            assertEquals(1, provider.count { provider.onTextInputNode(hasTestTag("query")) })
        }
}
