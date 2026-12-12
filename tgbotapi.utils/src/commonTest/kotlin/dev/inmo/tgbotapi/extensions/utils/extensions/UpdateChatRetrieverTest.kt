package dev.inmo.tgbotapi.extensions.utils.extensions

import dev.inmo.tgbotapi.types.InlineMessageId
import dev.inmo.tgbotapi.types.UpdateId
import dev.inmo.tgbotapi.types.chat.CommonUser
import dev.inmo.tgbotapi.types.chat.PrivateChatImpl
import dev.inmo.tgbotapi.types.toChatId
import dev.inmo.tgbotapi.types.update.CommonChatMemberUpdatedUpdate
import dev.inmo.tgbotapi.types.update.SharedWidgetQueryUpdate
import dev.inmo.tgbotapi.types.update.WidgetQueryUpdate
import dev.inmo.tgbotapi.types.widgets.SharedWidgetQuery
import dev.inmo.tgbotapi.types.widgets.WidgetId
import dev.inmo.tgbotapi.types.widgets.WidgetQuery
import dev.inmo.tgbotapi.types.widgets.WidgetQueryId
import dev.inmo.tgbotapi.types.widgets.WidgetQueryType
import dev.inmo.tgbotapi.utils.PreviewFeature
import dev.inmo.tgbotapi.utils.RiskFeature
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdateChatRetrieverTest {
    @Test
    @OptIn(PreviewFeature::class, RiskFeature::class)
    fun widgetQueryConvertersCustomizeChatResolution() {
        val user = CommonUser(1L.toChatId(), "Widget user")
        val chat = PrivateChatImpl(2L.toChatId())
        val widgetQuery = WidgetQuery(WidgetQueryId("query"), user, WidgetQueryType.Data(), "data", "instance", chat)
        val direct = WidgetQueryUpdate(UpdateId(1), widgetQuery)
        val inline = WidgetQueryUpdate(UpdateId(2), widgetQuery.copy(chat = null, inlineMessageId = InlineMessageId("inline")))
        val shared = SharedWidgetQueryUpdate(
            UpdateId(3),
            SharedWidgetQuery(WidgetQueryId("shared"), user, WidgetQueryType.Data(), "data", WidgetId("widget"))
        )

        assertEquals(chat, direct.sourceChat())
        assertEquals(chat, direct.sourceChatWithConverters { _: CommonChatMemberUpdatedUpdate -> null })
        assertNull(inline.sourceChat())
        assertNull(shared.sourceChat())
        assertEquals(user, shared.sourceUser())

        assertNull(direct.sourceChatWithConverters(widgetQueryUpdateConverter = { null }))
        assertEquals(user, inline.sourceChatWithConverters(widgetQueryUpdateConverter = { it.data.from }))
        assertEquals(user, shared.sourceChatWithConverters(sharedWidgetQueryUpdateConverter = { it.data.from }))
        assertEquals(chat, direct.sourceChatWithConverters(sharedWidgetQueryUpdateConverter = { it.data.from }))
    }
}
