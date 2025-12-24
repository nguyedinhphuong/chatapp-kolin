// File: activities/AdminLoginActivity.kt
package com.example.chatapp.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.repositories.AdminRepository
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class AdminLoginActivity : AppCompatActivity() {

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: Button
    private lateinit var progressBar: ProgressBar

    private lateinit var adminRepository: AdminRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_login)

        adminRepository = AdminRepository()

        // Check if already logged in
        if (adminRepository.isAdminLoggedIn()) {
            navigateToDashboard()
            return
        }

        initViews()
        setupListeners()
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun setupListeners() {
        btnLogin.setOnClickListener {
            loginAdmin()
        }
    }

    private fun loginAdmin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty()) {
            etEmail.error = "Vui lòng nhập email"
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Vui lòng nhập mật khẩu"
            return
        }

        showLoading(true)

        lifecycleScope.launch {
            val result = adminRepository.adminLogin(email, password)

            showLoading(false)

            result.onSuccess {
                Toast.makeText(
                    this@AdminLoginActivity,
                    "Đăng nhập thành công",
                    Toast.LENGTH_SHORT
                ).show()
                navigateToDashboard()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    this@AdminLoginActivity,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !isLoading
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, AdminDashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}