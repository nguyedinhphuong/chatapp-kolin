package com.example.chatapp.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.chatapp.fragments.FriendsFragment
import com.example.chatapp.fragments.MyPostsFragment
import com.example.chatapp.fragments.NewsfeedFragment
import com.example.chatapp.fragments.ProfileFragment

class MainViewPagerAdapter(fragmentActivity: FragmentActivity) :
    FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount(): Int = 4

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> NewsfeedFragment()      // Tab 1: Newsfeed
            1 -> FriendsFragment()        // Tab 2: Bạn bè
            2 -> MyPostsFragment()        // Tab 3: Của tôi
            3 -> ProfileFragment()        // Tab 4: Profile
            else -> NewsfeedFragment()
        }
    }
}