package io.github.drahmedabdulrahman10_alt.nabda.data.ai

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTaskDayOrder
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Calendar
import java.util.Date
import org.json.JSONObject

data class WeekTaskSummary(
    val title: String,
    val dayName: String,
    val isDone: Boolean
)

data class DailyHabitSummary(
    val title: String,
    val streak: Int,
    val missedThisWeek: Int
)

data class OpenGoalSummary(
    val title: String,
    val openSteps: List<String>
)

data class WeekPlanInput(
    val weekTasks: List<WeekTaskSummary>,
    val dailyHabits: List<DailyHabitSummary>,
    val openGoals: List<OpenGoalSummary>
)

data class PlannedTask(
    val title: String,
    /** 0 = Saturday .. 6 = Friday. */
    val dayIndex: Int,
    val priority: TaskPriority
)

data class WeekPlan(
    val summary: String,
    val tasks: List<PlannedTask>
)

data class GoalSplitInput(
    val title: String,
    val description: String?,
    val existingSteps: List<String>,
    val periodLabel: String
)

data class StepPlan(
    val title: String,
    /** Days from today (0..30). */
    val dayOffset: Int
)

/**
 * Pure prompt builders and JSON parsers for «مساعد الأسبوع» (next-week planning & goal splitting).
 */
object WeekAssistant {

    const val MAX_WEEK_TASKS = 10
    const val MAX_GOAL_STEPS = 8

    const val WEEK_PLAN_SYSTEM_PROMPT =
        "أنت «مساعد الأسبوع» داخل تطبيق «نبضة» لإدارة المهام.\n" +
            "بناءً على ملخص مهام هذا الأسبوع والمهام اليومية والأهداف المفتوحة، اكتب ملخصاً قصيراً عن الأسبوع واقترح خطة واقعية للأسبوع الجاي (بحد أقصى 10 مهام)، مع تفضيل المهام اللي ما خلصتش، والخطوات المفتوحة في الأهداف، وما فات من المهام اليومية.\n" +
            "أخرج النتيجة بصيغة JSON فقط بدون أي نص إضافي أو علامات Markdown بهذا الشكل بالضبط:\n" +
            "{\"summary\": \"جملتان أو ثلاث جمل قصيرة بالعامية المصرية عن الأسبوع\", " +
            "\"tasks\": [{\"title\": \"عنوان المهمة\", \"day\": 0, \"priority\": \"HIGH\"}]}\n" +
            "قواعد صارمة:\n" +
            "- day رقم صحيح من 0 إلى 6 حيث: 0 = السبت، 1 = الأحد، 2 = الاثنين، 3 = الثلاثاء، 4 = الأربعاء، 5 = الخميس، 6 = الجمعة.\n" +
            "- priority إحدى القيم فقط: HIGH أو MEDIUM أو LOW.\n" +
            "- الحد الأقصى لعدد المهام في tasks هو 10 مهام واقعية وعملية."

    const val GOAL_SPLIT_SYSTEM_PROMPT =
        "أنت مساعد تخطيط داخل تطبيق «نبضة» لإدارة المهام والأهداف.\n" +
            "قسّم الهدف التالي إلى 3 إلى 8 خطوات عملية محددة وموزّعة على الأيام القادمة بدون تكرار الخطوات الموجودة بالفعل.\n" +
            "أخرج النتيجة بصيغة JSON فقط بدون أي نص إضافي أو علامات Markdown بهذا الشكل بالضبط:\n" +
            "{\"steps\": [{\"title\": \"عنوان الخطوة\", \"day_offset\": 0}]}\n" +
            "قواعد صارمة:\n" +
            "- day_offset رقم صحيح من 0 إلى 30 يمثل عدد الأيام من اليوم (0 = اليوم، 1 = غداً، ...).\n" +
            "- اجعل كل خطوة واضحة وقابلة للتنفيذ في يوم واحد."

