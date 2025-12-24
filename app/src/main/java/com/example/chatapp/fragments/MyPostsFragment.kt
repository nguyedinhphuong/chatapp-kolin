// File: fragments/MyPostsFragment.kt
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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.activities.CreatePostActivity
import com.example.chatapp.activities.EditPostActivity
import com.example.chatapp.activities.PostDetailActivity
import com.example.chatapp.adapters.MyPostsAdapter
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.BookPostRepository
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class MyPostsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var fabAdd: FloatingActionButton

    private lateinit var myPostsAdapter: MyPostsAdapter
    private lateinit var authRepository: AuthRepository
    private lateinit var bookPostRepository: BookPostRepository

    private var currentUserId: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_my_posts, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerView)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        fabAdd = view.findViewById(R.id.fabAdd)

        authRepository = AuthRepository()
        bookPostRepository = BookPostRepository(requireContext())

        currentUserId = authRepository.getCurrentUserId() ?: return

        setupRecyclerView()
        setupFab()
        loadMyPosts()
    }

    private fun setupRecyclerView() {
        myPostsAdapter = MyPostsAdapter(
            context = requireContext(),
            onPostClick = { post ->
                openPostDetail(post.id)
            },
            onEditClick = { post ->
                openEditPost(post.id)
            },
            onDeleteClick = { post ->
                showDeleteDialog(post.id)
            },
            onMarkSoldClick = { post ->
                markAsSold(post.id)
            }
        )

        recyclerView.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = myPostsAdapter
        }
    }

    private fun setupFab() {
        fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), CreatePostActivity::class.java))
        }
    }

    private fun loadMyPosts() {
        viewLifecycleOwner.lifecycleScope.launch {
            bookPostRepository.getUserPostsFlow(currentUserId).collect { posts ->
                if (posts.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    myPostsAdapter.submitList(posts)
                }
            }
        }
    }

    private fun openPostDetail(postId: String) {
        val intent = Intent(requireContext(), PostDetailActivity::class.java)
        intent.putExtra("postId", postId)
        startActivity(intent)
    }

    private fun openEditPost(postId: String) {
        val intent = Intent(requireContext(), EditPostActivity::class.java)
        intent.putExtra("postId", postId)
        startActivity(intent)
    }

    private fun showDeleteDialog(postId: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Xóa bài viết")
            .setMessage("Bạn có chắc muốn xóa bài viết này?")
            .setPositiveButton("Xóa") { _, _ ->
                deletePost(postId)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun deletePost(postId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = bookPostRepository.deletePost(postId, currentUserId)

            result.onSuccess {
                Toast.makeText(context, "Đã xóa bài viết", Toast.LENGTH_SHORT).show()
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun markAsSold(postId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = bookPostRepository.markAsSold(postId)

            result.onSuccess {
                Toast.makeText(context, "Đã đánh dấu đã bán", Toast.LENGTH_SHORT).show()
            }

            result.onFailure {
                Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadMyPosts()
    }
}