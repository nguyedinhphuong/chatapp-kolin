// File: adapters/FriendRequestAdapter.kt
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
import com.example.chatapp.models.FriendRequest
import com.example.chatapp.utils.AvatarManager
import java.text.SimpleDateFormat
import java.util.*

class FriendRequestAdapter(
    private val onAcceptClick: (FriendRequest) -> Unit = {},
    private val onRejectClick: (FriendRequest) -> Unit = {}
) : ListAdapter<FriendRequest, FriendRequestAdapter.ViewHolder>(FriendRequestDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_friend_request, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatar)
        private val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val btnAccept: Button = itemView.findViewById(R.id.btnAccept)
        private val btnReject: Button = itemView.findViewById(R.id.btnReject)

        fun bind(request: FriendRequest) {
            // Avatar
            ivAvatar.setImageResource(AvatarManager.getAvatarResource(request.senderAvatarId))

            // Sender info
            tvUsername.text = request.senderUsername
            tvTime.text = formatTime(request.createdAt)

            // Click listeners
            btnAccept.setOnClickListener { onAcceptClick(request) }
            btnReject.setOnClickListener { onRejectClick(request) }
        }

        private fun formatTime(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < 60_000 -> "Vừa xong"
                diff < 3600_000 -> "${diff / 60_000} phút trước"
                diff < 86400_000 -> "${diff / 3600_000} giờ trước"
                diff < 604800_000 -> "${diff / 86400_000} ngày trước"
                else -> SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestamp))
            }
        }
    }

    class FriendRequestDiffCallback : DiffUtil.ItemCallback<FriendRequest>() {
        override fun areItemsTheSame(oldItem: FriendRequest, newItem: FriendRequest): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: FriendRequest, newItem: FriendRequest): Boolean {
            return oldItem == newItem
        }
    }
}