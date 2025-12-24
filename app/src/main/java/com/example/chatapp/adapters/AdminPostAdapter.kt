package com.example.chatapp.adapters

import android.content.Context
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
import com.example.chatapp.models.BookPost
import com.example.chatapp.utils.LocalStorageManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class AdminPostAdapter(
    private val context: Context,
    private val onViewClick: (BookPost) -> Unit = {},
    private val onDeleteClick: (BookPost) -> Unit = {}
) : ListAdapter<BookPost, AdminPostAdapter.ViewHolder>(PostDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_post, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivImage: ImageView = itemView.findViewById(R.id.ivImage)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvStats: TextView = itemView.findViewById(R.id.tvStats)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvCreatedAt: TextView = itemView.findViewById(R.id.tvCreatedAt)
        private val btnView: Button = itemView.findViewById(R.id.btnView)
        private val btnDelete: Button = itemView.findViewById(R.id.btnDelete)

        fun bind(post: BookPost) {
            // Load image
            val bitmap = LocalStorageManager.loadImage(context, post.imageUrl)
            if (bitmap != null) {
                ivImage.setImageBitmap(bitmap)
            } else {
                ivImage.setImageResource(R.drawable.ic_image)
            }

            // Post info
            tvTitle.text = post.title
            tvUsername.text = "By: ${post.username}"
            tvPrice.text = formatPrice(post.price)
            tvStats.text = "❤️ ${post.likesCount} | 💬 ${post.commentsCount}"

            // Status
            if (post.isSold()) {
                tvStatus.text = "ĐÃ BÁN"
                tvStatus.setBackgroundResource(R.drawable.bg_sold)
                tvStatus.visibility = View.VISIBLE
            } else {
                tvStatus.visibility = View.GONE
            }

            // Created date
            tvCreatedAt.text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(Date(post.createdAt))

            // Click listeners
            btnView.setOnClickListener { onViewClick(post) }
            btnDelete.setOnClickListener { onDeleteClick(post) }
        }

        private fun formatPrice(price: Long): String {
            val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
            return "${formatter.format(price)}đ"
        }
    }

    class PostDiffCallback : DiffUtil.ItemCallback<BookPost>() {
        override fun areItemsTheSame(oldItem: BookPost, newItem: BookPost): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BookPost, newItem: BookPost): Boolean {
            return oldItem == newItem
        }
    }
}
