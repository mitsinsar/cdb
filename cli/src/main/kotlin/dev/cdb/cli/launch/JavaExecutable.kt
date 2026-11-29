package dev.cdb.cli.launch

private val JAVA_FILE_NAMES = setOf("java", "java.exe")

internal fun isJavaExecutable(word: String): Boolean {
    val fileName = word.substringAfterLast('/').substringAfterLast('\\')
    return fileName.lowercase() in JAVA_FILE_NAMES
}
