// File: models/Comment.kt
package com.example.chatapp.models

data class Comment(
    val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatarId: Int = 12,
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    constructor() : this("", "", "", "", 12, "", 0L)
}