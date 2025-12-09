package com.example.whatsapp_sdk_clone.viewmodels

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.ReactionsRequest
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.BaseMessage
import com.cometchat.chat.models.CustomMessage
import com.cometchat.chat.models.MediaMessage
import com.cometchat.chat.models.Reaction
import com.cometchat.chat.models.ReactionEvent
import com.cometchat.chat.models.TextMessage
import com.example.whatsapp_sdk_clone.data.model.ChatItem
import com.example.whatsapp_sdk_clone.data.repository.ChatRepository
import org.json.JSONObject

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _messageList = MutableLiveData<List<ChatItem>?>()
    val messageList: MutableLiveData<List<ChatItem>?> get() = _messageList

    fun sendMessage(
        receiverId: String,
        message: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER
    ) {
        repository.sendMessage(receiverId, message, receiverType) { successMessage ->
            successMessage?.let {
                val updatedMessages =
                    _messageList.value.orEmpty() + ChatItem(
                        messageId = it.id,
                        text = it.text,
                        senderUid = it.sender.uid,
                        isSentByUser = true,
                        messageType = CometChatConstants.MESSAGE_TYPE_TEXT,
                        edited_at = it.editedAt
                    )
                _messageList.postValue(updatedMessages)
            }
        }
    }

    fun sendCustomMessage(
        receiverId: String,
        callType: String,
        sessionId: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_GROUP
    ) {
        val data = JSONObject().apply {
            put("callType", callType)
            put("sessionId", sessionId)
            put("initiatorUid", CometChat.getLoggedInUser()?.uid)
            put("timestamp", System.currentTimeMillis())
        }

        repository.sendCustomMessage(receiverId, callType, data, receiverType) { sentMessage ->
            sentMessage?.let {
                val chatItem = ChatItem(
                    messageId = it.id,
                    text = "${CometChat.getLoggedInUser()?.name} initiated a $callType call",
                    senderUid = it.sender.uid,
                    isSentByUser = true,
                    messageType = callType,
                    sentAt = it.sentAt
                )

                val updatedMessages = _messageList.value.orEmpty() + chatItem
                _messageList.postValue(updatedMessages)
            }
        }
    }

    fun sendMediaMessage(
        context: Context,
        receiverId: String,
        uri: Uri,
        messageType: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER
    ) {
        repository.sendMediaMessage(context, receiverId, uri, messageType, receiverType) { successMessage ->
            successMessage?.let {
                val updatedMessages = _messageList.value.orEmpty() + ChatItem(
                    messageId = it.id,
                    text = it.attachment?.fileName ?: "",
                    mediaUrl = it.attachment?.fileUrl,
                    senderUid = it.sender.uid,
                    isSentByUser = true,
                    messageType = messageType
                )
                _messageList.postValue(updatedMessages)
            }
        }
    }

    fun fetchMessages(
        receiverId: String,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER
    ) {
        if (receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
            repository.getMessages_group(receiverId, null, receiverType) { messages ->
                _messageList.postValue(messages)
                messages.forEach { msg ->
                    msg.messageId?.let { fetchReactions(it) }
                }
            }
        } else if (receiverType == CometChatConstants.RECEIVER_TYPE_USER) {
            repository.getMessages_user(receiverId, null, receiverType) { messages ->
                _messageList.postValue(messages)
                messages.forEach { msg ->
                    msg.messageId?.let { fetchReactions(it) }
                }
            }
        }

    }

    fun loadOlderMessages(
        receiverId: String,
        lastMessageId: Long?,
        receiverType: String = CometChatConstants.RECEIVER_TYPE_USER
    ) {
        if (receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
            repository.getMessages_group(receiverId, lastMessageId, receiverType) { olderMessages ->
                val currentMessages = _messageList.value.orEmpty()
                val updatedMessages = olderMessages + currentMessages
                _messageList.postValue(updatedMessages)
            }
        } else if (receiverType == CometChatConstants.RECEIVER_TYPE_USER) {
            repository.getMessages_user(receiverId, lastMessageId, receiverType) { olderMessages ->
                val currentMessages = _messageList.value.orEmpty()
                val updatedMessages = olderMessages + currentMessages
                _messageList.postValue(updatedMessages)
            }
        }
    }

    fun editMessage(message: ChatItem, receiverType: String = CometChatConstants.RECEIVER_TYPE_USER) {
        val updatedMessage = TextMessage(
            message.senderUid,
            message.text,
            receiverType
        ).apply {
            id = message.messageId!!
        }

        CometChat.editMessage(updatedMessage, object : CometChat.CallbackListener<BaseMessage>() {
            override fun onSuccess(updatedMessage: BaseMessage) {
                if (updatedMessage is TextMessage) {
                    val updatedMessages = _messageList.value.orEmpty().map { msg ->
                        if (msg.messageId == updatedMessage.id) {
                            msg.copy(text = updatedMessage.text)
                        } else msg
                    }
                    _messageList.postValue(updatedMessages)
                }
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatViewModel", "Failed to edit message: ${e.message}")
            }
        })
    }

    fun updateMessageReaction(messageId: Long, reaction: String, isAdded: Boolean) {
        val updatedList = _messageList.value?.map { msg ->
            if (msg.messageId == messageId) {
                val updatedReactions = msg.reactions.toMutableList()

                if (isAdded && !updatedReactions.contains(reaction)) {
                    updatedReactions.add(reaction)
                } else if (!isAdded) {

                    updatedReactions.removeAll { it == reaction }
                }

                msg.copy(reactions = updatedReactions)
            } else msg
        }

        val updated = updatedList?.find { it.messageId == messageId }
        if (updated != null) {
            Log.d("ReactionDebug", "✅ Message $messageId updated with reactions: ${updated.reactions}")
        } else {
            Log.e("ReactionDebug", "❌ Message $messageId NOT FOUND in list: ${_messageList.value?.map { it.messageId }}")
        }

        _messageList.postValue(updatedList)
    }

    fun updateEditedMessage(editedMessage: TextMessage) {
        val updatedList = _messageList.value?.map { chatItem ->
            if (chatItem.messageId == editedMessage.id) {
                chatItem.copy(text = editedMessage.text, edited_at = editedMessage.editedAt)
            } else {
                chatItem
            }
        }
        Log.d("ChatViewModel", "Earlier List: {${_messageList.value.toString()}")

        _messageList.postValue(updatedList)
        Log.d("ChatViewModel", "Updated List: {${updatedList.toString()}")
    }

    fun handleMessageDeleted(deletedMessage: BaseMessage) {
        val updatedList = _messageList.value?.map { item ->
            if (item.messageId == deletedMessage.id) {
                val deletedText = if (deletedMessage.type == CometChatConstants.MESSAGE_TYPE_TEXT) {
                    "This message was deleted"
                } else {
                    "This media was deleted"
                }

                item.copy(
                    text = deletedText,
                    mediaUrl = null,
                    messageType = "Deleted ${deletedMessage.type.replaceFirstChar { it.uppercaseChar() }}",
                    isDeleted = true
                )
            } else {
                item
            }
        }
        _messageList.value = updatedList
    }

    fun deleteMessage(messageId: Long) {
        CometChat.deleteMessage(messageId, object : CometChat.CallbackListener<BaseMessage>() {
            override fun onSuccess(deletedMessage: BaseMessage) {
                val deletedText = if (deletedMessage.type == CometChatConstants.MESSAGE_TYPE_TEXT) {
                    "This message was deleted"
                } else {
                    "This media was deleted"
                }

                val updatedList = _messageList.value?.map { item ->
                    if (item.messageId == deletedMessage.id) {
                        item.copy(
                            text = deletedText,
                            mediaUrl = null,
                            messageType = "Deleted ${deletedMessage.type.replaceFirstChar { it.uppercaseChar() }}",
                            isDeleted = true
                        )
                    } else item
                }
                _messageList.postValue(updatedList)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatViewModel", "Failed to delete message: ${e.message}")
            }
        })
    }

    fun addReaction(messageId: Long, reaction: String) {
        CometChat.addReaction(messageId, reaction, object : CometChat.CallbackListener<BaseMessage>() {
            override fun onSuccess(updatedMessage: BaseMessage) {
                fetchReactions(messageId)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatViewModel", "Failed to add reaction: ${e.message}")
            }
        })
    }

    fun removeReaction(messageId: Long, reaction: String) {
        CometChat.removeReaction(messageId, reaction, object : CometChat.CallbackListener<BaseMessage>() {
            override fun onSuccess(updatedMessage: BaseMessage) {
                fetchReactions(messageId)
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatViewModel", "Failed to remove reaction: ${e.message}")
            }
        })
    }

    fun fetchReactions(messageId: Long, callback: ((List<Map<String, Any>>) -> Unit)? = null) {
        val request = ReactionsRequest.ReactionsRequestBuilder()
            .setMessageId(messageId)
            .build()
        request.fetchNext(object : CometChat.CallbackListener<List<Reaction>>() {
            override fun onSuccess(reactions: List<Reaction>) {
                val updatedMessages = _messageList.value.orEmpty().map { msg ->
                    if (msg.messageId == messageId) {
                        msg.copy(reactions = reactions.mapNotNull { it.reaction })
                    } else msg
                }
                _messageList.postValue(updatedMessages)
                callback?.invoke(reactions.map {
                    mapOf("reaction" to it.reaction)
                })
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatViewModel", "Failed to fetch reactions: ${e.message}")
                callback?.invoke(emptyList())
            }
        })
    }

    fun addRealtimeReactionListener(listenerId: String) {
        CometChat.addMessageListener(listenerId, object : CometChat.MessageListener() {
            override fun onMessageReactionAdded(event: ReactionEvent?) {
                super.onMessageReactionAdded(event)
                event?.parentMessageId?.let { fetchReactions(it) }
            }

            override fun onMessageReactionRemoved(event: ReactionEvent?) {
                super.onMessageReactionRemoved(event)
                event?.parentMessageId?.let { fetchReactions(it) }
            }
        })
    }

    fun removeRealtimeReactionListener(listenerId: String) {
        CometChat.removeMessageListener(listenerId)
    }

    fun addIncomingMessage(textMessage: TextMessage) {
        val updatedMessages = _messageList.value.orEmpty() + ChatItem(
            messageId = textMessage.id,
            text = textMessage.text,
            senderUid = textMessage.sender.uid,
            messageType = CometChatConstants.MESSAGE_TYPE_TEXT,
            isSentByUser = textMessage.sender.uid == CometChat.getLoggedInUser()?.uid,
            reactions = textMessage.reactions?.mapNotNull { it.reaction } ?: emptyList()
        )
        _messageList.postValue(updatedMessages)
    }

    fun addIncomingMediaMessage(mediaMessage: MediaMessage) {
        val fileUrl = mediaMessage.attachment?.fileName ?: return
        val updatedMessages = _messageList.value.orEmpty() + ChatItem(
            messageId = mediaMessage.id,
            text = fileUrl,
            senderUid = mediaMessage.sender.uid,
            messageType = mediaMessage.type,
            isSentByUser = mediaMessage.sender.uid == CometChat.getLoggedInUser()?.uid,
            reactions = mediaMessage.reactions?.mapNotNull { it.reaction } ?: emptyList()
        )
        _messageList.postValue(updatedMessages)
    }

    fun addIncomingCustomMessage(message: CustomMessage) {
        val sessionId = message.customData?.optString("sessionId") ?: return
        val callType = message.customData?.optString("callType") ?: return

        val chatItem = ChatItem(
            messageId = message.id,
            text = "${message.sender?.name} initiated a $callType call",
            senderUid = message.sender?.uid ?: "",
            isSentByUser = message.sender?.uid == CometChat.getLoggedInUser()?.uid,
            messageType = callType,
            sentAt = message.sentAt,
            sessionId = sessionId,
            callType = callType,
            isDeleted = false
        )

        val updatedList = _messageList.value.orEmpty() + chatItem
        _messageList.postValue(updatedList)
    }

    fun updateMessageReceipt(messageId: Long, status: String, timestamp: Long) {
        val updatedList = _messageList.value.orEmpty().map { msg ->
            if (msg.messageId == messageId) {
                when (status) {
                    "delivered" -> msg.copy(deliveryStatus = "delivered", deliveredAt = timestamp)
                    "read" -> msg.copy(deliveryStatus = "read", readAt = timestamp)
                    else -> msg
                }
            } else msg
        }
        _messageList.postValue(updatedList)
    }
}

