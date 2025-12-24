package com.example.chatapp.models

data class AdminStats(
    val totalUsers: Int = 0,
    val totalPosts: Int = 0,
    val totalComments: Int = 0,
    val totalLikes: Int = 0,
    val totalChats: Int = 0,
    val totalFriendRequests: Int = 0,
    val todayNewUsers: Int = 0,
    val todayNewPosts: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis()
){
    constructor() : this(0, 0, 0, 0, 0, 0, 0, 0, 0L)
}