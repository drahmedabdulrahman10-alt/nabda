package io.github.drahmedabdulrahman10_alt.nabda.util

import java.time.DayOfWeek
import java.time.LocalDate

data class ParsedQuickAdd(
    val title: String,
    val dayOffset: Int?,
    val reminderMinute: Int?,
    val reminderPrayer: Prayer?,
    val highPriority: Boolean
) {
    val understood: Boolean
        get() = dayOffset != null || reminderMinute != null || reminderPrayer != null || highPriority
}

object QuickAddParser {

    private const val WORD_CHAR =
        "[\\u0620-\\u065F\\u0660-\\u0669\\u066E-\\u06D3\\u06F0-\\u06F9\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFFA-Za-z0-9_]"
    private const val WORD_START = "(?<!$WORD_CHAR)"
    private const val WORD_END = "(?!$WORD_CHAR)"

    private val DAY_REGEX = Regex(
        "$WORD_START(" +
            "بعد\\s+بكر[ةه]" +
            "|النهارد[ةه]" +
            "|بكر[ةه]" +
            "|غد(?:ًا|اً|ا)" +
            "|(?:يوم\\s+)?(?:السبت|الأحد|الاحد|الحد|الإثنين|الاثنين|الاتنين|الثلاثاء|التلات|الأربعاء|الاربعاء|الأربع|الاربع|الخميس|الجمعة|الجمعه)" +
            "|يوم\\s+(?:سبت|أحد|احد|حد|إثنين|اثنين|اتنين|ثلاثاء|تلات|أربعاء|اربعاء|أربع|اربع|خميس|جمعة|جمعه)" +
            ")$WORD_END"
    )

    private val CLOCK_REGEX = Regex(
        "$WORD_START(?<![0-9][.:])" +
            "(?:" +
            "(?:(?:الساع[ةه]|س)\\s*)?([0-9]{1,2})(?:[:.]([0-9]{2}))?\\s*" +
            "(صباح(?:ًا|اً|ا)|الصبح|ص|مساءً?|بالليل|العصر|المغرب|م)$WORD_END" +
            "|" +
            "الساع[ةه]\\s+([0-9]{1,2})(?:[:.]([0-9]{2}))?(?!$WORD_CHAR|[.:][0-9])" +
            ")"
    )

    private val PRAYER_REGEX = Regex(
        "${WORD_START}بعد\\s+(الفجر|الظهر|العصر|المغرب|العشاء)$WORD_END"
    )

    private val WHITESPACE_REGEX = Regex("\\s+")

    private val TRIM_CHARS = charArrayOf(' ', '\t', '\n', '\r', '،', ',', '-', '—', '–', ':', '：')

    fun parse(input: String, today: LocalDate): ParsedQuickAdd {
        if (input.isBlank()) {
            return unchanged(input)
        }

        val normalized = normalizeForMatching(input)
        val removals = mutableListOf<IntRange>()

        val dayMatch = DAY_REGEX.find(normalized)
        val dayOffset = dayMatch?.let { match ->
            removals += match.range
            resolveDayOffset(match.groupValues[1], today)
        }

        val clockResult = findClock(normalized)
        val reminderMinute = clockResult?.first
        if (clockResult != null) {
            removals += clockResult.second
        }

        // If both a clock and a prayer appear, the clock wins and the prayer phrase stays in the title.
        val reminderPrayer = if (reminderMinute == null) {
            PRAYER_REGEX.find(normalized)?.let { match ->
                removals += match.range
                resolvePrayer(match.groupValues[1])
            }
        } else {
            null
        }

        var highPriority = false
        for (i in normalized.indices) {
            if (normalized[i] == '!') {
                highPriority = true
                removals += i..i
            }
        }

        if (dayOffset == null && reminderMinute == null && reminderPrayer == null && !highPriority) {
            return unchanged(input)
        }

        val cleanedTitle = removeSpansAndClean(input, removals)
        if (cleanedTitle.isEmpty()) {
            return unchanged(input)
        }

        return ParsedQuickAdd(
            title = cleanedTitle,
            dayOffset = dayOffset,
            reminderMinute = reminderMinute,
            reminderPrayer = reminderPrayer,
            highPriority = highPriority
        )
    }

