package com.example.chatapp.models

data class ReportedContent(
    val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val contentType: String = "", // post, comment, user, message
    val contentId: String = "",
    val reason: String = "",
    val description: String = "",
    val status: String = "pending", // pending, resolved, rejected
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long = 0L,
    val resolvedBy: String = ""
){
    constructor() : this("", "", "", "", "", "", "", "pending", 0L, 0L, "")
}