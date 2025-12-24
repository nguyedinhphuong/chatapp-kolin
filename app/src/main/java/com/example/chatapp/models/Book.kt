// File: models/Book.kt
package com.example.chatapp.models

data class Book(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val category: String = "",
    val condition: String = "Mới", // "Mới", "Như mới", "Cũ"
    val description: String = "",
    val price: Long = 0L,
    val imageUrl: String = "",
    val thumbnailUrl: String = "",
    val ownerId: String = "",
    val status: String = "available", // "available", "sold"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    constructor() : this(
        "", "", "", "", "Mới", "", 0L, "", "", "", "available", 0L, 0L
    )
}