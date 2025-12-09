package com.example.whatsapp_sdk_clone.viewmodels

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.cometchat.chat.models.BaseMessage
import com.cometchat.chat.models.TextMessage
import com.example.whatsapp_sdk_clone.data.repository.ChatRepository

class ThreadViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _threadMessages = MutableLiveData<List<TextMessage>>()
    val threadMessages: LiveData<List<TextMessage>> = _threadMessages

    fun fetchThreadMessages(parentMessageId: Long) {
        repository.getThreadMessages(parentMessageId) { messages ->
            _threadMessages.postValue(messages)
        }
    }

    fun sendThreadMessage(
        parentMessageId: Long,
        receiverId: String,
        text: String
    ) {
        Log.d("ThreadMessageFlow", "Inside Viewmodel: Sending Thread Message message: $text")
        repository.sendThreadMessage(parentMessageId, receiverId, text) { message ->
            message?.let {
                val updated = _threadMessages.value.orEmpty() + it
                _threadMessages.postValue(updated)
            }
        }
    }

    fun addThreadMessage(message: TextMessage) {
        val updated = _threadMessages.value.orEmpty() + message
        _threadMessages.postValue(updated)
    }

    fun editThreadMessage(message: BaseMessage) {
        if (message is TextMessage) {
            val updated = _threadMessages.value.orEmpty().map {
                if (it.id == message.id) message else it
            }
            _threadMessages.postValue(updated)
        }
    }

    fun removeThreadMessage(messageId: Long) {
        val updated = _threadMessages.value.orEmpty().filterNot { it.id == messageId }
        _threadMessages.postValue(updated)
    }
}