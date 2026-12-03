package com.mitsinsar.cdb.agent.logs

import java.io.PrintStream
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.nio.charset.Charset
import java.nio.charset.IllegalCharsetNameException

internal const val STDOUT_ENCODING_PROPERTY = "sun.stdout.encoding"
internal const val STDERR_ENCODING_PROPERTY = "sun.stderr.encoding"

private const val CHARSET_METHOD = "charset"

// PrintStream.charset() exists from JDK 18. JDK 11 to 17 choose System.out's and System.err's charset from
// sun.stdout.encoding and sun.stderr.encoding, else the default charset, so the fallback does the same.
internal fun charsetOf(
    stream: PrintStream,
    encodingProperty: String?,
): Charset = streamCharset(stream) ?: charsetFromProperty(encodingProperty)

internal fun charsetFromProperty(encodingProperty: String?): Charset {
    if (encodingProperty == null || !isSupportedCharset(encodingProperty)) return Charset.defaultCharset()
    return Charset.forName(encodingProperty)
}

private fun streamCharset(stream: PrintStream): Charset? {
    val charsetMethod =
        try {
            MethodHandles
                .publicLookup()
                .findVirtual(PrintStream::class.java, CHARSET_METHOD, MethodType.methodType(Charset::class.java))
        } catch (ignoredBeforeJdk18: NoSuchMethodException) {
            return null
        } catch (ignoredInaccessible: IllegalAccessException) {
            return null
        }
    return charsetMethod.invokeWithArguments(stream) as Charset
}

private fun isSupportedCharset(name: String): Boolean =
    try {
        Charset.isSupported(name)
    } catch (ignoredIllegalName: IllegalCharsetNameException) {
        false
    }
