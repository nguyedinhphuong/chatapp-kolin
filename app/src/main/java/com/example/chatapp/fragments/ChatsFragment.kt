// File: fragments/ChatsFragment.kt
package com.example.chatapp.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.activities.ChatActivity
import com.example.chatapp.adapters.ChatAdapter
import com.example.chatapp.models.Chat
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.ChatRepository
import com.example.chatapp.utils.Constants
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class ChatsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var chatRepository: ChatRepository
    private lateinit var authRepository: AuthRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_chats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerView)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        chatRepository = ChatRepository()
        authRepository = AuthRepository()

        setupRecyclerView()
        loadChats()
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter { chat ->
            // Click vào chat → mở ChatActivity
            openChat(chat)
        }

        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = chatAdapter
        }
    }

    private fun loadChats() {
        val currentUserId = authRepository.getCurrentUserId() ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            chatRepository.getUserChatsFlow(currentUserId).collect { chats ->
                if (chats.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    chatAdapter.submitList(chats)
                }
            }
        }
    }

    private fun openChat(chat: Chat) {
        val currentUserId = authRepository.getCurrentUserId() ?: return
        val receiverId = chat.participants.find { it != currentUserId } ?: return

        val intent = Intent(requireContext(), ChatActivity::class.java)
        intent.putExtra(Constants.KEY_RECEIVER_ID, receiverId)
        startActivity(intent)
    }
}