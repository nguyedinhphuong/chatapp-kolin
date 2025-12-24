package com.example.chatapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.models.Chat
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.utils.AvatarManager
import com.example.chatapp.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class ChatAdapter(
    private val onChatClick: (Chat) -> Unit
) : ListAdapter<Chat, ChatAdapter.ChatViewHolder>(ChatDiffCallback()) {

    private val authRepository = AuthRepository()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        private val tvLastMessage: TextView = itemView.findViewById(R.id.tvLastMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatar)

        fun bind(chat: Chat) {
            val currentUserId = authRepository.getCurrentUserId() ?: return
            val otherUserId = chat.participants.find { it != currentUserId } ?: return

            // Load user khác
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val doc = firestore.collection(Constants.USERS_COLLECTION)
                        .document(otherUserId)
                        .get()
                        .await()

                    val user = doc.toObject(User::class.java)

                    tvUsername.text = user?.username ?: "Unknown"

                    // Load avatar
                    val avatarRes = AvatarManager.getAvatarResource(user?.avatarId ?: 12)
                    ivAvatar.setImageResource(avatarRes)

                } catch (e: Exception) {
                    tvUsername.text = "Unknown"
                }
            }

            // Last message
            tvLastMessage.text = chat.lastMessage

            // Format time
            tvTime.text = formatTime(chat.lastMessageTime)

            // Click chat item
            itemView.setOnClickListener {
                onChatClick(chat)
            }
        }

        private fun formatTime(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < 60000 -> "Vừa xong"
                diff < 3600000 -> "${diff / 60000} phút"
                diff < 86400000 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
                else -> SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(timestamp))
            }
        }
    }

    class ChatDiffCallback : DiffUtil.ItemCallback<Chat>() {
        override fun areItemsTheSame(oldItem: Chat, newItem: Chat): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Chat, newItem: Chat): Boolean {
            return oldItem == newItem
        }
    }
}
