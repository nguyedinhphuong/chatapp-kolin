package com.example.chatapp.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.activities.ChatActivity
import com.example.chatapp.adapters.FriendAdapter
import com.example.chatapp.adapters.FriendRequestAdapter
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.FriendRepository
import com.example.chatapp.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FriendsFragment : Fragment() {

    private lateinit var searchView: SearchView
    private lateinit var layoutRequests: LinearLayout
    private lateinit var tvRequestsCount: TextView
    private lateinit var rvRequests: RecyclerView
    private lateinit var rvFriends: RecyclerView
    private lateinit var tvFriendsCount: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var btnExpandRequests: Button

    private lateinit var friendRequestAdapter: FriendRequestAdapter
    private lateinit var friendAdapter: FriendAdapter

    private lateinit var authRepository: AuthRepository
    private lateinit var friendRepository: FriendRepository
    private lateinit var firestore: FirebaseFirestore

    private var currentUserId: String = ""
    private var currentUser: User? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_friends, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchView = view.findViewById(R.id.searchView)
        layoutRequests = view.findViewById(R.id.layoutRequests)
        tvRequestsCount = view.findViewById(R.id.tvRequestsCount)
        rvRequests = view.findViewById(R.id.rvRequests)
        rvFriends = view.findViewById(R.id.rvFriends)
        tvFriendsCount = view.findViewById(R.id.tvFriendsCount)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        btnExpandRequests = view.findViewById(R.id.btnExpandRequests)

        authRepository = AuthRepository()
        friendRepository = FriendRepository()
        firestore = FirebaseFirestore.getInstance()

        currentUserId = authRepository.getCurrentUserId() ?: return

        setupSearchView()
        setupRecyclerViews()
        loadCurrentUser()
        loadFriendRequests()
        loadFriends()
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let { searchUserByEmail(it) }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                return false
            }
        })
    }

    private fun setupRecyclerViews() {
        // Friend Requests RecyclerView
        friendRequestAdapter = FriendRequestAdapter(
            onAcceptClick = { request ->
                acceptFriendRequest(request.id)
            },
            onRejectClick = { request ->
                rejectFriendRequest(request.id)
            }
        )

        rvRequests.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = friendRequestAdapter
        }

        // Friends RecyclerView
        friendAdapter = FriendAdapter(
            currentUserId = currentUserId,
            onChatClick = { friend ->
                openChat(friend.id)
            },
            onUnfriendClick = { friend ->
                showUnfriendDialog(friend)
            }
        )

        rvFriends.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = friendAdapter
        }

        // Expand/Collapse requests
        btnExpandRequests.setOnClickListener {
            if (rvRequests.visibility == View.VISIBLE) {
                rvRequests.visibility = View.GONE
                btnExpandRequests.text = "Hiển thị ▼"
            } else {
                rvRequests.visibility = View.VISIBLE
                btnExpandRequests.text = "Ẩn ▲"
            }
        }
    }

    private fun loadCurrentUser() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                    .document(currentUserId)
                    .get()
                    .await()

                currentUser = userDoc.toObject(User::class.java)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadFriendRequests() {
        viewLifecycleOwner.lifecycleScope.launch {
            friendRepository.getReceivedRequestsFlow(currentUserId).collect { requests ->
                if (requests.isEmpty()) {
                    layoutRequests.visibility = View.GONE
                } else {
                    layoutRequests.visibility = View.VISIBLE
                    tvRequestsCount.text = "Lời mời kết bạn (${requests.size})"
                    friendRequestAdapter.submitList(requests)
                }
            }
        }
    }

    private fun loadFriends() {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = friendRepository.getFriends(currentUserId)

            result.onSuccess { friends ->
                tvFriendsCount.text = "Bạn bè (${friends.size})"

                if (friends.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    rvFriends.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    rvFriends.visibility = View.VISIBLE
                    friendAdapter.submitList(friends)
                }
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi tải danh sách bạn bè", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun searchUserByEmail(email: String) {
        if (email.isEmpty()) {
            Toast.makeText(context, "Vui lòng nhập email", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val result = friendRepository.searchUserByEmail(email)

            result.onSuccess { user ->
                if (user == null) {
                    Toast.makeText(context, "Không tìm thấy user", Toast.LENGTH_SHORT).show()
                } else if (user.id == currentUserId) {
                    Toast.makeText(context, "Đây là tài khoản của bạn", Toast.LENGTH_SHORT).show()
                } else {
                    showAddFriendDialog(user)
                }
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi tìm kiếm: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddFriendDialog(user: User) {
        val current = currentUser ?: return

        // Check if already friends
        if (current.isFriend(user.id)) {
            Toast.makeText(context, "Đã là bạn bè", Toast.LENGTH_SHORT).show()
            return
        }

        // Check if request already sent
        if (current.hasSentRequestTo(user.id)) {
            Toast.makeText(context, "Đã gửi lời mời trước đó", Toast.LENGTH_SHORT).show()
            return
        }

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Kết bạn")
            .setMessage("Gửi lời mời kết bạn tới ${user.username}?")
            .setPositiveButton("Gửi") { _, _ ->
                sendFriendRequest(user)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun sendFriendRequest(receiver: User) {
        val sender = currentUser ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            val result = friendRepository.sendFriendRequest(
                senderId = sender.id,
                senderUsername = sender.username,
                senderAvatarId = sender.avatarId,
                receiverId = receiver.id,
                receiverUsername = receiver.username,
                receiverAvatarId = receiver.avatarId
            )

            result.onSuccess {
                Toast.makeText(context, "Đã gửi lời mời", Toast.LENGTH_SHORT).show()
                searchView.setQuery("", false)
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun acceptFriendRequest(requestId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = friendRepository.acceptFriendRequest(requestId)

            result.onSuccess {
                Toast.makeText(context, "Đã chấp nhận lời mời", Toast.LENGTH_SHORT).show()
                loadFriends()
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun rejectFriendRequest(requestId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = friendRepository.rejectFriendRequest(requestId)

            result.onSuccess {
                Toast.makeText(context, "Đã từ chối", Toast.LENGTH_SHORT).show()
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showUnfriendDialog(friend: User) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Hủy kết bạn")
            .setMessage("Bạn có chắc muốn hủy kết bạn với ${friend.username}?")
            .setPositiveButton("Hủy kết bạn") { _, _ ->
                unfriend(friend.id)
            }
            .setNegativeButton("Không", null)
            .show()
    }

    private fun unfriend(friendId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = friendRepository.removeFriend(currentUserId, friendId)

            result.onSuccess {
                Toast.makeText(context, "Đã hủy kết bạn", Toast.LENGTH_SHORT).show()
                loadFriends()
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openChat(userId: String) {
        val intent = Intent(requireContext(), ChatActivity::class.java)
        intent.putExtra(Constants.KEY_RECEIVER_ID, userId)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        loadCurrentUser()
        loadFriends()
    }
}