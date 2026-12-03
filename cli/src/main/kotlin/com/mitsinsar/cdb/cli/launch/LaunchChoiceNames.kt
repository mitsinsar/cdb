package com.mitsinsar.cdb.cli.launch

internal val INJECT_NAMES: Map<String, Inject> = mapOf("javaagent" to Inject.JAVAAGENT, "env" to Inject.ENV)

internal val UNTIL_NAMES: Map<String, Until> = mapOf("agent" to Until.AGENT, "window" to Until.WINDOW)

internal fun <T> Map<String, T>.nameOf(choice: T): String = entries.first { entry -> entry.value == choice }.key
