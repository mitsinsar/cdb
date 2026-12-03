package com.mitsinsar.cdb.cli.launch

import java.io.InputStream
import java.io.OutputStream

internal class RunningProcess : Process() {
    override fun isAlive(): Boolean = true

    override fun getOutputStream(): OutputStream = OutputStream.nullOutputStream()

    override fun getInputStream(): InputStream = InputStream.nullInputStream()

    override fun getErrorStream(): InputStream = InputStream.nullInputStream()

    override fun waitFor(): Int = 0

    override fun exitValue(): Int = throw IllegalThreadStateException("still running")

    override fun destroy() = Unit
}
