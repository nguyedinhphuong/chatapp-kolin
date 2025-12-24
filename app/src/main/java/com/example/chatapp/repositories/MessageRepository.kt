// File: repositories/MessageRepository.kt - LOCAL STORAGE VERSION
package com.example.chatapp.repositories

import android.content.Context
import android.net.Uri
import com.example.chatapp.models.Message
import com.example.chatapp.utils.Constants
import com.example.chatapp.utils.LocalStorageManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MessageRepository(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()

    // ============================================================================
    // GỬI TIN NHẮN TEXT
    // ============================================================================

    suspend fun sendMessage(
        senderId: String,
        receiverId: String,
        message: String
    ): Result<Message> {
        return try {
            val messageId = firestore.collection(Constants.MESSAGES_COLLECTION)
                .document().id

            val newMessage = Message(
                id = messageId,
                senderId = senderId,
                receiverId = receiverId,
                message = message,
                timestamp = System.currentTimeMillis(),
                type = "text"
            )

            firestore.collection(Constants.MESSAGES_COLLECTION)
                .document(messageId)
                .set(newMessage)
                .await()

            updateLastMessage(senderId, receiverId, message, "text")

            Result.success(newMessage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // GỬI ẢNH - LƯU VÀO LOCAL STORAGE
    // ============================================================================

    suspend fun sendImageMessage(
        senderId: String,
        receiverId: String,
        imageBytes: ByteArray,
        thumbnailBytes: ByteArray?,
        caption: String = ""
    ): Result<Message> {
        return try {
            val messageId = UUID.randomUUID().toString()

            // Lưu ảnh vào local storage
            val imagePath = LocalStorageManager.saveImage(context, imageBytes)
                ?: throw Exception("Không thể lưu ảnh")

            // Lưu thumbnail
            val thumbnailPath = if (thumbnailBytes != null) {
                LocalStorageManager.saveThumbnail(context, thumbnailBytes) ?: ""
            } else ""

            val newMessage = Message(
                id = messageId,
                senderId = senderId,
                receiverId = receiverId,
                message = caption,
                timestamp = System.currentTimeMillis(),
                type = "image",
                imageUrl = imagePath,  // Path thay vì URL
                thumbnailUrl = thumbnailPath
            )

            firestore.collection(Constants.MESSAGES_COLLECTION)
                .document(messageId)
                .set(newMessage)
                .await()

            updateLastMessage(senderId, receiverId, "📷 Ảnh", "image")

            Result.success(newMessage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // GỬI FILE - LƯU VÀO LOCAL STORAGE
    // ============================================================================

    suspend fun sendFileMessage(
        senderId: String,
        receiverId: String,
        fileUri: Uri,
        fileName: String,
        fileSize: Long,
        fileType: String
    ): Result<Message> {
        return try {
            val messageId = UUID.randomUUID().toString()

            // Lưu file vào local storage
            val filePath = LocalStorageManager.saveFile(context, fileUri, fileName)
                ?: throw Exception("Không thể lưu file")

            val newMessage = Message(
                id = messageId,
                senderId = senderId,
                receiverId = receiverId,
                message = "",
                timestamp = System.currentTimeMillis(),
                type = "file",
                fileUrl = filePath,  // Path thay vì URL
                fileName = fileName,
                fileSize = fileSize,
                fileType = fileType
            )

            firestore.collection(Constants.MESSAGES_COLLECTION)
                .document(messageId)
                .set(newMessage)
                .await()

            updateLastMessage(senderId, receiverId, "📎 $fileName", "file")

            Result.success(newMessage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // LẤY TIN NHẮN REAL-TIME
    // ============================================================================

    fun getMessagesFlow(userId1: String, userId2: String): Flow<List<Message>> = callbackFlow {
        val listener = firestore.collection(Constants.MESSAGES_COLLECTION)
            .whereIn("senderId", listOf(userId1, userId2))
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents
                    ?.mapNotNull { it.toObject(Message::class.java) }
                    ?.filter {
                        (it.senderId == userId1 && it.receiverId == userId2) ||
                                (it.senderId == userId2 && it.receiverId == userId1)
                    }
                    ?.filter { !it.isDeletedForUser(userId1) }
                    ?: emptyList()

                trySend(messages)
            }

        awaitClose { listener.remove() }
    }

    // ============================================================================
    // ĐÁNH DẤU ĐÃ ĐỌC
    // ============================================================================

    suspend fun markMessagesAsRead(receiverId: String, senderId: String): Result<Unit> {
        return try {
            val snapshot = firestore.collection(Constants.MESSAGES_COLLECTION)
                .whereEqualTo("senderId", senderId)
                .whereEqualTo("receiverId", receiverId)
                .whereEqualTo("isRead", false)
                .get()
                .await()

            val batch = firestore.batch()
            snapshot.documents.forEach { doc ->
                batch.update(doc.reference, mapOf(
                    "isRead" to true,
                    "readAt" to System.currentTimeMillis()
                ))
            }
            batch.commit().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // XÓA TIN NHẮN
    // ============================================================================

    suspend fun deleteMessage(messageId: String, userId: String, deleteForEveryone: Boolean): Result<Unit> {
        return try {
            val messageRef = firestore.collection(Constants.MESSAGES_COLLECTION).document(messageId)
            val doc = messageRef.get().await()
            val message = doc.toObject(Message::class.java)

            if (deleteForEveryone) {
                // Xóa file local nếu có
                message?.let {
                    if (it.imageUrl.isNotEmpty()) {
                        LocalStorageManager.deleteFile(context, it.imageUrl)
                        if (it.thumbnailUrl.isNotEmpty()) {
                            LocalStorageManager.deleteFile(context, it.thumbnailUrl)
                        }
                    }
                    if (it.fileUrl.isNotEmpty()) {
                        LocalStorageManager.deleteFile(context, it.fileUrl)
                    }
                }

                messageRef.update(
                    mapOf(
                        "isDeleted" to true,
                        "deletedAt" to System.currentTimeMillis(),
                        "message" to "Tin nhắn đã được thu hồi"
                    )
                ).await()
            } else {
                val deletedFor = doc.get("deletedFor") as? List<String> ?: emptyList()
                messageRef.update("deletedFor", deletedFor + userId).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // CẬP NHẬT LAST MESSAGE
    // ============================================================================

    private suspend fun updateLastMessage(
        userId1: String,
        userId2: String,
        message: String,
        messageType: String
    ) {
        try {
            val chatId = generateChatId(userId1, userId2)
            val chatRef = firestore.collection(Constants.CHATS_COLLECTION).document(chatId)

            val chatDoc = chatRef.get().await()

            if (!chatDoc.exists()) {
                val newChat = hashMapOf(
                    "id" to chatId,
                    "participants" to listOf(userId1, userId2),
                    "lastMessage" to message,
                    "lastMessageType" to messageType,
                    "lastMessageTime" to System.currentTimeMillis(),
                    "unreadCount" to mapOf(userId1 to 0, userId2 to 1),
                    "isPinned" to mapOf(userId1 to false, userId2 to false)
                )
                chatRef.set(newChat).await()
            } else {
                val unreadCount = chatDoc.get("unreadCount") as? Map<String, Any> ?: emptyMap()
                val currentCount = (unreadCount[userId2] as? Long)?.toInt() ?: 0

                val updates = hashMapOf<String, Any>(
                    "lastMessage" to message,
                    "lastMessageType" to messageType,
                    "lastMessageTime" to System.currentTimeMillis(),
                    "unreadCount.$userId2" to (currentCount + 1)
                )
                chatRef.update(updates).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun resetUnreadCount(chatId: String, userId: String): Result<Unit> {
        return try {
            firestore.collection(Constants.CHATS_COLLECTION)
                .document(chatId)
                .update("unreadCount.$userId", 0)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun generateChatId(userId1: String, userId2: String): String {
        return if (userId1 < userId2) "${userId1}_${userId2}" else "${userId2}_${userId1}"
    }
}