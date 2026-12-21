package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Stands in for Espresso's package-private exception, which is matched by its simple name. */
private class RootViewWithoutFocusException : RuntimeException("no window has focus")

class AnrDialogsTest {
    private var runs = 0
    private var looks = 0

    private fun lookingFinds(answered: Boolean): () -> Boolean = {
        looks++
        answered
    }

    @Test
    fun aTitleNamesItsAppByLabelOrADistinctivePartOfThePackage() {
        assertTrue(dialogTitleNamesApp("Exampleapp isn't responding", "com.exampleapp.android.qa", null))
        assertTrue(dialogTitleNamesApp("Notes isn't responding", "org.example.notes", null))
        assertTrue(dialogTitleNamesApp("Daily Planner isn't responding", "com.example.app", "Daily Planner"))
        assertFalse(dialogTitleNamesApp("Settings isn't responding", "com.exampleapp.android.qa", "Exampleapp"))
    }

    @Test
    fun commonAndShortPartsNameNoApp() {
        assertFalse(dialogTitleNamesApp("Android System isn't responding", "com.example.android.app", ""))
        assertFalse(dialogTitleNamesApp("Debug Tools isn't responding", "net.abc.debug", null))
    }

    @Test
    fun aTitleNamesItsAppByItsWholePackageId() {
        assertTrue(dialogTitleNamesApp("Process com.abc.app isn't responding", "com.abc.app", null))
        assertTrue(dialogTitleNamesApp("COM.ABC.APP isn't responding", "com.abc.app", "Planner"))
        assertFalse(dialogTitleNamesApp("Process com.xyz.app isn't responding", "com.abc.app", null))
    }

    @Test
    fun theFirstDialogOfAnotherAppIsChosen() {
        val dialogs = listOf(
            AnrDialog("Exampleapp isn't responding", "own"),
            AnrDialog(null, "untitled"),
            AnrDialog("Settings isn't responding", "settings"),
            AnrDialog("Maps isn't responding", "maps"),
        )
        assertEquals("settings", otherAppWaitButton(dialogs, "com.exampleapp.android.qa") { null })
        assertEquals("maps", otherAppWaitButton(dialogs, "com.example.app") { "Settings" })
    }

    @Test
    fun theAppsOwnAndUntitledDialogsAreLeftAlone() {
        val dialogs = listOf(AnrDialog("Daily Planner isn't responding", "own"), AnrDialog(null, "untitled"))
        assertNull(otherAppWaitButton(dialogs, "com.example.app") { "Daily Planner" })
    }

    @Test
    fun theLabelIsNotReadWithoutATitledDialog() {
        var reads = 0
        val label = {
            reads++
            "Daily Planner"
        }
        assertNull(otherAppWaitButton(emptyList<AnrDialog<String>>(), "com.example.app", label))
        assertNull(otherAppWaitButton(listOf(AnrDialog(null, "untitled")), "com.example.app", label))
        assertEquals(0, reads)
    }

    @Test
    fun noDialogIsNotAnswered() {
        var presses = 0
        var closeChecks = 0
        val answered = answerAnrDialog<String>(find = { null }, press = { presses++ }) {
            closeChecks++
            true
        }
        assertFalse(answered)
        assertEquals(0, presses)
        assertEquals(0, closeChecks)
    }

    @Test
    fun aDialogThatClosesIsPressedOnce() {
        val pressed = mutableListOf<String>()
        assertTrue(answerAnrDialog(find = { "wait" }, press = { pressed += it }) { true })
        assertEquals(listOf("wait"), pressed)
    }

    @Test
    fun aDialogThatStaysUpIsPressedOnceMoreAndReportedOpen() {
        var presses = 0
        assertFalse(answerAnrDialog(find = { "wait" }, press = { presses++ }) { false })
        assertEquals(2, presses)
    }

    @Test
    fun aDialogGoneAtTheSecondLookCountsAsClosed() {
        var looks = 0
        var presses = 0
        val answered = answerAnrDialog(
            find = { if (looks++ == 0) "wait" else null },
            press = { presses++ },
        ) { false }
        assertTrue(answered)
        assertEquals(1, presses)
    }

