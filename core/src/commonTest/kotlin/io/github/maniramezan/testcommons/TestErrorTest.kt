package io.github.maniramezan.testcommons

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TestErrorTest {
    @Test
    fun testErrorsAreEqual() {
        assertEquals<Throwable>(TestError(), TestError())
        assertEquals(TestError().hashCode(), TestError().hashCode())
        assertNotEquals<Any>(TestError(), IllegalStateException())
    }
}
