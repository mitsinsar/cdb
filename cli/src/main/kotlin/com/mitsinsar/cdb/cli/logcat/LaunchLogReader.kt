package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import java.io.IOException
import java.nio.channels.Channels
import java.nio.file.Files
import java.nio.file.Path

private const val LINE_END = '\n'.code.toByte()

internal class LaunchLogReader(
    private val choice: LogSourceChoice.LaunchLog,
    private val isAlive: (Long) -> Boolean,
) : LogReader {
    private val classifier = LineClassifier()
    private var offset = 0L
    private var pending = ByteArray(0)
    private var nextSeq = 1L
    private var isFirstRead = true

    override fun readNew(): LogRead {
        val isGone = !choice.isRunning || choice.pid?.let(isAlive) != true
        val appended =
            try {
                readAppended()
            } catch (error: IOException) {
                return LogRead.Failed(unreadable(error))
            }
        val notes = firstReadNotes()
        if (!isGone) return LogRead.Lines(completeLines(appended), notes)
        return LogRead.Ended(completeLines(appended) + pendingLine(), notes + endNotes())
    }

    private fun readAppended(): ByteArray {
        val bytes = readFrom(choice.path, offset)
        offset += bytes.size
        return bytes
    }

    private fun completeLines(appended: ByteArray): List<LogLine> {
        val text = pending + appended
        val lastEnd = text.lastIndexOf(LINE_END)
        pending = text.copyOfRange(lastEnd + 1, text.size)
        if (lastEnd < 0) return emptyList()
        return splitLines(text.copyOfRange(0, lastEnd)).map(::classify)
    }

    private fun pendingLine(): List<LogLine> {
        if (pending.isEmpty()) return emptyList()
        val line = classify(pending)
        pending = ByteArray(0)
        return listOf(line)
    }

    private fun classify(lineBytes: ByteArray): LogLine {
        val text = String(lineBytes, Charsets.UTF_8)
        return classifier.classify(TextLine(nextSeq++, time = null, LineSource.LOG, thread = null, text = text))
    }

    private fun firstReadNotes(): List<String> {
        if (!isFirstRead) return emptyList()
        isFirstRead = false
        if (choice.isRunning) return emptyList()
        return listOf(LogcatNoteText.notRunning(choice.appName, choice.launchId, choice.path.toString()))
    }

    private fun endNotes(): List<String> {
        val pid = choice.pid
        if (!choice.isRunning || pid == null) return emptyList()
        return listOf(LogcatNoteText.exited(CliText.appLabel(choice.appName, pid)))
    }

    private fun unreadable(error: IOException): CommandFailure {
        val reason = error.message ?: error.javaClass.simpleName
        return CommandFailure(
            ExitCode.NO_APP,
            LogcatText.launchLogUnreadable(choice.path.toString(), choice.appName, reason),
        )
    }
}

private fun readFrom(
    path: Path,
    offset: Long,
): ByteArray =
    Files.newByteChannel(path).use { channel ->
        channel.position(offset)
        Channels.newInputStream(channel).readAllBytes()
    }

private fun splitLines(text: ByteArray): List<ByteArray> {
    val lines = mutableListOf<ByteArray>()
    var start = 0
    text.forEachIndexed { index, byte ->
        if (byte == LINE_END) {
            lines += text.copyOfRange(start, index)
            start = index + 1
        }
    }
    lines += text.copyOfRange(start, text.size)
    return lines
}
