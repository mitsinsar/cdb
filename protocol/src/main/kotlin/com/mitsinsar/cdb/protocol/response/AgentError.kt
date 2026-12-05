package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.window.WindowInfo

object ErrorCode {
    const val UNAUTHORIZED = "unauthorized"
    const val UNSUPPORTED_VERSION = "unsupported_version"
    const val BAD_REQUEST = "bad_request"
    const val NOT_FOUND = "not_found"
    const val CHECK_FAILED = "check_failed"
    const val AMBIGUOUS = "ambiguous"
    const val TIMEOUT = "timeout"
    const val INTERNAL = "internal"
    const val BUSY = "busy"
    const val HOOK_FAILED = "hook_failed"
}

sealed interface AgentError {
    val code: String

    data object Unauthorized : AgentError {
        override val code: String = ErrorCode.UNAUTHORIZED
    }

    data class UnsupportedVersion(
        val supported: Int,
    ) : AgentError {
        override val code: String = ErrorCode.UNSUPPORTED_VERSION
    }

    data class BadRequest(
        val message: String,
    ) : AgentError {
        override val code: String = ErrorCode.BAD_REQUEST
    }

    data class NotFound(
        val closest: List<String>,
        val subject: MissingSubject = MissingSubject.ELEMENT,
        val reason: NotFoundReason? = null,
        val steps: Int? = null,
        val count: Int? = null,
    ) : AgentError {
        override val code: String = ErrorCode.NOT_FOUND
    }

    data class Ambiguous(
        val matches: List<UiNode>,
        val windows: List<WindowInfo> = emptyList(),
    ) : AgentError {
        override val code: String = ErrorCode.AMBIGUOUS
    }

    data class CheckFailed(
        val check: ElementCheck,
        val node: UiNode,
    ) : AgentError {
        override val code: String = ErrorCode.CHECK_FAILED
    }

    data class Timeout(
        val message: String,
        val closest: List<String> = emptyList(),
        val busy: String? = null,
        val isWaitExpired: Boolean = false,
    ) : AgentError {
        override val code: String = ErrorCode.TIMEOUT
    }

    data class Internal(
        val message: String,
    ) : AgentError {
        override val code: String = ErrorCode.INTERNAL
    }

    data class HookFailed(
        val hook: FailedHook,
        val exception: String,
    ) : AgentError {
        override val code: String = ErrorCode.HOOK_FAILED
    }

    /** The agent holds as many connections as it can and did not read the request, so sending it again is safe. */
    data object Busy : AgentError {
        override val code: String = ErrorCode.BUSY
    }
}

enum class MissingSubject { WINDOW, ELEMENT, STATE, ROUTE, LINK_HANDLER, FILE_DIALOG, MENU }

enum class NotFoundReason { END_OF_SCROLL, IN_FILE_DIALOG, STILL_SCROLLED_OUT, ONLY_SCROLLED_OUT }
