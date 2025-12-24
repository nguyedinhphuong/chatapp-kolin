// File: repositories/FriendRepository.kt
package com.example.chatapp.repositories

import com.example.chatapp.models.FriendRequest
import com.example.chatapp.models.User
import com.example.chatapp.utils.Constants
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FriendRepository {

    private val firestore = FirebaseFirestore.getInstance()

    // ============================================================================
    // TÌM USER BẰNG EMAIL
    // ============================================================================

    suspend fun searchUserByEmail(email: String): Result<User?> {
        return try {
            val snapshot = firestore.collection(Constants.USERS_COLLECTION)
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .await()

            val user = snapshot.documents.firstOrNull()?.toObject(User::class.java)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // GỬI LỜI MỜI KẾT BẠN
    // ============================================================================

    suspend fun sendFriendRequest(
        senderId: String,
        senderUsername: String,
        senderAvatarId: Int,
        receiverId: String,
        receiverUsername: String,
        receiverAvatarId: Int
    ): Result<FriendRequest> {
        return try {
            // Kiểm tra đã gửi chưa
            val existingRequest = firestore.collection("friendRequests")
                .whereEqualTo("senderId", senderId)
                .whereEqualTo("receiverId", receiverId)
                .whereEqualTo("status", "pending")
                .get()
                .await()
            if (!existingRequest.isEmpty) {
                return Result.failure(Exception("Đã gửi lời mời trước đó"))
            }
            val requestId = firestore.collection("friendRequests").document().id
            val friendRequest = FriendRequest(
                id = requestId,
                senderId = senderId,
                senderUsername = senderUsername,
                senderAvatarId = senderAvatarId,
                receiverId = receiverId,
                receiverUsername = receiverUsername,
                receiverAvatarId = receiverAvatarId,
                status = "pending",
                createdAt = System.currentTimeMillis()
            )
            val batch = firestore.batch()

            //Lưu request
            val requestRef = firestore.collection("friendRequests").document(requestId)
            batch.set(requestRef, friendRequest)

            //  Cập nhật người gửi
            val senderRef = firestore.collection(Constants.USERS_COLLECTION).document(senderId)
            batch.update(senderRef, "friendRequestsSent", FieldValue.arrayUnion(receiverId))

            // Cập nhật người nhận
            val receiverRef = firestore.collection(Constants.USERS_COLLECTION).document(receiverId)
            batch.update(receiverRef, "friendRequestsReceived", FieldValue.arrayUnion(senderId))

            // THỰC THI (Commit)
            // Chỉ gọi await() một lần duy nhất tại đây.
            // Nếu mạng rớt ở đây, CẢ 3 thao tác trên đều KHÔNG được lưu -> Đảm bảo an toàn dữ liệu.
            batch.commit().await()

            Result.success(friendRequest)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

//            // Lưu request
//            firestore.collection("friendRequests")
//                .document(requestId)
//                .set(friendRequest)
//                .await()
//            // Cập nhật user
//            firestore.collection(Constants.USERS_COLLECTION)
//                .document(senderId)
//                .update("friendRequestsSent", FieldValue.arrayUnion(receiverId))
//                .await()
//            firestore.collection(Constants.USERS_COLLECTION)
//                .document(receiverId)
//                .update("friendRequestsReceived", FieldValue.arrayUnion(senderId))
//                .await()
//            Result.success(friendRequest)
    // ============================================================================
    // CHẤP NHẬN LỜI MỜI
    // ============================================================================

    suspend fun acceptFriendRequest(requestId: String): Result<Unit> {
        return try {
            val requestDoc = firestore.collection("friendRequests")
                .document(requestId)
                .get()
                .await()

            val request = requestDoc.toObject(FriendRequest::class.java)
                ?: return Result.failure(Exception("Request không tồn tại"))

            // Update request status
            firestore.collection("friendRequests")
                .document(requestId)
                .update(
                    mapOf(
                        "status" to "accepted",
                        "respondedAt" to System.currentTimeMillis()
                    )
                )
                .await()

            // Add to friends list
            firestore.collection(Constants.USERS_COLLECTION)
                .document(request.senderId)
                .update(
                    mapOf(
                        "friendsList" to FieldValue.arrayUnion(request.receiverId),
                        "friendsCount" to FieldValue.increment(1)
                    )
                )
                .await()

            firestore.collection(Constants.USERS_COLLECTION)
                .document(request.receiverId)
                .update(
                    mapOf(
                        "friendsList" to FieldValue.arrayUnion(request.senderId),
                        "friendsCount" to FieldValue.increment(1)
                    )
                )
                .await()

            // Remove from pending lists
            firestore.collection(Constants.USERS_COLLECTION)
                .document(request.senderId)
                .update("friendRequestsSent", FieldValue.arrayRemove(request.receiverId))
                .await()

            firestore.collection(Constants.USERS_COLLECTION)
                .document(request.receiverId)
                .update("friendRequestsReceived", FieldValue.arrayRemove(request.senderId))
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // TỪ CHỐI LỜI MỜI
    // ============================================================================

    suspend fun rejectFriendRequest(requestId: String): Result<Unit> {
        return try {
            val requestDoc = firestore.collection("friendRequests")
                .document(requestId)
                .get()
                .await()

            val request = requestDoc.toObject(FriendRequest::class.java)
                ?: return Result.failure(Exception("Request không tồn tại"))

            // Update request status
            firestore.collection("friendRequests")
                .document(requestId)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "respondedAt" to System.currentTimeMillis()
                    )
                )
                .await()

            // Remove from pending lists
            firestore.collection(Constants.USERS_COLLECTION)
                .document(request.senderId)
                .update("friendRequestsSent", FieldValue.arrayRemove(request.receiverId))
                .await()

            firestore.collection(Constants.USERS_COLLECTION)
                .document(request.receiverId)
                .update("friendRequestsReceived", FieldValue.arrayRemove(request.senderId))
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // LẤY DANH SÁCH LỜI MỜI NHẬN ĐƯỢC
    // ============================================================================

    fun getReceivedRequestsFlow(userId: String): Flow<List<FriendRequest>> = callbackFlow {
        val listener = firestore.collection("friendRequests")
            .whereEqualTo("receiverId", userId)
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val requests = snapshot?.documents
                    ?.mapNotNull { it.toObject(FriendRequest::class.java) }
                    ?: emptyList()

                trySend(requests)
            }

        awaitClose { listener.remove() }
    }

    // ============================================================================
    // LẤY DANH SÁCH BẠN BÈ
    // ============================================================================

    suspend fun getFriends(userId: String): Result<List<User>> {
        return try {
            val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .get()
                .await()

            val friendIds = userDoc.get("friendsList") as? List<String> ?: emptyList()

            if (friendIds.isEmpty()) {
                return Result.success(emptyList())
            }

            // Firestore "in" query giới hạn 10 items, nên phải split
            val friends = mutableListOf<User>()
            friendIds.chunked(10).forEach { chunk ->
                val snapshot = firestore.collection(Constants.USERS_COLLECTION)
                    .whereIn("id", chunk)
                    .get()
                    .await()

                friends.addAll(
                    snapshot.documents.mapNotNull { it.toObject(User::class.java) }
                )
            }

            Result.success(friends)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ============================================================================
    // XÓA BẠN
    // ============================================================================

    suspend fun removeFriend(userId: String, friendId: String): Result<Unit> {
        return try {
            // Remove from both users
            firestore.collection(Constants.USERS_COLLECTION)
                .document(userId)
                .update(
                    mapOf(
                        "friendsList" to FieldValue.arrayRemove(friendId),
                        "friendsCount" to FieldValue.increment(-1)
                    )
                )
                .await()

            firestore.collection(Constants.USERS_COLLECTION)
                .document(friendId)
                .update(
                    mapOf(
                        "friendsList" to FieldValue.arrayRemove(userId),
                        "friendsCount" to FieldValue.increment(-1)
                    )
                )
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}