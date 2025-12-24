// File: adapters/AdminUserAdapter.kt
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
import java.text.SimpleDateFormat
import java.util.*

class AdminUserAdapter(
    private val onViewClick: (User) -> Unit = {},
    private val onDeleteClick: (User) -> Unit = {}
) : ListAdapter<User, AdminUserAdapter.ViewHolder>(UserDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_user, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatar)
        private val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        private val tvEmail: TextView = itemView.findViewById(R.id.tvEmail)
        private val tvStats: TextView = itemView.findViewById(R.id.tvStats)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvCreatedAt: TextView = itemView.findViewById(R.id.tvCreatedAt)
        private val btnView: Button = itemView.findViewById(R.id.btnView)
        private val btnDelete: Button = itemView.findViewById(R.id.btnDelete)

        fun bind(user: User) {
            // Avatar
            ivAvatar.setImageResource(AvatarManager.getAvatarResource(user.avatarId))

            // User info
            tvUsername.text = user.username
            tvEmail.text = user.email
            tvStats.text = "Friends: ${user.friendsCount} | Posts: ${user.postsCount}"

            // Status
            tvStatus.text = user.status.uppercase()
            tvStatus.setTextColor(
                itemView.context.getColor(
                    if (user.status == "online") R.color.green else R.color.gray
                )
            )

            // Created date
            tvCreatedAt.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(Date(user.createAt))

            // Click listeners
            btnView.setOnClickListener { onViewClick(user) }
            btnDelete.setOnClickListener { onDeleteClick(user) }
        }
    }

    class UserDiffCallback : DiffUtil.ItemCallback<User>() {
        override fun areItemsTheSame(oldItem: User, newItem: User): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: User, newItem: User): Boolean {
            return oldItem == newItem
        }
    }
}