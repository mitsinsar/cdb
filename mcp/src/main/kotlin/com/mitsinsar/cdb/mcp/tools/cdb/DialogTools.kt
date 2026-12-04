package com.mitsinsar.cdb.mcp.tools.cdb

import java.io.File

private val dialogChooseSchema =
    ToolSchema(
        ToolName.DIALOG_CHOOSE,
        listOf(appProperty, windowProperty, nonEmptyStringArrayProperty(ParameterName.PATHS)),
        required = listOf(ParameterName.PATHS),
    )

private val dialogCancelSchema = ToolSchema(ToolName.DIALOG_CANCEL, listOf(appProperty, windowProperty))

/**
 * The tools that answer the native file dialog an app has open.
 *
 * The server checks that [DialogChooseRequest.paths] is not empty and that every path is absolute. Both answer
 * [ToolAnswer.Failed] when the app has no file dialog open.
 */
interface DialogTools {
    fun dialogChoose(request: DialogChooseRequest): ToolAnswer

    fun dialogCancel(request: DialogCancelRequest): ToolAnswer
}

internal fun dialogChooseTool(tools: CdbTools): CdbTool<DialogChooseRequest> =
    CdbTool(dialogChooseSchema, ::readDialogChooseRequest, tools::dialogChoose)

internal fun dialogCancelTool(tools: CdbTools): CdbTool<DialogCancelRequest> =
    CdbTool(
        dialogCancelSchema,
        { arguments -> arguments.requestOf(DialogCancelRequest(arguments.app(), arguments.window())) },
        tools::dialogCancel,
    )

private fun readDialogChooseRequest(arguments: ToolArguments): ArgumentRead<DialogChooseRequest> {
    val app = arguments.app()
    val window = arguments.window()
    val paths = arguments.requiredStringList(ParameterName.PATHS).flatMap(::absolutePathsOnly)
    return arguments.checked(paths.map { absolute -> DialogChooseRequest(app, window, absolute) })
}

private fun absolutePathsOnly(paths: List<String>): ArgumentRead<List<String>> {
    if (paths.isEmpty()) return ArgumentRead.Invalid(ArgumentText.empty(ParameterName.PATHS))
    val relative = paths.firstOrNull { path -> !File(path).isAbsolute } ?: return ArgumentRead.Read(paths)
    return ArgumentRead.Invalid(relativePathProblem(relative))
}

private fun relativePathProblem(relative: String): String =
    "${quoted(ParameterName.PATHS)} must hold absolute paths; got $relative"