    private fun unchanged(input: String) = ParsedQuickAdd(
        title = input,
        dayOffset = null,
        reminderMinute = null,
        reminderPrayer = null,
        highPriority = false
    )

    private fun normalizeForMatching(input: String): String {
        val out = CharArray(input.length)
        for (i in input.indices) {
            out[i] = when (val ch = input[i]) {
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                '：' -> ':'
                '،' -> ','
                '٫' -> '.'
                '！' -> '!'
                else -> ch
            }
        }
        return String(out)
    }

    private fun resolveDayOffset(token: String, today: LocalDate): Int {
        val compact = token.replace(WHITESPACE_REGEX, " ").trim()
        return when {
            compact.startsWith("بعد ") -> 2
            compact == "النهارده" || compact == "النهاردة" -> 0
            compact == "بكرة" || compact == "بكره" || compact.startsWith("غد") -> 1
            else -> {
                val word = compact.removePrefix("يوم ").trim()
                val target = when (word) {
                    "السبت", "سبت" -> DayOfWeek.SATURDAY
                    "الحد", "الأحد", "الاحد", "حد", "أحد", "احد" -> DayOfWeek.SUNDAY
                    "الاتنين", "الإثنين", "الاثنين", "اتنين", "إثنين", "اثنين" -> DayOfWeek.MONDAY
                    "التلات", "الثلاثاء", "تلات", "ثلاثاء" -> DayOfWeek.TUESDAY
                    "الأربع", "الاربع", "الأربعاء", "الاربعاء", "أربع", "اربع", "أربعاء", "اربعاء" -> DayOfWeek.WEDNESDAY
                    "الخميس", "خميس" -> DayOfWeek.THURSDAY
                    "الجمعة", "الجمعه", "جمعة", "جمعه" -> DayOfWeek.FRIDAY
                    else -> return 0
                }
                val diff = (target.value - today.dayOfWeek.value + 7) % 7
                if (diff == 0) 7 else diff
            }
        }
    }

    private fun findClock(normalized: String): Pair<Int, IntRange>? {
        for (match in CLOCK_REGEX.findAll(normalized)) {
            val markedHourStr = match.groupValues[1]
            if (markedHourStr.isNotEmpty()) {
                val hour = markedHourStr.toIntOrNull() ?: continue
                val minute = match.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: continue
                if (hour !in 1..12 || minute !in 0..59) continue
                val marker = match.groupValues[3]
                val isAm = marker == "ص" || marker == "الصبح" || marker.startsWith("صباح")
                val hour24 = if (isAm) {
                    if (hour == 12) 0 else hour
                } else {
                    if (hour == 12) 12 else hour + 12
                }
                return (hour24 * 60 + minute) to match.range
            } else {
                val hour = match.groupValues[4].toIntOrNull() ?: continue
                val minute = match.groupValues[5].ifEmpty { "0" }.toIntOrNull() ?: continue
                if (hour !in 0..23 || minute !in 0..59) continue
                val hour24 = when (hour) {
                    in 1..6 -> hour + 12
                    else -> hour
                }
                return (hour24 * 60 + minute) to match.range
            }
        }
        return null
    }

    private fun resolvePrayer(name: String): Prayer? = when (name) {
        "الفجر" -> Prayer.FAJR
        "الظهر" -> Prayer.DHUHR
        "العصر" -> Prayer.ASR
        "المغرب" -> Prayer.MAGHRIB
        "العشاء" -> Prayer.ISHA
        else -> null
    }

    private fun removeSpansAndClean(input: String, removals: List<IntRange>): String {
        val masked = CharArray(input.length) { input[it] }
        for (range in removals) {
            for (i in range) {
                masked[i] = ' '
            }
        }
        return String(masked)
            .replace(WHITESPACE_REGEX, " ")
            .trim { it in TRIM_CHARS }
    }
}
