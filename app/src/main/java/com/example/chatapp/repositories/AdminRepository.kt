// File: repositories/AdminRepository.kt
package com.example.chatapp.repositories

import com.example.chatapp.models.Admin
import com.example.chatapp.models.AdminStats
import com.example.chatapp.models.BookPost
import com.example.chatapp.models.ReportedContent
import com.example.chatapp.models.User
import com.example.chatapp.utils.Constants
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class AdminRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    // ============================================================================
    // ADMIN AUTHENTICATION
    // ============================================================================

    suspend fun adminLogin(email: String, password: String): Result<Admin> {
        return try {
            // Login with Firebase Auth
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID is null")

            // Check if user is admin
            val adminDoc = firestore.collection("admins")
                .document(userId)
                .get()
                .await()

            if (!adminDoc.exists()) {
                auth.signOut()
                throw Exception("Bạn không có quyền admin")
            }

            val admin = adminDoc.toObject(Admin::class.java)
                ?: throw Exception("Admin data not found")

            if (!admin.isActive) {
                auth.signOut()
                throw Exception("Tài khoản admin đã bị vô hiệu hóa")
            }

            // Update last login
            firestore.collection("admins")
                .document(userId)
                .update("lastLoginAt", System.currentTimeMillis())
                .await()

            Result.success(admin)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // DASHBOARD STATS
    // ============================================================================

    suspend fun getAdminStats(): Result<AdminStats> {
        return try {
            val now = System.currentTimeMillis()
            val todayStart = now - (now % 86400000) // Start of today

            // Count total users
            val usersSnapshot = firestore.collection(Constants.USERS_COLLECTION).get().await()
            val totalUsers = usersSnapshot.size()

            val todayNewUsers = usersSnapshot.documents.count {
                (it.getLong("createAt") ?: 0L) >= todayStart
            }

            // Count total posts
            val postsSnapshot = firestore.collection("bookPosts").get().await()
            val totalPosts = postsSnapshot.size()

            val todayNewPosts = postsSnapshot.documents.count {
                (it.getLong("createdAt") ?: 0L) >= todayStart
            }

            // Count total comments
            val commentsSnapshot = firestore.collection("comments").get().await()
            val totalComments = commentsSnapshot.size()

            // Count total likes
            val likesSnapshot = firestore.collection("likes").get().await()
            val totalLikes = likesSnapshot.size()

            // Count total chats
            val chatsSnapshot = firestore.collection(Constants.CHATS_COLLECTION).get().await()
            val totalChats = chatsSnapshot.size()

            // Count total friend requests
            val requestsSnapshot = firestore.collection("friendRequests").get().await()
            val totalFriendRequests = requestsSnapshot.size()

            val stats = AdminStats(
                totalUsers = totalUsers,
                totalPosts = totalPosts,
                totalComments = totalComments,
                totalLikes = totalLikes,
                totalChats = totalChats,
                totalFriendRequests = totalFriendRequests,
                todayNewUsers = todayNewUsers,
                todayNewPosts = todayNewPosts,
                lastUpdated = System.currentTimeMillis()
            )

            Result.success(stats)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // USER MANAGEMENT
    // ============================================================================

    suspend fun getAllUsers(limit: Int = 50): Result<List<User>> {
        return try {
            val snapshot = firestore.collection(Constants.USERS_COLLECTION)
                .orderBy("createAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            val users = snapshot.documents.mapNotNull { it.toObject(User::class.java) }
            Result.success(users)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchUsers(query: String): Result<List<User>> {
        return try {
            val snapshot = firestore.collection(Constants.USERS_COLLECTION)
                .get()
                .await()

            val users = snapshot.documents
                .mapNotNull { it.toObject(User::class.java) }
                .filter {
                    it.username.contains(query, ignoreCase = true) ||
                            it.email.contains(query, ignoreCase = true)
                }

            Result.success(users)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserDetails(userId: String): Result<User> {
        return try {
            val doc = firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .get()
                .await()

            val user = doc.toObject(User::class.java)
                ?: throw Exception("User not found")

            Result.success(user)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUser(userId: String): Result<Unit> {
        return try {
            // Delete user's posts
            val postsSnapshot = firestore.collection("bookPosts")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val batch = firestore.batch()
            postsSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }

            // Delete user's comments
            val commentsSnapshot = firestore.collection("comments")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            commentsSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }

            // Delete user's likes
            val likesSnapshot = firestore.collection("likes")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            likesSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }

            // Delete user document
            batch.delete(
                firestore.collection(Constants.USERS_COLLECTION).document(userId)
            )

            batch.commit().await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // POST MANAGEMENT
    // ============================================================================

    suspend fun getAllPosts(limit: Int = 50): Result<List<BookPost>> {
        return try {
            val snapshot = firestore.collection("bookPosts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            val posts = snapshot.documents.mapNotNull { it.toObject(BookPost::class.java) }
            Result.success(posts)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchPosts(query: String): Result<List<BookPost>> {
        return try {
            val snapshot = firestore.collection("bookPosts")
                .get()
                .await()

            val posts = snapshot.documents
                .mapNotNull { it.toObject(BookPost::class.java) }
                .filter {
                    it.title.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                }

            Result.success(posts)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            val batch = firestore.batch()
            // Delete post
            batch.delete(
                firestore.collection("bookPosts").document(postId)
            )
            // Delete likes
            val likesSnapshot = firestore.collection("likes")
                .whereEqualTo("postId", postId)
                .get()
                .await()
            likesSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            // Delete comments
            val commentsSnapshot = firestore.collection("comments")
                .whereEqualTo("postId", postId)
                .get()
                .await()

            commentsSnapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }

            batch.commit().await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // REPORTED CONTENT
    // ============================================================================

    suspend fun getReportedContent(): Result<List<ReportedContent>> {
        return try {
            val snapshot = firestore.collection("reportedContent")
                .whereEqualTo("status", "pending")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val reports = snapshot.documents.mapNotNull {
                it.toObject(ReportedContent::class.java)
            }

            Result.success(reports)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, adminId: String): Result<Unit> {
        return try {
            firestore.collection("reportedContent")
                .document(reportId)
                .update(
                    mapOf(
                        "status" to "resolved",
                        "resolvedAt" to System.currentTimeMillis(),
                        "resolvedBy" to adminId
                    )
                )
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectReport(reportId: String, adminId: String): Result<Unit> {
        return try {
            firestore.collection("reportedContent")
                .document(reportId)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "resolvedAt" to System.currentTimeMillis(),
                        "resolvedBy" to adminId
                    )
                )
                .await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // HELPER
    // ============================================================================

    fun getCurrentAdminId(): String? {
        return auth.currentUser?.uid
    }

    fun isAdminLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    suspend fun logout(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}