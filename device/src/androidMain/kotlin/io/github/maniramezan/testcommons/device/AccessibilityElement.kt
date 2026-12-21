package io.github.maniramezan.testcommons.device

import io.github.maniramezan.testcommons.Frame

/**
 * One accessibility node, read once into plain values.
 *
 * Reading every field up front avoids the IPC round trip that each `UiObject2` property access
 * costs, so a whole screen can be queried quickly and consistently. Frames are in screen pixels.
 * Elements come from [AccessibilitySnapshot.capture].
 *
 * Two elements are equal when their own values are equal. [clickableAncestor] is a link into the
 * tree rather than a value of the node, so equality, [hashCode], and [toString] leave it out and
 * never walk up the tree.
 *
 * @property resourceName The full view ID resource name, such as `com.example:id/save`, or empty.
 * @property text The node's text, or empty.
 * @property contentDescription The content description, or empty.
 * @property hintText The hint or placeholder, or `null`.
 * @property className The widget class, such as `android.widget.Button`.
 * @property packageName The package that owns the window.
 * @property frame The bounds on screen.
 * @property isEnabled Whether the node accepts input.
 * @property isVisibleToUser Whether any part of the node is on screen.
 * @property isClickable Whether the node handles clicks itself.
 * @property isLongClickable Whether the node handles long clicks.
 * @property isPassword Whether the node is a password field, whose text is masked.
 * @property isFocused Whether the node has input focus.
 * @property isSelected Whether the node is selected.
 * @property isChecked Whether the node is checked.
 * @property isScrollable Whether the node scrolls.
 * @property depth The distance from the window root.
 * @property clickableAncestor The nearest clickable ancestor, resolved while walking the tree.
 */
public class AccessibilityElement internal constructor(
    public val resourceName: String,
    public val text: String,
    public val contentDescription: String,
    public val hintText: String?,
    public val className: String,
    public val packageName: String,
    public val frame: Frame,
    public val isEnabled: Boolean,
    public val isVisibleToUser: Boolean,
    public val isClickable: Boolean,
    public val isLongClickable: Boolean,
    public val isPassword: Boolean,
    public val isFocused: Boolean,
    public val isSelected: Boolean,
    public val isChecked: Boolean,
    public val isScrollable: Boolean,
    public val depth: Int,
    public val clickableAncestor: AccessibilityElement?,
) {
    /** The resource entry name, such as `save` for `com.example:id/save`, or empty. */
    public val resourceEntryName: String get() = resourceName.substringAfterLast('/')

    /** The text when present, otherwise the content description. */
    public val label: String get() = text.ifBlank { contentDescription }

    /**
     * Returns whether this element matches every non-null selector.
     *
     * [id] matches the full resource name, the resource entry name, or the content description
     * (Compose test tags exposed with `testTagsAsResourceId` appear as entry names). [text]
     * matches the text or content description exactly; [containsText] matches either one by
     * substring. With no selectors, every element matches.
     *
     * @param id An ID to match.
     * @param text An exact label to match.
     * @param containsText A label fragment to match.
     * @return `true` when every given selector matches.
     */
    public fun matches(id: String? = null, text: String? = null, containsText: String? = null): Boolean {
        if (id != null && id != resourceName && id != resourceEntryName && id != contentDescription) return false
        if (text != null && text != this.text && text != contentDescription) return false
        if (containsText != null && containsText !in this.text && containsText !in contentDescription) return false
        return true
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AccessibilityElement) return false
        return resourceName == other.resourceName &&
            text == other.text &&
            contentDescription == other.contentDescription &&
            hintText == other.hintText &&
            className == other.className &&
            packageName == other.packageName &&
            frame == other.frame &&
            isEnabled == other.isEnabled &&
            isVisibleToUser == other.isVisibleToUser &&
            isClickable == other.isClickable &&
            isLongClickable == other.isLongClickable &&
            isPassword == other.isPassword &&
            isFocused == other.isFocused &&
            isSelected == other.isSelected &&
            isChecked == other.isChecked &&
            isScrollable == other.isScrollable &&
            depth == other.depth
    }

    override fun hashCode(): Int {
        var result = resourceName.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + contentDescription.hashCode()
        result = 31 * result + (hintText?.hashCode() ?: 0)
        result = 31 * result + className.hashCode()
        result = 31 * result + packageName.hashCode()
        result = 31 * result + frame.hashCode()
        result = 31 * result + isEnabled.hashCode()
        result = 31 * result + isVisibleToUser.hashCode()
        result = 31 * result + isClickable.hashCode()
        result = 31 * result + isLongClickable.hashCode()
        result = 31 * result + isPassword.hashCode()
        result = 31 * result + isFocused.hashCode()
        result = 31 * result + isSelected.hashCode()
        result = 31 * result + isChecked.hashCode()
        result = 31 * result + isScrollable.hashCode()
        result = 31 * result + depth
        return result
    }

    override fun toString(): String = buildString {
        append("AccessibilityElement(className=").append(className)
        append(", resourceName=").append(resourceName)
        append(", text=").append(text)
        append(", contentDescription=").append(contentDescription)
        append(", hintText=").append(hintText)
        append(", packageName=").append(packageName)
        append(", frame=").append(frame)
        append(", depth=").append(depth)
        append(", enabled=").append(isEnabled)
        append(", visible=").append(isVisibleToUser)
        append(", clickable=").append(isClickable)
        append(", longClickable=").append(isLongClickable)
        append(", password=").append(isPassword)
        append(", focused=").append(isFocused)
        append(", selected=").append(isSelected)
        append(", checked=").append(isChecked)
        append(", scrollable=").append(isScrollable)
        append(", clickableAncestor=")
        append(clickableAncestor?.let { "${it.className}@${it.frame}" })
        append(')')
    }
}
