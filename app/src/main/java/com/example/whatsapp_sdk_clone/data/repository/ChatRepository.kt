package com.example.whatsapp_sdk_clone.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.MessagesRequest
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.Action
import com.cometchat.chat.models.BaseMessage
import com.cometchat.chat.models.CustomMessage
import com.cometchat.chat.models.MediaMessage
import com.cometchat.chat.models.TextMessage
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.data.model.ChatItem
import org.json.JSONObject
import java.io.File

class ChatRepository {

    fun sendMessage(
        receiverId: String,
        message: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER,
        callback: (TextMessage?) -> Unit
    ) {
        val textMessage = TextMessage(receiverId, message, receiverType)
        CometChat.sendMessage(textMessage, object : CometChat.CallbackListener<TextMessage>() {
            override fun onSuccess(sentMessage: TextMessage) {
                callback(sentMessage)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatRepository", "Message send failed: ${e.message}")
                callback(null)
            }
        })
    }

    fun sendMediaMessage(
        context: Context,
        receiverId: String,
        uri: Uri,
        messageType: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER,
        callback: (MediaMessage?) -> Unit
    ) {
        val file = uriToFile(context, uri)

        if (file == null) {
            Log.e("ChatRepository", "Failed to convert Uri to File")
            callback(null)
            return
        }

        val mediaMessage = MediaMessage(receiverId, file, messageType, receiverType)

        CometChat.sendMediaMessage(mediaMessage, object : CometChat.CallbackListener<MediaMessage>() {
            override fun onSuccess(sentMessage: MediaMessage) {
                callback(sentMessage)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatRepository", "Failed to send media: ${e.message}")
                callback(null)
            }
        })
    }

    fun sendCustomMessage(
        receiverId: String,
        customType: String,
        data: JSONObject,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_GROUP,
        callback: (CustomMessage?) -> Unit
    ) {
        val customMessage = CustomMessage(receiverId, receiverType, customType, data)

        CometChat.sendCustomMessage(customMessage, object : CometChat.CallbackListener<CustomMessage>() {
            override fun onSuccess(message: CustomMessage) {
                callback(message)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatRepository", "Custom message send failed: ${e.message}")
                callback(null)
            }
        })
    }

    fun getMessages_user(
        receiverId: String,
        lastMessageId: Long?,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER,
        callback: (List<ChatItem>) -> Unit
    ) {
        val requestBuilder = MessagesRequest.MessagesRequestBuilder()
            .setLimit(20)
            .setCategories(listOf("message"))
            .setTypes(
                listOf(
                    CometChatConstants.MESSAGE_TYPE_TEXT,
                    CometChatConstants.MESSAGE_TYPE_IMAGE,
                    CometChatConstants.MESSAGE_TYPE_VIDEO,
                    CometChatConstants.MESSAGE_TYPE_AUDIO,
                    CometChatConstants.MESSAGE_TYPE_FILE
                )
            )

        if (receiverType == CometChatConstants.RECEIVER_TYPE_USER) {
            requestBuilder.setUID(receiverId)
        } else if (receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
            requestBuilder.setGUID(receiverId)
        }

        if (lastMessageId != null) {
            requestBuilder.setMessageId(lastMessageId)
        }

        val request = requestBuilder.build()

        request.fetchPrevious(object : CometChat.CallbackListener<List<BaseMessage>>() {
            override fun onSuccess(messages: List<BaseMessage>) {

                Log.d("Fetched Messages", messages.toString())

                val chatItems = messages
                    .filter { it.parentMessageId.toInt() == 0 }
                    .mapNotNull { it.toChatItem_user() }
                    .sortedBy { it.messageId }

                callback(chatItems)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatRepository", "Fetching messages failed: ${e.message}")
                callback(emptyList())
            }
        })
    }


    fun getMessages_group(
        receiverId: String,
        lastMessageId: Long?,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER,
        callback: (List<ChatItem>) -> Unit
    ) {
        val requestBuilder = MessagesRequest.MessagesRequestBuilder()
            .setLimit(100)
            .setCategories(listOf(
                CometChatConstants.CATEGORY_MESSAGE,
                CometChatConstants.CATEGORY_ACTION,
                CometChatConstants.CATEGORY_CUSTOM))

        if (receiverType == CometChatConstants.RECEIVER_TYPE_USER) {
            requestBuilder.setUID(receiverId)
        } else if (receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
            requestBuilder.setGUID(receiverId)
        }

        if (lastMessageId != null) {
            requestBuilder.setMessageId(lastMessageId.toLong())
        }

        val request = requestBuilder.build()

        request.fetchPrevious(object : CometChat.CallbackListener<List<BaseMessage>>() {
            override fun onSuccess(messages: List<BaseMessage>) {

                Log.d("Fetched Messages", messages.toString())

                val chatItems = messages
                    .filter { it.parentMessageId.toInt() == 0 }
                    .mapNotNull { it.toChatItem_group() }
                    .sortedBy { it.messageId }

                callback(chatItems)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatRepository", "Fetching messages failed: ${e.message}")
                callback(emptyList())
            }
        })
    }

