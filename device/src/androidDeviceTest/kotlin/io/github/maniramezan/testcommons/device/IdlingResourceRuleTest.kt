package io.github.maniramezan.testcommons.device

import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.IdlingResource
import org.junit.After
import org.junit.Test
import org.junit.runner.Description
import org.junit.runners.model.Statement
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class IdlingResourceRuleTest {
    private val registry = IdlingRegistry.getInstance()

    @After
    fun clearRegistry() {
        registry.resources.forEach { registry.unregister(it) }
    }

    @Test
    fun registersResourcesOnlyDuringEachTest() {
        val first = FakeResource("first")
        val second = FakeResource("second")
        val rule = IdlingResourceRule(first, second)
        repeat(2) {
            rule.runAround { assertEquals(setOf<IdlingResource>(first, second), registry.resources.toSet()) }
            assertEquals(emptySet(), registry.resources.toSet())
        }
    }

    @Test
    fun preexistingRegistrationsSurvive() {
        val shared = FakeResource("shared")
        val unrelated = FakeResource("unrelated")
        val added = FakeResource("added")
        registry.register(shared, unrelated)
        IdlingResourceRule(shared, added).runAround {
            assertEquals(setOf<IdlingResource>(shared, unrelated, added), registry.resources.toSet())
        }
        assertEquals(setOf<IdlingResource>(shared, unrelated), registry.resources.toSet())
    }

    @Test
    fun aFailingTestStillUnregisters() {
        val failure = AssertionError("test failed")
        val thrown = assertFailsWith<AssertionError> {
            IdlingResourceRule(FakeResource("first")).runAround { throw failure }
        }
        assertSame(failure, thrown)
        assertEquals(emptySet(), registry.resources.toSet())
    }

    @Test
    fun aNameClashWithARegisteredResourceFailsWithoutRegistering() {
        val registered = FakeResource("network")
        registry.register(registered)
        val failure = assertFailsWith<IllegalStateException> {
            IdlingResourceRule(FakeResource("first"), FakeResource("network")).runAround {}
        }
        assertContains(failure.message.orEmpty(), "network")
        assertEquals(setOf<IdlingResource>(registered), registry.resources.toSet())
    }

    @Test
    fun aNameClashBetweenArgumentsFailsWithoutRegistering() {
        assertFailsWith<IllegalStateException> {
            IdlingResourceRule(FakeResource("same"), FakeResource("same")).runAround {}
        }
        assertEquals(emptySet(), registry.resources.toSet())
    }

    private fun IdlingResourceRule.runAround(test: () -> Unit) {
        val statement = object : Statement() {
            override fun evaluate() = test()
        }
        apply(statement, Description.EMPTY).evaluate()
    }

    private class FakeResource(private val name: String) : IdlingResource {
        override fun getName(): String = name

        override fun isIdleNow(): Boolean = true

        override fun registerIdleTransitionCallback(callback: IdlingResource.ResourceCallback?) = Unit
    }
}
