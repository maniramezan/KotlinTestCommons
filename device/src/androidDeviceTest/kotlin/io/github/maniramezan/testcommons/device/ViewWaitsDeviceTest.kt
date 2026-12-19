package io.github.maniramezan.testcommons.device

import androidx.test.espresso.PerformException
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class ViewWaitsDeviceTest {
    private val fixture = FixtureRule()

    @get:Rule
    val rules: RuleChain = withDiagnostics(fixture)

    @Test
    fun espressoWaitsForDelayedViews() {
        waitUntilDisplayed(withText("Loaded"))
        waitUntilGone(withText("Missing"), timeout = 100.milliseconds)
        assertFailsWith<PerformException> {
            waitUntilDisplayed(withText("Missing"), timeout = 200.milliseconds, pollInterval = 20.milliseconds)
        }
        assertFailsWith<PerformException> { waitUntilGone(withText("Save"), timeout = 100.milliseconds) }
    }
}
