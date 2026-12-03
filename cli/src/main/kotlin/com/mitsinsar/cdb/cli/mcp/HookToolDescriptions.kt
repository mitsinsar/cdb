package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.open.OpenText
import com.mitsinsar.cdb.cli.state.StateText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts

private const val STATE_ANSWER_SENTENCE =
    "With a name, answers only its value. A state whose reader failed is reported with its error, " +
        "and the others are still answered."
private const val OPEN_LIST_SENTENCE = "Without route or link, lists the routes and whether the app handles links."
private const val ROUTE_HELP = "The route to open, by the name the app registers. Not with link."
private const val PARAMETERS_HELP = "The route's parameters, as names and string values, for route only."
private const val LINK_HELP =
    "A deep link with a scheme, such as myapp://item/42, given to the app's link handler. Not with route."

internal val stateTexts =
    ToolTexts(
        "${StateText.HELP} $STATE_ANSWER_SENTENCE",
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.NAME to StateText.NAME_HELP,
        ),
    )

internal val openTexts =
    ToolTexts(
        "${OpenText.HELP} $OPEN_LIST_SENTENCE",
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.ROUTE to ROUTE_HELP,
            ParameterName.PARAMETERS to PARAMETERS_HELP,
            ParameterName.LINK to LINK_HELP,
        ),
    )
