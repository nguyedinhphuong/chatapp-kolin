// File: models/FriendRequest.kt
package com.example.chatapp.models

data class FriendRequest(
    val id: String = "",
    val senderId: String = "",
    val senderUsername: String = "",
    val senderAvatarId: Int = 12,
    val receiverId: String = "",
    val receiverUsername: String = "",
    val receiverAvatarId: Int = 12,
    val status: String = "pending", // pending, accepted, rejected
    val createdAt: Long = System.currentTimeMillis(),
    val respondedAt: Long = 0L
) {
    constructor() : this("", "", "", 12, "", "", 12, "pending", 0L, 0L)

    fun isPending() = status == "pending"
    fun isAccepted() = status == "accepted"
    fun isRejected() = status == "rejected"
}