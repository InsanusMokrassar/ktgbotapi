package dev.inmo.tgbotapi.extensions.api.verifications

import dev.inmo.tgbotapi.bot.TelegramBot
import dev.inmo.tgbotapi.requests.verifications.VerifyChat
import dev.inmo.tgbotapi.types.*
import dev.inmo.tgbotapi.types.chat.*
import dev.inmo.tgbotapi.types.message.ParseMode
import dev.inmo.tgbotapi.types.message.RawMessageEntities
import dev.inmo.tgbotapi.types.message.textsources.TextSourcesList

/** Verifies the chat with an optional plain-text description. */
public suspend fun TelegramBot.verifyChat(chatId: ChatIdentifier, description: String? = null): Unit =
    execute(VerifyChat(chatId, description))

/** Verifies the chat with a description formatted using the supplied parse mode. */
public suspend fun TelegramBot.verifyChat(
    chatId: ChatIdentifier,
    description: String? = null,
    customDescriptionParseMode: ParseMode?
): Unit = execute(VerifyChat(chatId, description, customDescriptionParseMode = customDescriptionParseMode))

/** Verifies the chat using an optional parse mode or raw description entities. */
public suspend fun TelegramBot.verifyChat(
    chatId: ChatIdentifier,
    description: String? = null,
    customDescriptionParseMode: ParseMode? = null,
    customDescriptionEntities: RawMessageEntities? = null
): Unit = execute(VerifyChat(chatId, description, customDescriptionParseMode, customDescriptionEntities))

public suspend fun TelegramBot.verifyChat(chatId: ChatIdentifier, description: TextSourcesList): Unit =
    execute(VerifyChat(chatId, description))

/** Uses [verifyUser] for private chats. */
public suspend fun TelegramBot.verifyChat(chat: Chat, description: String? = null): Unit =
    if (chat is PrivateChat) verifyUser(chat, description) else verifyChat(chat.id, description)

/** Uses [verifyUser] for private chats. */
public suspend fun TelegramBot.verifyChat(
    chat: Chat,
    description: String? = null,
    customDescriptionParseMode: ParseMode?
): Unit = if (chat is PrivateChat) {
    verifyUser(chat, description, customDescriptionParseMode = customDescriptionParseMode)
} else {
    verifyChat(chat.id, description, customDescriptionParseMode = customDescriptionParseMode)
}

/** Uses [verifyUser] for private chats. */
public suspend fun TelegramBot.verifyChat(
    chat: Chat,
    description: String? = null,
    customDescriptionParseMode: ParseMode? = null,
    customDescriptionEntities: RawMessageEntities? = null
): Unit = if (chat is PrivateChat) {
    verifyUser(chat, description, customDescriptionParseMode, customDescriptionEntities)
} else {
    verifyChat(chat.id, description, customDescriptionParseMode, customDescriptionEntities)
}

public suspend fun TelegramBot.verifyChat(chat: Chat, description: TextSourcesList): Unit =
    if (chat is PrivateChat) verifyUser(chat, description) else verifyChat(chat.id, description)
