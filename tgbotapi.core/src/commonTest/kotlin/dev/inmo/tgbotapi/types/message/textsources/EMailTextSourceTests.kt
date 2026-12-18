package dev.inmo.tgbotapi.types.message.textsources

import kotlin.test.Test
import kotlin.test.assertEquals

class EMailTextSourceTests {

    @Test
    fun testEMailTextSourceFormatting() {
        val source = emailTextSource("user@example.com")

        assertEquals("[user@example.com](mailto://user@example.com)", source.markdown)
        assertEquals("[user@example\\.com](mailto://user@example.com)", source.markdownV2)
        assertEquals(
            "<a href=\"mailto://user@example.com\">user@example.com</a>",
            source.html
        )
    }
}
