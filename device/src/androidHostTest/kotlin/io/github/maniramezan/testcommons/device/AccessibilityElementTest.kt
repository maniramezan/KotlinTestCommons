package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AccessibilityElementTest {
    private val save = element(text = "Save", contentDescription = "Save draft", resourceName = "com.example:id/save")

    @Test
    fun derivesLabelAndEntryName() {
        assertEquals("save", save.resourceEntryName)
        assertEquals("Save", save.label)
        assertEquals("Icon", element(contentDescription = "Icon").label)
        assertEquals("", element().resourceEntryName)
    }

    @Test
    fun matchesEverySelectorGiven() {
        assertTrue(save.matches())
        assertTrue(save.matches(id = "com.example:id/save"))
        assertTrue(save.matches(id = "save"))
        assertTrue(save.matches(id = "Save draft"))
        assertFalse(save.matches(id = "cancel"))
        assertTrue(save.matches(text = "Save"))
        assertTrue(save.matches(text = "Save draft"))
        assertFalse(save.matches(text = "save"))
        assertTrue(save.matches(containsText = "draft"))
        assertTrue(save.matches(containsText = "Sa"))
        assertFalse(save.matches(containsText = "Cancel"))
        assertFalse(save.matches(id = "save", text = "Cancel"))
    }

    @Test
    fun equalityComparesTheNodesOwnValuesButNotItsAncestor() {
        val container = element(text = "Container", isClickable = true)
        val other = element(text = "Other", isClickable = true)
        val label = element(text = "Save", depth = 2, clickableAncestor = container)
        val sameLabel = element(text = "Save", depth = 2, clickableAncestor = other)
        assertEquals(label, sameLabel)
        assertEquals(label.hashCode(), sameLabel.hashCode())
        assertEquals(label, label)
        assertNotEquals(label, element(text = "Save", depth = 3, clickableAncestor = container))
        assertNotEquals(label, element(text = "Save", depth = 2, isClickable = true))
        assertNotEquals<Any>(label, "Save")
    }

    @Test
    fun toStringNamesTheAncestorWithoutWalkingUpTheTree() {
        var ancestor = element(text = "Root", isClickable = true)
        repeat(50) { ancestor = element(text = "Level $it", isClickable = true, clickableAncestor = ancestor) }
        val description = element(text = "Leaf", clickableAncestor = ancestor).toString()
        assertContains(description, "text=Leaf")
        assertContains(description, "clickableAncestor=android.view.View@")
        assertFalse("Level 48" in description)
        assertContains(element().toString(), "clickableAncestor=null")
    }
}
