package dev.cdb.cli.record

internal class FirstFrameNotice(
    private val source: FrameSource,
    private val notice: () -> Unit,
) : FrameSource {
    private var isNoticed = false

    override fun next(): FrameRead {
        val read = source.next()
        if (read is FrameRead.Frame && !isNoticed) {
            isNoticed = true
            notice()
        }
        return read
    }
}
