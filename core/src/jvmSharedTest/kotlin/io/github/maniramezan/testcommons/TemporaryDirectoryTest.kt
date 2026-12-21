package io.github.maniramezan.testcommons

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TemporaryDirectoryTest {
    @Test
    fun createsUniqueDirectoriesAndWritesNestedFiles() {
        val first = TemporaryDirectory(prefix = "Import")
        val second = TemporaryDirectory()
        try {
            assertNotEquals(first.file, second.file)
            assertTrue(first.file.name.startsWith("Import-"))
            val file = first.write("{}", "fixtures/empty.json")
            assertEquals("{}", file.readText())
            assertEquals(File(first.file, "fixtures/empty.json").canonicalFile, file)
        } finally {
            first.remove()
            second.remove()
        }
        assertFalse(first.file.exists())
        first.remove()
    }

    @Test
    fun useRemovesTheDirectory() {
        val directory = TemporaryDirectory(prefix = "Use").use { directory ->
            directory.write("{}", "fixtures/empty.json")
            assertTrue(directory.file.exists())
            directory
        }
        assertFalse(directory.file.exists())
    }

    @Test
    fun closingTwiceIsHarmless() {
        val directory = TemporaryDirectory()
        directory.close()
        directory.close()
        assertFalse(directory.file.exists())
    }

    @Test
    fun rejectsEscapingPathsAndInvalidPrefixes() {
        val directory = TemporaryDirectory()
        try {
            for (name in listOf("", ".", "a/..", "../outside", "/absolute", "a/../../outside")) {
                assertFailsWith<IllegalArgumentException> { directory.write(byteArrayOf(), name) }
                assertFailsWith<IllegalArgumentException> { directory.write("", name) }
            }
        } finally {
            directory.remove()
        }
        for (prefix in listOf("", "a/b", "a\\b", ".", "..", "a\u0000b")) {
            assertFailsWith<IllegalArgumentException> { TemporaryDirectory(prefix = prefix) }
        }
    }

    @Test
    fun createsInsideTheGivenParentAndNeverReusesADirectory() {
        val parent = TemporaryDirectory()
        try {
            val child = TemporaryDirectory(parent = parent.file)
            assertEquals(parent.file, child.file.parentFile)
            File(parent.file, "missing/child").let { missing ->
                assertFailsWith<java.nio.file.NoSuchFileException> { TemporaryDirectory(parent = missing) }
            }
        } finally {
            parent.remove()
        }
    }

    @Test
    fun removalDeletesSymlinksWithoutFollowingThem() {
        val outside = TemporaryDirectory()
        val directory = TemporaryDirectory()
        try {
            val survivor = outside.write("keep", "keep.txt")
            java.nio.file.Files.createSymbolicLink(
                File(directory.file, "link").toPath(),
                outside.file.toPath(),
            )
            directory.remove()
            assertFalse(directory.file.exists())
            assertTrue(survivor.exists())
        } finally {
            directory.remove()
            outside.remove()
        }
    }
}
