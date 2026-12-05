package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.ClearText
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.menu.MenuText
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun typeResultText(
    text: String,
    result: CommandResult.Typed,
): String {
    val described = if (text.isEmpty()) clearedText(result) else typedText(result)
    return ScrollIntoViewText.withScrolledSteps(described, result.scrolledSteps)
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
    val elementText = elementTextOf(result.node)
    val pasted =
        if (elementText == null) PasteText.pasted(characterText) else PasteText.pastedInto(characterText, elementText)
    return ScrollIntoViewText.withScrolledSteps(pasted, result.scrolledSteps)
}

internal fun pressedText(
    result: CommandResult.Pressed,
    specs: List<String>,
): String {
    val pressed = elementTextOf(result.node)?.let { elementText -> InputText.pressedOn(specs, elementText) }
    val pressedText = ScrollIntoViewText.withScrolledSteps(pressed ?: InputText.pressed(specs), result.scrolledSteps)
    return (listOf(pressedText) + result.menuItems.map(MenuText::choseNote)).joinToString(" ")
}

private fun elementTextOf(node: UiNode?): String? = node?.let(::roleAndName)?.ifEmpty { null }
