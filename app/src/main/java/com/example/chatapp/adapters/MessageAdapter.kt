// File: adapters/MessageAdapter.kt - LOCAL STORAGE VERSION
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
import com.example.chatapp.models.Message
import com.example.chatapp.utils.LocalStorageManager
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter(
    private val context: Context,
    private val currentUserId: String,
    private val onImageClick: (String) -> Unit = {},
    private val onFileClick: (String, String) -> Unit = { _, _ -> },
    private val onMessageLongClick: (Message) -> Unit = {}
) : ListAdapter<Message, RecyclerView.ViewHolder>(MessageDiffCallback()) {

    companion object {
        private const val VIEW_TYPE_TEXT_SENT = 1
        private const val VIEW_TYPE_TEXT_RECEIVED = 2
        private const val VIEW_TYPE_IMAGE_SENT = 3
        private const val VIEW_TYPE_IMAGE_RECEIVED = 4
        private const val VIEW_TYPE_FILE_SENT = 5
        private const val VIEW_TYPE_FILE_RECEIVED = 6
    }

    override fun getItemViewType(position: Int): Int {
        val message = getItem(position)
        val isSent = message.senderId == currentUserId

        return when {
            message.isText() -> if (isSent) VIEW_TYPE_TEXT_SENT else VIEW_TYPE_TEXT_RECEIVED
            message.isImage() -> if (isSent) VIEW_TYPE_IMAGE_SENT else VIEW_TYPE_IMAGE_RECEIVED
            message.isFile() -> if (isSent) VIEW_TYPE_FILE_SENT else VIEW_TYPE_FILE_RECEIVED
            else -> VIEW_TYPE_TEXT_SENT
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_TEXT_SENT -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_sent, parent, false)
                TextMessageViewHolder(view)
            }
            VIEW_TYPE_TEXT_RECEIVED -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_received, parent, false)
                TextMessageViewHolder(view)
            }
            VIEW_TYPE_IMAGE_SENT, VIEW_TYPE_IMAGE_RECEIVED -> {
                val layoutId = if (viewType == VIEW_TYPE_IMAGE_SENT) {
                    R.layout.item_message_image_sent
                } else {
                    R.layout.item_message_image_received
                }
                val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
                ImageMessageViewHolder(view)
            }
            VIEW_TYPE_FILE_SENT, VIEW_TYPE_FILE_RECEIVED -> {
                val layoutId = if (viewType == VIEW_TYPE_FILE_SENT) {
                    R.layout.item_message_file_sent
                } else {
                    R.layout.item_message_file_received
                }
                val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
                FileMessageViewHolder(view)
            }
            else -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_sent, parent, false)
                TextMessageViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)
        when (holder) {
            is TextMessageViewHolder -> holder.bind(message)
            is ImageMessageViewHolder -> holder.bind(message)
            is FileMessageViewHolder -> holder.bind(message)
        }
    }

    // ============================================================================
    // TEXT MESSAGE VIEW HOLDER
    // ============================================================================

    inner class TextMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMessage: TextView = itemView.findViewById(R.id.tvMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(message: Message) {
            tvMessage.text = if (message.isDeleted) {
                "Tin nhắn đã được thu hồi"
            } else {
                message.message
            }
            tvTime.text = formatTime(message.timestamp)

            itemView.setOnLongClickListener {
                onMessageLongClick(message)
                true
            }
        }
    }

    // ============================================================================
    // IMAGE MESSAGE VIEW HOLDER
    // ============================================================================

    inner class ImageMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivImage: ImageView = itemView.findViewById(R.id.ivImage)
        private val tvCaption: TextView? = itemView.findViewById(R.id.tvCaption)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(message: Message) {
            // Load ảnh từ local storage
            val bitmap = LocalStorageManager.loadImage(context, message.imageUrl)
            if (bitmap != null) {
                ivImage.setImageBitmap(bitmap)
            } else {
                ivImage.setImageResource(R.drawable.ic_image)
            }

            // Caption
            if (message.message.isNotEmpty()) {
                tvCaption?.visibility = View.VISIBLE
                tvCaption?.text = message.message
            } else {
                tvCaption?.visibility = View.GONE
            }

            tvTime.text = formatTime(message.timestamp)

            ivImage.setOnClickListener {
                onImageClick(message.imageUrl)
            }

            itemView.setOnLongClickListener {
                onMessageLongClick(message)
                true
            }
        }
    }

    // ============================================================================
    // FILE MESSAGE VIEW HOLDER
    // ============================================================================

    inner class FileMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivFileIcon: ImageView = itemView.findViewById(R.id.ivFileIcon)
        private val tvFileName: TextView = itemView.findViewById(R.id.tvFileName)
        private val tvFileSize: TextView = itemView.findViewById(R.id.tvFileSize)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(message: Message) {
            tvFileName.text = message.fileName
            tvFileSize.text = formatFileSize(message.fileSize)
            tvTime.text = formatTime(message.timestamp)

            // Set icon theo loại file
            ivFileIcon.setImageResource(getFileIcon(message.fileType))

            itemView.setOnClickListener {
                onFileClick(message.fileUrl, message.fileName)
            }

            itemView.setOnLongClickListener {
                onMessageLongClick(message)
                true
            }
        }

        private fun getFileIcon(fileType: String): Int {
            return when (fileType) {
                "pdf" -> R.drawable.ic_file
                "doc" -> R.drawable.ic_file
                "txt" -> R.drawable.ic_file
                else -> R.drawable.ic_file
            }
        }
    }

    // ============================================================================
    // HELPER FUNCTIONS
    // ============================================================================

    private fun formatTime(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<Message>() {
        override fun areItemsTheSame(oldItem: Message, newItem: Message): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Message, newItem: Message): Boolean {
            return oldItem == newItem
        }
    }
}