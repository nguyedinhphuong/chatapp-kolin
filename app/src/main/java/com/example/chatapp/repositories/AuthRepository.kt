// File: repositories/AuthRepository.kt - UPDATED
package com.example.chatapp.repositories

import com.example.chatapp.models.User
import com.example.chatapp.utils.Constants
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    suspend fun register(
        email: String,
        password: String,
        username: String,
        avatarId: Int = 12
    ): Result<User> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID is null")
            val user = User(
                id = userId,
                email = email,
                username = username,
                avatarId = avatarId,  // NEW
                status = "online",
                createAt = System.currentTimeMillis()
            )
            try {
                firestore.collection(Constants.USERS_COLLECTION)
                    .document(userId)
                    .set(user)
                    .await()
                updateUserStatus(userId, "online")
            } catch (firestoreException: Exception) {
                auth.currentUser?.delete()?.await()
                throw Exception("Lỗi lưu thông tin: ${firestoreException.message}")
            }

            Result.success(user)
        } catch (e: Exception) {
            auth.signOut()
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID is null")

            val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .get()
                .await()

            val user = userDoc.toObject(User::class.java)
                ?: throw Exception("User not found in database")

            updateUserStatus(userId, "online")

            Result.success(user)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout(): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid
            if (userId != null) {
                updateUserStatus(userId, "offline")
            }
            auth.signOut()
            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun updateUserStatus(userId: String, status: String) {
        try {
            firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .update(
                    mapOf(
                        "status" to status,
                        "lastSeen" to System.currentTimeMillis()
                    )
                )
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun isLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    fun getCurrentUserEmail(): String? {
        return auth.currentUser?.email
    }
}