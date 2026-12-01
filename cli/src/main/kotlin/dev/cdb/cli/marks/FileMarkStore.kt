package dev.cdb.cli.marks

import dev.cdb.cli.discovery.createOwnerOnlyFile
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.discovery.PortFile
import java.io.IOException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Instant

private const val MARKS_FOLDER = "marks"
private const val MARK_FILE_EXTENSION = ".json"

internal fun systemMarkStore(cdbHome: Path): MarkStore = FileMarkStore(cdbHome, Instant::now)

internal class FileMarkStore(
    private val cdbHome: Path,
    private val clock: () -> Instant,
) : MarkStore {
    override fun save(
        app: PortFile,
        marks: MarkSet,
    ) {
        val path = pathOf(app)
        Files.createDirectories(path.parent)
        createOwnerOnlyFile(path)
        Files.writeString(path, MarkSetCodec.encode(app, marks, clock()), StandardOpenOption.TRUNCATE_EXISTING)
    }

    override fun load(app: PortFile): StoredMarks {
        val path = pathOf(app)
        val text =
            try {
                Files.readString(path)
            } catch (_: NoSuchFileException) {
                return StoredMarks.None
            } catch (error: IOException) {
                return StoredMarks.Unreadable(path.toString(), error.message ?: error.javaClass.simpleName)
            }
        return when (val decoded = MarkSetCodec.decode(text)) {
            is DecodeResult.Rejected -> StoredMarks.Unreadable(path.toString(), decoded.reason)
            is DecodeResult.Decoded -> marksOfSameProcess(app, decoded.value)
        }
    }

    private fun pathOf(app: PortFile): Path =
        cdbHome.toAbsolutePath().resolve(MARKS_FOLDER).resolve("${app.pid}$MARK_FILE_EXTENSION")
}

private fun marksOfSameProcess(
    app: PortFile,
    stored: StoredMarkFile,
): StoredMarks {
    if (stored.pid != app.pid || stored.startedAt != app.startedAt) return StoredMarks.None
    return StoredMarks.Found(stored.marks)
}
