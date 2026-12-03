package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.text.countText

internal object InputText {
    const val TYPE_HELP = "Type text into the element that has keyboard focus, or into one you name."
    const val TYPE_EXAMPLE =
        "Example: cdb type \"hello world\" --into \"Search\"\n\n" +
            "Example: cdb type \"hello world\" --into \"^Search\" --regex --role text"
    const val TYPED_TEXT_RULE = "A newline in it is pressed as Enter and a tab as Tab."
    const val TYPE_TEXT_HELP =
        "Text to type, as one argument. $TYPED_TEXT_RULE Put -- before a text that starts with -."
    const val INTO_TAG_OPTION_HELP = "Test tag of the element to tap before typing."
    const val CLEAR_OPTION_HELP = "Select everything in the element and delete it before typing."
    const val KEY_HELP =
        "Press keys in order on the element that has keyboard focus, or on one you name. " +
            "Letters, space and unshifted digits also type their character, unless ctrl, alt or meta is held."
    const val KEY_EXAMPLE =
        "Example: cdb key cmd+a backspace --on \"Search\"\n\nExample: cdb key enter --on \"Search\" --role text"
    const val KEYS_HELP =
        "Keys to press, each as modifiers and a key joined by +, for example enter, tab or ctrl+shift+k. " +
            "Case does not matter."
    const val INTO_MARK_OPTION_HELP = "Number of the element to tap before typing, ${SelectorText.MARK_SOURCE}."
    const val ON_MARK_OPTION_HELP = "Number of the element to tap before pressing, ${SelectorText.MARK_SOURCE}."
    const val ON_TAG_OPTION_HELP = "Test tag of the element to tap before pressing."
    const val EMPTY_TEXT = "The text to type is empty."
    const val EXTRA_ARGUMENT = "Give the text to type as one argument, in quotes."
    const val UNKNOWN_OPTION = "Unknown option. If the text to type starts with -, put -- before it."

    fun intoHelp(containsName: String): String =
        "Text of the element to tap before typing: an exact match on its name, unless $containsName is given."

    fun onHelp(containsName: String): String =
        "Text of the element to tap before pressing: an exact match on its name, unless $containsName is given."

    fun oneTargetAtMost(names: SelectorNames): String = "Give at most one of ${names.text} and ${names.tag}."

    fun oneTargetOrMark(
        names: SelectorNames,
        markName: String,
    ): String = "Give at most one of ${names.text}, ${names.tag} and $markName."

    fun indexNeedsTarget(names: SelectorNames): String =
        "${names.index} picks among elements that match ${names.text} or ${names.tag}, so it needs one of them."

    fun characters(count: Int): String = countText(count, "character", "characters")

    fun typed(characterText: String): String = "Typed $characterText"

    fun typedInto(
        characterText: String,
        elementText: String,
    ): String = "Typed $characterText into $elementText"

    fun pressed(specs: List<String>): String = "Pressed ${specs.joinToString(" ")}"

    fun pressedOn(
        specs: List<String>,
        elementText: String,
    ): String = "${pressed(specs)} on $elementText"
}
