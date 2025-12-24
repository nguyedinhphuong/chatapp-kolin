// File: fragments/UsersFragment.kt
package com.example.chatapp.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.activities.ChatActivity
import com.example.chatapp.adapters.UserAdapter
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.UserRepository
import com.example.chatapp.utils.Constants
import kotlinx.coroutines.launch

class UsersFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var userAdapter: UserAdapter
    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_users, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerView)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        userRepository = UserRepository()
        authRepository = AuthRepository()

        setupRecyclerView()
        loadUsers()
    }

    private fun setupRecyclerView() {
        userAdapter = UserAdapter { user ->
            // Click vào user → mở chat
            openChatWithUser(user)
        }

        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = userAdapter
        }
    }

    private fun loadUsers() {
        val currentUserId = authRepository.getCurrentUserId() ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            val result = userRepository.getAllUsers(currentUserId)

            result.onSuccess { users ->
                if (users.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    userAdapter.submitList(users)
                }
            }

            result.onFailure { exception ->
                Toast.makeText(
                    requireContext(),
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun openChatWithUser(user: User) {
        val intent = Intent(requireContext(), ChatActivity::class.java)
        intent.putExtra(Constants.KEY_RECEIVER_ID, user.id)
        startActivity(intent)
    }
}