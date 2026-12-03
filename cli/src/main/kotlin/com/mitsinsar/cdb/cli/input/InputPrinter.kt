package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.ClearText
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.PasteText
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
    val elementText = elementTextOf(result.node) ?: return InputText.pressed(specs)
    return InputText.pressedOn(specs, elementText)
}

private fun elementTextOf(node: UiNode?): String? = node?.let(::roleAndName)?.ifEmpty { null }
