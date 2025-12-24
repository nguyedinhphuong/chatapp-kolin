package com.example.chatapp.activities

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.utils.SharedPrefsHelper
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvRegister: TextView
    private lateinit var tvForgotPassword: TextView
    private lateinit var tvAdminAccess: TextView

    private lateinit var authRepository: AuthRepository
    private lateinit var prefsHelper: SharedPrefsHelper

    private var clickCount = 0
    private var lastClickTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            setContentView(R.layout.activity_login)

            authRepository = AuthRepository()
            prefsHelper = SharedPrefsHelper(this)

            // Kiểm tra đã đăng nhập chưa
            if (authRepository.isLoggedIn()) {
                navigateToMain()
                return
            }

            initViews()
            setupListeners()

        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        progressBar = findViewById(R.id.progressBar)
        tvRegister = findViewById(R.id.tvRegister)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)
        tvAdminAccess = findViewById(R.id.tvAdminAccess)
    }

    private fun setupListeners() {
        btnLogin.setOnClickListener {
            loginUser()
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        tvForgotPassword.setOnClickListener {
            Toast.makeText(this, "Tính năng đang phát triển", Toast.LENGTH_SHORT).show()
        }

        val root = findViewById<View>(R.id.rootLayout)

        root.setOnClickListener {
            val now = System.currentTimeMillis()

            if(now - lastClickTime < 500) {
                clickCount++
                if(clickCount >=5){
                    tvAdminAccess.visibility = View.VISIBLE
                    Toast.makeText(this, "Admin mode enabled", Toast.LENGTH_SHORT).show()
                }
            }else{
                clickCount = 1
            }

            lastClickTime = now
        }
        tvAdminAccess.setOnClickListener {
            startActivity(Intent(this, AdminLoginActivity::class.java))
        }
    }

    private fun loginUser() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (!validateInput(email, password)) return

        showLoading(true)

        lifecycleScope.launch {
            try {
                val result = authRepository.login(email, password)

                showLoading(false)

                result.onSuccess { user ->
                    prefsHelper.saveUserId(user.id)
                    prefsHelper.setLoggedIn(true)

                    Toast.makeText(
                        this@LoginActivity,
                        "Đăng nhập thành công",
                        Toast.LENGTH_SHORT
                    ).show()

                    navigateToMain()
                }

                result.onFailure { exception ->
                    val errorMessage = when {
                        exception.message?.contains("password") == true ->
                            "Email hoặc mật khẩu không đúng"
                        exception.message?.contains("network") == true ->
                            "Lỗi kết nối mạng"
                        else -> "Đăng nhập thất bại: ${exception.message}"
                    }
                    Toast.makeText(this@LoginActivity, errorMessage, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(this@LoginActivity, "Lỗi: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun validateInput(email: String, password: String): Boolean {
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

        return true
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !isLoading
    }

    private fun navigateToMain() {
        try {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi navigate: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }
}