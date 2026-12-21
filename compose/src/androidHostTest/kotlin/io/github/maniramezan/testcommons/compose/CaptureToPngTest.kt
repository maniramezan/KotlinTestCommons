package io.github.maniramezan.testcommons.compose

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CaptureToPngTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun capturesTheNodeAsAPngOfItsSize() {
        composeRule.setContent { Box(Modifier.size(10.dp, 6.dp).background(Color.Red).testTag("box")) }
        val png = composeRule.onNodeWithTag("box").captureToPng()
        val decoded = assertNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
        val (width, height) = with(composeRule.density) { 10.dp.roundToPx() to 6.dp.roundToPx() }
        assertEquals(width to height, decoded.width to decoded.height)
        assertEquals(android.graphics.Color.RED, decoded.getPixel(width / 2, height / 2))
    }
}
