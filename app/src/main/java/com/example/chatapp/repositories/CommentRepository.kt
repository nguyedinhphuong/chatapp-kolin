// File: repositories/CommentRepository.kt
package com.example.chatapp.repositories

import com.example.chatapp.models.Comment
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CommentRepository {

    private val firestore = FirebaseFirestore.getInstance()

    // ============================================================================
    // THÊM COMMENT
    // ============================================================================

    suspend fun addComment(
        postId: String,
        userId: String,
        username: String,
        userAvatarId: Int,
        content: String
    ): Result<Comment> {
        return try {
            val commentId = UUID.randomUUID().toString()

            val comment = Comment(
                id = commentId,
                postId = postId,
                userId = userId,
                username = username,
                userAvatarId = userAvatarId,
                content = content,
                createdAt = System.currentTimeMillis()
            )

            // Save comment
            firestore.collection("comments")
                .document(commentId)
                .set(comment)
                .await()

            // Update post comments count
            firestore.collection("bookPosts")
                .document(postId)
                .update("commentsCount", FieldValue.increment(1))
                .await()

            Result.success(comment)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // XÓA COMMENT
    // ============================================================================

    suspend fun deleteComment(commentId: String, postId: String): Result<Unit> {
        return try {
            // Delete comment
            firestore.collection("comments")
                .document(commentId)
                .delete()
                .await()

            // Update post comments count
            firestore.collection("bookPosts")
                .document(postId)
                .update("commentsCount", FieldValue.increment(-1))
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // LẤY COMMENTS CỦA POST
    // ============================================================================

    fun getCommentsFlow(postId: String): Flow<List<Comment>> = callbackFlow {
        val listener = firestore.collection("comments")
            .whereEqualTo("postId", postId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val comments = snapshot?.documents
                    ?.mapNotNull { it.toObject(Comment::class.java) }
                    ?: emptyList()

                trySend(comments)
            }

        awaitClose { listener.remove() }
    }

    // ============================================================================
    // ĐẾM COMMENTS
    // ============================================================================

    suspend fun getCommentsCount(postId: String): Result<Int> {
        return try {
            val snapshot = firestore.collection("comments")
                .whereEqualTo("postId", postId)
                .get()
                .await()

            Result.success(snapshot.size())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}