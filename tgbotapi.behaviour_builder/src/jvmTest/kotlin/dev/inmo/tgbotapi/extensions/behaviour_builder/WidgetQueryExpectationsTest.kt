package dev.inmo.tgbotapi.extensions.behaviour_builder

import dev.inmo.tgbotapi.bot.RequestsExecutor
import dev.inmo.tgbotapi.extensions.behaviour_builder.expectations.waitAnyWidgetQuery
import dev.inmo.tgbotapi.requests.abstracts.Request
import dev.inmo.tgbotapi.requests.answers.AnswerWidgetQuery
import dev.inmo.tgbotapi.types.UpdateId
import dev.inmo.tgbotapi.types.chat.CommonUser
import dev.inmo.tgbotapi.types.toChatId
import dev.inmo.tgbotapi.types.update.SharedWidgetQueryUpdate
import dev.inmo.tgbotapi.types.update.WidgetQueryUpdate
import dev.inmo.tgbotapi.types.update.abstracts.UnknownUpdate
import dev.inmo.tgbotapi.types.widgets.SharedWidgetQuery
import dev.inmo.tgbotapi.types.widgets.WidgetId
import dev.inmo.tgbotapi.types.widgets.WidgetQuery
import dev.inmo.tgbotapi.types.widgets.WidgetQueryId
import dev.inmo.tgbotapi.types.widgets.WidgetQuerySource
import dev.inmo.tgbotapi.types.widgets.WidgetQueryType
import dev.inmo.tgbotapi.updateshandlers.FlowsUpdatesFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetQueryExpectationsTest {
    @Test
    fun waitsForBothQueryTypesWithOneInitialRequest() = runBlocking {
        val sender = CommonUser(1L.toChatId(), "Example")
        val query = WidgetQuery(WidgetQueryId("query"), sender, WidgetQueryType.Data(), "data", "chat-instance")
        val sharedQuery = SharedWidgetQuery(
            WidgetQueryId("shared-query"), sender, WidgetQueryType.Data(), "data", WidgetId("shared-widget")
        )
        val updates = FlowsUpdatesFilter(
            upstreamUpdatesFlow = flowOf(
                UnknownUpdate(UpdateId(1), JsonNull),
                WidgetQueryUpdate(UpdateId(2), query),
                SharedWidgetQueryUpdate(UpdateId(3), sharedQuery)
            )
        )
        val initialRequest = AnswerWidgetQuery(WidgetQueryId("initial"))
        val errorRequest = AnswerWidgetQuery(WidgetQueryId("error"))
        val requests = mutableListOf<Request<*>>()
        val bot = object : RequestsExecutor {
            override suspend fun <T : Any> execute(request: Request<T>): T {
                requests += request
                return Json.decodeFromString(request.resultDeserializer, "true")
            }

            override fun close() = Unit
        }
        val scope = CoroutineScope(Job())
        try {
            val context = object : BehaviourContext by BehaviourContext(bot, scope) {
                override val flowsUpdatesFilter: FlowsUpdatesFilter = updates
            }
            val received = withTimeout(5_000) {
                context.waitAnyWidgetQuery(initialRequest) { errorRequest }.take(2).toList()
            }

            assertEquals(listOf<WidgetQuerySource>(query, sharedQuery), received)
            assertEquals(listOf<Request<*>>(initialRequest, errorRequest), requests)
        } finally {
            scope.cancel()
        }
    }
}
