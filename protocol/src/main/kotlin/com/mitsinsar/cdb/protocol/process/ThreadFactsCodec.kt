package com.mitsinsar.cdb.protocol.process

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.enumChoiceOr
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.stringList
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val LIVE_FIELD = "live"
private const val DAEMON_FIELD = "daemon"
private const val PEAK_FIELD = "peak"
private const val ID_FIELD = "id"
private const val NAME_FIELD = "name"
private const val STATE_FIELD = "state"
private const val IS_DAEMON_FIELD = "isDaemon"
private const val LOCK_FIELD = "lock"
private const val LOCK_OWNER_FIELD = "lockOwner"
private const val FRAMES_FIELD = "frames"
private const val IS_STACK_CUT_FIELD = "isStackCut"

internal fun ThreadCounts.toJsonObject(): JsonObject =
    jsonObject(LIVE_FIELD to live.toJson(), DAEMON_FIELD to daemon.toJson(), PEAK_FIELD to peak.toJson())

internal fun FieldReader.readThreadCounts(): ThreadCounts {
    val counts = ThreadCounts(live = int(LIVE_FIELD), daemon = int(DAEMON_FIELD), peak = int(PEAK_FIELD))
    rejectNegative(LIVE_FIELD, counts.live.toLong())
    rejectNegative(DAEMON_FIELD, counts.daemon.toLong())
    rejectNegative(PEAK_FIELD, counts.peak.toLong())
    return counts
}

internal fun ThreadSnapshot.toJsonObject(): JsonObject =
    jsonObject(
        ID_FIELD to id.toJson(),
        NAME_FIELD to name.toJson(),
        STATE_FIELD to state.wireName().toJson(),
        IS_DAEMON_FIELD to isDaemon.toJson(),
        LOCK_FIELD to lock?.toJson(),
        LOCK_OWNER_FIELD to lockOwner?.toJson(),
        FRAMES_FIELD to frames.map { frame -> frame.toJson() }.toJsonArray(),
        IS_STACK_CUT_FIELD to isStackCut.toJson(),
    )

internal fun FieldReader.readThreadSnapshot(): ThreadSnapshot =
    ThreadSnapshot(
        id = long(ID_FIELD),
        name = string(NAME_FIELD),
        state = enumChoiceOr(STATE_FIELD, ThreadState.UNKNOWN),
        isDaemon = boolean(IS_DAEMON_FIELD),
        lock = optionalString(LOCK_FIELD),
        lockOwner = optionalString(LOCK_OWNER_FIELD),
        frames = stringList(FRAMES_FIELD),
        isStackCut = boolean(IS_STACK_CUT_FIELD),
    )
