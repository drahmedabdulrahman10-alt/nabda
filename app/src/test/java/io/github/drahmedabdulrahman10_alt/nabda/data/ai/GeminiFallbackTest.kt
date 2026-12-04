package io.github.drahmedabdulrahman10_alt.nabda.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiFallbackTest {

    @Test
    fun fallbackStatuses_onPrimaryModel_returnTrue() {
        val retryable = listOf(429, 500, 502, 503, 504)
        for (status in retryable) {
            assertTrue(
                "Expected fallback for HTTP $status",
                AiTaskAssistantService.shouldFallback(status, AiTaskAssistantService.DEFAULT_GEMINI_MODEL)
            )
            assertTrue(
                "Expected fallback for prefixed primary model on HTTP $status",
                AiTaskAssistantService.shouldFallback(status, "  models/${AiTaskAssistantService.DEFAULT_GEMINI_MODEL}  ")
            )
        }
    }

    @Test
    fun nonRetryableStatuses_returnFalse() {
        val nonRetryable = listOf(200, 400, 401, 403, 404, 408, 501)
        for (status in nonRetryable) {
            assertFalse(
                "Expected no fallback for HTTP $status",
                AiTaskAssistantService.shouldFallback(status, AiTaskAssistantService.DEFAULT_GEMINI_MODEL)
            )
        }
    }

    @Test
    fun alreadyOnFallbackModel_returnsFalseEvenForRetryableStatuses() {
        val fallback = AiTaskAssistantService.FALLBACK_GEMINI_MODEL
        assertEquals("gemini-3.5-flash", fallback)
        val variants = listOf(
            fallback,
            "  $fallback  ",
            "models/$fallback",
            "  models/$fallback  ",
            "models/ $fallback "
        )
        for (status in listOf(429, 500, 502, 503, 504)) {
            for (model in variants) {
                assertFalse(
                    "Expected no fallback when already using '$model' on HTTP $status",
                    AiTaskAssistantService.shouldFallback(status, model)
                )
            }
        }
    }
}
