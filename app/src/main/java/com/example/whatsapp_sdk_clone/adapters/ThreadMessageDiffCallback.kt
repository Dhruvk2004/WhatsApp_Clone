package com.example.whatsapp_sdk_clone.adapters

import androidx.recyclerview.widget.DiffUtil
import com.cometchat.chat.models.BaseMessage
import com.cometchat.chat.models.TextMessage

/**
 * DiffUtil.ItemCallback implementation for BaseMessage.
 * Used by ThreadMessageAdapter for efficient RecyclerView updates.
 */
class ThreadMessageDiffCallback : DiffUtil.ItemCallback<BaseMessage>() {

    /**
     * Checks if two items represent the same message by comparing message id.
     * This determines if items are the same logical entity.
     */
    override fun areItemsTheSame(oldItem: BaseMessage, newItem: BaseMessage): Boolean {
        return oldItem.id == newItem.id
    }

    /**
     * Checks if the contents of two items are the same.
     * For TextMessage types, compares the text content.
     * For other message types, compares by id.
     */
    override fun areContentsTheSame(oldItem: BaseMessage, newItem: BaseMessage): Boolean {
        if (oldItem is TextMessage && newItem is TextMessage) {
            return oldItem.text == newItem.text
        }
        return oldItem.id == newItem.id
    }
}
