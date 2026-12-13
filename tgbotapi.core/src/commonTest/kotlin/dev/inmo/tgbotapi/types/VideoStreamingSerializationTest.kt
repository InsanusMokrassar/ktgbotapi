package dev.inmo.tgbotapi.types

import dev.inmo.tgbotapi.requests.abstracts.FileId
import dev.inmo.tgbotapi.requests.abstracts.MultipartRequest
import dev.inmo.tgbotapi.requests.abstracts.asMultipartFile
import dev.inmo.tgbotapi.requests.abstracts.json
import dev.inmo.tgbotapi.requests.edit.media.EditChatMessageMedia
import dev.inmo.tgbotapi.requests.send.media.SendPaidMedia
import dev.inmo.tgbotapi.requests.send.media.SendVideo
import dev.inmo.tgbotapi.requests.send.media.SendVideoData
import dev.inmo.tgbotapi.requests.send.media.SendVisualMediaGroup
import dev.inmo.tgbotapi.types.files.VideoFile
import dev.inmo.tgbotapi.types.files.toTelegramMediaVideo
import dev.inmo.tgbotapi.types.files.toTelegramPaidMediaVideo as fileToPaidMediaVideo
import dev.inmo.tgbotapi.types.media.TelegramMediaVideo
import dev.inmo.tgbotapi.types.media.TelegramPaidMediaVideo
import dev.inmo.tgbotapi.types.media.toTelegramPaidMediaVideo as mediaToPaidMediaVideo
import dev.inmo.tgbotapi.types.message.payments.PaidMedia
import dev.inmo.tgbotapi.types.message.payments.toTelegramPaidMediaVideo as paidToPaidMediaVideo
import dev.inmo.tgbotapi.types.message.textsources.boldTextSource
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VideoStreamingSerializationTest {
    private val chat = ChatId(RawChatId(42L))
    private val videoFile = VideoFile(FileId("video"), TgFileUniqueId("unique-video"), width = 640, height = 360)
    private val entities = listOf(boldTextSource("caption"))

    @Test
    fun sendVideoUsesStreamingKeyForStoredAndUploadedVideos() {
        val stored = assertIs<SendVideoData>(SendVideo(chat, videoFile.fileId, supportsStreaming = true))
        val upload = byteArrayOf(1).asMultipartFile("video.mp4")
        val callback = EphemeralMessageParameters(callbackQueryId = CallbackQueryId("callback"))
        val uploaded = assertIs<MultipartRequest<*>>(SendVideo(callback, upload, supportsStreaming = true))

        assertStreamingFlag(stored.json())
        assertStreamingFlag(uploaded.paramsJson)
        assertEquals(mapOf(upload.fileId to upload), uploaded.mediaMap)
    }

    @Test
    fun inputMediaVideoFactoriesSerializeStreamingInGroupsAndEdits() {
        val upload = byteArrayOf(1).asMultipartFile("video.mp4")
        val plain = TelegramMediaVideo(upload, text = "caption", supportsStreaming = true)
        val formatted = TelegramMediaVideo(videoFile.fileId, entities = entities, supportsStreaming = true)
        val group = assertIs<MultipartRequest<*>>(SendVisualMediaGroup(chat, listOf(plain, formatted)))
        val edit = EditChatMessageMedia(chat, MessageId(1L), formatted)

        assertEquals(mapOf(upload.fileId to upload), group.mediaMap)
        val groupMedia = group.paramsJson.getValue("media").jsonArray
        assertEquals(2, groupMedia.size)
        assertEquals(JsonPrimitive("attach://${upload.fileId}"), groupMedia[0].jsonObject["media"])
        groupMedia.forEach { assertStreamingFlag(it.jsonObject) }
        assertStreamingFlag(edit.paramsJson.getValue("media").jsonObject)
        assertFalse(TelegramMediaVideo(videoFile.fileId).supportsStreaming)
    }

    @Test
    fun videoFileConversionsForwardStreamingForBothCaptionForms() {
        assertTrue(videoFile.toTelegramMediaVideo(text = "caption", supportsStreaming = true).supportsStreaming)
        assertTrue(videoFile.toTelegramMediaVideo(textSources = entities, supportsStreaming = true).supportsStreaming)
        assertFalse(videoFile.toTelegramMediaVideo().supportsStreaming)
    }

    @Test
    fun inputPaidMediaVideoConstructorsAndConversionsSerializeStreaming() {
        val upload = byteArrayOf(1).asMultipartFile("paid-video.mp4")
        val paidVideo = PaidMedia.Video(videoFile)
        val videos = listOf(
            TelegramPaidMediaVideo(upload, supportsStreaming = true),
            videoFile.fileToPaidMediaVideo(supportsStreaming = true),
            videoFile.mediaToPaidMediaVideo(supportsStreaming = true),
            paidVideo.mediaToPaidMediaVideo(supportsStreaming = true),
            paidVideo.paidToPaidMediaVideo(supportsStreaming = true)
        )
        val request = assertIs<MultipartRequest<*>>(SendPaidMedia(chat, 1, videos))

        assertEquals(mapOf(upload.fileId to upload), request.mediaMap)
        val paidMedia = request.paramsJson.getValue("media").jsonArray
        assertEquals(videos.size, paidMedia.size)
        paidMedia.forEach { assertStreamingFlag(it.jsonObject) }
        assertFalse(paidVideo.paidToPaidMediaVideo().supportsStreaming)

        val convert: (VideoFile) -> TelegramPaidMediaVideo = VideoFile::fileToPaidMediaVideo
        assertFalse(convert(videoFile).supportsStreaming)
    }

    private fun assertStreamingFlag(payload: JsonObject) {
        assertEquals(JsonPrimitive(true), payload["supports_streaming"])
        assertFalse("support_streaming" in payload)
    }
}
