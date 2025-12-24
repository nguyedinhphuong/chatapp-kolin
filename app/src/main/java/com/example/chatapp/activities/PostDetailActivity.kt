// File: activities/PostDetailActivity.kt
package com.example.chatapp.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.adapters.CommentAdapter
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.BookPostRepository
import com.example.chatapp.repositories.CommentRepository
import com.example.chatapp.repositories.LikeRepository
import com.example.chatapp.utils.AvatarManager
import com.example.chatapp.utils.Constants
import com.example.chatapp.utils.LocalStorageManager
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class PostDetailActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var ivUserAvatar: ImageView
    private lateinit var tvUsername: TextView
    private lateinit var tvTime: TextView
    private lateinit var ivBookImage: ImageView
    private lateinit var tvTitle: TextView
    private lateinit var tvPrice: TextView
    private lateinit var tvCondition: TextView
    private lateinit var tvCategory: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnLike: ImageView
    private lateinit var tvLikesCount: TextView
    private lateinit var btnChat: Button
    private lateinit var rvComments: RecyclerView
    private lateinit var etComment: TextInputEditText
    private lateinit var btnSendComment: ImageView
    private lateinit var tvCommentsCount: TextView

    private lateinit var commentAdapter: CommentAdapter
    private lateinit var authRepository: AuthRepository
    private lateinit var bookPostRepository: BookPostRepository
    private lateinit var commentRepository: CommentRepository
    private lateinit var likeRepository: LikeRepository
    private lateinit var firestore: FirebaseFirestore

    private var postId: String = ""
    private var currentUserId: String = ""
    private var postUserId: String = ""
    private var isLiked: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_detail)

        postId = intent.getStringExtra("postId") ?: run {
            Toast.makeText(this, "Lỗi: Không tìm thấy bài viết", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        authRepository = AuthRepository()
        bookPostRepository = BookPostRepository(this)
        commentRepository = CommentRepository()
        likeRepository = LikeRepository()
        firestore = FirebaseFirestore.getInstance()

        currentUserId = authRepository.getCurrentUserId() ?: return

        initViews()
        setupRecyclerView()
        setupListeners()
        loadPost()
        loadComments()
        checkLikeStatus()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        ivUserAvatar = findViewById(R.id.ivUserAvatar)
        tvUsername = findViewById(R.id.tvUsername)
        tvTime = findViewById(R.id.tvTime)
        ivBookImage = findViewById(R.id.ivBookImage)
        tvTitle = findViewById(R.id.tvTitle)
        tvPrice = findViewById(R.id.tvPrice)
        tvCondition = findViewById(R.id.tvCondition)
        tvCategory = findViewById(R.id.tvCategory)
        tvDescription = findViewById(R.id.tvDescription)
        tvStatus = findViewById(R.id.tvStatus)
        btnLike = findViewById(R.id.btnLike)
        tvLikesCount = findViewById(R.id.tvLikesCount)
        btnChat = findViewById(R.id.btnChat)
        rvComments = findViewById(R.id.rvComments)
        etComment = findViewById(R.id.etComment)
        btnSendComment = findViewById(R.id.btnSendComment)
        tvCommentsCount = findViewById(R.id.tvCommentsCount)
    }

    private fun setupRecyclerView() {
        commentAdapter = CommentAdapter(
            currentUserId = currentUserId,
            onDeleteClick = { comment ->
                deleteComment(comment.id)
            }
        )

        rvComments.apply {
            layoutManager = LinearLayoutManager(this@PostDetailActivity)
            adapter = commentAdapter
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnLike.setOnClickListener {
            toggleLike()
        }

        btnChat.setOnClickListener {
            openChat()
        }

        btnSendComment.setOnClickListener {
            sendComment()
        }
    }

    private fun loadPost() {
        lifecycleScope.launch {
            val result = bookPostRepository.getPost(postId)

            result.onSuccess { post ->
                post?.let {
                    postUserId = it.userId

                    // User info
                    ivUserAvatar.setImageResource(AvatarManager.getAvatarResource(it.userAvatarId))
                    tvUsername.text = it.username
                    tvTime.text = formatTime(it.createdAt)

                    // Book image
                    val bitmap = LocalStorageManager.loadImage(this@PostDetailActivity, it.imageUrl)
                    if (bitmap != null) {
                        ivBookImage.setImageBitmap(bitmap)
                    }

                    // Book info
                    tvTitle.text = it.title
                    tvPrice.text = formatPrice(it.price)
                    tvCondition.text = "Tình trạng: ${it.condition}"
                    tvCategory.text = "Danh mục: ${it.category}"
                    tvDescription.text = it.description

                    // Status
                    if (it.isSold()) {
                        tvStatus.visibility = View.VISIBLE
                        tvStatus.text = "ĐÃ BÁN"
                    } else {
                        tvStatus.visibility = View.GONE
                    }

                    // Likes
                    tvLikesCount.text = "${it.likesCount} lượt thích"
                    tvCommentsCount.text = "Bình luận (${it.commentsCount})"

                    // Hide chat button if it's current user's post
                    btnChat.visibility = if (it.userId == currentUserId) View.GONE else View.VISIBLE
                }
            }

            result.onFailure {
                Toast.makeText(this@PostDetailActivity, "Lỗi tải bài viết", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun loadComments() {
        lifecycleScope.launch {
            commentRepository.getCommentsFlow(postId).collect { comments ->
                commentAdapter.submitList(comments)
            }
        }
    }

    private fun checkLikeStatus() {
        lifecycleScope.launch {
            val result = likeRepository.isLiked(postId, currentUserId)

            result.onSuccess { liked ->
                isLiked = liked
                updateLikeButton()
            }
        }
    }

    private fun toggleLike() {
        lifecycleScope.launch {
            if (isLiked) {
                likeRepository.unlikePost(postId, currentUserId)
            } else {
                likeRepository.likePost(postId, currentUserId)
            }

            isLiked = !isLiked
            updateLikeButton()
            loadPost() // Reload to update count
        }
    }

    private fun updateLikeButton() {
        btnLike.setImageResource(
                if (isLiked) R.drawable.ic_heart_fill else R.drawable.ic_heart
        )
    }

    private fun sendComment() {
        val content = etComment.text.toString().trim()

        if (content.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập bình luận", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                    .document(currentUserId)
                    .get()
                    .await()

                val user = userDoc.toObject(User::class.java)

                user?.let {
                    val result = commentRepository.addComment(
                        postId = postId,
                        userId = it.id,
                        username = it.username,
                        userAvatarId = it.avatarId,
                        content = content
                    )

                    result.onSuccess {
                        etComment.text?.clear()
                        loadPost() // Reload to update comment count
                    }

                    result.onFailure { exception ->
                        Toast.makeText(
                            this@PostDetailActivity,
                            "Lỗi: ${exception.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@PostDetailActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private fun deleteComment(commentId: String) {
        lifecycleScope.launch {
            val result = commentRepository.deleteComment(commentId, postId)

            result.onSuccess {
                Toast.makeText(this@PostDetailActivity, "Đã xóa bình luận", Toast.LENGTH_SHORT).show()
                loadPost()
            }

            result.onFailure {
                Toast.makeText(this@PostDetailActivity, "Lỗi xóa", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openChat() {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra(Constants.KEY_RECEIVER_ID, postUserId)
        startActivity(intent)
    }

    private fun formatTime(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    private fun formatPrice(price: Long): String {
        val formatter = NumberFormat.getInstance(Locale("vi", "VN"))
        return "${formatter.format(price)}đ"
    }
}