    @Test
    fun aDialogThatClosesAfterTheSecondPressIsAnswered() {
        var presses = 0
        assertTrue(answerAnrDialog(find = { "wait" }, press = { presses++ }) { presses == 2 })
        assertEquals(2, presses)
    }

    @Test
    fun focusLossIsFoundAsTheFailureOrACause() {
        assertTrue(RootViewWithoutFocusException().isWindowFocusLoss())
        assertTrue(IllegalStateException("wrapped", RootViewWithoutFocusException()).isWindowFocusLoss())
        assertFalse(AssertionError("not found").isWindowFocusLoss())
    }

    @Test
    fun aStepThatPassesRunsOnceAndNeverLooksForADialog() {
        val value = retryingAfterAnswer(lookingFinds(true)) {
            runs++
            "done"
        }
        assertEquals("done", value)
        assertEquals(1, runs)
        assertEquals(0, looks)
    }

    @Test
    fun anyOtherFailureIsRethrownWithoutLooking() {
        val failure = AssertionError("not found")
        val thrown = assertFailsWith<AssertionError> {
            retryingAfterAnswer(lookingFinds(true)) {
                runs++
                throw failure
            }
        }
        assertSame(failure, thrown)
        assertEquals(1, runs)
        assertEquals(0, looks)
        assertFailsWith<OutOfMemoryError> { retryingAfterAnswer(lookingFinds(true)) { throw OutOfMemoryError() } }
        assertFailsWith<InterruptedException> {
            retryingAfterAnswer(lookingFinds(true)) { throw InterruptedException() }
        }
        assertEquals(0, looks)
    }

    @Test
    fun aFocusLossWithNoDialogIsRethrownUnchanged() {
        val failure = RootViewWithoutFocusException()
        val thrown = assertFailsWith<RootViewWithoutFocusException> {
            retryingAfterAnswer(lookingFinds(false)) {
                runs++
                throw failure
            }
        }
        assertSame(failure, thrown)
        assertEquals(1, runs)
        assertEquals(1, looks)
    }

    @Test
    fun aFocusLossBehindAnAnsweredDialogRunsTheStepOnceMore() {
        val value = retryingAfterAnswer(lookingFinds(true)) {
            runs++
            if (runs == 1) throw IllegalStateException("perform failed", RootViewWithoutFocusException())
            runs
        }
        assertEquals(2, value)
    }

    @Test
    fun aRetryThatFailsAgainCarriesTheFirstFailure() {
        val first = RootViewWithoutFocusException()
        val thrown = assertFailsWith<AssertionError> {
            retryingAfterAnswer(lookingFinds(true)) {
                runs++
                if (runs == 1) throw first
                throw AssertionError("still not found")
            }
        }
        assertEquals(2, runs)
        assertSame(first, thrown.suppressed.single())
    }

    @Test
    fun aRetryThatRethrowsTheSameFailureDoesNotSuppressItInItself() {
        val failure = RootViewWithoutFocusException()
        val thrown = assertFailsWith<RootViewWithoutFocusException> {
            retryingAfterAnswer(lookingFinds(true)) {
                runs++
                throw failure
            }
        }
        assertSame(failure, thrown)
        assertEquals(2, runs)
        assertTrue(thrown.suppressed.isEmpty())
    }

    @Test
    fun aCauseChainThatLoopsIsSearchedOnlySoFar() {
        val first = IllegalStateException("first")
        val second = IllegalStateException("second", first)
        first.initCause(second)
        assertFalse(first.isWindowFocusLoss())
    }

    @Test
    fun aFailureWhileAnsweringKeepsTheOriginalFailure() {
        val failure = RootViewWithoutFocusException()
        val lookFailure = IllegalStateException("dialog closed before the click")
        val thrown = assertFailsWith<RootViewWithoutFocusException> {
            retryingAfterAnswer({ throw lookFailure }) {
                runs++
                throw failure
            }
        }
        assertSame(failure, thrown)
        assertSame(lookFailure, thrown.suppressed.single())
        assertEquals(1, runs)
    }
}
