package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.ToolRegistry

/**
 * Builds the registry of the cdb tools.
 *
 * Fails with [IllegalStateException] when [CdbTools.describe] leaves out a parameter's description.
 */
fun cdbToolRegistry(tools: CdbTools): ToolRegistry =
    ToolRegistry(
        listOf(
            devicesTool(tools).toDefinition(tools),
            infoTool(tools).toDefinition(tools),
            launchTool(tools).toDefinition(tools),
            attachTool(tools).toDefinition(tools),
            killTool(tools).toDefinition(tools),
            logsTool(tools).toDefinition(tools),
            quitTool(tools).toDefinition(tools),
            restartTool(tools).toDefinition(tools),
            dumpTool(tools).toDefinition(tools),
            tapTool(tools).toDefinition(tools),
            doubleTapTool(tools).toDefinition(tools),
            rightClickTool(tools).toDefinition(tools),
            hoverTool(tools).toDefinition(tools),
            longPressTool(tools).toDefinition(tools),
            scrollTool(tools).toDefinition(tools),
            dragTool(tools).toDefinition(tools),
            typeTool(tools).toDefinition(tools),
            keyTool(tools).toDefinition(tools),
            waitTool(tools).toDefinition(tools),
            findTool(tools).toDefinition(tools),
            assertTool(tools).toDefinition(tools),
            accessibilityTool(tools).toDefinition(tools),
            stateTool(tools).toDefinition(tools),
            openTool(tools).toDefinition(tools),
            screenshotTool(tools).toDefinition(tools),
            recordTool(tools).toDefinition(tools),
            clipboardGetTool(tools).toDefinition(tools),
            clipboardSetTool(tools).toDefinition(tools),
            pasteTool(tools).toDefinition(tools),
            windowsTool(tools).toDefinition(tools),
            windowTool(tools).toDefinition(tools),
            dialogChooseTool(tools).toDefinition(tools),
            dialogCancelTool(tools).toDefinition(tools),
            menuTool(tools).toDefinition(tools),
        ),
    )
