package dev.inmo.tgbotapi.extensions.api.send

import dev.inmo.tgbotapi.bot.RequestsExecutor
import dev.inmo.tgbotapi.requests.abstracts.Request
import dev.inmo.tgbotapi.requests.send.SendContact
import dev.inmo.tgbotapi.requests.send.SendRichMessage
import dev.inmo.tgbotapi.requests.send.SendTextMessage
import dev.inmo.tgbotapi.types.CallbackQueryId
import dev.inmo.tgbotapi.types.ChatId
import dev.inmo.tgbotapi.types.Contact
import dev.inmo.tgbotapi.types.EphemeralChatId
import dev.inmo.tgbotapi.types.EphemeralMessageId
import dev.inmo.tgbotapi.types.EphemeralMessageParameters
import dev.inmo.tgbotapi.types.MessageId
import dev.inmo.tgbotapi.types.MessageThreadId
import dev.inmo.tgbotapi.types.RawChatId
import dev.inmo.tgbotapi.types.ReplyParameters
import dev.inmo.tgbotapi.types.message.HTML
import dev.inmo.tgbotapi.types.message.textsources.boldTextSource
import dev.inmo.tgbotapi.types.rich.InputRichMessageHTML
import kotlinx.serialization.json.Json
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class EphemeralRawSendOverloadsTest {
    private object RequestCaptured : Throwable()

    private class CapturingBot : RequestsExecutor {
        lateinit var request: Request<*>

        override suspend fun <T : Any> execute(request: Request<T>): T {
            this.request = request
            throw RequestCaptured
        }

        override fun close() = Unit
    }

    private fun CapturingBot.capture(block: suspend CapturingBot.() -> Unit): Request<*> {
        var completion: Result<Unit>? = null
        block.startCoroutine(
            this,
            object : Continuation<Unit> {
                override val context = EmptyCoroutineContext

                override fun resumeWith(result: Result<Unit>) {
                    completion = result
                }
            }
        )

        val completed = completion ?: error("Request coroutine did not complete synchronously")
        assertTrue(completed.isFailure)
        assertSame(RequestCaptured, completed.exceptionOrNull())
        return request
    }

    @Test
    fun directChatOverloadCanTargetOneReceiver() {
        val chatId = ChatId(RawChatId(1L))
        val receiverUserId = ChatId(RawChatId(2L))
        val request = CapturingBot().capture {
            sendContact(
                chatId = chatId,
                phoneNumber = "+10000000000",
                firstName = "Direct",
                receiverUserId = receiverUserId
            )
        } as SendContact

        assertEquals(chatId, request.chatId)
        assertEquals(EphemeralMessageParameters(receiverUserId), request.ephemeralMessageParameters)
    }

    @Test
    fun genericChatOverloadUsesTheReceiverFromTheChatIdentifier() {
        val receiverUserId = ChatId(RawChatId(4L))
        val chatId = EphemeralChatId(RawChatId(3L), receiverUserId)
        val request = CapturingBot().capture {
            send(
                chatId = chatId,
                contact = Contact("+10000000001", "Generic")
            )
        } as SendContact

        assertEquals(chatId, request.chatId)
        assertEquals(EphemeralMessageParameters(receiverUserId), request.ephemeralMessageParameters)
    }

    @Test
    fun rawCallbackOnlyTargetsSurviveDirectAndGenericOverloads() {
        val callback = CallbackQueryId("pressed-button")
        val contact = Contact("+10000000004", "Callback")
        val direct = CapturingBot().capture {
            sendContact(contact = contact, callbackQueryId = callback, replaceCallbackQueryMessage = true)
        } as SendContact
        val generic = CapturingBot().capture {
            send(contact = contact, callbackQueryId = callback, replaceCallbackQueryMessage = true)
        } as SendContact

        assertNull(direct.chatId)
        assertEquals(EphemeralMessageParameters(callbackQueryId = callback, replaceCallbackQueryMessage = true), direct.ephemeralMessageParameters)
        assertEquals(direct, generic)
    }

    @Test
    fun callbackReplyToAMessageOmitsBothChatIdentifiers() {
        val source = ChatId(RawChatId(8L))
        val messageId = MessageId(12L)
        val target = EphemeralMessageParameters(callbackQueryId = CallbackQueryId("callback"))
        val request = CapturingBot().capture {
            reply(
                toChatId = source,
                toMessageId = messageId,
                contact = Contact("+1234", "Contact"),
                ephemeralMessageParameters = target
            )
        } as SendContact

        assertNull(request.chatId)
        assertEquals(target, request.ephemeralMessageParameters)
        val reply = assertIs<ReplyParameters.Chat>(request.replyParameters)
        assertNull(reply.chatIdentifier)
        assertEquals(messageId, reply.messageId)
    }

    @Test
    fun callbackIdRepliesToRegularMessagesKeepTheSourceAndOptions() {
        val chatId = ChatId(RawChatId(8))
        val messageId = MessageId(12)
        val source = Json { ignoreUnknownKeys = true }.decodeFromString(
            SendTextMessage(chatId, "Source").resultDeserializer,
            """{"message_id":12,"date":1,"chat":{"id":8,"type":"private","first_name":"Alice"},"from":{"id":7,"is_bot":false,"first_name":"Alice"},"text":"Source"}"""
        )
        val callback = CallbackQueryId("reply")
        val thread = MessageThreadId(9)
        val direct = assertIs<SendTextMessage>(CapturingBot().capture {
            reply(
                source,
                "<b>Reply</b>",
                callback,
                parseMode = HTML,
                replyInThreadId = thread,
                replaceCallbackQueryMessage = true,
                protectContent = true
            )
        })
        val withEntities = assertIs<SendTextMessage>(CapturingBot().capture {
            reply(chatId, messageId, listOf(boldTextSource("Reply")), callback, replaceCallbackQueryMessage = true)
        })

        assertEquals(HTML, direct.parseMode)
        assertEquals(thread, direct.threadId)
        assertTrue(direct.protectContent)
        assertEquals(listOf(boldTextSource("Reply")), withEntities.textSources)
        for (request in listOf(direct, withEntities)) {
            assertNull(request.chatId)
            assertEquals(
                EphemeralMessageParameters(callbackQueryId = callback, replaceCallbackQueryMessage = true),
                request.ephemeralMessageParameters
            )
            val target = assertIs<ReplyParameters.Chat>(request.replyParameters)
            assertNull(target.chatIdentifier)
            assertEquals(messageId, target.messageId)
        }
    }

    @Test
    fun callbackIdRepliesKeepTheEphemeralSourceAcrossEntryPoints() {
        val callback = CallbackQueryId("pressed")
        val messageId = EphemeralMessageId(27)
        val richMessage = InputRichMessageHTML("<b>Reply</b>")
        val rich = assertIs<SendRichMessage>(CapturingBot().capture {
            reply(callback, messageId, richMessage, replaceCallbackQueryMessage = false)
        })
        val namedRich = CapturingBot().capture {
            replyToEphemeralRichMessage(callback, messageId, richMessage, replaceCallbackQueryMessage = false)
        }
        val text = assertIs<SendTextMessage>(CapturingBot().capture {
            replyToEphemeral(callback, messageId, "Reply", replaceCallbackQueryMessage = false)
        })
        val target = EphemeralMessageParameters(callbackQueryId = callback, replaceCallbackQueryMessage = false)

        assertEquals(rich, namedRich)
        assertEquals(richMessage, rich.richMessage)
        assertNull(rich.chatId)
        assertEquals(target, rich.ephemeralMessageParameters)
        assertEquals(ReplyParameters(messageId), rich.replyParameters)
        assertNull(text.chatId)
        assertEquals(target, text.ephemeralMessageParameters)
        assertEquals(rich.replyParameters, text.replyParameters)
    }

    @Test
    fun replyToAnEphemeralMessageKeepsItsIdOnBothRoutes() {
        val sourceId = EphemeralMessageId(27L)
        val recipient = ChatId(RawChatId(2L))
        val destination = EphemeralChatId(RawChatId(1L), recipient, sourceId)
        val callback = EphemeralMessageParameters(callbackQueryId = CallbackQueryId("press"))
        val chatRequest = CapturingBot().capture {
            replyToEphemeralWithContact(chatId = destination, phoneNumber = "+1234", firstName = "Contact")
        } as SendContact
        val callbackRequest = CapturingBot().capture {
            replyToEphemeralWithContact(
                ephemeralMessageParameters = callback, ephemeralMessageId = sourceId,
                phoneNumber = "+1234", firstName = "Contact"
            )
        } as SendContact

        assertEquals(destination, chatRequest.chatId)
        assertEquals(EphemeralMessageParameters(recipient), chatRequest.ephemeralMessageParameters)
        assertNull(callbackRequest.chatId)
        assertEquals(callback, callbackRequest.ephemeralMessageParameters)
        assertEquals(ReplyParameters(sourceId), chatRequest.replyParameters)
        assertEquals(chatRequest.replyParameters, callbackRequest.replyParameters)
    }

    @Test
    fun chatAndCallbackParameterObjectSelectDifferentDestinations() {
        val chatId = ChatId(RawChatId(5L))
        val defaultRequest = CapturingBot().capture {
            sendContact(
                chatId = chatId,
                phoneNumber = "+10000000002",
                firstName = "Default"
            )
        } as SendContact
        assertNull(defaultRequest.ephemeralMessageParameters)

        val ephemeralMessageParameters = EphemeralMessageParameters(
            callbackQueryId = CallbackQueryId("object-callback"),
            replaceCallbackQueryMessage = false
        )
        val objectRequest = CapturingBot().capture {
            sendContact(
                phoneNumber = "+10000000003",
                firstName = "Object",
                ephemeralMessageParameters = ephemeralMessageParameters
            )
        } as SendContact

        assertEquals(chatId, defaultRequest.chatId)
        assertNull(objectRequest.chatId)
        assertEquals(ephemeralMessageParameters, objectRequest.ephemeralMessageParameters)
    }
}