    /** Collects a week's tasks, active daily tasks (streak + missed this week), and open goals into [WeekPlanInput]. */
    fun buildWeekPlanInput(
        tasks: List<DailyTask>,
        fixedTasks: List<FixedTask>,
        completions: List<FixedTaskCompletion>,
        goals: List<Goal>,
        weekStart: Date,
        today: Date = Date(),
        userId: String = LOCAL_USER_ID
    ): WeekPlanInput {
        val saturday = ArabicCalendarUtils.getSaturdayOfWeek(weekStart)
        val todayStart = ArabicCalendarUtils.startOfDay(today)
        val dayHeaders = ArabicCalendarUtils.getWeekDayColumnHeaders()
        val tasksByDayId = tasks.groupBy { it.dayId }

        val weekTasks = buildList {
            for (offset in 0..6) {
                val dayDate = ArabicCalendarUtils.addDays(saturday, offset)
                val dayId = ArabicCalendarUtils.buildDayId(userId, dayDate)
                val dayName = dayHeaders[offset]
                tasksByDayId[dayId]
                    .orEmpty()
                    .sortedWith(DailyTaskDayOrder)
                    .forEach { task ->
                        add(
                            WeekTaskSummary(
                                title = task.title,
                                dayName = dayName,
                                isDone = task.isCompleted
                            )
                        )
                    }
            }
        }

        val doneDaysByHabit = HashMap<String, HashSet<String>>()
        for (completion in completions) {
            doneDaysByHabit.getOrPut(completion.fixedTaskId) { HashSet() }.add(completion.dayId)
        }
        val todayId = ArabicCalendarUtils.buildDayId(userId, todayStart)

        val dailyHabits = fixedTasks
            .filter { it.isActive }
            .map { habit ->
                val doneDays = doneDaysByHabit[habit.id].orEmpty()
                val streak = computeHabitStreak(habit, doneDays, todayStart, todayId, userId)
                val missed = computeHabitMissedInWeek(habit, doneDays, saturday, todayStart, userId)
                DailyHabitSummary(
                    title = habit.title,
                    streak = streak,
                    missedThisWeek = missed
                )
            }

        val openGoals = goals
            .filter { !it.effectiveIsCompleted() }
            .map { goal ->
                OpenGoalSummary(
                    title = goal.title,
                    openSteps = goal.milestones.filter { !it.isDone }.map { it.title }
                )
            }

        return WeekPlanInput(
            weekTasks = weekTasks,
            dailyHabits = dailyHabits,
            openGoals = openGoals
        )
    }

    fun buildWeekPlanUserPrompt(input: WeekPlanInput): String = buildString {
        appendLine("مهام هذا الأسبوع:")
        if (input.weekTasks.isEmpty()) {
            appendLine("- لا توجد مهام مسجلة هذا الأسبوع.")
        } else {
            input.weekTasks.forEach { task ->
                val status = if (task.isDone) "تمت" else "لم تنجز"
                appendLine("- [${task.dayName}] ${task.title} ($status)")
            }
        }

        appendLine()
        appendLine("المهام اليومية:")
        if (input.dailyHabits.isEmpty()) {
            appendLine("- لا توجد مهام يومية.")
        } else {
            input.dailyHabits.forEach { habit ->
                appendLine("- ${habit.title} (السلسلة الحالية: ${habit.streak}، فاتت هذا الأسبوع: ${habit.missedThisWeek})")
            }
        }

        appendLine()
        appendLine("الأهداف المفتوحة:")
        if (input.openGoals.isEmpty()) {
            appendLine("- لا توجد أهداف مفتوحة.")
        } else {
            input.openGoals.forEach { goal ->
                appendLine("- ${goal.title}")
                goal.openSteps.forEach { step ->
                    appendLine("  • خطوة مفتوحة: $step")
                }
            }
        }
    }.trim()

    fun buildGoalSplitUserPrompt(input: GoalSplitInput): String = buildString {
        appendLine("الهدف: ${input.title.trim()}")
        if (!input.description.isNullOrBlank()) {
            appendLine("الوصف: ${input.description.trim()}")
        }
        if (input.periodLabel.isNotBlank()) {
            appendLine("الفترة: ${input.periodLabel.trim()}")
        }
        if (input.existingSteps.isNotEmpty()) {
            appendLine("الخطوات الموجودة بالفعل:")
            input.existingSteps.forEach { step ->
                appendLine("- ${step.trim()}")
            }
        } else {
            appendLine("لا توجد خطوات مضافة لهذا الهدف بعد.")
        }
    }.trim()

