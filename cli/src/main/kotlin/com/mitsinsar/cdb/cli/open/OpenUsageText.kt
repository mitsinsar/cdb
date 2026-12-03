package com.mitsinsar.cdb.cli.open

internal object OpenUsageText {
    const val EMPTY_ROUTE = "The route name is empty. Give a route, such as settings, or none to list them."

    fun notAParameter(word: String): String = "$word is not a parameter. Write name=value, such as tab=privacy."

    fun givenTwice(name: String): String = "Parameter $name is given twice."

    fun linkTakesNoParameters(linkWithParameters: String): String =
        "A link takes no parameters; put them in the link: $linkWithParameters"

    fun notALink(
        word: String,
        reason: String,
    ): String = "$word is not a link: $reason."
}
