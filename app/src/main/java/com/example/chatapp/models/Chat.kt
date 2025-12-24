package com.example.chatapp.models
// data tự động sinh các hàm gần giống Springboot
data class Chat(
    val id: String = "",
    val participants: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Map<String, Int> = emptyMap()
){
    constructor() : this("", emptyList(), "", 0L, emptyMap())
}