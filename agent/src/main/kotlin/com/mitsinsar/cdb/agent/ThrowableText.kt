package com.mitsinsar.cdb.agent

internal fun throwableText(error: Throwable): String {
    val className = error.javaClass.name
    val message = error.message ?: return className
    return "$className: $message"
}
