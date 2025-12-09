package com.example.whatsapp_sdk_clone.data.model

data class ChatItem(
    val messageId: Long,
    var text: String,
    var mediaUrl: String? = null,
    val senderUid: String,
    val isSentByUser: Boolean,
    val messageType: String? = null,
    val reactions: List<String> = emptyList(),
    val deliveryStatus: String? = "sent",
    val sentAt: Long? = 0,
    val deliveredAt: Long? = 0,
    val readAt: Long? = 0,
    val edited_at: Long? = null,
    val isDeleted: Boolean = false,
    val sessionId: String? = null,
    val callType: String? = null
)
