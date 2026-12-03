package com.mitsinsar.cdb.agent.wait

internal class WaitProgress {
    var baseline: ChangeSnapshot? = null
    var closest: List<String> = emptyList()
    var idleSinceNanos: Long? = null
    var busy: String? = null
}
