package com.mitsinsar.cdb.demo

private const val FIRST_TASK_ID = 0

internal data class TaskList(
    val tasks: List<Task> = STARTING_TASKS,
) {
    val openCount: Int get() = tasks.count { task -> !task.isDone }

    fun add(title: String): TaskList {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return this
        return TaskList(listOf(Task(id = nextId(), title = trimmedTitle)) + tasks)
    }

    fun toggle(id: Int): TaskList =
        TaskList(tasks.map { task -> if (task.id == id) task.copy(isDone = !task.isDone) else task })

    fun filter(query: String): List<Task> = tasks.filter { task -> task.title.contains(query.trim(), ignoreCase = true) }

    private fun nextId(): Int = tasks.maxOfOrNull(Task::id)?.plus(1) ?: FIRST_TASK_ID
}
