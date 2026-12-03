package dev.cdb.cli.open

internal object OpenUsageText {
    fun notAParameter(word: String): String = "$word is not a parameter. Write name=value, such as tab=privacy."

    fun givenTwice(name: String): String = "Parameter $name is given twice."

    fun linkTakesNoParameters(linkWithParameters: String): String =
        "A link takes no parameters; put them in the link: $linkWithParameters"

    fun notALink(
        word: String,
        reason: String,
    ): String = "$word is not a link: $reason."
}
