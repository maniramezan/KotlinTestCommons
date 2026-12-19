package io.github.maniramezan.testcommons

import kotlin.test.Test
import kotlin.test.assertEquals

class FixtureEnvironmentTest {
    @Test
    fun replacesAndRemovesWithoutMutatingTheBase() {
        val base = mapOf("A" to "1", "B" to "2")
        val result = fixtureEnvironment(base, mapOf("A" to "x", "B" to null, "C" to "3"))
        assertEquals(mapOf("A" to "x", "C" to "3"), result)
        assertEquals(mapOf("A" to "1", "B" to "2"), base)
        assertEquals(mapOf("K" to "v"), fixtureEnvironment(overrides = mapOf("K" to "v")))
    }
}
