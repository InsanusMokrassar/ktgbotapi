package dev.inmo.tgbotapi.extensions.api.send

import dev.inmo.tgbotapi.bot.RequestsExecutor
import dev.inmo.tgbotapi.requests.abstracts.FileId
import dev.inmo.tgbotapi.requests.abstracts.Request
import dev.inmo.tgbotapi.requests.send.media.SendVideoData
import dev.inmo.tgbotapi.types.CallbackQueryId
import dev.inmo.tgbotapi.types.ChatId
import dev.inmo.tgbotapi.types.EphemeralChatId
import dev.inmo.tgbotapi.types.EphemeralMessageId
import dev.inmo.tgbotapi.types.EphemeralMessageParameters
import dev.inmo.tgbotapi.types.MessageId
import dev.inmo.tgbotapi.types.RawChatId
import dev.inmo.tgbotapi.types.ReplyParameters
import dev.inmo.tgbotapi.types.TgFileUniqueId
import dev.inmo.tgbotapi.types.files.VideoFile
import dev.inmo.tgbotapi.types.message.textsources.boldTextSource
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VideoReplyStreamingTest {
    private val chat = ChatId(RawChatId(42L))
    private val messageId = MessageId(7L)
    private val file = FileId("video")
    private val video = VideoFile(file, TgFileUniqueId("unique-video"), width = 640, height = 360)
    private val entities = listOf(boldTextSource("caption"))
    private val callback = EphemeralMessageParameters(callbackQueryId = CallbackQueryId("callback"))

    @Test
    fun chatRepliesByMessageIdForwardStreaming() {
        val replies = listOf(
            capture { replyWithVideo(chat, messageId, file, text = "caption", supportsStreaming = true) },
            capture { replyWithVideo(chat, messageId, file, entities = entities, supportsStreaming = true) },
            capture { reply(chat, messageId, video, text = "caption", supportsStreaming = true) },
            capture { reply(chat, messageId, video, entities = entities, supportsStreaming = true) }
        )
        for (request in replies) {
            assertTrue(request.supportsStreaming)
            assertEquals(chat, request.chatId)
            assertEquals(messageId, assertIs<ReplyParameters.Chat>(request.replyParameters).messageId)
            assertNull(request.ephemeralMessageParameters)
        }
        assertFalse(capture { replyWithVideo(chat, messageId, file) }.supportsStreaming)
    }

    @Test
    fun callbackRepliesByMessageIdForwardStreaming() {
        val replies = listOf(
            capture {
                replyWithVideo(
                    chat, messageId, file, text = "caption",
                    ephemeralMessageParameters = callback, supportsStreaming = true
                )
            },
            capture {
                replyWithVideo(
                    chat, messageId, file, entities = entities,
                    ephemeralMessageParameters = callback, supportsStreaming = true
                )
            },
            capture {
                reply(
                    chat, messageId, video, text = "caption",
                    ephemeralMessageParameters = callback, supportsStreaming = true
                )
            },
            capture {
                reply(
                    chat, messageId, video, entities = entities,
                    ephemeralMessageParameters = callback, supportsStreaming = true
                )
            }
        )
        for (request in replies) {
            assertTrue(request.supportsStreaming)
            assertNull(request.chatId)
            assertEquals(messageId, assertIs<ReplyParameters.Chat>(request.replyParameters).messageId)
            assertEquals(callback, request.ephemeralMessageParameters)
        }
    }

    @Test
    fun repliesToEphemeralMessagesForwardStreaming() {
        val receiver = ChatId(RawChatId(43L))
        val ephemeralMessageId = EphemeralMessageId(9L)
        val ephemeralChat = EphemeralChatId(chat.chatId, receiver, ephemeralMessageId)
        val chatReply = capture {
            replyToEphemeralWithVideo(chat, receiver, ephemeralMessageId, file, supportsStreaming = true)
        }
        val callbackReply = capture {
            replyToEphemeralWithVideo(callback, ephemeralMessageId, file, supportsStreaming = true)
        }
        val replyFromId = capture {
            replyToEphemeralWithVideo(ephemeralChat, file, supportsStreaming = true)
        }

        for (request in listOf(chatReply, callbackReply, replyFromId)) {
            assertTrue(request.supportsStreaming)
            assertEquals(ephemeralMessageId, assertIs<ReplyParameters.Ephemeral>(request.replyParameters).ephemeralMessageId)
        }
        assertEquals(chat, chatReply.chatId)
        assertEquals(receiver, chatReply.ephemeralMessageParameters?.receiverUserId)
        assertNull(callbackReply.chatId)
        assertEquals(callback, callbackReply.ephemeralMessageParameters)
        assertEquals(ephemeralChat, replyFromId.chatId)
        assertEquals(receiver, replyFromId.ephemeralMessageParameters?.receiverUserId)
        assertFalse(capture { replyToEphemeralWithVideo(ephemeralChat, file) }.supportsStreaming)
    }

    private class CapturedRequest(val request: Request<*>) : RuntimeException()

    private val bot = object : RequestsExecutor {
        override suspend fun <T : Any> execute(request: Request<T>): T = throw CapturedRequest(request)

        override fun close() = Unit
    }

    private fun capture(block: suspend RequestsExecutor.() -> Unit): SendVideoData {
        var result: Result<Unit>? = null
        val call: suspend () -> Unit = { bot.block() }
        call.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        val captured = assertIs<CapturedRequest>(requireNotNull(result).exceptionOrNull())
        return assertIs<SendVideoData>(captured.request)
    }
}
