package dev.inmo.tgbotapi.bot.ktor.base

import dev.inmo.tgbotapi.bot.ktor.KtorCallFactory
import dev.inmo.tgbotapi.requests.DownloadFileStream
import dev.inmo.tgbotapi.requests.abstracts.Request
import dev.inmo.tgbotapi.utils.ByteReadChannelAllocator
import dev.inmo.tgbotapi.utils.RiskFeature
import dev.inmo.tgbotapi.utils.TelegramAPIUrlsKeeper
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.utils.io.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json

@RiskFeature
object DownloadFileChannelRequestCallFactory : KtorCallFactory {
    override suspend fun <T : Any> makeCall(
        client: HttpClient,
        urlsKeeper: TelegramAPIUrlsKeeper,
        request: Request<T>,
        jsonFormatter: Json
    ): T? = (request as? DownloadFileStream) ?.let {
        val copyBodyTo: suspend (ByteWriteChannel) -> Unit = resolveFile(it.filePath) ?.let { file ->
            { outChannel ->
                byteReadChannel(file).copyAndClose(outChannel)
            }
        } ?: let { _ ->
            val fullUrl = urlsKeeper.createFileLinkUrl(it.filePath)
            return@let { outChannel ->
                // `get` would save the whole body in memory before returning it
                client.prepareGet(fullUrl).execute { response ->
                    response.bodyAsChannel().copyAndClose(outChannel)
                }
            }
        }

        @Suppress("UNCHECKED_CAST")
        ByteReadChannelAllocator {
            val scope = CoroutineScope(currentCoroutineContext() + SupervisorJob())
            val outChannel = ByteChannel()
            scope.launch {
                runCatching {
                    copyBodyTo(outChannel)
                }.onFailure { cause ->
                    // Without this the reader waits forever if the request fails
                    outChannel.cancel(cause)
                }
                scope.cancel()
            }
            outChannel
        } as T
    }
}
