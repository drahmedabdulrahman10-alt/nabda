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
            customSounds = mapOf("QUOTES" to "content://media/1"),
            aiProvider = "OPENROUTER",
            aiModelName = "some/model"
        )
        assertEquals(s, SettingsJson.fromJson(SettingsJson.toJson(s)))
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
