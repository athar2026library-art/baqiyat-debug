package com.example.ui

import com.example.data.Zekr

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val isLoading: Boolean = false,
    val recordings: List<Zekr> = emptyList()
)
