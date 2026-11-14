package io.github.drahmedabdulrahman10_alt.nabda

import java.util.Calendar
import java.util.Date

/** A local date at midnight; [month] is 1-based. */
fun date(year: Int, month: Int, day: Int): Date = Calendar.getInstance().apply {
    clear()
    set(year, month - 1, day)
}.time
