package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val ROW_HEIGHT_PX = 50f

/** A list whose rows reorder only through a long-press drag, as reorderable lists do. */
@Composable
private fun ReorderableList(items: MutableList<String>) {
    Column {
        items.forEachIndexed { index, item ->
            BasicText(
                item,
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("row")
                    .pointerInput(item, index) {
                        var dragged = 0f
                        detectDragGesturesAfterLongPress(
                            onDragStart = { dragged = 0f },
                            onDragEnd = {
                                val target = (index + (dragged / size.height).roundToInt()).coerceIn(0, items.lastIndex)
                                items.add(target, items.removeAt(index))
                            },
                        ) { change, amount ->
                            change.consume()
                            dragged += amount.y
                        }
                    },
            )
        }
    }
}

/** A row that records the horizontal distance it was swiped, in pixels. */
@Composable
private fun SwipeRow(onSwiped: (Float) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("swipe")
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { onSwiped(total) },
                ) { _, amount -> total += amount }
            },
    )
}

private fun SemanticsNodeInteractionsProvider.rowTexts(): List<String> =
    onAllNodes(hasTestTag("row")).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].joinToString() }

class GesturesTest {
    @Test
    fun dragWithHoldReordersALongPressList() =
        runComposeUiTest {
            val items = mutableStateListOf("A", "B", "C", "D")
            setContent { ReorderableList(items) }
            onNodeWithText("A").dragWithHold(to = onNodeWithText("C"))
            waitForIdle()
            assertEquals(listOf("B", "C", "A", "D"), rowTexts())
        }

    @Test
    fun dragWithoutHoldDoesNotStartALongPressDrag() =
        runComposeUiTest {
            val items = mutableStateListOf("A", "B", "C", "D")
            setContent { ReorderableList(items) }
            onNodeWithText("A").dragWithHold(to = onNodeWithText("C"), hold = Duration.ZERO)
            waitForIdle()
            assertEquals(listOf("A", "B", "C", "D"), rowTexts())
        }

    @Test
    fun swipeToDismissFollowsTheLayoutDirection() =
        runComposeUiTest {
            var direction by mutableStateOf(LayoutDirection.Ltr)
            var swiped = 0f
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    SwipeRow { swiped = it }
                }
            }
            val width = onNodeWithTag("swipe").fetchSemanticsNode().size.width
            onNodeWithTag("swipe").swipeToDismiss()
            assertTrue(swiped > width / 2f, "toward the end in LTR swiped $swiped")
            onNodeWithTag("swipe").swipeToDismiss(towardEnd = false, duration = 300.milliseconds)
            assertTrue(swiped < -width / 2f, "toward the start in LTR swiped $swiped")
            direction = LayoutDirection.Rtl
            waitForIdle()
            onNodeWithTag("swipe").swipeToDismiss()
            assertTrue(swiped < -width / 2f, "toward the end in RTL swiped $swiped")
            onNodeWithTag("swipe").swipeToDismiss(towardEnd = false)
            assertTrue(swiped > width / 2f, "toward the start in RTL swiped $swiped")
        }

    @Test
    fun pullToRefreshOverscrollsAListAtTheTop() =
        runComposeUiTest {
            setContent {
                var refreshing by remember { mutableStateOf(false) }
                var pulled by remember { mutableFloatStateOf(0f) }
                val refresh = remember {
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                            pulled += available.y
                            return Offset(0f, available.y)
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            if (pulled > ROW_HEIGHT_PX) refreshing = true
                            pulled = 0f
                            return Velocity.Zero
                        }
                    }
                }
                Column {
                    BasicText(if (refreshing) "Refreshing" else "Idle")
                    LazyColumn(Modifier.fillMaxSize().nestedScroll(refresh).testTag("list")) {
                        items(50) { BasicText("Row $it", Modifier.height(50.dp)) }
                    }
                }
            }
            onNodeWithTag("list").pullToRefresh()
            waitForText("Refreshing")
        }

    @Test
    fun rejectsNegativeDurations() =
        runComposeUiTest {
            setContent { SwipeRow {} }
            val row = onNodeWithTag("swipe")
            assertFailsWith<IllegalArgumentException> { row.dragWithHold(row, hold = (-1).milliseconds) }
            assertFailsWith<IllegalArgumentException> { row.swipeToDismiss(duration = (-1).milliseconds) }
            assertFailsWith<IllegalArgumentException> { row.pullToRefresh(settle = (-1).milliseconds) }
        }
}
