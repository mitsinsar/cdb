package dev.cdb.cli.attach

internal sealed interface JvmChoice {
    data class Chosen(
        val pid: Long,
    ) : JvmChoice

    data class NoMatch(
        val query: String,
        val attachable: List<AttachableJvm>,
    ) : JvmChoice

    data class Several(
        val query: String,
        val matching: List<AttachableJvm>,
    ) : JvmChoice
}

internal fun chooseJvm(
    jvms: List<AttachableJvm>,
    query: String,
    ownPid: Long,
): JvmChoice {
    val pid = query.toLongOrNull()
    if (pid != null && query.all(Char::isDigit)) return JvmChoice.Chosen(pid)
    val others = jvms.filter { jvm -> jvm.pid != ownPid }.sortedBy(AttachableJvm::pid)
    val matching = others.filter { jvm -> jvm.name == query }
    return when (matching.size) {
        0 -> JvmChoice.NoMatch(query, others)
        1 -> JvmChoice.Chosen(matching.single().pid)
        else -> JvmChoice.Several(query, matching)
    }
}
