package com.example.whatsapp_sdk_clone.data.interfaces

import com.example.whatsapp_sdk_clone.data.model.ChatItem

interface MessageActionListener {
    fun onEditMessage(message: ChatItem)
    fun onDeleteMessage(messageId: Long?)
    fun onReactMessage(messageId: Long, reaction: String)
    fun onRemoveReaction(messageId: Long, reaction: String)
    fun onReplyMessage(message: ChatItem)
    fun onCopyMessage(text: String)
}