// File: fragments/NewsfeedFragment.kt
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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.chatapp.R
import com.example.chatapp.activities.ChatActivity
import com.example.chatapp.activities.PostDetailActivity
import com.example.chatapp.adapters.BookPostAdapter
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.BookPostRepository
import com.example.chatapp.repositories.CommentRepository
import com.example.chatapp.repositories.LikeRepository
import com.example.chatapp.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class NewsfeedFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var tvEmpty: TextView

    private lateinit var postAdapter: BookPostAdapter
    private lateinit var authRepository: AuthRepository
    private lateinit var bookPostRepository: BookPostRepository
    private lateinit var likeRepository: LikeRepository
    private lateinit var commentRepository: CommentRepository
    private lateinit var firestore: FirebaseFirestore

    private var currentUserId: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_newsfeed, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerView)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        authRepository = AuthRepository()
        bookPostRepository = BookPostRepository(requireContext())
        likeRepository = LikeRepository()
        commentRepository = CommentRepository()
        firestore = FirebaseFirestore.getInstance()

        currentUserId = authRepository.getCurrentUserId() ?: return

        setupRecyclerView()
        setupSwipeRefresh()
        loadNewsfeed()
    }

    private fun setupRecyclerView() {
        postAdapter = BookPostAdapter(
            context = requireContext(),
            currentUserId = currentUserId,
            onLikeClick = { postId, isLiked ->
                handleLike(postId, isLiked)
            },
            onCommentClick = { postId ->
                openPostDetail(postId)
            },
            onPostClick = { postId ->
                openPostDetail(postId)
            },
            onUserClick = { userId ->
                // TODO: Open user profile
            },
            onChatClick = { userId ->
                openChat(userId)
            }
        )

        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = postAdapter
        }
    }

    private fun setupSwipeRefresh() {
        swipeRefresh.setOnRefreshListener {
            loadNewsfeed()
        }
    }

    private fun loadNewsfeed() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Get current user's friends list
                val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                    .document(currentUserId)
                    .get()
                    .await()

                val user = userDoc.toObject(User::class.java)
                val friendIds = user?.friendsList ?: emptyList()

                if (friendIds.isEmpty()) {
                    showEmptyState()
                    swipeRefresh.isRefreshing = false
                    return@launch
                }

                // Load posts from friends
                bookPostRepository.getNewsfeedFlow(friendIds).collect { posts ->
                    swipeRefresh.isRefreshing = false

                    if (posts.isEmpty()) {
                        showEmptyState()
                    } else {
                        tvEmpty.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                        postAdapter.submitList(posts)
                    }
                }

            } catch (e: Exception) {
                swipeRefresh.isRefreshing = false
                showEmptyState()
            }
        }
    }

    private fun handleLike(postId: String, isLiked: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            if (isLiked) {
                likeRepository.unlikePost(postId, currentUserId)
            } else {
                likeRepository.likePost(postId, currentUserId)
            }
        }
    }

    private fun openPostDetail(postId: String) {
        val intent = Intent(requireContext(), PostDetailActivity::class.java)
        intent.putExtra("postId", postId)
        startActivity(intent)
    }

    private fun openChat(userId: String) {
        val intent = Intent(requireContext(), ChatActivity::class.java)
        intent.putExtra(Constants.KEY_RECEIVER_ID, userId)
        startActivity(intent)
    }

    private fun showEmptyState() {
        tvEmpty.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
        tvEmpty.text = "Chưa có bài viết nào\nHãy kết bạn để xem bài viết!"
    }

    override fun onResume() {
        super.onResume()
        loadNewsfeed()
    }
}