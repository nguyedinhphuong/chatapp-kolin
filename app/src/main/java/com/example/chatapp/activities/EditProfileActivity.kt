package com.example.chatapp.activities

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.repositories.UserRepository
import com.example.chatapp.utils.Constants
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class EditProfileActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var etUsername: TextInputEditText
    private lateinit var etBio: TextInputEditText
    private lateinit var btnSave: Button
    private lateinit var progressBar: ProgressBar

    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var firestore: FirebaseFirestore

    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        userRepository = UserRepository()
        authRepository = AuthRepository()
        firestore = FirebaseFirestore.getInstance()

        initViews()
        setupListeners()
        loadCurrentUserData()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        etUsername = findViewById(R.id.etUsername)
        etBio = findViewById(R.id.etBio)
        btnSave = findViewById(R.id.btnSave)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveProfile()
        }
    }

    private fun loadCurrentUserData() {
        val userId = authRepository.getCurrentUserId() ?: run {
            Toast.makeText(this, "Lỗi: Không tìm thấy user", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            try {
                val userDoc = firestore.collection(Constants.USERS_COLLECTION)
                    .document(userId)
                    .get()
                    .await()

                currentUser = userDoc.toObject(User::class.java)

                currentUser?.let { user ->
                    etUsername.setText(user.username)
                    etBio.setText(user.bio)
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@EditProfileActivity,
                    "Lỗi tải dữ liệu: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun saveProfile() {
        val username = etUsername.text.toString().trim()
        val bio = etBio.text.toString().trim()

        if (!validateInput(username)) {
            return
        }

        val userId = authRepository.getCurrentUserId() ?: return

        showLoading(true)

        lifecycleScope.launch {
            val result = userRepository.updateUserProfile(
                userId = userId,
                username = username,
                bio = bio,
                profileImage = currentUser?.profileImage ?: ""
            )

            showLoading(false)

            result.onSuccess {
                Toast.makeText(
                    this@EditProfileActivity,
                    "Cập nhật thành công!",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    this@EditProfileActivity,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun validateInput(username: String): Boolean {
        if (username.isEmpty()) {
            etUsername.error = "Vui lòng nhập tên"
            etUsername.requestFocus()
            return false
        }

        if (username.length < 3) {
            etUsername.error = "Tên phải có ít nhất 3 ký tự"
            etUsername.requestFocus()
            return false
        }

        return true
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnSave.isEnabled = !isLoading
    }
}