package io.github.maniramezan.testcommons

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ObservationTimeoutTest {
    @Test
    fun describesTheLastObservation() {
        val timeout = ObservationTimeout(listOf(1, 2))
        assertEquals(listOf(1, 2), timeout.lastObservation)
        assertTrue(timeout.message.orEmpty().endsWith("[1, 2]"))
    }
}
