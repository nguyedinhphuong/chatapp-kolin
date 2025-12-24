// File: activities/ChatActivity.kt - LOCAL STORAGE VERSION
package com.example.chatapp.activities

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.adapters.MessageAdapter
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.MessageRepository
import com.example.chatapp.repositories.UserRepository
import com.example.chatapp.utils.Constants
import com.example.chatapp.utils.FileUtils
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class ChatActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageView
    private lateinit var btnAttachment: ImageView
    private lateinit var btnCamera: ImageView
    private lateinit var btnBack: ImageView
    private lateinit var tvUsername: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvTyping: TextView

    private lateinit var messageAdapter: MessageAdapter
    private lateinit var messageRepository: MessageRepository
    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository

    private var receiverId: String = ""
    private var currentUserId: String = ""

    // Image picker
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { handleImageSelected(it) }
    }

    // File picker
    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { handleFileSelected(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        receiverId = intent.getStringExtra(Constants.KEY_RECEIVER_ID) ?: run {
            Toast.makeText(this, "Lỗi: Không tìm thấy người nhận", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // IMPORTANT: Pass context to MessageRepository
        messageRepository = MessageRepository(this)
        userRepository = UserRepository()
        authRepository = AuthRepository()

        currentUserId = authRepository.getCurrentUserId() ?: run {
            finish()
            return
        }

        initViews()
        setupRecyclerView()
        loadReceiverInfo()
        loadMessages()
        setupListeners()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        btnAttachment = findViewById(R.id.btnAttachment)
        btnCamera = findViewById(R.id.btnCamera)
        btnBack = findViewById(R.id.btnBack)
        tvUsername = findViewById(R.id.tvUsername)
        tvStatus = findViewById(R.id.tvStatus)
        tvTyping = findViewById(R.id.tvTyping)
    }

    private fun setupRecyclerView() {
        messageAdapter = MessageAdapter(
            context = this,  // Pass context for loading local images
            currentUserId = currentUserId,
            onImageClick = { imagePath ->
                openImageViewer(imagePath)
            },
            onFileClick = { filePath, fileName ->
                Toast.makeText(this, "File: $fileName", Toast.LENGTH_SHORT).show()
            },
            onMessageLongClick = { message ->
                showMessageOptions(message)
            }
        )

        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@ChatActivity)
            adapter = messageAdapter
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnSend.setOnClickListener { sendTextMessage() }

        btnAttachment.setOnClickListener { showAttachmentOptions() }

        btnCamera.setOnClickListener { imagePickerLauncher.launch("image/*") }
    }

    private fun loadReceiverInfo() {

        lifecycleScope.launch {
            val result = userRepository.getUserById(receiverId)
            result.onSuccess { user ->
                tvUsername.text = user.username
                updateStatus(user.status)
            }
        }
    }

    private fun updateStatus(status: String) {
        val isOnline = status == "online"
        tvStatus.text = if (isOnline) "Online" else "Offline"
        tvStatus.setTextColor(getColor(if (isOnline) R.color.green else R.color.gray))
    }
    private fun loadMessages() {
        lifecycleScope.launch {
            messageRepository.getMessagesFlow(currentUserId, receiverId).collect { messages ->
                messageAdapter.submitList(messages)
                if (messages.isNotEmpty()) {
                    recyclerView.scrollToPosition(messages.size - 1)
                }
                messageRepository.markMessagesAsRead(currentUserId, receiverId)
            }
        }
    }
    private fun sendTextMessage() {
        val message = etMessage.text.toString().trim()

        if (message.isEmpty()) return
        lifecycleScope.launch {
            val result = messageRepository.sendMessage(currentUserId, receiverId, message)
            result.onSuccess {
                etMessage.text.clear()
            }
            result.onFailure { exception ->
                Toast.makeText(
                    this@ChatActivity,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showAttachmentOptions() {
        val options = arrayOf("Ảnh", "File")
        AlertDialog.Builder(this)
            .setTitle("Chọn loại file")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> imagePickerLauncher.launch("image/*")
                    1 -> filePickerLauncher.launch("*/*")
                }
            }
            .show()
    }

    private fun handleImageSelected(uri: Uri) {
        lifecycleScope.launch {
            try {
                // Compress image
                val imageBytes = FileUtils.compressImage(this@ChatActivity, uri)
                val thumbnailBytes = FileUtils.createThumbnail(this@ChatActivity, uri)
                if (imageBytes == null) {
                    Toast.makeText(this@ChatActivity, "Lỗi nén ảnh", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                // Show caption dialog
                showCaptionDialog { caption ->
                    lifecycleScope.launch {
                        val result = messageRepository.sendImageMessage(
                            currentUserId, receiverId, imageBytes, thumbnailBytes, caption
                        )
                        result.onFailure {
                            Toast.makeText(
                                this@ChatActivity,
                                "Lỗi gửi ảnh: ${it.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

            } catch (e: Exception) {
                Toast.makeText(this@ChatActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleFileSelected(uri: Uri) {
        lifecycleScope.launch {
            try {
                val fileName = FileUtils.getFileName(this@ChatActivity, uri)
                val fileSize = FileUtils.getFileSize(this@ChatActivity, uri)
                val fileType = FileUtils.getFileType(fileName)
                AlertDialog.Builder(this@ChatActivity)
                    .setTitle("Gửi file")
                    .setMessage("$fileName (${FileUtils.formatFileSize(fileSize)})")
                    .setPositiveButton("Gửi") { _, _ ->
                        lifecycleScope.launch {
                            val result = messageRepository.sendFileMessage(
                                currentUserId, receiverId, uri, fileName, fileSize, fileType
                            )
                            result.onFailure {
                                Toast.makeText(
                                    this@ChatActivity,
                                    "Lỗi gửi file: ${it.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(this@ChatActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCaptionDialog(onConfirm: (String) -> Unit) {
        val input = EditText(this)
        input.hint = "Thêm chú thích (tùy chọn)"

        AlertDialog.Builder(this)
            .setTitle("Gửi ảnh")
            .setView(input)
            .setPositiveButton("Gửi") { _, _ ->
                onConfirm(input.text.toString().trim())
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun openImageViewer(imagePath: String) {
        val intent = Intent(this, ImageViewerActivity::class.java)
        intent.putExtra("imagePath", imagePath)  // Path thay vì URL
        intent.putExtra("isLocal", true)  // Flag để biết là local file
        startActivity(intent)
    }

    private fun showMessageOptions(message: com.example.chatapp.models.Message) {
        val options = if (message.senderId == currentUserId) {
            arrayOf("Xóa cho tôi", "Thu hồi tin nhắn")
        } else {
            arrayOf("Xóa cho tôi")
        }

        AlertDialog.Builder(this)
            .setTitle("Tùy chọn")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> deleteMessage(message.id, false)
                    1 -> deleteMessage(message.id, true)
                }
            }
            .show()
    }

    private fun deleteMessage(messageId: String, deleteForEveryone: Boolean) {
        lifecycleScope.launch {
            val result = messageRepository.deleteMessage(messageId, currentUserId, deleteForEveryone)

            result.onSuccess {
                Toast.makeText(this@ChatActivity, "Đã xóa tin nhắn", Toast.LENGTH_SHORT).show()
            }

            result.onFailure {
                Toast.makeText(
                    this@ChatActivity,
                    "Lỗi xóa: ${it.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}