package io.github.drahmedabdulrahman10_alt.nabda.util

/**
 * A number with its noun the Arabic way: [one] for 1 ("جلسة واحدة"), [two] for 2 ("جلستين"),
 * "n [few]" for 3..10 and 0 ("3 جلسات"), and "n [many]" from 11 up ("11 جلسة").
 */
fun countLabel(n: Int, one: String, two: String, few: String, many: String): String = when (n) {
    1 -> one
    2 -> two
    in 3..10, 0 -> "$n $few"
    else -> "$n $many"
}

fun sessionsLabel(n: Int) = countLabel(n, "جلسة واحدة", "جلستين", "جلسات", "جلسة")
fun minutesLabel(n: Int) = countLabel(n, "دقيقة واحدة", "دقيقتين", "دقائق", "دقيقة")
fun tasksLabel(n: Int) = countLabel(n, "مهمة واحدة", "مهمتين", "مهام", "مهمة")
fun goalsLabel(n: Int) = countLabel(n, "هدف واحد", "هدفين", "أهداف", "هدفًا")
fun timesLabel(n: Int) = countLabel(n, "مرة واحدة", "مرتين", "مرات", "مرة")
fun calendarDaysLabel(n: Int) = countLabel(n, "يوم واحد", "يومين", "أيام", "يومًا")

/** For "انقطعت ... عن": "يومًا" / "يومين" / "3 أيام" / "11 يومًا". */
fun daysLabel(n: Int) = countLabel(n, "يومًا", "يومين", "أيام", "يومًا")
