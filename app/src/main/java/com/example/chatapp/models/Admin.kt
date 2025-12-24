package com.example.chatapp.models

data class Admin(
    val id: String = "",
    val email: String = "",
    val username: String = "",
    val role: String = "admin",
    val avatarId: Int = 12,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLogin: Long = 0L,
    val isActive: Boolean = true
) {
    constructor() : this("", "", "", "admin", 12, 0L, 0L, true)
}