    fun BaseMessage.toChatItem_group(): ChatItem? {
        return when (this) {
            is TextMessage -> {
                Log.d("ChatRepository", "Converting TextMessage to ChatItem: $text")
                ChatItem(
                messageId = this.id,
                text = this.text ?: "This message was deleted",
                senderUid = this.sender?.uid ?: "",
                isSentByUser = this.sender?.uid == CometChat.getLoggedInUser()?.uid,
                messageType = this.type,
                sentAt = this.sentAt,
                deliveredAt = this.deliveredAt,
                readAt = this.readAt,
                isDeleted = this.deletedAt > 0
            )
        }

            is MediaMessage -> ChatItem(
                messageId = this.id,
                text = this.caption ?: "Deleted Media",
                mediaUrl = this.attachment?.fileUrl,
                senderUid = this.sender?.uid ?: "",
                isSentByUser = this.sender?.uid == CometChat.getLoggedInUser()?.uid,
                messageType = this.type,
                sentAt = this.sentAt,
                deliveredAt = this.deliveredAt,
                readAt = this.readAt,
                isDeleted = this.deletedAt > 0
            )

            is Action -> {
                val byUser = this.actionBy as? User
                val onUser = this.actionOn as? User
                val onMessage = this.actionOn as? BaseMessage

                val actionByName = byUser?.name?.substringBefore(" ") ?: byUser?.uid ?: "Someone"
                val actionOnName = when {
                    onUser != null -> onUser.name?.substringBefore(" ") ?: onUser.uid
                    onMessage != null -> onMessage.sender?.name?.substringBefore(" ") ?: "someone"
                    else -> ""
                }

                val displayText = when {
                    // Group message deleted (someone else's message)
                    this.action.equals("deleted", ignoreCase = true) && onMessage != null && byUser?.uid != onMessage.sender?.uid -> {
                        "$actionByName deleted ${actionOnName}'s message"
                    }

                    // Scope changed
                    this.action.equals("scopeChanged", ignoreCase = true) -> {
                        "$actionByName changed $actionOnName's scope"
                    }

                    // Default for other actions
                    actionOnName.isNotBlank() -> "$actionByName ${this.action} $actionOnName"

                    else -> "$actionByName ${this.action}"
                }

                ChatItem(
                    messageId = this.id,
                    text = displayText,
                    senderUid = byUser?.uid ?: "",
                    isSentByUser = false,
                    messageType = "action",
                    sentAt = this.sentAt
                )
            }

            is CustomMessage -> {
                val callType = this.customData?.optString("callType") ?: return null
                val sessionId = this.customData?.optString("sessionId") ?: return null

                Log.d("ChatRepository", "Custom message with callType: $callType, sessionId: $sessionId")
                ChatItem(
                    messageId = this.id,
                    text = "${callType} Call",
                    senderUid = this.sender?.uid ?: "",
                    isSentByUser = this.sender?.uid == CometChat.getLoggedInUser()?.uid,
                    messageType = callType,
                    sentAt = this.sentAt,
                    sessionId = sessionId,
                    callType = callType,
                    isDeleted = false
                )
            }

            else -> null
        }
    }

    fun BaseMessage.toChatItem_user(): ChatItem? {
        return when (this.category) {
            CometChatConstants.CATEGORY_MESSAGE -> {
                when (this) {
                    is TextMessage -> ChatItem(
                        messageId = this.id,
                        text = this.text ?: "This message was deleted",
                        senderUid = this.sender.uid,
                        isSentByUser = this.sender.uid == CometChat.getLoggedInUser()?.uid,
                        messageType = this.type,
                        sentAt = this.sentAt,
                        deliveredAt = this.deliveredAt,
                        readAt = this.readAt,
                        isDeleted = this.deletedAt > 0
                    )
                    is MediaMessage -> ChatItem(
                        messageId = this.id,
                        text = this.caption ?: "Deleted Media",
                        mediaUrl = this.attachment?.fileUrl,
                        senderUid = this.sender.uid,
                        isSentByUser = this.sender.uid == CometChat.getLoggedInUser()?.uid,
                        messageType = this.type,
                        sentAt = this.sentAt,
                        deliveredAt = this.deliveredAt,
                        readAt = this.readAt,
                        isDeleted = this.deletedAt > 0
                    )
                    else -> null
                }
            }

            else -> null
        }
    }

    private fun uriToFile(context: Context, uri: Uri): File? {
        val contentResolver = context.contentResolver
        val inputStream = contentResolver.openInputStream(uri) ?: return null
        val file = File(context.cacheDir, "temp_media_file")

        inputStream.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return file
    }

    fun sendThreadMessage(
        parentMessageId: Long,
        receiverId: String,
        message: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER,
        callback: (TextMessage?) -> Unit
    ) {
        Log.d("ThreadMessageFlow", "Inside Repository: Sending Thread Message message: $message")
        val textMessage = TextMessage(receiverId, message, receiverType).apply {
            this.parentMessageId = parentMessageId
        }

        CometChat.sendMessage(textMessage, object : CometChat.CallbackListener<TextMessage>() {
            override fun onSuccess(sentMessage: TextMessage){
                Log.d("ThreadMessageFlow", "Send the Thread Message message: ${sentMessage.text}")
                callback(sentMessage)
            }
            override fun onError(e: CometChatException) {
                Log.d("ThreadMessageFlow", "Error while sending Thread Message: ${e.message}")
                callback(null)
            }
        })
    }

    fun getThreadMessages(
        parentMessageId: Long,
        callback: (List<TextMessage>) -> Unit
    ) {
        val request = MessagesRequest.MessagesRequestBuilder()
            .setParentMessageId(parentMessageId)
            .setLimit(30)
            .build()

        request.fetchPrevious(object : CometChat.CallbackListener<List<BaseMessage>>() {
            override fun onSuccess(messages: List<BaseMessage>) {
                val filtered = messages.mapNotNull { it as? TextMessage }
                    .sortedBy { it.sentAt }
                callback(filtered)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatRepository", "Fetch thread messages failed: ${e.message}")
                callback(emptyList())
            }
        })
    }

}

