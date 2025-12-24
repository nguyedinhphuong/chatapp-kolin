// File: models/Like.kt
package com.example.chatapp.models

data class Like(
    val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    constructor() : this("", "", "", 0L)
}