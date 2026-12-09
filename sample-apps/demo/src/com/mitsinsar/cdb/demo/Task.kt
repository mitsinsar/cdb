package com.mitsinsar.cdb.demo

internal data class Task(
    val id: Int,
    val title: String,
    val isDone: Boolean = false,
)

private val STARTING_TITLES =
    listOf(
        "Book flights to Lisbon",
        "Renew passport",
        "Water the plants",
        "Call the bank",
        "Pick up dry cleaning",
        "Plan Sunday dinner",
        "Send invoice to Acme",
        "Back up photos",
        "Fix the bike light",
        "Read chapter 4",
        "Order printer ink",
        "Reply to Maya",
    )

private const val DONE_AT_START_COUNT = 2

internal val STARTING_TASKS =
    STARTING_TITLES.mapIndexed { index, title -> Task(id = index, title = title, isDone = index < DONE_AT_START_COUNT) }
