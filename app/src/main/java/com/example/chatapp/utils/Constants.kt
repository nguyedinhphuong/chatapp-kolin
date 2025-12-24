// File: utils/Constants.kt
package com.example.chatapp.utils

object Constants {
    // Firebase Collections
    const val USERS_COLLECTION = "users"
    const val MESSAGES_COLLECTION = "messages"
    const val CHATS_COLLECTION = "chats"
    const val BOOK_POSTS_COLLECTION = "bookPosts"
    const val COMMENTS_COLLECTION = "comments"
    const val LIKES_COLLECTION = "likes"
    const val FRIEND_REQUESTS_COLLECTION = "friendRequests"

    // Intent Keys
    const val KEY_RECEIVER_ID = "receiverId"
    const val KEY_POST_ID = "postId"
    const val KEY_USER_ID = "userId"

    // SharedPreferences Keys
    const val PREF_NAME = "chat_app_prefs"
    const val KEY_IS_LOGGED_IN = "isLoggedIn"
    const val KEY_USER_ID_PREF = "userId"
    const val KEY_USER_EMAIL = "userEmail"

    // File Size Limits (in MB)
    const val MAX_IMAGE_SIZE_MB = 10
    const val MAX_FILE_SIZE_MB = 20

    // Pagination
    const val MESSAGES_PAGE_SIZE = 50
    const val POSTS_PAGE_SIZE = 20
    const val COMMENTS_PAGE_SIZE = 50

    // Image Quality
    const val IMAGE_COMPRESSION_QUALITY = 80
    const val THUMBNAIL_SIZE = 300

    // Friend Request Status
    const val STATUS_PENDING = "pending"
    const val STATUS_ACCEPTED = "accepted"
    const val STATUS_REJECTED = "rejected"

    // Post Status
    const val POST_STATUS_AVAILABLE = "available"
    const val POST_STATUS_SOLD = "sold"

    // User Status
    const val USER_STATUS_ONLINE = "online"
    const val USER_STATUS_OFFLINE = "offline"

    // Message Types
    const val MESSAGE_TYPE_TEXT = "text"
    const val MESSAGE_TYPE_IMAGE = "image"
    const val MESSAGE_TYPE_FILE = "file"

    // Categories
    val BOOK_CATEGORIES = listOf(
        "Công nghệ",
        "Văn học",
        "Kinh tế",
        "Khoa học",
        "Nghệ thuật",
        "Ngoại ngữ",
        "Thiếu nhi",

        "Khác"
    )

    // Conditions
    val BOOK_CONDITIONS = listOf(
        "Mới",
        "Như mới",
        "Cũ"
    )
}