// File: models/User.kt - UPDATED FOR SOCIAL FEATURES
package com.example.chatapp.models

data class User(
    val id: String = "",
    val email: String = "",
    val username: String = "",
    val avatarId: Int = 12,
    val status: String = "offline",
    val bio: String = "",
    val lastSeen: Long = System.currentTimeMillis(),
    val isTyping: Boolean = false,
    val createAt: Long = System.currentTimeMillis(),
    val profileImage: String = "",

    // Social features
    val friendsList: List<String> = emptyList(),
    val friendRequestsSent: List<String> = emptyList(),
    val friendRequestsReceived: List<String> = emptyList(),
    val postsCount: Int = 0,
    val friendsCount: Int = 0
) {
    constructor() : this(
        "", "", "", 12, "offline", "", 0L, false, 0L, "",
        emptyList(), emptyList(), emptyList(), 0, 0
    )

    fun isFriend(userId: String) = friendsList.contains(userId)
    fun hasSentRequestTo(userId: String) = friendRequestsSent.contains(userId)
    fun hasReceivedRequestFrom(userId: String) = friendRequestsReceived.contains(userId)
}