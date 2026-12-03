package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.discovery.createOwnerOnlyFile
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.io.IOException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration
import java.time.Instant
import java.util.UUID

private const val MARKS_FOLDER = "marks"
private const val MARK_FILE_EXTENSION = ".json"
private const val TEMPORARY_PREFIX = ".marks-"
private const val TEMPORARY_SUFFIX = ".tmp"
private const val TEMPORARY_GLOB = "$TEMPORARY_PREFIX*$TEMPORARY_SUFFIX"
private val staleTemporaryAge = Duration.ofMinutes(1)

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
        removeStaleTemporaries(path.parent, clock())
        replaceAtomically(path, MarkSetCodec.encode(app, marks, clock()))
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

    override fun forget(app: PortFile) {
        Files.deleteIfExists(pathOf(app))
    }

    private fun pathOf(app: PortFile): Path =
        cdbHome.toAbsolutePath().resolve(MARKS_FOLDER).resolve("${app.pid}$MARK_FILE_EXTENSION")
}

private fun replaceAtomically(
    path: Path,
    text: String,
) {
    val temporary = path.resolveSibling("$TEMPORARY_PREFIX${UUID.randomUUID()}$TEMPORARY_SUFFIX")
    createOwnerOnlyFile(temporary)
    try {
        Files.writeString(temporary, text)
        Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        Files.deleteIfExists(temporary)
    }
}

private fun removeStaleTemporaries(
    folder: Path,
    now: Instant,
) {
    val temporaries = Files.newDirectoryStream(folder, TEMPORARY_GLOB).use { paths -> paths.toList() }
    temporaries.filter { temporary -> isStale(temporary, now) }.forEach(Files::deleteIfExists)
}

private fun isStale(
    temporary: Path,
    now: Instant,
): Boolean {
    val modified =
        try {
            Files.getLastModifiedTime(temporary).toInstant()
        } catch (_: NoSuchFileException) {
            return false
        }
    return modified.plus(staleTemporaryAge).isBefore(now)
}

private fun marksOfSameProcess(
    app: PortFile,
    stored: StoredMarkFile,
): StoredMarks {
    if (stored.pid != app.pid || stored.startedAt != app.startedAt) return StoredMarks.None
    return StoredMarks.Found(stored.marks)
}
