package com.mitsinsar.cdb.agent.logs

internal const val JUL_FRAME_SEARCH_DEPTH = 24

private const val JUL_PACKAGE_PREFIX = "java.util.logging."

internal object JulWriterCheck : LineFilter {
    private val walker = StackWalker.getInstance()

    override fun isSkipped(): Boolean =
        walker.walk { frames ->
            frames
                .limit(JUL_FRAME_SEARCH_DEPTH.toLong())
                .anyMatch { frame -> frame.className.startsWith(JUL_PACKAGE_PREFIX) }
        }
}
