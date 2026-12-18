import dev.inmo.tgbotapi.extensions.utils.formatting.hashTagMarkdownV2
import kotlin.test.Test
import kotlin.test.assertEquals

class StringFormattingTest {

    @Test
    fun hashTagMarkdownV2EscapesHashOnce() {
        assertEquals("\\#tag", "tag".hashTagMarkdownV2())
        assertEquals("\\#tag", "#tag".hashTagMarkdownV2())
        assertEquals("\\#a\\_b", "a_b".hashTagMarkdownV2())
        assertEquals("\\#a\\_b", "#a_b".hashTagMarkdownV2())
        assertEquals("\\#a\\\\\\.b", "a\\.b".hashTagMarkdownV2())
        assertEquals("\\#a\\\\\\.b", "#a\\.b".hashTagMarkdownV2())
    }
}
