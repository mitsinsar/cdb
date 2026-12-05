package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolOutcome
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress

val describedParameters =
    listOf(
        "app",
        "window",
        "jar",
        "classpath",
        "main",
        "command",
        "bundle",
        "args",
        "gradle",
        "task",
        "gradleArgs",
        "jvmArgs",
        "env",
        "cwd",
        "name",
        "dataDir",
        "until",
        "timeoutMs",
        "keepOnFailure",
        "ownRuntime",
        "copy",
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
        "frames",
        "fps",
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
        "waitMs",
        "noScroll",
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
        "paths",
        "path",
        "x",
        "y",
        "width",
        "height",
        "locale",
        "timeZone",
        "scale",
        "threads",
        "route",
        "parameters",
        "link",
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

    override fun launch(request: LaunchRequest): ToolAnswer = remember(request)

    override fun attach(request: AttachRequest): ToolAnswer = remember(request)

    override fun kill(request: KillRequest): ToolAnswer = remember(request)

    override fun logs(request: LogsRequest): ToolAnswer = remember(request)

    override fun info(request: InfoRequest): ToolAnswer = remember(request)

    override fun quit(request: QuitRequest): ToolAnswer = remember(request)

    override fun restart(request: RestartRequest): ToolAnswer = remember(request)

    override fun dump(request: DumpRequest): ToolAnswer = remember(request)

    override fun tap(request: TapRequest): ToolAnswer = remember(request)

    override fun doubleTap(request: PointerGestureRequest): ToolAnswer = remember(request)

    override fun rightClick(request: PointerGestureRequest): ToolAnswer = remember(request)

    override fun hover(request: PointerGestureRequest): ToolAnswer = remember(request)

    override fun longPress(request: LongPressRequest): ToolAnswer = remember(request)

    override fun scroll(request: ScrollRequest): ToolAnswer = remember(request)

    override fun drag(request: DragRequest): ToolAnswer = remember(request)

    override fun type(request: TypeRequest): ToolAnswer = remember(request)

    override fun key(request: KeyRequest): ToolAnswer = remember(request)

    override fun wait(request: WaitRequest): ToolAnswer = remember(request)

    override fun find(request: FindRequest): ToolAnswer = remember(request)

    override fun assert(request: AssertRequest): ToolAnswer = remember(request)

    override fun accessibility(request: AccessibilityRequest): ToolAnswer = remember(request)

    override fun screenshot(request: ScreenshotRequest): ToolAnswer = remember(request)

    override fun record(request: RecordRequest): ToolAnswer = remember(request)

    override fun clipboardGet(request: ClipboardGetRequest): ToolAnswer = remember(request)

    override fun clipboardSet(request: ClipboardSetRequest): ToolAnswer = remember(request)

    override fun paste(request: PasteRequest): ToolAnswer = remember(request)

    override fun windows(request: WindowsRequest): ToolAnswer = remember(request)

    override fun window(request: WindowRequest): ToolAnswer = remember(request)

    override fun dialogChoose(request: DialogChooseRequest): ToolAnswer = remember(request)

    override fun dialogCancel(request: DialogCancelRequest): ToolAnswer = remember(request)

    override fun menu(request: MenuRequest): ToolAnswer = remember(request)

    override fun state(request: StateRequest): ToolAnswer = remember(request)

    override fun open(request: OpenRequest): ToolAnswer = remember(request)

    private fun remember(request: Any): ToolAnswer {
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
