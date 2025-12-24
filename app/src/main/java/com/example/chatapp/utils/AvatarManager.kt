// File: utils/AvatarManager.kt
package com.example.chatapp.utils

import com.example.chatapp.R

object AvatarManager {

    val AVATARS = listOf(
        AvatarItem(1, R.drawable.avatar_1, "Boy Blue"),
        AvatarItem(2, R.drawable.avatar_2, "Boy Red"),
        AvatarItem(3, R.drawable.avatar_3, "Boy Green"),
        AvatarItem(4, R.drawable.avatar_4, "Boy Yellow"),
        AvatarItem(5, R.drawable.avatar_5, "Girl Pink"),
        AvatarItem(6, R.drawable.avatar_6, "Girl Purple"),
        AvatarItem(7, R.drawable.avatar_7, "Girl Orange"),
        AvatarItem(8, R.drawable.avatar_8, "Girl Cyan"),
        AvatarItem(9, R.drawable.avatar_9, "Cat"),
        AvatarItem(10, R.drawable.avatar_10, "Dog"),
        AvatarItem(11, R.drawable.avatar_11, "Robot"),
        AvatarItem(12, R.drawable.avatar_12, "Default")
    )

    fun getAvatarResource(avatarId: Int): Int {
        return AVATARS.find { it.id == avatarId }?.drawableRes ?: R.drawable.avatar_12
    }

    fun getRandomAvatarId(): Int {
        return (1..12).random()
    }

    // Lấy avatar item
    fun getAvatarItem(avatarId: Int): AvatarItem {
        return AVATARS.find { it.id == avatarId } ?: AVATARS.last()
    }
}

// Data class cho avatar item
data class AvatarItem(
    val id: Int,
    val drawableRes: Int,
    val name: String
)