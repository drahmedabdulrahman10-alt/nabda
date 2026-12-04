package io.github.drahmedabdulrahman10_alt.nabda

import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.QuickAddParser
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickAddParserTest {

    // 2026-12-04 is a Friday.
    private val friday = LocalDate.of(2026, 12, 4)

    @Test
    fun fullExample_tomorrowClockAndPriority() {
        val result = QuickAddParser.parse("بكرة 5م اتصل بأحمد !", friday)
        assertTrue(result.understood)
        assertEquals("اتصل بأحمد", result.title)
        assertEquals(1, result.dayOffset)
        assertEquals(17 * 60, result.reminderMinute)
        assertNull(result.reminderPrayer)
        assertTrue(result.highPriority)
    }

    @Test
    fun arabicIndicDigits_gluedPmMarker() {
        val result = QuickAddParser.parse("٥م مراجعة التقرير", friday)
        assertTrue(result.understood)
        assertEquals("مراجعة التقرير", result.title)
        assertNull(result.dayOffset)
        assertEquals(17 * 60, result.reminderMinute)
        assertFalse(result.highPriority)
    }

    @Test
    fun clockWithColonAndSpacedPmMarker() {
        val result = QuickAddParser.parse("5:30 م موعد الدكتور", friday)
        assertTrue(result.understood)
        assertEquals("موعد الدكتور", result.title)
        assertEquals(17 * 60 + 30, result.reminderMinute)
    }

    @Test
    fun clockWithDotAndArabicDigits() {
        val result = QuickAddParser.parse("٩.١٥ ص اجتماع الفريق", friday)
        assertTrue(result.understood)
        assertEquals("اجتماع الفريق", result.title)
        assertEquals(9 * 60 + 15, result.reminderMinute)
    }

    @Test
    fun alSaa_morningHourWithoutMarker() {
        val result = QuickAddParser.parse("الساعة 9 تسليم المشروع", friday)
        assertTrue(result.understood)
        assertEquals("تسليم المشروع", result.title)
        assertEquals(9 * 60, result.reminderMinute)
    }

    @Test
    fun alSaa_24HourWithoutMarker() {
        val result = QuickAddParser.parse("الساعة 17 تمرين", friday)
        assertTrue(result.understood)
        assertEquals("تمرين", result.title)
        assertEquals(17 * 60, result.reminderMinute)
    }

    @Test
    fun alSaa_noonAndAfternoonHeuristicWithoutMarker() {
        val noon = QuickAddParser.parse("الساعة 12 غداء مع العائلة", friday)
        assertEquals(12 * 60, noon.reminderMinute)
        assertEquals("غداء مع العائلة", noon.title)

        val afternoon = QuickAddParser.parse("الساعه 4 اتصال بالعميل", friday)
        assertEquals(16 * 60, afternoon.reminderMinute)
        assertEquals("اتصال بالعميل", afternoon.title)
    }

    @Test
    fun twelveAm_isMidnightZero() {
        val result = QuickAddParser.parse("12ص إغلاق الحسابات", friday)
        assertTrue(result.understood)
        assertEquals("إغلاق الحسابات", result.title)
        assertEquals(0, result.reminderMinute)
    }

    @Test
    fun twelvePm_isNoon720() {
        val result = QuickAddParser.parse("12م صلاة الظهر", friday)
        assertTrue(result.understood)
        assertEquals("صلاة الظهر", result.title)
        assertEquals(12 * 60, result.reminderMinute)
    }

    @Test
    fun clockWithAllAmAndPmMarkersAndPrefixes() {
        val morning = QuickAddParser.parse("الساعة 6 صباحًا جري", friday)
        assertEquals(6 * 60, morning.reminderMinute)
        assertEquals("جري", morning.title)

        val sobh = QuickAddParser.parse("س 7:30 الصبح فطار", friday)
        assertEquals(7 * 60 + 30, sobh.reminderMinute)
        assertEquals("فطار", sobh.title)

        val night = QuickAddParser.parse("10 بالليل قراءة", friday)
        assertEquals(22 * 60, night.reminderMinute)
        assertEquals("قراءة", night.title)

        val masaa = QuickAddParser.parse("8 مساءً عشاء", friday)
        assertEquals(20 * 60, masaa.reminderMinute)
        assertEquals("عشاء", masaa.title)

        val asrClock = QuickAddParser.parse("4 العصر مذاكرة", friday)
        assertEquals(16 * 60, asrClock.reminderMinute)
        assertEquals("مذاكرة", asrClock.title)

        val maghribClock = QuickAddParser.parse("6 المغرب زيارة", friday)
        assertEquals(18 * 60, maghribClock.reminderMinute)
        assertEquals("زيارة", maghribClock.title)
    }

    @Test
    fun dayAfterTomorrow_matchesBeforeTomorrow() {
        val taa = QuickAddParser.parse("بعد بكرة السفر للإسكندرية", friday)
        assertTrue(taa.understood)
        assertEquals(2, taa.dayOffset)
        assertEquals("السفر للإسكندرية", taa.title)

        val haa = QuickAddParser.parse("السفر بعد بكره", friday)
        assertTrue(haa.understood)
        assertEquals(2, haa.dayOffset)
        assertEquals("السفر", haa.title)
    }

    @Test
    fun todayVariants_andTomorrowVariants() {
        val todayHaa = QuickAddParser.parse("النهارده شراء خضار", friday)
        assertEquals(0, todayHaa.dayOffset)
        assertEquals("شراء خضار", todayHaa.title)

        val todayTaa = QuickAddParser.parse("النهاردة تنظيف المكتب", friday)
        assertEquals(0, todayTaa.dayOffset)
        assertEquals("تنظيف المكتب", todayTaa.title)

        val ghadan = QuickAddParser.parse("غدًا تسديد الفاتورة", friday)
        assertEquals(1, ghadan.dayOffset)
        assertEquals("تسديد الفاتورة", ghadan.title)

        val bokraHaa = QuickAddParser.parse("بكره مراجعة الدروس", friday)
        assertEquals(1, bokraHaa.dayOffset)
        assertEquals("مراجعة الدروس", bokraHaa.title)
    }

    @Test
    fun alYoum_isNotTreatedAsDayWord() {
        val result = QuickAddParser.parse("مراجعة مهام اليوم", friday)
        assertFalse(result.understood)
        assertNull(result.dayOffset)
        assertEquals("مراجعة مهام اليوم", result.title)
    }

    @Test
    fun yawmAlSabt_fromSeveralWeekdaysIncludingSaturdayItself() {
        val thursday = LocalDate.of(2026, 12, 3)
        assertEquals(DayOfWeek.THURSDAY, thursday.dayOfWeek)
        val fromThursday = QuickAddParser.parse("يوم السبت زيارة العائلة", thursday)
        assertEquals(2, fromThursday.dayOffset)
        assertEquals("زيارة العائلة", fromThursday.title)

        val fromFriday = QuickAddParser.parse("يوم السبت زيارة العائلة", friday)
        assertEquals(1, fromFriday.dayOffset)

        val saturday = LocalDate.of(2026, 12, 5)
        assertEquals(DayOfWeek.SATURDAY, saturday.dayOfWeek)
        val fromSaturday = QuickAddParser.parse("يوم السبت زيارة العائلة", saturday)
        assertEquals(7, fromSaturday.dayOffset)

        val sunday = LocalDate.of(2026, 12, 6)
        assertEquals(DayOfWeek.SUNDAY, sunday.dayOfWeek)
        val fromSunday = QuickAddParser.parse("يوم السبت زيارة العائلة", sunday)
        assertEquals(6, fromSunday.dayOffset)
    }

    @Test
    fun thursdayWithoutYawm() {
        val monday = LocalDate.of(2026, 12, 7)
        assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
        val result = QuickAddParser.parse("الخميس اجتماع الإدارة", monday)
        assertTrue(result.understood)
        assertEquals(3, result.dayOffset)
        assertEquals("اجتماع الإدارة", result.title)
    }

    @Test
    fun allEgyptianAndStandardWeekdayVariants() {
        // Friday = 2026-12-04: Sat=1, Sun=2, Mon=3, Tue=4, Wed=5, Thu=6, Fri=7
        assertEquals(2, QuickAddParser.parse("الحد شغل", friday).dayOffset)
        assertEquals(2, QuickAddParser.parse("الأحد شغل", friday).dayOffset)
        assertEquals(3, QuickAddParser.parse("الاتنين شغل", friday).dayOffset)
        assertEquals(3, QuickAddParser.parse("الإثنين شغل", friday).dayOffset)
        assertEquals(4, QuickAddParser.parse("التلات شغل", friday).dayOffset)
        assertEquals(4, QuickAddParser.parse("الثلاثاء شغل", friday).dayOffset)
        assertEquals(4, QuickAddParser.parse("يوم التلات شغل", friday).dayOffset)
        assertEquals(5, QuickAddParser.parse("الأربع شغل", friday).dayOffset)
        assertEquals(5, QuickAddParser.parse("الاربعاء شغل", friday).dayOffset)
        assertEquals(7, QuickAddParser.parse("الجمعة شغل", friday).dayOffset)
        assertEquals(1, QuickAddParser.parse("يوم سبت شغل", friday).dayOffset)
    }

    @Test
    fun afterAsr_setsReminderPrayer() {
        val result = QuickAddParser.parse("بعد العصر قراءة الورد", friday)
        assertTrue(result.understood)
        assertEquals("قراءة الورد", result.title)
        assertNull(result.reminderMinute)
        assertEquals(Prayer.ASR, result.reminderPrayer)
    }

    @Test
    fun allFivePrayers_areRecognized() {
        assertEquals(Prayer.FAJR, QuickAddParser.parse("بعد الفجر أذكار", friday).reminderPrayer)
        assertEquals(Prayer.DHUHR, QuickAddParser.parse("بعد الظهر قيلولة", friday).reminderPrayer)
        assertEquals(Prayer.ASR, QuickAddParser.parse("بعد العصر رياضة", friday).reminderPrayer)
        assertEquals(Prayer.MAGHRIB, QuickAddParser.parse("بعد المغرب درس", friday).reminderPrayer)
        assertEquals(Prayer.ISHA, QuickAddParser.parse("بعد العشاء نوم", friday).reminderPrayer)
    }

    @Test
    fun clockAndPrayerTogether_clockWinsAndPrayerStaysInTitle() {
        val result = QuickAddParser.parse("بكرة 5م بعد العصر اتصل بأحمد", friday)
        assertTrue(result.understood)
        assertEquals(1, result.dayOffset)
        assertEquals(17 * 60, result.reminderMinute)
        assertNull(result.reminderPrayer)
        assertEquals("بعد العصر اتصل بأحمد", result.title)
    }

    @Test
    fun exclamationAlone_returnsUnchangedAndNotUnderstood() {
        val single = QuickAddParser.parse("!", friday)
        assertFalse(single.understood)
        assertFalse(single.highPriority)
        assertEquals("!", single.title)

        val multi = QuickAddParser.parse("!!!", friday)
        assertFalse(multi.understood)
        assertEquals("!!!", multi.title)
    }

    @Test
    fun fullwidthExclamationAndMultipleExclamations_setHighPriority() {
        val result = QuickAddParser.parse("تجديد الرخصة！！", friday)
        assertTrue(result.understood)
        assertTrue(result.highPriority)
        assertEquals("تجديد الرخصة", result.title)
    }

    @Test
    fun fiveMaham_isNotATime() {
        val result = QuickAddParser.parse("5 مهام للمراجعة", friday)
        assertFalse(result.understood)
        assertNull(result.reminderMinute)
        assertEquals("5 مهام للمراجعة", result.title)
    }

    @Test
    fun bareNumberWithoutMarkerOrAlSaa_staysInTitle() {
        val result = QuickAddParser.parse("اشتري 3 كيلو برتقال", friday)
        assertFalse(result.understood)
        assertNull(result.reminderMinute)
        assertEquals("اشتري 3 كيلو برتقال", result.title)
    }

    @Test
    fun plainTitle_isCompletelyUntouched() {
        val raw = "مراجعة: الفصل الأول - الباب الثاني"
        val result = QuickAddParser.parse(raw, friday)
        assertFalse(result.understood)
        assertEquals(raw, result.title)
        assertNull(result.dayOffset)
        assertNull(result.reminderMinute)
        assertNull(result.reminderPrayer)
        assertFalse(result.highPriority)
    }

    @Test
    fun onlyTokens_leavesEmptyTitle_returnsUnchangedAndNotUnderstood() {
        val raw = "بكرة 5م !"
        val result = QuickAddParser.parse(raw, friday)
        assertFalse(result.understood)
        assertEquals(raw, result.title)
        assertNull(result.dayOffset)
        assertNull(result.reminderMinute)
        assertFalse(result.highPriority)

        val prayerOnly = QuickAddParser.parse("يوم السبت بعد المغرب", friday)
        assertFalse(prayerOnly.understood)
        assertEquals("يوم السبت بعد المغرب", prayerOnly.title)
    }

    @Test
    fun westernAndArabicMixed_parsesCorrectlyAndPreservesTitleDigits() {
        val result = QuickAddParser.parse("بكرة ٥:30 م send 3 emails !", friday)
        assertTrue(result.understood)
        assertEquals(1, result.dayOffset)
        assertEquals(17 * 60 + 30, result.reminderMinute)
        assertTrue(result.highPriority)
        assertEquals("send 3 emails", result.title)

        val arabicDigitsInTitle = QuickAddParser.parse("بكرة اشتري ٣ كيلو تفاح 5م", friday)
        assertTrue(arabicDigitsInTitle.understood)
        assertEquals(1, arabicDigitsInTitle.dayOffset)
        assertEquals(17 * 60, arabicDigitsInTitle.reminderMinute)
        assertEquals("اشتري ٣ كيلو تفاح", arabicDigitsInTitle.title)
    }

    @Test
    fun punctuationAroundMatchedTokens_isTrimmedFromTitle() {
        val result = QuickAddParser.parse("بكرة، 5م - اتصل بأحمد:", friday)
        assertTrue(result.understood)
        assertEquals(1, result.dayOffset)
        assertEquals(17 * 60, result.reminderMinute)
        assertEquals("اتصل بأحمد", result.title)
    }

    @Test
    fun wholeWordBoundaries_preventFalseMatchesInsideLongerWords() {
        assertFalse(QuickAddParser.parse("استيقظ مبكرة", friday).understood)
        assertFalse(QuickAddParser.parse("المشي في الحديقة", friday).understood)
        assertFalse(QuickAddParser.parse("قراءة الأربعين النووية", friday).understood)
        assertFalse(QuickAddParser.parse("شراء قماش 1.5م", friday).understood)
        assertFalse(QuickAddParser.parse("حل س 5 من الكتاب", friday).understood)
    }

    @Test
    fun invalidClockValues_areIgnored() {
        assertFalse(QuickAddParser.parse("25م مراجعة", friday).understood)
        assertFalse(QuickAddParser.parse("الساعة 25 مراجعة", friday).understood)
        assertFalse(QuickAddParser.parse("5:75م مراجعة", friday).understood)
        assertFalse(QuickAddParser.parse("الساعة 9:99 مراجعة", friday).understood)
    }

    @Test
    fun alThalath_isNotTreatedAsTuesday() {
        val result = QuickAddParser.parse("الثلاث مهام الأساسية", friday)
        assertFalse(result.understood)
        assertNull(result.dayOffset)
        assertEquals("الثلاث مهام الأساسية", result.title)
    }

    @Test
    fun allParserRegexes_compileWithoutUnicodeProperties() {
        val regexes = QuickAddParser::class.java.declaredFields
            .filter { it.type == Regex::class.java }
            .map { field ->
                field.isAccessible = true
                field.name to (field.get(QuickAddParser) as Regex)
            }

        assertTrue("Expected parser regex fields", regexes.size >= 4)
        for ((name, regex) in regexes) {
            assertFalse("$name must not contain \\p{", regex.pattern.contains("\\p{"))
            assertFalse("$name must not contain \\P{", regex.pattern.contains("\\P{"))
            val flags = regex.options.fold(0) { acc, opt -> acc or opt.value }
            java.util.regex.Pattern.compile(regex.pattern, flags)
        }
    }
}
