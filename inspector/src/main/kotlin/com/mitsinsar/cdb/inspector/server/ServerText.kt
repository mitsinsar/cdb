package com.mitsinsar.cdb.inspector.server

private const val MILLISECONDS_PER_SECOND = 1_000L

internal object ServerText {
    const val WRONG_TOKEN = "Missing or wrong inspector token. Open the address cdb inspect printed."
    const val ONLY_GET = "The inspector only answers GET."
    const val NO_TREE =
        "The app sent a picture of the window without its tree, so there is nothing to inspect. Refresh to try again."
    const val NOT_A_PICTURE = "The app sent a picture that is not base64, so it cannot be shown. Refresh to try again."

    fun liveInterval(intervalMs: Long): String {
        val seconds = intervalMs / MILLISECONDS_PER_SECOND
        if (seconds == 1L) return "second"
        return "$seconds seconds"
    }

    fun foreignHost(port: Int): String = "This inspector answers only on $LOOPBACK_HOST:$port."

    fun notFound(path: String): String = "Nothing at $path. The inspector serves its page at /."

    fun badWindow(value: String): String = "window needs a window index such as 0, not \"$value\"."

    fun missingPage(file: String): String = "its page file $file is missing from cdb's installation"

    fun internalFailure(error: Throwable): String {
        val cause = listOfNotNull(error.javaClass.name, error.message).joinToString(": ")
        return "The inspector hit an internal error ($cause). Refresh to try again."
    }
}
