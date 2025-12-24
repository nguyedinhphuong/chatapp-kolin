// File: fragments/AdminUsersFragment.kt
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
import com.example.chatapp.adapters.AdminUserAdapter
import com.example.chatapp.repositories.AdminRepository
import kotlinx.coroutines.launch

class AdminUsersFragment : Fragment() {

    private lateinit var searchView: SearchView
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView

    private lateinit var adminUserAdapter: AdminUserAdapter
    private lateinit var adminRepository: AdminRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin_users, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adminRepository = AdminRepository()

        initViews(view)
        setupRecyclerView()
        setupSearchView()
        loadUsers()
    }

    private fun initViews(view: View) {
        searchView = view.findViewById(R.id.searchView)
        recyclerView = view.findViewById(R.id.recyclerView)
        progressBar = view.findViewById(R.id.progressBar)
        tvEmpty = view.findViewById(R.id.tvEmpty)
    }

    private fun setupRecyclerView() {
        adminUserAdapter = AdminUserAdapter(
            onViewClick = { user ->
                // View user details
                showUserDetailsDialog(user)
            },
            onDeleteClick = { user ->
                // Delete user
                showDeleteConfirmDialog(user.id, user.username)
            }
        )

        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = adminUserAdapter
        }
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let { searchUsers(it) }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    loadUsers()
                }
                return false
            }
        })
    }

    private fun loadUsers() {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.getAllUsers(100)

            showLoading(false)

            result.onSuccess { users ->
                if (users.isEmpty()) {
                    showEmpty(true)
                } else {
                    showEmpty(false)
                    adminUserAdapter.submitList(users)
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

    private fun searchUsers(query: String) {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.searchUsers(query)

            showLoading(false)

            result.onSuccess { users ->
                if (users.isEmpty()) {
                    showEmpty(true)
                } else {
                    showEmpty(false)
                    adminUserAdapter.submitList(users)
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

    private fun showUserDetailsDialog(user: com.example.chatapp.models.User) {
        val dialog = android.app.AlertDialog.Builder(requireContext())

        val message = """
            ID: ${user.id}
            Username: ${user.username}
            Email: ${user.email}
            Friends: ${user.friendsCount}
            Posts: ${user.postsCount}
            Status: ${user.status}
            Created: ${java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            .format(java.util.Date(user.createAt))}
        """.trimIndent()

        dialog.setTitle("User Details")
        dialog.setMessage(message)
        dialog.setPositiveButton("OK", null)
        dialog.show()
    }

    private fun showDeleteConfirmDialog(userId: String, username: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Xóa user")
            .setMessage("Bạn có chắc muốn xóa user '$username'?\n\nHành động này sẽ xóa:\n- Tất cả bài viết\n- Tất cả comments\n- Tất cả likes\n- Dữ liệu user")
            .setPositiveButton("Xóa") { _, _ ->
                deleteUser(userId)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun deleteUser(userId: String) {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.deleteUser(userId)

            showLoading(false)

            result.onSuccess {
                Toast.makeText(context, "Đã xóa user", Toast.LENGTH_SHORT).show()
                loadUsers()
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