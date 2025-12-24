// File: adapters/BookPostAdapter.kt
package com.example.chatapp.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.models.BookPost
import com.example.chatapp.utils.AvatarManager
import com.example.chatapp.utils.LocalStorageManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class BookPostAdapter(
    private val context: Context,
    private val currentUserId: String,
    private val onLikeClick: (String, Boolean) -> Unit = { _, _ -> },
    private val onCommentClick: (String) -> Unit = {},
    private val onPostClick: (String) -> Unit = {},
    private val onUserClick: (String) -> Unit = {},
    private val onChatClick: (String) -> Unit = {}
) : ListAdapter<BookPost, BookPostAdapter.ViewHolder>(BookPostDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_book_post, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivUserAvatar: ImageView = itemView.findViewById(R.id.ivUserAvatar)
        private val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val ivBookImage: ImageView = itemView.findViewById(R.id.ivBookImage)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvCondition: TextView = itemView.findViewById(R.id.tvCondition)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        private val tvLikesCount: TextView = itemView.findViewById(R.id.tvLikesCount)
        private val tvCommentsCount: TextView = itemView.findViewById(R.id.tvCommentsCount)
        private val btnLike: ImageView = itemView.findViewById(R.id.btnLike)
        private val btnComment: ImageView = itemView.findViewById(R.id.btnComment)
        private val btnChat: TextView = itemView.findViewById(R.id.btnChat)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)

        fun bind(post: BookPost) {
            // User info
            ivUserAvatar.setImageResource(AvatarManager.getAvatarResource(post.userAvatarId))
            tvUsername.text = post.username
            tvTime.text = formatTime(post.createdAt)

            // Book image
            val bitmap = LocalStorageManager.loadImage(context, post.imageUrl)
            if (bitmap != null) {
                ivBookImage.setImageBitmap(bitmap)
            } else {
                ivBookImage.setImageResource(R.drawable.ic_image)
            }

            // Book info
            tvTitle.text = post.title
            tvPrice.text = formatPrice(post.price)
            tvCondition.text = post.condition
            tvDescription.text = post.description

            // Status
            if (post.isSold()) {
                tvStatus.visibility = View.VISIBLE
                tvStatus.text = "ĐÃ BÁN"
                tvStatus.setBackgroundResource(R.drawable.bg_sold)
            } else {
                tvStatus.visibility = View.GONE
            }

            // Engagement
            tvLikesCount.text = "${post.likesCount}"
            tvCommentsCount.text = "${post.commentsCount}"

            // TODO: Check if user liked
            // btnLike.setImageResource(if (isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart)

            // Click listeners
            ivUserAvatar.setOnClickListener { onUserClick(post.userId) }
            tvUsername.setOnClickListener { onUserClick(post.userId) }

            ivBookImage.setOnClickListener { onPostClick(post.id) }
            itemView.setOnClickListener { onPostClick(post.id) }

            btnLike.setOnClickListener {
                // TODO: Get actual like status
                onLikeClick(post.id, false)
            }

            btnComment.setOnClickListener { onCommentClick(post.id) }
            tvCommentsCount.setOnClickListener { onCommentClick(post.id) }

            // Hide chat button if it's current user's post
            if (post.userId == currentUserId) {
                btnChat.visibility = View.GONE
            } else {
                btnChat.visibility = View.VISIBLE
                btnChat.setOnClickListener { onChatClick(post.userId) }
            }
        }

        private fun formatTime(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < 60_000 -> "Vừa xong"
                diff < 3600_000 -> "${diff / 60_000}m"
                diff < 86400_000 -> "${diff / 3600_000}h"
                diff < 604800_000 -> "${diff / 86400_000}d"
                else -> SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestamp))
            }
        }

        private fun formatPrice(price: Long): String {
            val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
            return "${formatter.format(price)}đ"
        }
    }

    class BookPostDiffCallback : DiffUtil.ItemCallback<BookPost>() {
        override fun areItemsTheSame(oldItem: BookPost, newItem: BookPost): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BookPost, newItem: BookPost): Boolean {
            return oldItem == newItem
        }
    }
}