package dev.cdb.cli

internal object MissText {
    fun noWindowTitled(
        title: String,
        appName: String,
        closest: List<String>,
    ): String = "No window \"$title\" in $appName.${closestSuffix(closest)}"

    fun noWindowAtIndex(
        index: Int,
        appName: String,
        closest: List<String>,
    ): String = "No window with index $index in $appName.${closestSuffix(closest)}"

    fun noWindowShowing(appName: String): String = "No window of $appName is showing."

    fun noElementMatches(
        appName: String,
        closest: List<String>,
    ): String = "No element matches in $appName.${closestSuffix(closest)}"

    fun severalElementsMatch(
        appName: String,
        count: Int,
    ): String = "$count elements match in $appName; narrow the selector or pass an index."
}

private fun closestSuffix(closest: List<String>): String {
    if (closest.isEmpty()) return ""
    return " Closest: ${closest.joinToString(", ") { text -> "\"$text\"" }}"
}
