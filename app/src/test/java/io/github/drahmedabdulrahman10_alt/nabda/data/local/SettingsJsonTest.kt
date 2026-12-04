package io.github.drahmedabdulrahman10_alt.nabda.data.local

import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsJsonTest {

    private val defaults = UserSettings(id = "local", userId = "local")

    @Test
    fun roundTrip_keepsEverySetting() {
        val s = defaults.copy(
            themeMode = "DARK",
            colorTheme = "NORD",
            quoteNotificationsEnabled = false,
            useRandomTimeForQuotes = true,
            quoteNotificationHour = 6,
            quoteNotificationMinute = 45,
            quoteRandomStartHour = 5,
            quoteRandomEndHour = 10,
            contactNotificationsEnabled = false,
            useRandomTimeForContacts = true,
            rotateContactsDaily = true,
            foldDoneTasks = true,
            prayerDayLayout = true,
            hapticFeedback = false,
            weeklySummaryEnabled = false,
            autoCarryUnfinished = true,
            contactNotificationHour = 21,
            contactNotificationMinute = 15,
            contactRandomStartHour = 18,
            contactRandomEndHour = 22,
            habitAlertsEnabled = false,
            habitAlertHour = 22,
            habitAlertMinute = 10,
            habitMissedDays = 4,
            loudFocus = false,
            loudTasks = false,
            loudQuotes = true,
            loudContacts = true,
            loudHabits = true,
            soundMode = "SYSTEM",
            customSounds = mapOf(
                "QUOTES" to "content://media/1",
                "PRAYER" to "adhan_refaat",
                "SALAWAT" to "salawat_2"
            ),
            aiProvider = "OPENROUTER",
            aiModelName = "some/model",
            weekAssistantEnabled = false,
            whatsAppMessage = "سلام يا {الاسم}",
            prayerLat = 30.0444,
            prayerLon = 31.2357,
            prayerPlaceName = "القاهرة",
            prayerMethod = "MAKKAH",
            asrMadhab = "HANAFI",
            prayerRemindersEnabled = true,
            prayerEnabledMask = 0b10101,
            prayerLeadMinutes = 10,
            loudPrayer = false,
            fajrAdhanEnabled = false,
            prayerStatusNotification = false,
            salawatEnabled = true,
            salawatIntervalMinutes = 45,
            salawatStartMinute = 9 * 60,
            salawatEndMinute = 21 * 60,
            loudSalawat = false,
            salawatAudibleOnSilent = false,
            morningAzkarEnabled = true,
            eveningAzkarEnabled = true,
            morningAzkarAfterFajrMinutes = 25,
            eveningAzkarAfterAsrMinutes = 15,
            azkarAsDailyTasks = true,
            morningAzkarTaskId = "ft_morning",
            eveningAzkarTaskId = "ft_evening"
        )
        assertEquals(s, SettingsJson.fromJson(SettingsJson.toJson(s)))
    }

    @Test
    fun oldSettingsJsonWithoutNewFields_loadsWithDefaults() {
        val legacyJson = """
            {
              "themeMode": "DARK",
              "colorTheme": "NABDA",
              "quoteNotificationsEnabled": true,
              "contactNotificationHour": 19,
              "habitMissedDays": 3,
              "loudFocus": true,
              "soundMode": "NABDA",
              "aiProvider": "GEMINI",
              "aiModelName": "gemini-3.8-flash"
            }
        """.trimIndent()
        val loaded = SettingsJson.fromJson(legacyJson)
        assertEquals("DARK", loaded.themeMode)
        assertEquals(3, loaded.habitMissedDays)
        assertEquals(false, loaded.autoCarryUnfinished)
        assertEquals(false, loaded.prayerDayLayout)
        assertEquals(true, loaded.hapticFeedback)
        assertEquals(true, loaded.weeklySummaryEnabled)
        assertEquals(true, loaded.weekAssistantEnabled)
        assertEquals(defaults.whatsAppMessage, loaded.whatsAppMessage)
        assertEquals(null, loaded.prayerLat)
        assertEquals(null, loaded.prayerLon)
        assertEquals("", loaded.prayerPlaceName)
        assertEquals("EGYPT", loaded.prayerMethod)
        assertEquals("SHAFII", loaded.asrMadhab)
        assertEquals(false, loaded.prayerRemindersEnabled)
        assertEquals(31, loaded.prayerEnabledMask)
        assertEquals(0, loaded.prayerLeadMinutes)
        assertEquals(true, loaded.loudPrayer)
        assertEquals(true, loaded.fajrAdhanEnabled)
        assertEquals(true, loaded.prayerStatusNotification)
        assertEquals(false, loaded.salawatEnabled)
        assertEquals(30, loaded.salawatIntervalMinutes)
        assertEquals(8 * 60, loaded.salawatStartMinute)
        assertEquals(22 * 60, loaded.salawatEndMinute)
        assertEquals(true, loaded.loudSalawat)
        assertEquals(true, loaded.salawatAudibleOnSilent)
        assertEquals(false, loaded.morningAzkarEnabled)
        assertEquals(false, loaded.eveningAzkarEnabled)
        assertEquals(20, loaded.morningAzkarAfterFajrMinutes)
        assertEquals(20, loaded.eveningAzkarAfterAsrMinutes)
        assertEquals(false, loaded.azkarAsDailyTasks)
        assertEquals("", loaded.morningAzkarTaskId)
        assertEquals("", loaded.eveningAzkarTaskId)
    }

    @Test
    fun missingFields_takeTheDefaults() {
        assertEquals(defaults, SettingsJson.fromJson("{}"))
        assertEquals(defaults.copy(themeMode = "LIGHT"), SettingsJson.fromJson("{\"themeMode\":\"LIGHT\"}"))
    }

    @Test
    fun emptyModel_takesTheProvidersDefault() {
        val openRouter = SettingsJson.fromJson(SettingsJson.toJson(defaults.copy(aiProvider = "OPENROUTER", aiModelName = " ")))
        assertEquals("google/gemini-3.8-flash", openRouter.aiModelName)
        val gemini = SettingsJson.fromJson(SettingsJson.toJson(defaults.copy(aiProvider = "GEMINI", aiModelName = "")))
        assertEquals("gemini-3.8-flash", gemini.aiModelName)
    }

    @Test
    fun retiredModel_movesToTheCurrentDefault() {
        assertEquals("gemini-3.8-flash", SettingsJson.fromJson("{\"aiModelName\":\"gemini-2.5-flash\"}").aiModelName)
        assertEquals(
            "google/gemini-3.8-flash",
            SettingsJson.fromJson("{\"aiProvider\":\"OPENROUTER\",\"aiModelName\":\"google/gemini-2.5-flash\"}").aiModelName
        )
        // A model the user chose stays as it is.
        assertEquals("gemini-4-hydrogen", SettingsJson.fromJson("{\"aiModelName\":\"gemini-4-hydrogen\"}").aiModelName)
    }

    @Test
    fun brokenJson_givesTheDefaults() {
        assertEquals(defaults, SettingsJson.fromJson("{not json"))
    }

    @Test
    fun outOfRangeValues_areClamped() {
        val s = UserSettings(quoteNotificationHour = 40, quoteNotificationMinute = -3, habitMissedDays = 99)
        val back = SettingsJson.fromJson(SettingsJson.toJson(s))
        assertEquals(23, back.quoteNotificationHour)
        assertEquals(0, back.quoteNotificationMinute)
        assertEquals(30, back.habitMissedDays)
        assertEquals(1, SettingsJson.fromJson("{\"habitMissedDays\":0}").habitMissedDays)
    }
}
