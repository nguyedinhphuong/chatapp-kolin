package com.example.chatapp.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.chatapp.fragments.AdminPostsFragment
import com.example.chatapp.fragments.AdminReportsFragment
import com.example.chatapp.fragments.AdminStatsFragment
import com.example.chatapp.fragments.AdminUsersFragment

class AdminViewPagerAdapter(fragmentActivity: FragmentActivity) :
    FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount(): Int = 4

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> AdminStatsFragment()    // Dashboard
            1 -> AdminUsersFragment()     // Users Management
            2 -> AdminPostsFragment()     // Posts Management
            3 -> AdminReportsFragment()   // Reports
            else -> AdminStatsFragment()
        }
    }
}