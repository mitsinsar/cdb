package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.ClearText
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.cli.menu.MenuText
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun typeResultText(
    text: String,
    result: CommandResult.Typed,
): String {
    if (text.isEmpty()) return clearedText(result)
    return typedText(result)
}

private fun typedText(result: CommandResult.Typed): String {
    val characterText = InputText.characters(result.characterCount)
    val elementText = elementTextOf(result.node) ?: return InputText.typed(characterText)
    return InputText.typedInto(characterText, elementText)
}

private fun clearedText(result: CommandResult.Typed): String {
    val elementText = elementTextOf(result.node) ?: return ClearText.CLEARED_FOCUSED
    return ClearText.cleared(elementText)
}

internal fun pastedText(result: CommandResult.Pasted): String {
    val characterText = InputText.characters(result.characterCount)
    val elementText = elementTextOf(result.node) ?: return PasteText.pasted(characterText)
    return PasteText.pastedInto(characterText, elementText)
}

internal fun pressedText(
    result: CommandResult.Pressed,
    specs: List<String>,
): String {
    val pressed = elementTextOf(result.node)?.let { elementText -> InputText.pressedOn(specs, elementText) }
    return (listOf(pressed ?: InputText.pressed(specs)) + result.menuItems.map(MenuText::choseNote)).joinToString(" ")
}

private fun elementTextOf(node: UiNode?): String? = node?.let(::roleAndName)?.ifEmpty { null }
