package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.response.isWaitableMiss

internal fun isWaitablePointMiss(point: TargetPoint): Boolean =
    point is TargetPoint.Refused && isWaitableMiss(point.error)

internal fun isWaitablePairMiss(pair: TargetPair): Boolean = pair is TargetPair.Refused && isWaitableMiss(pair.error)
