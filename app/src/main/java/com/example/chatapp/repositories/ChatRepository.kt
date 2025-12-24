package com.example.chatapp.repositories

import com.example.chatapp.models.Chat
import com.example.chatapp.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ChatRepository {

    private val firestore = FirebaseFirestore.getInstance()

    fun getUserChatsFlow(userId: String): Flow<List<Chat>> = callbackFlow {
        val listener = firestore.collection(Constants.CHATS_COLLECTION)
            .whereArrayContains("participants", userId)
            .orderBy("lastMessageTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val chats = snapshot?.documents
                    ?.mapNotNull { it.toObject(Chat::class.java) }
                    ?: emptyList()

                trySend(chats)
            }

        awaitClose { listener.remove() }
    }

    // Lấy chat giữa 2 users
    suspend fun getChatBetweenUsers(userId1: String, userId2: String): Result<Chat?> {
        return try {
            val chatId = generateChatId(userId1, userId2)
            val snapshot = firestore.collection(Constants.CHATS_COLLECTION)
                .document(chatId)
                .get()
                .await()

            val chat = snapshot.toObject(Chat::class.java)
            Result.success(chat)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createOrUpdateChat(
        userId1: String,
        userId2: String,
        lastMessage: String
    ): Result<String> {
        return try {
            val chatId = generateChatId(userId1, userId2)
            val chatRef = firestore.collection(Constants.CHATS_COLLECTION).document(chatId)

            val chatDoc = chatRef.get().await()

            if (!chatDoc.exists()) {
                val newChat = hashMapOf(
                    "id" to chatId,
                    "participants" to listOf(userId1, userId2),
                    "lastMessage" to lastMessage,
                    "lastMessageTime" to System.currentTimeMillis(),
                    "unreadCount" to mapOf(userId1 to 0, userId2 to 0)
                )
                chatRef.set(newChat).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "lastMessage" to lastMessage,
                    "lastMessageTime" to System.currentTimeMillis()
                )
                chatRef.update(updates).await()
            }

            Result.success(chatId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Tạo ID cho chat
    private fun generateChatId(userId1: String, userId2: String): String {
        return if (userId1 < userId2) "${userId1}_${userId2}" else "${userId2}_${userId1}"
    }
}