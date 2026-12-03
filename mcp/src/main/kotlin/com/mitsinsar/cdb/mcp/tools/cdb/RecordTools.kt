package com.mitsinsar.cdb.mcp.tools.cdb

interface RecordTools {
    /**
     * Starts or stops this session's one recording. `start` while a recording runs answers
     * [ToolAnswer.Failed]; `stop` also answers a recording that ended by itself (its timeout, its window or
     * app gone) with its summary.
     */
    fun record(request: RecordRequest): ToolAnswer
}
