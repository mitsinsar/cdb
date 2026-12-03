package com.mitsinsar.cdb.protocol.process

data class ThreadCounts(
    val live: Int,
    val daemon: Int,
    val peak: Int,
)

data class ThreadSnapshot(
    val id: Long,
    val name: String,
    val state: ThreadState,
    val isDaemon: Boolean,
    val lock: String?,
    val lockOwner: String?,
    val frames: List<String>,
    val isStackCut: Boolean,
)

enum class ThreadState { NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED, UNKNOWN }
