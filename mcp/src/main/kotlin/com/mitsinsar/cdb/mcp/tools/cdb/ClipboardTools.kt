package com.mitsinsar.cdb.mcp.tools.cdb

/**
 * The tools that read and write the app's clipboard, and paste through it.
 *
 * Implementations must check how the arguments combine, as [CdbTools] says, and answer
 * [ToolAnswer.InvalidArguments] when they do not. The text of [ClipboardSetRequest] and [PasteRequest] must not
 * appear in any answer; only [clipboardGet] answers clipboard text, because that is its result.
 */
interface ClipboardTools {
    fun clipboardGet(request: ClipboardGetRequest): ToolAnswer

    fun clipboardSet(request: ClipboardSetRequest): ToolAnswer

    fun paste(request: PasteRequest): ToolAnswer
}

private val clipboardGetSchema = ToolSchema(ToolName.CLIPBOARD_GET, listOf(appProperty))

private val clipboardSetSchema =
    ToolSchema(
        ToolName.CLIPBOARD_SET,
        listOf(appProperty, nonEmptyStringProperty(ParameterName.TEXT)),
        required = listOf(ParameterName.TEXT),
    )

internal fun clipboardGetTool(tools: CdbTools): CdbTool<ClipboardGetRequest> =
    CdbTool(
        clipboardGetSchema,
        { arguments -> arguments.requestOf(ClipboardGetRequest(arguments.app())) },
        tools::clipboardGet,
    )

internal fun clipboardSetTool(tools: CdbTools): CdbTool<ClipboardSetRequest> =
    CdbTool(clipboardSetSchema, ::readClipboardSetRequest, tools::clipboardSet)

private fun readClipboardSetRequest(arguments: ToolArguments): ArgumentRead<ClipboardSetRequest> {
    val request =
        arguments.requiredNonEmptyString(ParameterName.TEXT).map { text ->
            ClipboardSetRequest(app = arguments.app(), text = text)
        }
    return arguments.checked(request)
}
