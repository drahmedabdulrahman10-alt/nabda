package io.github.drahmedabdulrahman10_alt.nabda.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyTaskDayOrderTest {

    private fun task(id: String, priority: TaskPriority, done: Boolean = false, order: Long = 0, created: Long = 0) =
        DailyTask(id = id, priority = priority.name, isCompleted = done, order = order, createdAt = Timestamp(created))

    @Test
    fun openBeforeDone_thenImportance_thenOwnOrder() {
        val tasks = listOf(
            task("doneHigh", TaskPriority.HIGH, done = true, order = 1),
            task("low", TaskPriority.LOW, order = 1),
            task("medium2", TaskPriority.MEDIUM, order = 2),
            task("high", TaskPriority.HIGH, order = 9),
            task("medium1", TaskPriority.MEDIUM, order = 1)
        )
        assertEquals(
            listOf("high", "medium1", "medium2", "low", "doneHigh"),
            tasks.sortedWith(DailyTaskDayOrder).map { it.id }
        )
    }

    @Test
    fun withoutOrder_fallsBackToCreationTime() {
        val tasks = listOf(
            task("later", TaskPriority.MEDIUM, created = 2_000),
            task("earlier", TaskPriority.MEDIUM, created = 1_000)
        )
        assertEquals(listOf("earlier", "later"), tasks.sortedWith(DailyTaskDayOrder).map { it.id })
    }
}
