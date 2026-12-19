package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertEquals

class DiagnosticsOnFailureRuleTest {
    @Test
    fun fileStemsAreFileSystemSafe() {
        assertEquals("loads_fa_IR_", fileStem("loads[fa/IR]"))
        assertEquals("test", fileStem(null))
        assertEquals("test", fileStem(""))
        assertEquals("plain-name.v2", fileStem("plain-name.v2"))
    }
}
