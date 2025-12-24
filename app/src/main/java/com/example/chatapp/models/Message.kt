package com.example.chatapp.models

import com.google.firebase.firestore.Exclude

data class Message(
    val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis(),

    // Message type
    val type: String = "text",

    // Image/File
    val imageUrl: String = "",
    val thumbnailUrl: String = "",
    val fileUrl: String = "",
    val fileName: String = "",
    val fileSize: Long = 0L,
    val fileType: String = "",

    // Status
    val isRead: Boolean = false,
    val readAt: Long = 0L,
    val isDelivered: Boolean = false,
    val deliveredAt: Long = 0L,

    // Delete control
    val isDeleted: Boolean = false,
    val deletedFor: List<String> = emptyList(),
    val deletedAt: Long = 0L,

    // Legacy fields - kiểu Any? để tránh crash với document cũ
    @get:Exclude val deleted: Any? = null,
    @get:Exclude val read: Any? = null,
    @get:Exclude val delivered: Any? = null,
    @get:Exclude val image: Any? = null,
    @get:Exclude val file: Any? = null,
    @get:Exclude val text: Any? = null
) {
    constructor() : this(
        "", "", "", "", 0L, "text",
        "", "", "", "", 0L, "",
        false, 0L, false, 0L,
        false, emptyList(), 0L,
        null, null, null, null, null, null
    )

    fun isImage() = type == "image"
    fun isFile() = type == "file"
    fun isText() = type == "text"

    fun isDeletedForUser(userId: String) = deletedFor.contains(userId)
}
