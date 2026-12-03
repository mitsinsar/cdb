package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class AppProcessStarterTest {
    @Test
    fun `stops the process when its input cannot be closed`() {
        val process = UnclosableInputProcess()

        assertThrows(IOException::class.java) { closeInputOrStop(process) }

        assertTrue(process.isForciblyStopped)
    }

    private class UnclosableInputProcess : Process() {
        var isForciblyStopped = false

        override fun getOutputStream(): OutputStream =
            object : OutputStream() {
                override fun write(byte: Int) = Unit

                override fun close(): Unit = throw IOException("broken pipe")
            }

        override fun getInputStream(): InputStream = InputStream.nullInputStream()

        override fun getErrorStream(): InputStream = InputStream.nullInputStream()

        override fun waitFor(): Int = 0

        override fun exitValue(): Int = 0

        override fun destroy() = Unit

        override fun destroyForcibly(): Process {
            isForciblyStopped = true
            return this
        }
    }
}
