// File: adapters/FriendAdapter.kt
package com.example.chatapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.models.User
import com.example.chatapp.utils.AvatarManager

class FriendAdapter(
    private val currentUserId: String,
    private val onChatClick: (User) -> Unit = {},
    private val onUnfriendClick: (User) -> Unit = {}
) : ListAdapter<User, FriendAdapter.ViewHolder>(FriendDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_friend, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatar)
        private val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        private val tvEmail: TextView = itemView.findViewById(R.id.tvEmail)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val statusIndicator: View = itemView.findViewById(R.id.statusIndicator)

        private val btnChat: View = itemView.findViewById(R.id.btnChat)
        private val btnUnfriend: View = itemView.findViewById(R.id.btnUnfriend)

        fun bind(user: User) {
            // Avatar
            ivAvatar.setImageResource(AvatarManager.getAvatarResource(user.avatarId))

            // User info
            tvUsername.text = user.username
            tvEmail.text = user.email

            // Status
            val isOnline = user.status == "online"
            tvStatus.text = if (isOnline) "Online" else "Offline"

            val statusColor = if (isOnline) R.color.green else R.color.gray
            tvStatus.setTextColor(itemView.context.getColor(statusColor))
            statusIndicator.backgroundTintList = itemView.context.getColorStateList(statusColor)

            // Click listeners
            btnChat.setOnClickListener { onChatClick(user) }
            btnUnfriend.setOnClickListener { onUnfriendClick(user) }
        }
    }

    class FriendDiffCallback : DiffUtil.ItemCallback<User>() {
        override fun areItemsTheSame(oldItem: User, newItem: User): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: User, newItem: User): Boolean {
            return oldItem == newItem
        }
    }
}