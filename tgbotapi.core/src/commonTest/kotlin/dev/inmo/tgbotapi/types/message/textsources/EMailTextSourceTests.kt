package dev.inmo.tgbotapi.types.message.textsources

import kotlin.test.Test
import kotlin.test.assertEquals

class EMailTextSourceTests {

    @Test
    fun testEMailTextSourceFormatting() {
        val source = emailTextSource("user@example.com")

        assertEquals("user@example.com", source.markdown)
        assertEquals("user@example\\.com", source.markdownV2)
        assertEquals("user@example.com", source.html)
    }

    @Test
    fun testEMailTextSourceWithUnderscore() {
        val source = emailTextSource("first_last@example.com")

        assertEquals("first_last@example.com", source.markdown)
        assertEquals("first\\_last@example\\.com", source.markdownV2)
        assertEquals("first_last@example.com", source.html)
    }
}
