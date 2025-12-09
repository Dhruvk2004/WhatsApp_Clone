package com.example.whatsapp_sdk_clone.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.whatsapp_sdk_clone.data.repository.ChatRepository

class ThreadViewModelFactory(private val repository: ChatRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ThreadViewModel::class.java)) {
            return ThreadViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}