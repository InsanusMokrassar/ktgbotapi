import dev.inmo.tgbotapi.extensions.utils.formatting.emailHTML
import dev.inmo.tgbotapi.extensions.utils.formatting.emailMarkdown
import dev.inmo.tgbotapi.extensions.utils.formatting.emailMarkdownV2
import kotlin.test.Test
import kotlin.test.assertEquals

class EmailFormattingTest {

    @Test
    fun emailAddressIsRenderedAsText() {
        assertEquals("user@example.com", "user@example.com".emailMarkdown())
        assertEquals("user@example\\.com", "user@example.com".emailMarkdownV2())
        assertEquals("user@example.com", "user@example.com".emailHTML())

        assertEquals("first_last@example.com", "first_last@example.com".emailMarkdown())
        assertEquals("first\\_last@example\\.com", "first_last@example.com".emailMarkdownV2())
        assertEquals("first_last@example.com", "first_last@example.com".emailHTML())
    }
}
