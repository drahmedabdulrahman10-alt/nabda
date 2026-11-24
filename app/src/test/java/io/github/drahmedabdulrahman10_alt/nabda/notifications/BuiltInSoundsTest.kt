package io.github.drahmedabdulrahman10_alt.nabda.notifications

import io.github.drahmedabdulrahman10_alt.nabda.notifications.BuiltInSounds.Group
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BuiltInSoundsTest {

    private val allPrayerKeys = setOf(
        "adhan_refaat",
        "adhan_abdulbasit",
        "adhan_minshawi",
        "adhan_mishary",
        "adhan_makkah"
    )
    private val allSalawatKeys = setOf("salawat_1", "salawat_2", "salawat_3")

    @Test
    fun unsetChoice_usesDefaultWhenDefaultRecordingExists() {
        assertEquals(
            "adhan_abdulbasit",
            BuiltInSounds.selectBuiltInKey(Group.PRAYER, null, allPrayerKeys)
        )
        assertEquals(
            "adhan_abdulbasit",
            BuiltInSounds.selectBuiltInKey(Group.PRAYER, "  ", allPrayerKeys)
        )
        assertEquals(
            "salawat_1",
            BuiltInSounds.selectBuiltInKey(Group.SALAWAT, null, allSalawatKeys)
        )
    }

    @Test
    fun unsetChoice_returnsNullWhenDefaultRecordingIsMissing() {
        assertNull(BuiltInSounds.selectBuiltInKey(Group.PRAYER, null, emptySet()))
        assertNull(BuiltInSounds.selectBuiltInKey(Group.PRAYER, null, setOf("adhan_refaat")))
        assertNull(BuiltInSounds.selectBuiltInKey(Group.SALAWAT, null, emptySet()))
        assertNull(BuiltInSounds.selectBuiltInKey(Group.SALAWAT, null, setOf("salawat_2")))
    }

    @Test
    fun chosenBuiltInRecording_isReturnedWhenPresent() {
        assertEquals(
            "adhan_minshawi",
            BuiltInSounds.selectBuiltInKey(Group.PRAYER, "adhan_minshawi", allPrayerKeys)
        )
        assertEquals(
            "salawat_3",
            BuiltInSounds.selectBuiltInKey(Group.SALAWAT, "salawat_3", allSalawatKeys)
        )
    }

    @Test
    fun chosenBuiltInRecording_fallsBackWhenItsFileIsMissing() {
        assertEquals(
            "adhan_abdulbasit",
            BuiltInSounds.selectBuiltInKey(
                Group.PRAYER,
                "adhan_refaat",
                setOf("adhan_abdulbasit", "adhan_makkah")
            )
        )
        assertNull(BuiltInSounds.selectBuiltInKey(Group.PRAYER, "adhan_refaat", emptySet()))
        assertNull(BuiltInSounds.selectBuiltInKey(Group.SALAWAT, "salawat_2", emptySet()))
    }

    @Test
    fun explicitNabdaToneOrCustomUri_returnsNullEvenWhenDefaultsExist() {
        assertNull(
            BuiltInSounds.selectBuiltInKey(
                Group.PRAYER,
                BuiltInSounds.NABDA_TONE_KEY,
                allPrayerKeys
            )
        )
        assertNull(
            BuiltInSounds.selectBuiltInKey(
                Group.SALAWAT,
                BuiltInSounds.NABDA_TONE_KEY,
                allSalawatKeys
            )
        )
        assertNull(
            BuiltInSounds.selectBuiltInKey(
                Group.PRAYER,
                "content://media/internal/audio/media/42",
                allPrayerKeys
            )
        )
    }
}
