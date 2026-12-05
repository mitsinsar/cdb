package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.request.SCROLL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MAX_STEPS
import com.mitsinsar.cdb.protocol.request.SCROLL_UNTIL_MIN_STEPS
import com.mitsinsar.cdb.protocol.request.ScrollDirection

private val directionNames = ScrollDirection.entries.map(ScrollDirection::wireName)

private val scrollSchema =
    ToolSchema(
        ToolName.SCROLL,
        listOf(
            appProperty,
            windowProperty,
            choiceProperty(ParameterName.DIRECTION, directionNames),
            stringProperty(ParameterName.IN),
            booleanProperty(ParameterName.IN_CONTAINS),
            stringProperty(ParameterName.IN_TAG),
            integerProperty(ParameterName.IN_INDEX, FIRST_INDEX.toLong()),
            stringProperty(ParameterName.IN_ROLE),
            booleanProperty(ParameterName.IN_REGEX),
            markProperty(ParameterName.IN_MARK),
            pointProperty(ParameterName.AT),
            stepsProperty(ParameterName.STEPS, SCROLL_MIN_STEPS..SCROLL_MAX_STEPS),
            stringProperty(ParameterName.UNTIL),
            stringProperty(ParameterName.UNTIL_TAG),
            containsProperty,
            roleProperty,
            regexProperty,
            stringProperty(ParameterName.TO),
            stringProperty(ParameterName.TO_TAG),
            integerProperty(ParameterName.TO_INDEX, FIRST_INDEX.toLong()),
            markProperty(ParameterName.TO_MARK),
            stepsProperty(ParameterName.MAX_STEPS, SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS),
            durationProperty(ParameterName.TIMEOUT_MS),
            targetWaitProperty,
        ),
    )

internal fun scrollTool(tools: CdbTools): CdbTool<ScrollRequest> =
    CdbTool(scrollSchema, ::readScrollRequest, tools::scroll)

private fun readScrollRequest(arguments: ToolArguments): ArgumentRead<ScrollRequest> {
    val request =
        ScrollRequest(
            app = arguments.app(),
            window = arguments.window(),
            direction = readDirection(arguments),
            inText = arguments.string(ParameterName.IN),
            inContains = arguments.flag(ParameterName.IN_CONTAINS),
            inTag = arguments.string(ParameterName.IN_TAG),
            inIndex = arguments.int(ParameterName.IN_INDEX, FIRST_INDEX),
            inRole = arguments.string(ParameterName.IN_ROLE),
            inRegex = arguments.flag(ParameterName.IN_REGEX),
            inMark = arguments.mark(ParameterName.IN_MARK),
            at = arguments.point(ParameterName.AT),
            steps = arguments.steps(ParameterName.STEPS, SCROLL_MIN_STEPS..SCROLL_MAX_STEPS),
            until = arguments.string(ParameterName.UNTIL),
            untilTag = arguments.string(ParameterName.UNTIL_TAG),
            contains = arguments.contains(),
            role = arguments.role(),
            regex = arguments.regex(),
            to = arguments.string(ParameterName.TO),
            toTag = arguments.string(ParameterName.TO_TAG),
            toIndex = arguments.int(ParameterName.TO_INDEX, FIRST_INDEX),
            toMark = arguments.mark(ParameterName.TO_MARK),
            maxSteps = arguments.steps(ParameterName.MAX_STEPS, SCROLL_UNTIL_MIN_STEPS..SCROLL_UNTIL_MAX_STEPS),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            waitMs = arguments.targetWait(),
        )
    return arguments.requestOf(request)
}

private fun readDirection(arguments: ToolArguments): ScrollDirection? =
    arguments.read(ParameterName.DIRECTION, ArgumentText.oneOf(directionNames)) { value ->
        ScrollDirection.entries.firstOrNull { direction -> direction.wireName() == asString(value) }
    }
