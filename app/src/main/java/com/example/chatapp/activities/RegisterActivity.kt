// File: activities/RegisterActivity.kt - UPDATED WITH AVATAR
package com.example.chatapp.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.utils.AvatarManager
import com.example.chatapp.utils.SharedPrefsHelper
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var ivAvatar: ImageView
    private lateinit var tvChangeAvatar: TextView
    private lateinit var etUsername: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var btnRegister: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvLogin: TextView

    private lateinit var authRepository: AuthRepository
    private lateinit var prefsHelper: SharedPrefsHelper

    private var selectedAvatarId: Int = AvatarManager.getRandomAvatarId()

    // Launcher để nhận kết quả từ AvatarSelectorActivity
    private val avatarSelectorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val avatarId = result.data?.getIntExtra(
                AvatarSelectorActivity.EXTRA_SELECTED_AVATAR_ID,
                selectedAvatarId
            ) ?: selectedAvatarId

            selectedAvatarId = avatarId
            updateAvatarDisplay()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        authRepository = AuthRepository()
        prefsHelper = SharedPrefsHelper(this)

        initViews()
        setupListeners()
        updateAvatarDisplay()
    }

    private fun initViews() {
        ivAvatar = findViewById(R.id.ivAvatar)
        tvChangeAvatar = findViewById(R.id.tvChangeAvatar)
        etUsername = findViewById(R.id.etUsername)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)
        progressBar = findViewById(R.id.progressBar)
        tvLogin = findViewById(R.id.tvLogin)
    }

    private fun setupListeners() {
        // Click avatar để đổi
        ivAvatar.setOnClickListener {
            openAvatarSelector()
        }

        tvChangeAvatar.setOnClickListener {
            openAvatarSelector()
        }

        btnRegister.setOnClickListener {
            registerUser()
        }

        tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun openAvatarSelector() {
        val intent = Intent(this, AvatarSelectorActivity::class.java)
        intent.putExtra(AvatarSelectorActivity.EXTRA_CURRENT_AVATAR_ID, selectedAvatarId)
        avatarSelectorLauncher.launch(intent)
    }

    private fun updateAvatarDisplay() {
        ivAvatar.setImageResource(AvatarManager.getAvatarResource(selectedAvatarId))
    }

    private fun registerUser() {
        val username = etUsername.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val confirmPassword = etConfirmPassword.text.toString().trim()

        if (!validateInput(username, email, password, confirmPassword)) {
            return
        }

        showLoading(true)

        lifecycleScope.launch {
            // Pass avatarId to register function
            val result = authRepository.register(email, password, username, selectedAvatarId)

            showLoading(false)

            result.onSuccess { user ->
                prefsHelper.saveUserId(user.id)
                prefsHelper.setLoggedIn(true)

                Toast.makeText(
                    this@RegisterActivity,
                    "Đăng ký thành công!",
                    Toast.LENGTH_SHORT
                ).show()

                navigateToMain()
            }

            result.onFailure { exception ->
                val errorMessage = when {
                    exception.message?.contains("already in use") == true ->
                        "Email đã được sử dụng"
                    exception.message?.contains("weak-password") == true ->
                        "Mật khẩu quá yếu"
                    exception.message?.contains("network") == true ->
                        "Lỗi kết nối mạng"
                    else -> "Đăng ký thất bại: ${exception.message}"
                }

                prefsHelper.clearData()

                Toast.makeText(
                    this@RegisterActivity,
                    errorMessage,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun validateInput(
        username: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Boolean {

        if (username.isEmpty()) {
            etUsername.error = "Vui lòng nhập tên người dùng"
            etUsername.requestFocus()
            return false
        }

        if (username.length < 3) {
            etUsername.error = "Tên người dùng phải có ít nhất 3 ký tự"
            etUsername.requestFocus()
            return false
        }

        if (email.isEmpty()) {
            etEmail.error = "Vui lòng nhập email"
            etEmail.requestFocus()
            return false
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Email không hợp lệ"
            etEmail.requestFocus()
            return false
        }

        if (password.isEmpty()) {
            etPassword.error = "Vui lòng nhập mật khẩu"
            etPassword.requestFocus()
            return false
        }

        if (password.length < 6) {
            etPassword.error = "Mật khẩu phải có ít nhất 6 ký tự"
            etPassword.requestFocus()
            return false
        }

        if (confirmPassword.isEmpty()) {
            etConfirmPassword.error = "Vui lòng xác nhận mật khẩu"
            etConfirmPassword.requestFocus()
            return false
        }

        if (password != confirmPassword) {
            etConfirmPassword.error = "Mật khẩu không khớp"
            etConfirmPassword.requestFocus()
            return false
        }

        return true
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnRegister.isEnabled = !isLoading
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}