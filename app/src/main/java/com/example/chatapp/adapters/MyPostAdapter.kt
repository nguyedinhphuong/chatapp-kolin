// File: adapters/MyPostsAdapter.kt
package com.example.chatapp.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.models.BookPost
import com.example.chatapp.utils.LocalStorageManager
import java.text.NumberFormat
import java.util.*

class MyPostsAdapter(
    private val context: Context,
    private val onPostClick: (BookPost) -> Unit = {},
    private val onEditClick: (BookPost) -> Unit = {},
    private val onDeleteClick: (BookPost) -> Unit = {},
    private val onMarkSoldClick: (BookPost) -> Unit = {}
) : ListAdapter<BookPost, MyPostsAdapter.ViewHolder>(MyPostsDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_my_post, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivImage: ImageView = itemView.findViewById(R.id.ivImage)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val btnMenu: ImageView = itemView.findViewById(R.id.btnMenu)
        private val tvLikesCount: TextView = itemView.findViewById(R.id.tvLikesCount)
        private val tvCommentsCount: TextView = itemView.findViewById(R.id.tvCommentsCount)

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
            tvPrice.text = formatPrice(post.price)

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

            // Click listeners
            itemView.setOnClickListener { onPostClick(post) }

            btnMenu.setOnClickListener { view ->
                showPopupMenu(view, post)
            }
        }

        private fun showPopupMenu(view: View, post: BookPost) {
            val popup = PopupMenu(context, view)
            popup.menuInflater.inflate(R.menu.menu_my_post, popup.menu)

            // Hide/show "Mark as Sold" based on status
            popup.menu.findItem(R.id.action_mark_sold)?.isVisible = post.isAvailable()

            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_edit -> {
                        onEditClick(post)
                        true
                    }
                    R.id.action_mark_sold -> {
                        onMarkSoldClick(post)
                        true
                    }
                    R.id.action_delete -> {
                        onDeleteClick(post)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }

        private fun formatPrice(price: Long): String {
            val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
            return "${formatter.format(price)}đ"
        }
    }

    class MyPostsDiffCallback : DiffUtil.ItemCallback<BookPost>() {
        override fun areItemsTheSame(oldItem: BookPost, newItem: BookPost): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BookPost, newItem: BookPost): Boolean {
            return oldItem == newItem
        }
    }
}