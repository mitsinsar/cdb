package com.mitsinsar.cdb.cli.screenshot.annotate

import com.mitsinsar.cdb.cli.screenshot.pngBytesOf
import java.awt.AWTError
import java.awt.image.BufferedImage

internal fun drawnOrNoFont(draw: () -> BufferedImage): MarkDrawing {
    val canvas =
        try {
            draw()
        } catch (expectedFontFailure: Error) {
            if (!isFontSetupFailure(expectedFontFailure)) throw expectedFontFailure
            return MarkDrawing.NoFont(reasonOf(expectedFontFailure))
        }
    return MarkDrawing.Drawn(pngBytesOf(canvas))
}

// On a machine without fonts the JDK's font manager throws a bare java.lang.Error ("No fonts found"),
// and a later call fails to load its class; any other Error, such as running out of memory, goes through.
private fun isFontSetupFailure(error: Error): Boolean =
    error is AWTError || error is InternalError || error is LinkageError || error.javaClass == Error::class.java

private fun reasonOf(error: Error): String = error.message ?: error.javaClass.simpleName
