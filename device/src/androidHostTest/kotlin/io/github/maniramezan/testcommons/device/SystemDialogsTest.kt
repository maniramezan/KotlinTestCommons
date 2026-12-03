package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SystemDialogsTest {
    @Test
    fun aTitleNamesItsAppByADistinctivePartOfThePackage() {
        assertTrue(dialogTitleNamesPackage("Exampleapp isn't responding", "com.exampleapp.android.qa"))
        assertTrue(dialogTitleNamesPackage("Notes isn't responding", "org.example.notes"))
        assertFalse(dialogTitleNamesPackage("Settings isn't responding", "com.exampleapp.android.qa"))
    }

    @Test
    fun commonAndShortPartsNameNoApp() {
        assertFalse(dialogTitleNamesPackage("Android System isn't responding", "com.example.android.app"))
        assertFalse(dialogTitleNamesPackage("Debug Tools isn't responding", "net.abc.debug"))
    }

    @Test
    fun aStepThatPassesRunsOnceAndNeverLooksForADialog() {
        var runs = 0
        var looks = 0
        val value = retryingAfterAnswer(answer = {
            looks++
            true
        }) {
            runs++
            "done"
        }
        assertEquals("done", value)
        assertEquals(1, runs)
        assertEquals(0, looks)
    }

    @Test
    fun aFailureWithNoDialogIsRethrownUnchanged() {
        val failure = IllegalStateException("not found")
        var runs = 0
        val thrown = assertFailsWith<IllegalStateException> {
            retryingAfterAnswer(answer = { false }) {
                runs++
                throw failure
            }
        }
        assertSame(failure, thrown)
        assertEquals(1, runs)
    }

    @Test
    fun aFailureBehindAnAnsweredDialogRunsTheStepOnceMore() {
        var runs = 0
        val value = retryingAfterAnswer(answer = { true }) {
            runs++
            if (runs == 1) throw AssertionError("no focus")
            runs
        }
        assertEquals(2, value)
    }

    @Test
    fun aRetryThatFailsAgainIsNotRetriedTwice() {
        var runs = 0
        assertFailsWith<AssertionError> {
            retryingAfterAnswer(answer = { true }) {
                runs++
                throw AssertionError("attempt $runs")
            }
        }
        assertEquals(2, runs)
    }

    @Test
    fun aVirtualMachineErrorIsNeverRetried() {
        var looks = 0
        assertFailsWith<OutOfMemoryError> {
            retryingAfterAnswer(answer = {
                looks++
                true
            }) { throw OutOfMemoryError() }
        }
        assertEquals(0, looks)
    }
}
