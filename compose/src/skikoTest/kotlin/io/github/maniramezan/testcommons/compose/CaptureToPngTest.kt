package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class CaptureToPngTest {
    @Test
    fun capturesTheNodeAsAPngOfItsSize() =
        runComposeUiTest {
            setContent { Box(Modifier.size(10.dp, 6.dp).background(Color.Red).testTag("box")) }
            val png = onNodeWithTag("box").captureToPng()
            assertContentEquals(PngSignature, png.copyOf(8))
            val (width, height) = with(density) { 10.dp.roundToPx() to 6.dp.roundToPx() }
            assertEquals(width to height, pngSize(png))
        }
}

private val PngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

/** Reads the width and height from a PNG's header chunk, which always follows the signature. */
internal fun pngSize(png: ByteArray): Pair<Int, Int> {
    fun int(at: Int) = (0 until 4).fold(0) { value, i -> (value shl 8) or (png[at + i].toInt() and 0xFF) }
    return int(16) to int(20)
}
