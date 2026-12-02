package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.tools.ToolOutcome
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.parseJson
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress

val describedParameters =
    listOf(
        "app",
        "window",
        "jar",
        "classpath",
        "main",
        "command",
        "args",
        "jvmArgs",
        "env",
        "cwd",
        "name",
        "dataDir",
        "until",
        "timeoutMs",
        "keepOnFailure",
        "all",
        "force",
        "noForce",
        "level",
        "grep",
        "uncaught",
        "limit",
        "after",
        "stopTimeoutMs",
        "filter",
        "maxDepth",
        "text",
        "tag",
        "at",
        "contains",
        "index",
        "role",
        "regex",
        "mark",
        "marks",
        "toMark",
        "via",
        "allWindows",
        "output",
        "compare",
        "diff",
        "threshold",
        "tolerance",
        "masks",
        "maskTags",
        "inMark",
        "intoMark",
        "onMark",
        "into",
        "intoTag",
        "clear",
        "noRestore",
        "keys",
        "on",
        "onTag",
        "gone",
        "changes",
        "idle",
        "pollMs",
        "quietForMs",
        "holdMs",
        "direction",
        "in",
        "inContains",
        "inTag",
        "inIndex",
        "inRole",
        "inRegex",
        "steps",
        "untilTag",
        "maxSteps",
        "to",
        "toContains",
        "toTag",
        "toIndex",
        "toRole",
        "toRegex",
        "toAt",
        "durationMs",
        "valuesOnly",
        "value",
        "valueContains",
        "valueRegex",
        "enabled",
        "disabled",
        "focused",
        "checked",
        "unchecked",
        "selected",
        "action",
        "x",
        "y",
        "width",
        "height",
        "locale",
        "timeZone",
        "scale",
    )

val defaultAnswer: ToolAnswer = ToolAnswer.Succeeded("done", JsonObject(mapOf("kind" to JsonString("done"))))

class FakeCdbTools(
    private val answer: ToolAnswer = defaultAnswer,
    private val parameterNames: List<String> = describedParameters,
) : CdbTools {
    val requests = mutableListOf<Any>()

    override fun describe(tool: String): ToolTexts =
        ToolTexts("Describes $tool.", parameterNames.associateWith { parameter -> "$tool $parameter." })

    override fun parseKeySpec(spec: String): KeySpecResult =
        when (spec) {
            "enter" -> KeySpecResult.Parsed(KeyPress(KeyName.ENTER))
            "tab" -> KeySpecResult.Parsed(KeyPress(KeyName.TAB))
            else -> KeySpecResult.Invalid("\"$spec\" is not a key.")
        }

    override fun devices(): ToolAnswer = answer.also { requests += Unit }

    override fun launch(request: LaunchRequest): ToolAnswer = record(request)

    override fun attach(request: AttachRequest): ToolAnswer = record(request)

    override fun kill(request: KillRequest): ToolAnswer = record(request)

    override fun logs(request: LogsRequest): ToolAnswer = record(request)

    override fun quit(request: QuitRequest): ToolAnswer = record(request)

    override fun restart(request: RestartRequest): ToolAnswer = record(request)

    override fun dump(request: DumpRequest): ToolAnswer = record(request)

    override fun tap(request: TapRequest): ToolAnswer = record(request)

    override fun doubleTap(request: PointerGestureRequest): ToolAnswer = record(request)

    override fun rightClick(request: PointerGestureRequest): ToolAnswer = record(request)

    override fun hover(request: PointerGestureRequest): ToolAnswer = record(request)

    override fun longPress(request: LongPressRequest): ToolAnswer = record(request)

    override fun scroll(request: ScrollRequest): ToolAnswer = record(request)

    override fun drag(request: DragRequest): ToolAnswer = record(request)

    override fun type(request: TypeRequest): ToolAnswer = record(request)

    override fun key(request: KeyRequest): ToolAnswer = record(request)

    override fun wait(request: WaitRequest): ToolAnswer = record(request)

    override fun find(request: FindRequest): ToolAnswer = record(request)

    override fun assert(request: AssertRequest): ToolAnswer = record(request)

    override fun accessibility(request: AccessibilityRequest): ToolAnswer = record(request)

    override fun screenshot(request: ScreenshotRequest): ToolAnswer = record(request)

    override fun clipboardGet(request: ClipboardGetRequest): ToolAnswer = record(request)

    override fun clipboardSet(request: ClipboardSetRequest): ToolAnswer = record(request)

    override fun paste(request: PasteRequest): ToolAnswer = record(request)

    override fun windows(request: WindowsRequest): ToolAnswer = record(request)

    override fun window(request: WindowRequest): ToolAnswer = record(request)

    private fun record(request: Any): ToolAnswer {
        requests += request
        return answer
    }
}

fun FakeCdbTools.call(
    tool: String,
    argumentsJson: String = "{}",
): ToolOutcome {
    val arguments = (parseJson(argumentsJson) as JsonParseResult.Parsed).value as JsonObject
    val definition = cdbToolRegistry(this).find(tool) ?: error("No tool $tool")
    return definition.call(arguments)
}

fun invalidMessageOf(outcome: ToolOutcome): String = (outcome as ToolOutcome.InvalidArguments).message
