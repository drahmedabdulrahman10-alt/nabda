package io.github.drahmedabdulrahman10_alt.nabda.data.ai

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalMilestone
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Timestamp
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.date
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekAssistantTest {

    @Test
    fun parseWeekPlan_validJson_parsesSummaryAndTasks() {
        val raw = """
            {
              "summary": "أسبوعك كان كويس في الأساسيات، لكن في مهمتين اتأجلوا. الأسبوع الجاي نبدأ بيهم بهدوء.",
              "tasks": [
                {"title": "اتصل بأحمد", "day": 0, "priority": "HIGH"},
                {"title": "مراجعة الفاتورة", "day": 2, "priority": "medium"},
                {"title": "ترتيب المكتب", "day": 6, "priority": "LOW"}
              ]
            }
        """.trimIndent()

        val result = WeekAssistant.parseWeekPlan(raw)
        assertTrue(result.isSuccess)
        val plan = result.getOrThrow()
        assertEquals(
            "أسبوعك كان كويس في الأساسيات، لكن في مهمتين اتأجلوا. الأسبوع الجاي نبدأ بيهم بهدوء.",
            plan.summary
        )
        assertEquals(
            listOf(
                PlannedTask("اتصل بأحمد", 0, TaskPriority.HIGH),
                PlannedTask("مراجعة الفاتورة", 2, TaskPriority.MEDIUM),
                PlannedTask("ترتيب المكتب", 6, TaskPriority.LOW)
            ),
            plan.tasks
        )
    }

    @Test
    fun parseWeekPlan_fencedJsonWithProse_stripsFencesAndParses() {
        val raw = """
            تفضل الخطة المقترحة:
            ```json
            {
              "summary": "أسبوع متوازن.",
              "tasks": [
                {"title": "قراءة فصل", "day": 1, "priority": "HIGH"}
              ]
            }
            ```
        """.trimIndent()

        val plan = WeekAssistant.parseWeekPlan(raw).getOrThrow()
        assertEquals("أسبوع متوازن.", plan.summary)
        assertEquals(listOf(PlannedTask("قراءة فصل", 1, TaskPriority.HIGH)), plan.tasks)
    }

    @Test
    fun parseWeekPlan_dropsInvalidItemsAndCapsAtTen() {
        val items = buildList {
            add("""{"title": "", "day": 0, "priority": "HIGH"}""")
            add("""{"title": "يوم خارج النطاق", "day": 7, "priority": "HIGH"}""")
            add("""{"title": "يوم سالب", "day": -1, "priority": "LOW"}""")
            add("""{"title": "يوم نصي", "day": "السبت", "priority": "MEDIUM"}""")
            add("""{"title": "يوم عشري", "day": 1.5, "priority": "MEDIUM"}""")
            add("""{"title": "بدون يوم", "priority": "MEDIUM"}""")
            add(""""not-an-object"""")
            for (i in 1..12) {
                add("""{"title": "مهمة $i", "day": ${i % 7}, "priority": "UNKNOWN"}""")
            }
        }.joinToString(",")

        val raw = """{"summary": "ملخص", "tasks": [$items]}"""
        val plan = WeekAssistant.parseWeekPlan(raw).getOrThrow()
        assertEquals(10, plan.tasks.size)
        assertEquals("مهمة 1", plan.tasks.first().title)
        assertEquals(TaskPriority.MEDIUM, plan.tasks.first().priority)
        assertEquals("مهمة 10", plan.tasks.last().title)
    }

    @Test
    fun parseWeekPlan_malformedOrEmptyJson_fails() {
        assertTrue(WeekAssistant.parseWeekPlan("not json at all").isFailure)
        assertTrue(WeekAssistant.parseWeekPlan("{broken").isFailure)
        assertTrue(WeekAssistant.parseWeekPlan("{}").isFailure)
        assertTrue(WeekAssistant.parseWeekPlan("""{"summary": "  ", "tasks": []}""").isFailure)
    }

    @Test
    fun parseGoalSteps_validAndFencedJson_parsesSteps() {
        val raw = """
            ```JSON
            {
              "steps": [
                {"title": "اختيار الكتاب وتجهيز خطة القراءة", "day_offset": 0},
                {"title": "قراءة الفصل الأول", "day_offset": 3},
                {"title": "تلخيص أهم النقاط", "day_offset": 30}
              ]
            }
            ```
        """.trimIndent()

        val steps = WeekAssistant.parseGoalSteps(raw).getOrThrow()
        assertEquals(
            listOf(
                StepPlan("اختيار الكتاب وتجهيز خطة القراءة", 0),
                StepPlan("قراءة الفصل الأول", 3),
                StepPlan("تلخيص أهم النقاط", 30)
            ),
            steps
        )
    }

    @Test
    fun parseGoalSteps_dropsInvalidItemsAndCapsAtEight() {
        val items = buildList {
            add("""{"title": "   ", "day_offset": 1}""")
            add("""{"title": "قبل اليوم", "day_offset": -1}""")
            add("""{"title": "بعد 30 يوم", "day_offset": 31}""")
            add("""{"title": "بدون إزاحة"}""")
            add("""{"title": "نص غير رقمي", "day_offset": "غدا"}""")
            for (i in 1..10) {
                add("""{"title": "خطوة $i", "day_offset": $i}""")
            }
        }.joinToString(",")

        val steps = WeekAssistant.parseGoalSteps("""{"steps": [$items]}""").getOrThrow()
        assertEquals(8, steps.size)
        assertEquals(StepPlan("خطوة 1", 1), steps.first())
        assertEquals(StepPlan("خطوة 8", 8), steps.last())
    }

    @Test
    fun parseGoalSteps_malformedOrEmptySteps_fails() {
        assertTrue(WeekAssistant.parseGoalSteps("[]").isFailure)
        assertTrue(WeekAssistant.parseGoalSteps("{bad json").isFailure)
        assertTrue(WeekAssistant.parseGoalSteps("""{"steps": []}""").isFailure)
        assertTrue(WeekAssistant.parseGoalSteps("""{"steps": [{"title": "", "day_offset": 1}]}""").isFailure)
    }

    @Test
    fun promptBuilders_includeRelevantInputs() {
        val weekPrompt = WeekAssistant.buildWeekPlanUserPrompt(
            WeekPlanInput(
                weekTasks = listOf(
                    WeekTaskSummary("إنهاء التقرير", "السبت", isDone = true),
                    WeekTaskSummary("اتصل بأحمد", "الأحد", isDone = false)
                ),
                dailyHabits = listOf(
                    DailyHabitSummary("ورد القرآن", streak = 5, missedThisWeek = 1)
                ),
                openGoals = listOf(
                    OpenGoalSummary("تعلّم لغة جديدة", listOf("حفظ 20 كلمة", "ممارسة الاستماع"))
                )
            )
        )
        assertTrue(weekPrompt.contains("إنهاء التقرير"))
        assertTrue(weekPrompt.contains("تمت"))
        assertTrue(weekPrompt.contains("اتصل بأحمد"))
        assertTrue(weekPrompt.contains("لم تنجز"))
        assertTrue(weekPrompt.contains("ورد القرآن"))
        assertTrue(weekPrompt.contains("5"))
        assertTrue(weekPrompt.contains("تعلّم لغة جديدة"))
        assertTrue(weekPrompt.contains("حفظ 20 كلمة"))

        val goalPrompt = WeekAssistant.buildGoalSplitUserPrompt(
            GoalSplitInput(
                title = "قراءة 4 كتب",
                description = "كتاب كل أسبوع",
                existingSteps = listOf("اختيار قائمة الكتب"),
                periodLabel = "نوفمبر 2026"
            )
        )
        assertTrue(goalPrompt.contains("قراءة 4 كتب"))
        assertTrue(goalPrompt.contains("كتاب كل أسبوع"))
        assertTrue(goalPrompt.contains("نوفمبر 2026"))
        assertTrue(goalPrompt.contains("اختيار قائمة الكتب"))
    }

    @Test
    fun buildWeekPlanInput_computesTasksStreaksMissedAndOpenGoals() {
        // 2026-11-28 is Saturday; 2026-12-02 is Wednesday (4 days into the week: Sat, Sun, Mon, Tue elapsed before Wed).
        val saturday = date(2026, 11, 28)
        val wednesday = date(2026, 12, 2)
        val satId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, saturday)
        val sunId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 11, 29))
        val monId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 11, 30))
        val tueId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 12, 1))

        val tasks = listOf(
            DailyTask(id = "t1", dayId = satId, title = "مهمة السبت", isCompleted = true),
            DailyTask(id = "t2", dayId = tueId, title = "مهمة الثلاثاء", isCompleted = false)
        )
        val habit = FixedTask(
            id = "h1",
            title = "المشي اليومي",
            isActive = true,
            startDate = Timestamp(saturday.time),
            weekDays = FixedTask.EVERY_DAY
        )
        // Done on Mon & Tue (streak = 2 before Wed); missed Sat & Sun (missedThisWeek = 2).
        val completions = listOf(
            FixedTaskCompletion(fixedTaskId = "h1", dayId = monId),
            FixedTaskCompletion(fixedTaskId = "h1", dayId = tueId)
        )
        val goals = listOf(
            Goal(
                id = "g1",
                title = "هدف مفتوح",
                milestones = listOf(
                    GoalMilestone("m1", "خطوة منجزة", isDone = true),
                    GoalMilestone("m2", "خطوة باقية", isDone = false)
                )
            ),
            Goal(id = "g2", title = "هدف مكتمل", isCompleted = true, progress = 100)
        )

        val input = WeekAssistant.buildWeekPlanInput(
            tasks = tasks,
            fixedTasks = listOf(habit),
            completions = completions,
            goals = goals,
            weekStart = saturday,
            today = wednesday
        )

        assertEquals(2, input.weekTasks.size)
        assertEquals(WeekTaskSummary("مهمة السبت", "السبت", true), input.weekTasks[0])
        assertEquals(WeekTaskSummary("مهمة الثلاثاء", "الثلاثاء", false), input.weekTasks[1])

        assertEquals(1, input.dailyHabits.size)
        assertEquals(DailyHabitSummary("المشي اليومي", streak = 2, missedThisWeek = 2), input.dailyHabits[0])

        assertEquals(1, input.openGoals.size)
        assertEquals(OpenGoalSummary("هدف مفتوح", listOf("خطوة باقية")), input.openGoals[0])
    }
}
