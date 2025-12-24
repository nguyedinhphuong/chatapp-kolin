// File: fragments/AdminPostsFragment.kt
package com.example.chatapp.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.adapters.AdminPostAdapter
import com.example.chatapp.repositories.AdminRepository
import kotlinx.coroutines.launch

class AdminPostsFragment : Fragment() {

    private lateinit var searchView: SearchView
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView

    private lateinit var adminPostAdapter: AdminPostAdapter
    private lateinit var adminRepository: AdminRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin_posts, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adminRepository = AdminRepository()

        initViews(view)
        setupRecyclerView()
        setupSearchView()
        loadPosts()
    }

    private fun initViews(view: View) {
        searchView = view.findViewById(R.id.searchView)
        recyclerView = view.findViewById(R.id.recyclerView)
        progressBar = view.findViewById(R.id.progressBar)
        tvEmpty = view.findViewById(R.id.tvEmpty)
    }

    private fun setupRecyclerView() {
        adminPostAdapter = AdminPostAdapter(
            context = requireContext(),
            onViewClick = { post ->
                showPostDetailsDialog(post)
            },
            onDeleteClick = { post ->
                showDeleteConfirmDialog(post.id, post.title)
            }
        )

        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = adminPostAdapter
        }
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let { searchPosts(it) }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    loadPosts()
                }
                return false
            }
        })
    }

    private fun loadPosts() {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.getAllPosts(100)

            showLoading(false)

            result.onSuccess { posts ->
                if (posts.isEmpty()) {
                    showEmpty(true)
                } else {
                    showEmpty(false)
                    adminPostAdapter.submitList(posts)
                }
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun searchPosts(query: String) {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.searchPosts(query)

            showLoading(false)

            result.onSuccess { posts ->
                if (posts.isEmpty()) {
                    showEmpty(true)
                } else {
                    showEmpty(false)
                    adminPostAdapter.submitList(posts)
                }
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showPostDetailsDialog(post: com.example.chatapp.models.BookPost) {
        val message = """
            ID: ${post.id}
            Title: ${post.title}
            Author: ${post.username}
            Price: ${post.price}đ
            Category: ${post.category}
            Condition: ${post.condition}
            Status: ${post.status}
            Likes: ${post.likesCount}
            Comments: ${post.commentsCount}
            Created: ${java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            .format(java.util.Date(post.createdAt))}
        """.trimIndent()

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Post Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showDeleteConfirmDialog(postId: String, title: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Xóa bài viết")
            .setMessage("Bạn có chắc muốn xóa bài viết '$title'?\n\nHành động này sẽ xóa:\n- Bài viết\n- Tất cả likes\n- Tất cả comments")
            .setPositiveButton("Xóa") { _, _ ->
                deletePost(postId)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun deletePost(postId: String) {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.deletePost(postId)

            showLoading(false)

            result.onSuccess {
                Toast.makeText(context, "Đã xóa bài viết", Toast.LENGTH_SHORT).show()
                loadPosts()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi xóa: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    private fun showEmpty(isEmpty: Boolean) {
        tvEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
}