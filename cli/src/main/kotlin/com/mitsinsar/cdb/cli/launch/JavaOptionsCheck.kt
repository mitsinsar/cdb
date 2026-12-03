package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.JVM_ARG_FLAG

private const val NAME_FLAG = "--name"
private const val DATA_DIR_FLAG = "--data-dir"
private const val CDB_HOME_LABEL = "The cdb home"

internal fun javaOptionsProblem(spec: LaunchSpec): String? {
    if (!usesEnvInjection(spec)) return null
    val options = spec.options
    val carried =
        listOfNotNull(
            options.name?.let { name -> NAME_FLAG to name },
            options.dataDir?.let { dataDir -> DATA_DIR_FLAG to dataDir.toString() },
            CDB_HOME_LABEL to options.cdbHome.toString(),
        ) + options.jvmArgs.map { jvmArg -> JVM_ARG_FLAG to jvmArg }
    val (label, value) = carried.firstOrNull { (_, value) -> DOUBLE_QUOTE in value } ?: return null
    return LaunchText.quoteInJavaOptions(label, value)
}
