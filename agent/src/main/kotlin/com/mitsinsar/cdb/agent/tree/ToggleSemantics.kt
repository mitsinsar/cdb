package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.CHECK_BOX_ROLE
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.RADIO_BUTTON_ROLE
import com.mitsinsar.cdb.protocol.tree.SWITCH_ROLE
import com.mitsinsar.cdb.protocol.tree.UiNode

private val cdbRoleByComposeRole =
    mapOf(
        "Checkbox" to CHECK_BOX_ROLE,
        "Switch" to SWITCH_ROLE,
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
    if (semantics == null) return accessibleRoleName
    val toggleRole = toggleRoleOf(semantics.roleName, semantics.toggleState != null) ?: return accessibleRoleName
    if (accessibleRoleName in genericRoles || isSwitchCalledCheckBox(accessibleRoleName, toggleRole)) return toggleRole
    return accessibleRoleName
}

// Compose 1.12's ComposeAccessible.computeAccessibleRole reports both Role.Checkbox and Role.Switch as
// AccessibleRole.CHECK_BOX, where Compose 1.5 reports a Switch as UNKNOWN.
private fun isSwitchCalledCheckBox(
    accessibleRoleName: String,
    toggleRole: String,
): Boolean = accessibleRoleName == CHECK_BOX_ROLE && toggleRole == SWITCH_ROLE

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
