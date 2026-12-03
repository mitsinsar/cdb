package com.mitsinsar.cdb.cli.record

internal class FrameNotice(
    private val source: FrameSource,
    private val matches: (FrameRead.Frame) -> Boolean,
    private val notice: () -> Unit,
) : FrameSource {
    private var isNoticed = false

    override fun next(): FrameRead {
        val read = source.next()
        if (read is FrameRead.Frame && !isNoticed && matches(read)) {
            isNoticed = true
            notice()
        }
        return read
    }
}
