package com.mitsinsar.cdb.mcp.tools.cdb

/**
 * The tools that look at elements without acting on them.
 *
 * Implementations must check how the arguments combine, as [CdbTools] says, and answer
 * [ToolAnswer.InvalidArguments] when they do not. A find with no match and an assert that does not hold
 * answer [ToolAnswer.Failed].
 */
interface CheckTools {
    fun find(request: FindRequest): ToolAnswer

    fun assert(request: AssertRequest): ToolAnswer

    /** Answers [ToolAnswer.Succeeded] with the report also when controls have no label. */
    fun accessibility(request: AccessibilityRequest): ToolAnswer
}
