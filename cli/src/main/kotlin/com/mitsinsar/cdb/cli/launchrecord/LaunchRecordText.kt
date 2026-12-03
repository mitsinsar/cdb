package com.mitsinsar.cdb.cli.launchrecord

internal object LaunchRecordText {
    fun launchLabel(
        name: String,
        launchId: String,
    ): String = "$name ($launchId)"

    fun noAppOrLaunch(
        query: String,
        runningLabels: List<String>,
        launchLabels: List<String>,
    ): String =
        "No running app and no launch matches \"$query\"." +
            listedPart("Running", runningLabels) + listedPart("Launched before", launchLabels)

    private fun listedPart(
        heading: String,
        labels: List<String>,
    ): String {
        if (labels.isEmpty()) return ""
        return " $heading: ${labels.joinToString(", ")}."
    }
}
