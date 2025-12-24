// File: models/BookPost.kt
package com.example.chatapp.models

data class BookPost(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatarId: Int = 12,

    // Book info
    val title: String = "",
    val description: String = "",
    val price: Long = 0L,
    val imageUrl: String = "",
    val thumbnailUrl: String = "",
    val category: String = "",
    val condition: String = "Mới",

    // Post status
    val status: String = "available", // available, sold

    // Engagement
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,

    // Timestamps
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    constructor() : this(
        "", "", "", 12,
        "", "", 0L, "", "", "", "Mới",
        "available",
        0, 0, 0,
        0L, 0L
    )

    fun isAvailable() = status == "available"
    fun isSold() = status == "sold"
}