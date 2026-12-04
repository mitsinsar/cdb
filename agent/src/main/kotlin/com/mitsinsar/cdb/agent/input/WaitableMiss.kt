package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject

private val waitableSubjects = setOf(MissingSubject.ELEMENT, MissingSubject.WINDOW)

internal fun isWaitableMiss(error: AgentError): Boolean =
    error is AgentError.NotFound && error.subject in waitableSubjects

internal fun isWaitablePointMiss(point: TargetPoint): Boolean =
    point is TargetPoint.Refused && isWaitableMiss(point.error)

internal fun isWaitablePairMiss(pair: TargetPair): Boolean = pair is TargetPair.Refused && isWaitableMiss(pair.error)

// A mark points into a past screenshot, so waiting for the screen to change cannot bring it back.
internal fun canWaitFor(target: TapTarget): Boolean = target !is TapTarget.ByMark
