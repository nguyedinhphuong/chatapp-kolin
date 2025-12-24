// File: repositories/BookPostRepository.kt
package com.example.chatapp.repositories

import android.content.Context
import android.net.Uri
import com.example.chatapp.models.BookPost
import com.example.chatapp.utils.Constants
import com.example.chatapp.utils.FileUtils
import com.example.chatapp.utils.LocalStorageManager
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BookPostRepository(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()

    // ============================================================================
    // TẠO BÀI VIẾT
    // ============================================================================

    suspend fun createPost(
        userId: String,
        username: String,
        userAvatarId: Int,
        title: String,
        description: String,
        price: Long,
        category: String,
        condition: String,
        imageUri: Uri
    ): Result<BookPost> {
        return try {
            // Compress and save image
            val imageBytes = FileUtils.compressImage(context, imageUri)
                ?: throw Exception("Không thể nén ảnh")

            val thumbnailBytes = FileUtils.createThumbnail(context, imageUri)

            val imagePath = LocalStorageManager.saveImage(context, imageBytes)
                ?: throw Exception("Không thể lưu ảnh")

            val thumbnailPath = if (thumbnailBytes != null) {
                LocalStorageManager.saveThumbnail(context, thumbnailBytes) ?: ""
            } else ""

            // Create post
            val postId = UUID.randomUUID().toString()

            val post = BookPost(
                id = postId,
                userId = userId,
                username = username,
                userAvatarId = userAvatarId,
                title = title,
                description = description,
                price = price,
                imageUrl = imagePath,
                thumbnailUrl = thumbnailPath,
                category = category,
                condition = condition,
                status = "available",
                createdAt = System.currentTimeMillis()
            )

            // Save to Firestore
            firestore.collection("bookPosts")
                .document(postId)
                .set(post)
                .await()

            // Update user posts count
            firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .update("postsCount", FieldValue.increment(1))
                .await()

            Result.success(post)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // CẬP NHẬT BÀI VIẾT
    // ============================================================================

    suspend fun updatePost(
        postId: String,
        title: String,
        description: String,
        price: Long,
        category: String,
        condition: String,
        status: String
    ): Result<Unit> {
        return try {
            firestore.collection("bookPosts")
                .document(postId)
                .update(
                    mapOf(
                        "title" to title,
                        "description" to description,
                        "price" to price,
                        "category" to category,
                        "condition" to condition,
                        "status" to status,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // XÓA BÀI VIẾT
    // ============================================================================

    suspend fun deletePost(postId: String, userId: String): Result<Unit> {
        return try {
            val postDoc = firestore.collection("bookPosts")
                .document(postId)
                .get()
                .await()
            val post = postDoc.toObject(BookPost::class.java)
            post?.let {
                if (it.imageUrl.isNotEmpty()) {
                    LocalStorageManager.deleteFile(context, it.imageUrl)
                }
                if (it.thumbnailUrl.isNotEmpty()) {
                    LocalStorageManager.deleteFile(context, it.thumbnailUrl)
                }
            }
            firestore.collection("bookPosts")
                .document(postId)
                .delete()
                .await()
            // Delete associated likes
            val likesSnapshot = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .get()
                .await()
            val batch = firestore.batch()
            likesSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            val commentsSnapshot = firestore.collection("comments")
                .whereEqualTo("postId", postId)
                .get()
                .await()
            commentsSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.commit().await()
            // Update user posts count
            firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .update("postsCount", FieldValue.increment(-1))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // LẤY BÀI VIẾT CỦA BẠN BÈ (NEWSFEED)
    // ============================================================================

    fun getNewsfeedFlow(friendIds: List<String>): Flow<List<BookPost>> = callbackFlow {
        if (friendIds.isEmpty()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        // Split into chunks of 10 (Firestore limit)
        val listeners = friendIds.chunked(10).map { chunk ->
            firestore.collection("bookPosts")
                .whereIn("userId", chunk)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    val posts = snapshot?.documents
                        ?.mapNotNull { it.toObject(BookPost::class.java) }
                        ?: emptyList()

                    trySend(posts)
                }
        }

        awaitClose { listeners.forEach { it.remove() } }
    }

    // ============================================================================
    // LẤY BÀI VIẾT CỦA MỘT USER
    // ============================================================================

    fun getUserPostsFlow(userId: String): Flow<List<BookPost>> = callbackFlow {
        val listener = firestore.collection("bookPosts")
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val posts = snapshot?.documents
                    ?.mapNotNull { it.toObject(BookPost::class.java) }
                    ?: emptyList()

                trySend(posts)
            }

        awaitClose { listener.remove() }
    }

    // ============================================================================
    // LẤY CHI TIẾT BÀI VIẾT
    // ============================================================================

    suspend fun getPost(postId: String): Result<BookPost?> {
        return try {
            val doc = firestore.collection("bookPosts")
                .document(postId)
                .get()
                .await()

            val post = doc.toObject(BookPost::class.java)
            Result.success(post)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // ĐÁNH DẤU ĐÃ BÁN
    // ============================================================================

    suspend fun markAsSold(postId: String): Result<Unit> {
        return try {
            firestore.collection("bookPosts")
                .document(postId)
                .update(
                    mapOf(
                        "status" to "sold",
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}