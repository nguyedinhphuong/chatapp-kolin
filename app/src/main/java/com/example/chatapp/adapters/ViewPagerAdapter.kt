// File: adapters/ViewPagerAdapter.kt
package com.example.chatapp.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.chatapp.fragments.ChatsFragment
import com.example.chatapp.fragments.UsersFragment

class ViewPagerAdapter(fragmentActivity: FragmentActivity) : FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> ChatsFragment() // Tab Chats
            1 -> UsersFragment() // Tab Users
            else -> ChatsFragment()
        }
    }
}