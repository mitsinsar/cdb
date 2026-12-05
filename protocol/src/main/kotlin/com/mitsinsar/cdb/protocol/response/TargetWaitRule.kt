package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.request.TapTarget

private val waitableSubjects = setOf(MissingSubject.ELEMENT, MissingSubject.WINDOW)

fun isWaitableMiss(error: AgentError): Boolean =
    error is AgentError.NotFound && error.subject in waitableSubjects &&
        error.reason != NotFoundReason.STILL_SCROLLED_OUT

// A mark points into a past screenshot, so waiting for the screen to change cannot bring it back.
fun canWaitFor(target: TapTarget): Boolean = target !is TapTarget.ByMark
