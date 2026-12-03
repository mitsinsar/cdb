package com.mitsinsar.cdb.cli.open

import com.mitsinsar.cdb.protocol.request.OpenTarget
import java.net.URI
import java.net.URISyntaxException

private const val SCHEME_SEPARATOR = ':'
private const val PARAMETER_SEPARATOR = '='
private const val QUERY_START = '?'
private const val QUERY_SEPARATOR = '&'
private const val NO_NAME = ""

internal fun parseOpenArguments(arguments: List<String>): OpenParse {
    val first = arguments.firstOrNull() ?: return OpenParse.ListAll
    if (first.isEmpty()) return OpenParse.Invalid(OpenUsageText.EMPTY_ROUTE)
    val rest = arguments.drop(1)
    val link = linkParseOf(first) ?: return routeParseOf(first, rest)
    if (link is OpenParse.Link && rest.isNotEmpty()) {
        return OpenParse.Invalid(OpenUsageText.linkTakesNoParameters(linkWithParameters(first, rest)))
    }
    return link
}

private fun linkParseOf(word: String): OpenParse? {
    if (SCHEME_SEPARATOR !in word) return null
    val uri =
        try {
            URI(word)
        } catch (error: URISyntaxException) {
            return OpenParse.Invalid(OpenUsageText.notALink(word, error.reason))
        }
    if (uri.scheme == null) return null
    return OpenParse.Link(OpenTarget.Link(word))
}

private fun routeParseOf(
    name: String,
    words: List<String>,
): OpenParse {
    val parameters = LinkedHashMap<String, String>()
    for (word in words) {
        val problem = parameterProblemOf(word, parameters.keys)
        if (problem != null) return OpenParse.Invalid(problem)
        parameters[parameterNameOf(word)] = word.substringAfter(PARAMETER_SEPARATOR)
    }
    return OpenParse.Route(OpenTarget.Route(name, parameters.toMap()))
}

private fun parameterProblemOf(
    word: String,
    givenNames: Set<String>,
): String? {
    val name = parameterNameOf(word)
    if (name.isEmpty()) return OpenUsageText.notAParameter(word)
    if (name in givenNames) return OpenUsageText.givenTwice(name)
    return null
}

private fun parameterNameOf(word: String): String =
    word.substringBefore(PARAMETER_SEPARATOR, missingDelimiterValue = NO_NAME)

private fun linkWithParameters(
    link: String,
    words: List<String>,
): String {
    val separator = if (QUERY_START in link) QUERY_SEPARATOR else QUERY_START
    return link + separator + words.joinToString(QUERY_SEPARATOR.toString())
}
