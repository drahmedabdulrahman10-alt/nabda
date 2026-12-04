package io.github.drahmedabdulrahman10_alt.nabda.notifications

import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SalawatPlayerServiceTest {

    @Test
    fun shouldUsePlayer_requiresAllThreeFlagsEnabled() {
        assertTrue(
            SalawatPlayerService.shouldUsePlayer(
                UserSettings(
                    salawatEnabled = true,
                    loudSalawat = true,
                    salawatAudibleOnSilent = true
                )
            )
        )
        assertFalse(
            SalawatPlayerService.shouldUsePlayer(
                UserSettings(
                    salawatEnabled = false,
                    loudSalawat = true,
                    salawatAudibleOnSilent = true
                )
            )
        )
        assertFalse(
            SalawatPlayerService.shouldUsePlayer(
                UserSettings(
                    salawatEnabled = true,
                    loudSalawat = false,
                    salawatAudibleOnSilent = true
                )
            )
        )
        assertFalse(
            SalawatPlayerService.shouldUsePlayer(
                UserSettings(
                    salawatEnabled = true,
                    loudSalawat = true,
                    salawatAudibleOnSilent = false
                )
            )
        )
    }
}
