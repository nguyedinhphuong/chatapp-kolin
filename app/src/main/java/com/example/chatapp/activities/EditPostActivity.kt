// File: activities/EditPostActivity.kt
package com.example.chatapp.activities

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.repositories.BookPostRepository
import com.example.chatapp.utils.LocalStorageManager
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class EditPostActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var ivImage: ImageView
    private lateinit var etTitle: TextInputEditText
    private lateinit var etPrice: TextInputEditText
    private lateinit var etDescription: TextInputEditText
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerCondition: Spinner
    private lateinit var spinnerStatus: Spinner
    private lateinit var btnUpdate: Button
    private lateinit var progressBar: ProgressBar

    private lateinit var bookPostRepository: BookPostRepository

    private var postId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_post)

        bookPostRepository = BookPostRepository(this)

        postId = intent.getStringExtra("postId") ?: run {
            Toast.makeText(this, "Lỗi: Không tìm thấy bài viết", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupSpinners()
        setupListeners()
        loadPost()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        ivImage = findViewById(R.id.ivImage)
        etTitle = findViewById(R.id.etTitle)
        etPrice = findViewById(R.id.etPrice)
        etDescription = findViewById(R.id.etDescription)
        spinnerCategory = findViewById(R.id.spinnerCategory)
        spinnerCondition = findViewById(R.id.spinnerCondition)
        spinnerStatus = findViewById(R.id.spinnerStatus)
        btnUpdate = findViewById(R.id.btnUpdate)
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

        // Status spinner
        val statuses = arrayOf("Đang bán", "Đã bán")
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerStatus.adapter = statusAdapter
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnUpdate.setOnClickListener {
            updatePost()
        }
    }

    private fun loadPost() {
        lifecycleScope.launch {
            val result = bookPostRepository.getPost(postId)

            result.onSuccess { post ->
                post?.let {
                    // Load image
                    val bitmap = LocalStorageManager.loadImage(this@EditPostActivity, it.imageUrl)
                    if (bitmap != null) {
                        ivImage.setImageBitmap(bitmap)
                    }

                    // Fill form
                    etTitle.setText(it.title)
                    etPrice.setText(it.price.toString())
                    etDescription.setText(it.description)

                    // Set spinners
                    val categories = resources.getStringArray(R.array.categories)
                    spinnerCategory.setSelection(categories.indexOf(it.category).coerceAtLeast(0))

                    val conditions = arrayOf("Mới", "Như mới", "Cũ")
                    spinnerCondition.setSelection(conditions.indexOf(it.condition).coerceAtLeast(0))

                    val statuses = arrayOf("available", "sold")
                    spinnerStatus.setSelection(statuses.indexOf(it.status).coerceAtLeast(0))
                }
            }

            result.onFailure {
                Toast.makeText(this@EditPostActivity, "Lỗi tải bài viết", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun updatePost() {
        val title = etTitle.text.toString().trim()
        val priceStr = etPrice.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val category = spinnerCategory.selectedItem.toString()
        val condition = spinnerCondition.selectedItem.toString()
        val statusIndex = spinnerStatus.selectedItemPosition
        val status = if (statusIndex == 0) "available" else "sold"

        if (!validateInput(title, priceStr, description)) return

        val price = priceStr.toLongOrNull() ?: 0L

        showLoading(true)

        lifecycleScope.launch {
            val result = bookPostRepository.updatePost(
                postId = postId,
                title = title,
                description = description,
                price = price,
                category = category,
                condition = condition,
                status = status
            )

            showLoading(false)

            result.onSuccess {
                Toast.makeText(this@EditPostActivity, "Đã cập nhật", Toast.LENGTH_SHORT).show()
                setResult(Activity.RESULT_OK)
                finish()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    this@EditPostActivity,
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
        btnUpdate.isEnabled = !isLoading
    }
}