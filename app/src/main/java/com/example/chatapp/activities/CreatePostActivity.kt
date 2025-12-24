// File: activities/CreatePostActivity.kt
package com.example.chatapp.activities

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.BookPostRepository
import com.example.chatapp.utils.Constants
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CreatePostActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var ivImage: ImageView
    private lateinit var btnSelectImage: Button
    private lateinit var etTitle: TextInputEditText
    private lateinit var etPrice: TextInputEditText
    private lateinit var etDescription: TextInputEditText
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerCondition: Spinner
    private lateinit var btnPost: Button
    private lateinit var progressBar: ProgressBar

    private lateinit var authRepository: AuthRepository
    private lateinit var bookPostRepository: BookPostRepository
    private lateinit var firestore: FirebaseFirestore

    private var selectedImageUri: Uri? = null
    private var currentUser: User? = null

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            ivImage.setImageURI(it)
            ivImage.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_post)

        authRepository = AuthRepository()
        bookPostRepository = BookPostRepository(this)
        firestore = FirebaseFirestore.getInstance()

        initViews()
        setupSpinners()
        setupListeners()
        loadCurrentUser()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        ivImage = findViewById(R.id.ivImage)
        btnSelectImage = findViewById(R.id.btnSelectImage)
        etTitle = findViewById(R.id.etTitle)
        etPrice = findViewById(R.id.etPrice)
        etDescription = findViewById(R.id.etDescription)
        spinnerCategory = findViewById(R.id.spinnerCategory)
        spinnerCondition = findViewById(R.id.spinnerCondition)
        btnPost = findViewById(R.id.btnPost)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun setupSpinners() {
        // Category spinner
        val categories = arrayOf(
            "Công nghệ", "Văn học", "Kinh tế", "Khoa học",
            "Nghệ thuật", "Ngoại ngữ", "Thiếu nhi", "Khác"
        )
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = categoryAdapter

        // Condition spinner
        val conditions = arrayOf("Mới", "Như mới", "Cũ")
        val conditionAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, conditions)
        conditionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCondition.adapter = conditionAdapter
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnSelectImage.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        ivImage.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        btnPost.setOnClickListener {
            createPost()
        }
    }

    private fun loadCurrentUser() {
        val userId = authRepository.getCurrentUserId() ?: return

        lifecycleScope.launch {
            try {
                val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                    .document(userId)
                    .get()
                    .await()

                currentUser = userDoc.toObject(User::class.java)
            } catch (e: Exception) {
                Toast.makeText(this@CreatePostActivity, "Lỗi tải thông tin", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createPost() {
        val title = etTitle.text.toString().trim()
        val priceStr = etPrice.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val category = spinnerCategory.selectedItem.toString()
        val condition = spinnerCondition.selectedItem.toString()

        if (!validateInput(title, priceStr, description)) return

        if (selectedImageUri == null) {
            Toast.makeText(this, "Vui lòng chọn ảnh sách", Toast.LENGTH_SHORT).show()
            return
        }

        val user = currentUser ?: return

        val price = priceStr.toLongOrNull() ?: 0L

        showLoading(true)

        lifecycleScope.launch {
            val result = bookPostRepository.createPost(
                userId = user.id,
                username = user.username,
                userAvatarId = user.avatarId,
                title = title,
                description = description,
                price = price,
                category = category,
                condition = condition,
                imageUri = selectedImageUri!!
            )

            showLoading(false)

            result.onSuccess {
                Toast.makeText(this@CreatePostActivity, "Đã đăng bài", Toast.LENGTH_SHORT).show()
                setResult(Activity.RESULT_OK)
                finish()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    this@CreatePostActivity,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun validateInput(title: String, price: String, description: String): Boolean {
        if (title.isEmpty()) {
            etTitle.error = "Vui lòng nhập tiêu đề"
            etTitle.requestFocus()
            return false
        }

        if (price.isEmpty()) {
            etPrice.error = "Vui lòng nhập giá"
            etPrice.requestFocus()
            return false
        }

        val priceValue = price.toLongOrNull()
        if (priceValue == null || priceValue <= 0) {
            etPrice.error = "Giá không hợp lệ"
            etPrice.requestFocus()
            return false
        }

        if (description.isEmpty()) {
            etDescription.error = "Vui lòng nhập mô tả"
            etDescription.requestFocus()
            return false
        }

        return true
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnPost.isEnabled = !isLoading
        btnSelectImage.isEnabled = !isLoading
    }
}