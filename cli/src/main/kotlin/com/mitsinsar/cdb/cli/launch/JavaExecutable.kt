package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

private const val JAVA_ON_PATH = "java"
private const val JAVA_HOME_VARIABLE = "JAVA_HOME"
private const val JAVA_HOME_BIN_FOLDER = "bin"
private val JAVA_FILE_NAMES = setOf(JAVA_ON_PATH, "java.exe")

internal fun defaultJava(environment: Map<String, String>): String {
    val javaHome = environment[JAVA_HOME_VARIABLE]
    if (javaHome.isNullOrEmpty()) return JAVA_ON_PATH
    return Path.of(javaHome, JAVA_HOME_BIN_FOLDER, JAVA_ON_PATH).toString()
}

internal fun isJavaExecutable(word: String): Boolean {
    val fileName = word.substringAfterLast('/').substringAfterLast('\\')
    return fileName.lowercase() in JAVA_FILE_NAMES
}
