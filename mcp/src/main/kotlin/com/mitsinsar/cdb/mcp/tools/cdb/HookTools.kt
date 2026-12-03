package com.mitsinsar.cdb.mcp.tools.cdb

interface HookTools {
    /**
     * Reads the state the app registers with cdb-hooks, or only [StateRequest.name]. A state whose reader failed
     * is part of a [ToolAnswer.Succeeded] report; a name that is not registered answers [ToolAnswer.Failed].
     */
    fun state(request: StateRequest): ToolAnswer

    /**
     * Opens [OpenRequest.route] or [OpenRequest.link], or lists what can be opened when neither is given. A route
     * or link handler that is missing or throws answers [ToolAnswer.Failed].
     */
    fun open(request: OpenRequest): ToolAnswer
}
