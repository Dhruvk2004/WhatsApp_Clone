package com.example.whatsapp_sdk_clone.data.model

data class UserItem(
    val uid: String?,
    val name: String?,
    val avatar: String?,
    var lastMessage: String?,
    var lastMessageTime: Long,
    val status: String?,
    var unreadMessageCount: Int
)

