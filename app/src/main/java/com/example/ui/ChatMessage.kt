package com.example.ui

import com.example.data.Zekr
import com.example.data.HadithEvidence

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val isLoading: Boolean = false,
    val recordings: List<Zekr> = emptyList(),
    val evidence: List<HadithEvidence> = emptyList(),
    val sourceUrl: String? = null,
    val shareable: Boolean = false
)
