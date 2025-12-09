package com.example.whatsapp_sdk_clone.data.model

data class GroupItem(
    val guid: String,
    val name: String,
    val avatar: String?,
    val type: String,
    val hasPassword: Boolean = false,
    val lastMessage: String,
    val unreadCount: Int = 0,
    val joined: Boolean = false
)

