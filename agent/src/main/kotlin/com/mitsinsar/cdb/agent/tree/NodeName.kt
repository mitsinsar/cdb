package com.mitsinsar.cdb.agent.tree

import javax.accessibility.AccessibleRole

private const val MERGED_NAME_SEPARATOR = ", "
private val editableFieldRoles = setOf(AccessibleRole.TEXT, AccessibleRole.PASSWORD_TEXT)

internal fun nameOf(
    semantics: NodeSemantics,
    accessibleName: String?,
    role: AccessibleRole?,
): String? =
    when (semantics) {
        is NodeSemantics.Read -> composeNameOf(semantics)
        NodeSemantics.Unreadable -> unreadableComposeNameOf(accessibleName, role)
        NodeSemantics.NotCompose -> accessibleName
    }

// The rule Compose Desktop 1.11 and newer use in ComposeAccessible's getAccessibleName. Compose 1.5 to 1.10 name a
// node by its typed text first, so cdb applies this rule itself to give the same names on every version.
private fun composeNameOf(semantics: NodeSemantics.Read): String? {
    val namingStrings = semantics.contentDescriptions ?: semantics.texts ?: return null
    return namingStrings.joinToString(MERGED_NAME_SEPARATOR)
}

// Compose 1.5 to 1.10 name an editable field by what was typed into it, which may be private.
private fun unreadableComposeNameOf(
    accessibleName: String?,
    role: AccessibleRole?,
): String? {
    if (role in editableFieldRoles) return null
    return accessibleName
}
