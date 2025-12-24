// File: fragments/AdminStatsFragment.kt
package com.example.chatapp.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.chatapp.R
import com.example.chatapp.repositories.AdminRepository
import kotlinx.coroutines.launch

class AdminStatsFragment : Fragment() {

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar

    private lateinit var tvTotalUsers: TextView
    private lateinit var tvTotalPosts: TextView
    private lateinit var tvTotalComments: TextView
    private lateinit var tvTotalLikes: TextView
    private lateinit var tvTotalChats: TextView
    private lateinit var tvTotalRequests: TextView
    private lateinit var tvTodayUsers: TextView
    private lateinit var tvTodayPosts: TextView
    private lateinit var tvLastUpdated: TextView

    private lateinit var adminRepository: AdminRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin_stats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adminRepository = AdminRepository()

        initViews(view)
        setupSwipeRefresh()
        loadStats()
    }

    private fun initViews(view: View) {
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        progressBar = view.findViewById(R.id.progressBar)

        tvTotalUsers = view.findViewById(R.id.tvTotalUsers)
        tvTotalPosts = view.findViewById(R.id.tvTotalPosts)
        tvTotalComments = view.findViewById(R.id.tvTotalComments)
        tvTotalLikes = view.findViewById(R.id.tvTotalLikes)
        tvTotalChats = view.findViewById(R.id.tvTotalChats)
        tvTotalRequests = view.findViewById(R.id.tvTotalRequests)
        tvTodayUsers = view.findViewById(R.id.tvTodayUsers)
        tvTodayPosts = view.findViewById(R.id.tvTodayPosts)
        tvLastUpdated = view.findViewById(R.id.tvLastUpdated)
    }

    private fun setupSwipeRefresh() {
        swipeRefresh.setOnRefreshListener {
            loadStats()
        }
    }

    private fun loadStats() {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.getAdminStats()

            showLoading(false)

            result.onSuccess { stats ->
                tvTotalUsers.text = stats.totalUsers.toString()
                tvTotalPosts.text = stats.totalPosts.toString()
                tvTotalComments.text = stats.totalComments.toString()
                tvTotalLikes.text = stats.totalLikes.toString()
                tvTotalChats.text = stats.totalChats.toString()
                tvTotalRequests.text = stats.totalFriendRequests.toString()
                tvTodayUsers.text = "+${stats.todayNewUsers}"
                tvTodayPosts.text = "+${stats.todayNewPosts}"

                val timeStr = java.text.SimpleDateFormat(
                    "HH:mm:ss dd/MM/yyyy",
                    java.util.Locale.getDefault()
                ).format(java.util.Date(stats.lastUpdated))

                tvLastUpdated.text = "Cập nhật lúc: $timeStr"
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi tải thống kê: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            if (!swipeRefresh.isRefreshing) {
                progressBar.visibility = View.VISIBLE
            }
        } else {
            progressBar.visibility = View.GONE
            swipeRefresh.isRefreshing = false
        }
    }

    override fun onResume() {
        super.onResume()
        loadStats()
    }
}