package dev.inmo.tgbotapi.requests

import com.sun.net.httpserver.HttpServer
import dev.inmo.tgbotapi.bot.ktor.KtorRequestsExecutor
import dev.inmo.tgbotapi.bot.ktor.telegramBot
import dev.inmo.tgbotapi.utils.TelegramAPIUrlsKeeper
import dev.inmo.tgbotapi.utils.defaultKtorEngine
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.utils.io.*
import kotlinx.coroutines.*
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.*

class DownloadFileStreamTests {
    private fun bot(port: Int) = telegramBot("123:test", apiUrl = "http://127.0.0.1:$port")

    @Test
    fun firstBytesArriveBeforeResponseIsComplete() = runBlocking<Unit> {
        val firstChunkRead = CountDownLatch(1)
        val restSent = AtomicBoolean(false)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.sendResponseHeaders(200, 0) // 0 means chunked
            exchange.responseBody.use { out ->
                out.write(ByteArray(1024))
                out.flush()
                firstChunkRead.await(5, TimeUnit.SECONDS)
                restSent.set(true)
                out.write(ByteArray(1024))
            }
        }
        server.start()
        val bot = bot(server.address.port)

        try {
            withTimeout(20_000) {
                val channel = bot.execute(DownloadFileStream("streaming-test.bin")).invoke()
                val buffer = ByteArray(8192)
                var total = channel.readAvailable(buffer)
                assertFalse(restSent.get(), "Response was buffered before being exposed")
                firstChunkRead.countDown()

                while (true) {
                    val read = channel.readAvailable(buffer)
                    if (read == -1) break
                    total += read
                }
                assertNull(channel.closedCause)
                assertEquals(2048, total)
            }
        } finally {
            bot.close()
            server.stop(0)
        }
    }

    @Test
    fun cancellingReadChannelClosesHttpResponse() = runBlocking<Unit> {
        val finishResponse = CountDownLatch(1)
        val responseJob = CompletableDeferred<Job>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { out ->
                out.write(42)
                out.flush()
                finishResponse.await()
            }
        }
        val client = HttpClient(defaultKtorEngine) {
            HttpResponseValidator {
                validateResponse { response -> responseJob.complete(response.coroutineContext.job) }
            }
        }
        val bot = KtorRequestsExecutor(
            TelegramAPIUrlsKeeper("123:test", hostUrl = "http://127.0.0.1:${server.address.port}"),
            client = client
        )

        try {
            server.start()
            withTimeout(20_000) {
                val channel = bot.execute(DownloadFileStream("cancel-test.bin")).invoke()
                val callJob = try {
                    assertEquals(42, channel.readByte().toInt())
                    responseJob.await().also {
                        assertTrue(it.isActive, "HTTP call must be active before cancellation")
                    }
                } finally {
                    channel.cancel()
                }

                val callFinished = withTimeoutOrNull(2_000) {
                    callJob.join()
                    true
                } ?: false
                assertTrue(callFinished, "Cancelling the download channel must close the paused HTTP response")
            }
        } finally {
            finishResponse.countDown()
            bot.close()
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun failedRequestClosesChannelWithCause() = runBlocking<Unit> {
        val unusedPort = ServerSocket(0).use { it.localPort }
        val bot = bot(unusedPort)

        try {
            withTimeout(20_000) {
                val channel = bot.execute(DownloadFileStream("failing-test.bin")).invoke()
                // Throws if the failure arrives while waiting, returns -1 if it arrived earlier
                val read = runCatching { channel.readAvailable(ByteArray(8192)) }
                assertTrue(read.isFailure || read.getOrNull() == -1)
                assertNotNull(channel.closedCause)
            }
        } finally {
            bot.close()
        }
    }
}
