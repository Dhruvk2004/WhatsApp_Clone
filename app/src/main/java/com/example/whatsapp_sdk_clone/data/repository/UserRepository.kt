package com.example.whatsapp_sdk_clone.data.repository

import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.UsersRequest
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.User

class UserRepository {
    private val limit = 10
    private val usersRequest: UsersRequest = UsersRequest.UsersRequestBuilder()
        .setLimit(limit)
        .build()

    fun fetchNextUsers(onComplete: (List<User>) -> Unit, onError: (String) -> Unit) {
        usersRequest.fetchNext(object : CometChat.CallbackListener<List<User>>() {
            override fun onSuccess(users: List<User>) = onComplete(users)
            override fun onError(e: CometChatException) = onError(e.message ?: "Unknown error")
        })
    }
}