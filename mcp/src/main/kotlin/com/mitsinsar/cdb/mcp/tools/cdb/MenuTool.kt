package com.mitsinsar.cdb.mcp.tools.cdb

private val menuSchema =
    ToolSchema(ToolName.MENU, listOf(appProperty, windowProperty, stringArrayProperty(ParameterName.PATH)))

/**
 * The tool that lists the app's menu bar, or chooses one of its items.
 *
 * The server checks that [MenuRequest.path] holds no empty name. An empty path lists the menus. A missing menu bar,
 * menu or item, a disabled item and a path that ends on a menu answer [ToolAnswer.Failed].
 */
interface MenuTools {
    fun menu(request: MenuRequest): ToolAnswer
}

internal fun menuTool(tools: CdbTools): CdbTool<MenuRequest> = CdbTool(menuSchema, ::readMenuRequest, tools::menu)

private fun readMenuRequest(arguments: ToolArguments): ArgumentRead<MenuRequest> {
    val app = arguments.app()
    val window = arguments.window()
    val path = arguments.stringList(ParameterName.PATH).orEmpty()
    val request =
        ArgumentRead.Read(MenuRequest(app, window, path)).refusedWhen(emptyNameProblem()) { read ->
            read.path.any(String::isEmpty)
        }
    return arguments.checked(request)
}

private fun emptyNameProblem(): String = "${quoted(ParameterName.PATH)} must not hold an empty name."