    fun parseWeekPlan(raw: String): Result<WeekPlan> {
        val root = extractJsonObject(raw)
            ?: return Result.failure(IllegalArgumentException("تعذّرت قراءة خطة الأسبوع من رد المساعد."))

        val summary = root.optString("summary", "").trim()
        val tasksArray = root.optJSONArray("tasks")
        val tasks = mutableListOf<PlannedTask>()
        if (tasksArray != null) {
            for (i in 0 until tasksArray.length()) {
                if (tasks.size >= MAX_WEEK_TASKS) break
                val item = tasksArray.optJSONObject(i) ?: continue
                val title = item.optString("title", "").trim().take(300)
                val dayIndex = parseIntField(item, "day")
                if (title.isBlank() || dayIndex == null || dayIndex !in 0..6) continue
                val priority = TaskPriority.fromString(item.optString("priority", "MEDIUM").trim())
                tasks.add(PlannedTask(title = title, dayIndex = dayIndex, priority = priority))
            }
        }

        if (summary.isBlank() && tasks.isEmpty()) {
            return Result.failure(IllegalArgumentException("لم يُرجع المساعد خطة صالحة للأسبوع."))
        }
        return Result.success(WeekPlan(summary = summary, tasks = tasks))
    }

    fun parseGoalSteps(raw: String): Result<List<StepPlan>> {
        val root = extractJsonObject(raw)
            ?: return Result.failure(IllegalArgumentException("تعذّرت قراءة الخطوات المقترحة من رد المساعد."))

        val stepsArray = root.optJSONArray("steps")
            ?: return Result.failure(IllegalArgumentException("لم يقترح المساعد خطوات واضحة لهذا الهدف."))

        val steps = mutableListOf<StepPlan>()
        for (i in 0 until stepsArray.length()) {
            if (steps.size >= MAX_GOAL_STEPS) break
            val item = stepsArray.optJSONObject(i) ?: continue
            val title = item.optString("title", "").trim().take(200)
            val dayOffset = parseIntField(item, "day_offset")
            if (title.isBlank() || dayOffset == null || dayOffset !in 0..30) continue
            steps.add(StepPlan(title = title, dayOffset = dayOffset))
        }

        if (steps.isEmpty()) {
            return Result.failure(IllegalArgumentException("لم يقترح المساعد خطوات واضحة لهذا الهدف."))
        }
        return Result.success(steps)
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val cleaned = raw.replace(JSON_FENCE, "").trim()
        if (cleaned.isEmpty()) return null
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start == -1 || end == -1 || end <= start) return null
        return try {
            JSONObject(cleaned.substring(start, end + 1))
        } catch (_: Exception) {
            null
        }
    }

    private fun parseIntField(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return when (val value = obj.opt(key)) {
            is Int -> value
            is Long -> if (value in Int.MIN_VALUE..Int.MAX_VALUE) value.toInt() else null
            is Number -> {
                val d = value.toDouble()
                if (d.isFinite() && d % 1.0 == 0.0) d.toInt() else null
            }
            is String -> value.trim().toIntOrNull()
            else -> null
        }
    }

    private fun computeHabitStreak(
        habit: FixedTask,
        doneDays: Set<String>,
        todayStart: Date,
        todayId: String,
        userId: String
    ): Int {
        var streak = 0
        val cursor = Calendar.getInstance().apply {
            time = todayStart
            if (todayId !in doneDays) add(Calendar.DAY_OF_YEAR, -1)
        }
        for (step in 0 until 400) {
            if (habit.isScheduledOn(cursor.time)) {
                val dayId = ArabicCalendarUtils.buildDayId(userId, cursor.time)
                if (dayId !in doneDays) break
                streak++
            }
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun computeHabitMissedInWeek(
        habit: FixedTask,
        doneDays: Set<String>,
        saturdayStart: Date,
        todayStart: Date,
        userId: String
    ): Int {
        val startMillis = habit.startDate?.let { ArabicCalendarUtils.startOfDay(it.toDate()).time } ?: Long.MIN_VALUE
        var missed = 0
        for (offset in 0..6) {
            val dayDate = ArabicCalendarUtils.addDays(saturdayStart, offset)
            if (!dayDate.before(todayStart)) continue
            if (dayDate.time < startMillis) continue
            if (habit.isScheduledOn(dayDate)) {
                val dayId = ArabicCalendarUtils.buildDayId(userId, dayDate)
                if (dayId !in doneDays) missed++
            }
        }
        return missed
    }
}
