package dev.inmo.tgbotapi.types.media

import dev.inmo.tgbotapi.requests.abstracts.FileId
import dev.inmo.tgbotapi.requests.abstracts.InputFile
import dev.inmo.tgbotapi.requests.abstracts.MultipartRequest
import dev.inmo.tgbotapi.requests.abstracts.fileIdToSend
import dev.inmo.tgbotapi.types.*
import dev.inmo.tgbotapi.types.message.textsources.TextSourcesList
import dev.inmo.tgbotapi.types.message.ParseMode
import dev.inmo.tgbotapi.types.message.parseModeField
import dev.inmo.tgbotapi.types.message.*
import dev.inmo.tgbotapi.types.message.RawMessageEntity
import dev.inmo.tgbotapi.types.message.toRawMessageEntities
import dev.inmo.tgbotapi.utils.extensions.makeString
import kotlinx.serialization.*

/** Builds an [InputMediaVideo](https://core.telegram.org/bots/api#inputmediavideo) with text and an optional parse mode. */
fun TelegramMediaVideo(
    file: InputFile,
    text: String? = null,
    parseMode: ParseMode? = null,
    spoilered: Boolean = false,
    showCaptionAboveMedia: Boolean = false,
    cover: InputFile? = null,
    startTimestamp: Seconds? = null,
    width: Int? = null,
    height: Int? = null,
    duration: Long? = null,
    thumb: InputFile? = null,
    supportsStreaming: Boolean = false
) = TelegramMediaVideo(
    file = file,
    text = text,
    parseMode = parseMode,
    rawEntities = null,
    spoilered = spoilered,
    showCaptionAboveMedia = showCaptionAboveMedia,
    cover = cover,
    startTimestamp = startTimestamp,
    width = width,
    height = height,
    duration = duration,
    thumb = thumb,
    supportsStreaming = supportsStreaming
)

/** Builds an [InputMediaVideo](https://core.telegram.org/bots/api#inputmediavideo) with caption entities. */
fun TelegramMediaVideo(
    file: InputFile,
    entities: TextSourcesList,
    spoilered: Boolean = false,
    showCaptionAboveMedia: Boolean = false,
    cover: InputFile? = null,
    startTimestamp: Seconds? = null,
    width: Int? = null,
    height: Int? = null,
    duration: Long? = null,
    thumb: InputFile? = null,
    supportsStreaming: Boolean = false
) = TelegramMediaVideo(
    file = file,
    text = entities.makeString(),
    parseMode = null,
    rawEntities = entities.toRawMessageEntities(),
    spoilered = spoilered,
    showCaptionAboveMedia = showCaptionAboveMedia,
    cover = cover,
    startTimestamp = startTimestamp,
    width = width,
    height = height,
    duration = duration,
    thumb = thumb,
    supportsStreaming = supportsStreaming
)

@ConsistentCopyVisibility
@Serializable
data class TelegramMediaVideo internal constructor (
    override val file: InputFile,
    @SerialName(captionField)
    override val text: String? = null,
    @SerialName(parseModeField)
    override val parseMode: ParseMode? = null,
    @SerialName(captionEntitiesField)
    private val rawEntities: List<RawMessageEntity>? = null,
    @SerialName(hasSpoilerField)
    override val spoilered: Boolean = false,
    @SerialName(coverField)
    override val cover: InputFile? = null,
    @SerialName(startTimestampField)
    override val startTimestamp: Seconds? = null,
    @SerialName(showCaptionAboveMediaField)
    override val showCaptionAboveMedia: Boolean = false,
    override val width: Int? = null,
    override val height: Int? = null,
    override val duration: Long? = null,
    override val thumb: InputFile? = null,
    @SerialName(supportsStreamingField)
    override val supportsStreaming: Boolean = false,
) : TelegramFreeMedia,
    RichMessageMemberTelegramMedia,
    SizedTelegramMedia,
    DuratedTelegramMedia,
    ThumbedTelegramMedia,
    CoveredTelegramMedia,
    WithCustomStartTelegramMedia,
    OptionallyStreamable,
    VisualMediaGroupMemberTelegramMedia,
    InputPollMedia,
    InputPollOptionMedia {
    @EncodeDefault
    override val type: String = TYPE
    override val textSources: TextSourcesList? by lazy {
        rawEntities ?.asTextSources(text ?: return@lazy null)
    }

    override fun serialize(format: StringFormat): String = format.encodeToString(serializer(), this)

    @SerialName(mediaField)
    override val media: String
    init { media = file.fileIdToSend } // crutch until js compiling will be fixed

    companion object {
        const val TYPE = "video"
    }
}
