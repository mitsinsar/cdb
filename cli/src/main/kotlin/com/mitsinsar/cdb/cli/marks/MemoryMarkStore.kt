package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.util.concurrent.ConcurrentHashMap

internal class MemoryMarkStore : MarkStore {
    private val marksByProcess = ConcurrentHashMap<AppProcess, MarkSet>()

    override fun save(
        app: PortFile,
        marks: MarkSet,
    ) {
        marksByProcess[AppProcess(app.pid, app.startedAt)] = marks
    }

    override fun load(app: PortFile): StoredMarks =
        marksByProcess[AppProcess(app.pid, app.startedAt)]?.let { marks -> StoredMarks.Found(marks) }
            ?: StoredMarks.None

    override fun forget(app: PortFile) {
        marksByProcess.remove(AppProcess(app.pid, app.startedAt))
    }

    private data class AppProcess(
        val pid: Long,
        val startedAt: String,
    )
}
