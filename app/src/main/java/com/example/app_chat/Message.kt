package com.example.app_chat

data class Message(
    val user: String = "",
    val text: String = "",
    val time: Long = 0L
)