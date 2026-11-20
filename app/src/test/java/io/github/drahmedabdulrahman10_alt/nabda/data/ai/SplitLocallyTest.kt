package io.github.drahmedabdulrahman10_alt.nabda.data.ai

import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitLocallyTest {

    private fun split(text: String) = AiTaskAssistantService.splitLocally(text)

    @Test
    fun linesBulletsAndCommas_becomeTasks() {
        val tasks = split("1. شراء خبز\n- الاتصال بالبنك، ترتيب المكتب\n• قراءة فصل")
        assertEquals(listOf("شراء خبز", "الاتصال بالبنك", "ترتيب المكتب", "قراءة فصل"), tasks.map { it.title })
    }

    @Test
    fun priorityWords_setThePriority() {
        val tasks = split("تجديد الرخصة ضروري\nتنظيف السيارة بعدين\nقراءة")
        assertEquals(listOf(TaskPriority.HIGH, TaskPriority.LOW, TaskPriority.MEDIUM), tasks.map { it.priority })
    }

    @Test
    fun theWordTask_isNotReadAsImportant() {
        val tasks = split("إنجاز مهمة التقرير\nمراجعة العقد مهم")
        assertEquals(listOf(TaskPriority.MEDIUM, TaskPriority.HIGH), tasks.map { it.priority })
    }

    @Test
    fun emptyPieces_areDropped() {
        assertEquals(0, split(" \n,،  - ").size)
    }
}
