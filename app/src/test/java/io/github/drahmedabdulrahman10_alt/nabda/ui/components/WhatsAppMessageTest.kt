package io.github.drahmedabdulrahman10_alt.nabda.ui.components

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DEFAULT_WHATSAPP_MESSAGE
import org.junit.Assert.assertEquals
import org.junit.Test

class WhatsAppMessageTest {

    @Test
    fun defaultTemplate_replacesNamePlaceholder() {
        assertEquals(
            "السلام عليكم ورحمة الله وبركاته أحمد، كيف حالك؟ أحببت الاطمئنان عليك",
            fillWhatsAppMessage(DEFAULT_WHATSAPP_MESSAGE, "أحمد")
        )
    }

    @Test
    fun customTemplate_replacesAllOccurrencesAndTrimsName() {
        assertEquals(
            "أهلاً يا أمي، طمنيني عليك يا أمي",
            fillWhatsAppMessage("أهلاً يا {الاسم}، طمنيني عليك يا {الاسم}", "  أمي  ")
        )
    }

    @Test
    fun blankTemplate_fallsBackToDefault() {
        assertEquals(
            "السلام عليكم ورحمة الله وبركاته خالد، كيف حالك؟ أحببت الاطمئنان عليك",
            fillWhatsAppMessage("   ", "خالد")
        )
        assertEquals(
            "السلام عليكم ورحمة الله وبركاته خالد، كيف حالك؟ أحببت الاطمئنان عليك",
            fillWhatsAppMessage("", "خالد")
        )
    }

    @Test
    fun customTemplateWithoutPlaceholder_staysUnchanged() {
        assertEquals(
            "السلام عليكم، كيف الحال؟",
            fillWhatsAppMessage("السلام عليكم، كيف الحال؟", "أحمد")
        )
    }
}
