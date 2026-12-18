import dev.inmo.tgbotapi.extensions.utils.formatting.emailHTML
import dev.inmo.tgbotapi.extensions.utils.formatting.emailMarkdown
import dev.inmo.tgbotapi.extensions.utils.formatting.emailMarkdownV2
import kotlin.test.Test
import kotlin.test.assertEquals

class EmailFormattingTest {

    @Test
    fun emailLinksContainTheAddressOnly() {
        val email = "user@example.com"
        assertEquals("[user@example.com](mailto://user@example.com)", email.emailMarkdown())
        assertEquals("[user@example\\.com](mailto://user@example.com)", email.emailMarkdownV2())
        assertEquals(
            "<a href=\"mailto://user@example.com\">user@example.com</a>",
            email.emailHTML()
        )
    }
}
