package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode

private const val CHECK_BOX_ROLE = "check box"
private const val RADIO_BUTTON_ROLE = "radio button"

private val cdbRoleByComposeRole =
    mapOf(
        "Checkbox" to CHECK_BOX_ROLE,
        "Switch" to "switch",
        "RadioButton" to RADIO_BUTTON_ROLE,
        "Tab" to "page tab",
        "Button" to "push button",
        "DropdownList" to "combo box",
    )

private val genericRoles = setOf("unknown", "panel", "filler")

private val checkStateByToggle =
    mapOf(
        ToggleRead.ON to NodeState.CHECKED,
        ToggleRead.OFF to NodeState.UNCHECKED,
        ToggleRead.INDETERMINATE to NodeState.MIXED,
    )

private val checkStates: Set<NodeState> = checkStateByToggle.values.toSet()

internal fun hasCheckState(node: UiNode): Boolean = node.states.any { state -> state in checkStates }

internal fun toggleRoleOf(
    composeRole: String?,
    isToggleable: Boolean,
): String? {
    if (composeRole != null) return cdbRoleByComposeRole[composeRole]
    if (isToggleable) return CHECK_BOX_ROLE
    return null
}

internal fun toggleStatesOf(
    toggle: ToggleRead?,
    isSelected: Boolean?,
    cdbRole: String?,
): Set<NodeState> {
    if (toggle != null) return setOf(checkStateByToggle.getValue(toggle))
    if (cdbRole != RADIO_BUTTON_ROLE || isSelected == null) return emptySet()
    return setOf(selectionCheckStateOf(isSelected))
}

internal fun nodeRoleNameOf(
    accessibleRoleName: String,
    semantics: NodeSemantics.Read?,
): String {
    if (semantics == null || accessibleRoleName !in genericRoles) return accessibleRoleName
    return toggleRoleOf(semantics.roleName, semantics.toggleState != null) ?: accessibleRoleName
}

internal fun composeCheckStatesOf(semantics: NodeSemantics.Read?): Set<NodeState> {
    if (semantics == null) return emptySet()
    val composeToggleRole = toggleRoleOf(semantics.roleName, semantics.toggleState != null)
    return toggleStatesOf(semantics.toggleState, semantics.isSelected, composeToggleRole)
}

internal fun withCheckStates(
    accessibleStates: Set<NodeState>,
    composeCheckStates: Set<NodeState>,
): Set<NodeState> {
    if (composeCheckStates.isEmpty()) return accessibleStates
    return accessibleStates - checkStates + composeCheckStates
}

private fun selectionCheckStateOf(isSelected: Boolean): NodeState {
    if (isSelected) return NodeState.CHECKED
    return NodeState.UNCHECKED
}
