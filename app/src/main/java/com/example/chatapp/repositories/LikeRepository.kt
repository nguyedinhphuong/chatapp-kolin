// File: repositories/LikeRepository.kt
package com.example.chatapp.repositories

import com.example.chatapp.models.Like
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LikeRepository {

    private val firestore = FirebaseFirestore.getInstance()

    // ============================================================================
    // LIKE POST
    // ============================================================================

    suspend fun likePost(postId: String, userId: String): Result<Unit> {
        return try {
            // Check if already liked
            val existingLike = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .whereEqualTo("userId", userId)
                .get()
                .await()

            if (!existingLike.isEmpty) {
                return Result.failure(Exception("Đã like bài viết này"))
            }

            val likeId = UUID.randomUUID().toString()

            val like = Like(
                id = likeId,
                postId = postId,
                userId = userId,
                createdAt = System.currentTimeMillis()
            )

            // Save like
            firestore.collection("likes")
                .document(likeId)
                .set(like)
                .await()

            // Update post likes count
            firestore.collection("bookPosts")
                .document(postId)
                .update("likesCount", FieldValue.increment(1))
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // UNLIKE POST
    // ============================================================================

    suspend fun unlikePost(postId: String, userId: String): Result<Unit> {
        return try {
            val snapshot = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .whereEqualTo("userId", userId)
                .get()
                .await()

            if (snapshot.isEmpty) {
                return Result.failure(Exception("Chưa like bài viết này"))
            }

            val likeId = snapshot.documents.first().id

            // Delete like
            firestore.collection("likes")
                .document(likeId)
                .delete()
                .await()

            // Update post likes count
            firestore.collection("bookPosts")
                .document(postId)
                .update("likesCount", FieldValue.increment(-1))
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // KIỂM TRA ĐÃ LIKE CHƯA
    // ============================================================================

    suspend fun isLiked(postId: String, userId: String): Result<Boolean> {
        return try {
            val snapshot = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .whereEqualTo("userId", userId)
                .limit(1)
                .get()
                .await()

            Result.success(!snapshot.isEmpty)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // ĐẾM LIKES
    // ============================================================================

    suspend fun getLikesCount(postId: String): Result<Int> {
        return try {
            val snapshot = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .get()
                .await()

            Result.success(snapshot.size())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // LẤY DANH SÁCH NGƯỜI LIKE
    // ============================================================================

    suspend fun getLikers(postId: String): Result<List<String>> {
        return try {
            val snapshot = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .get()
                .await()

            val userIds = snapshot.documents
                .mapNotNull { it.toObject(Like::class.java)?.userId }

            Result.success(userIds)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}