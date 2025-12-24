package com.example.chatapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.utils.AvatarItem
import com.google.android.material.card.MaterialCardView

class AvatarAdapter(
    private val currentAvatarId: Int,
    private val onAvatarClick: (AvatarItem) -> Unit
) : ListAdapter<AvatarItem, AvatarAdapter.AvatarViewHolder>(AvatarDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AvatarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_avatar, parent, false)
        return AvatarViewHolder(view)
    }

    override fun onBindViewHolder(holder: AvatarViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AvatarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatar)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val cardView: MaterialCardView = itemView.findViewById(R.id.cardView)
        private val ivSelected: ImageView = itemView.findViewById(R.id.ivSelected)

        fun bind(avatarItem: AvatarItem) {
            ivAvatar.setImageResource(avatarItem.drawableRes)
            tvName.text = avatarItem.name

            // Highlight avatar đang được chọn
            val isSelected = avatarItem.id == currentAvatarId
            cardView.strokeWidth = if (isSelected) 8 else 0
            cardView.strokeColor = ContextCompat.getColor(
                itemView.context,
                if (isSelected) R.color.primary else R.color.light_gray
            )

            ivSelected.visibility = if (isSelected) View.VISIBLE else View.GONE

            itemView.setOnClickListener {
                onAvatarClick(avatarItem)
            }
        }
    }

    class AvatarDiffCallback : DiffUtil.ItemCallback<AvatarItem>() {
        override fun areItemsTheSame(oldItem: AvatarItem, newItem: AvatarItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: AvatarItem, newItem: AvatarItem): Boolean {
            return oldItem == newItem
        }
    }
}
