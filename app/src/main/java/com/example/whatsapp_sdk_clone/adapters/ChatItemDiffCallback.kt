package com.example.whatsapp_sdk_clone.adapters

import androidx.recyclerview.widget.DiffUtil
import com.example.whatsapp_sdk_clone.data.model.ChatItem

/**
 * DiffUtil.ItemCallback implementation for ChatItem.
 * Used by ChatAdapter and GroupChatAdapter for efficient RecyclerView updates.
 */
class ChatItemDiffCallback : DiffUtil.ItemCallback<ChatItem>() {

    /**
     * Checks if two items represent the same message by comparing messageId.
     * This determines if items are the same logical entity.
     */
    override fun areItemsTheSame(oldItem: ChatItem, newItem: ChatItem): Boolean {
        return oldItem.messageId == newItem.messageId
    }

    /**
     * Checks if the contents of two items are the same.
     * Compares all fields that affect the visual representation of the message.
     */
    override fun areContentsTheSame(oldItem: ChatItem, newItem: ChatItem): Boolean {
        return oldItem.text == newItem.text &&
               oldItem.reactions == newItem.reactions &&
               oldItem.deliveryStatus == newItem.deliveryStatus &&
               oldItem.edited_at == newItem.edited_at &&
               oldItem.isDeleted == newItem.isDeleted &&
               oldItem.mediaUrl == newItem.mediaUrl &&
               oldItem.sessionId == newItem.sessionId
    }

    /**
     * Returns a payload object representing the specific changes between old and new items.
     * This enables partial binding - only updating the changed views instead of rebinding the entire ViewHolder.
     * 
     * @return A Set<String> containing the names of changed fields, or null if full rebind is needed.
     */
    override fun getChangePayload(oldItem: ChatItem, newItem: ChatItem): Any? {
        val changes = mutableSetOf<String>()
        
        if (oldItem.text != newItem.text) changes.add("text")
        if (oldItem.reactions != newItem.reactions) changes.add("reactions")
        if (oldItem.deliveryStatus != newItem.deliveryStatus) changes.add("deliveryStatus")
        if (oldItem.edited_at != newItem.edited_at) changes.add("edited")
        if (oldItem.isDeleted != newItem.isDeleted) changes.add("isDeleted")
        if (oldItem.mediaUrl != newItem.mediaUrl) changes.add("mediaUrl")
        if (oldItem.sessionId != newItem.sessionId) changes.add("sessionId")
        
        return if (changes.isNotEmpty()) changes else null
    }
}
