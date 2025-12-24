// File: activities/ProfileActivity.kt
package com.example.chatapp.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.models.User
import com.example.chatapp.repositories.AuthRepository
import com.example.chatapp.utils.AvatarManager
import com.example.chatapp.utils.Constants
import com.example.chatapp.utils.SharedPrefsHelper
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var btnEdit: ImageView
    private lateinit var btnChangePhoto: ImageView
    private lateinit var ivProfileImage: ImageView
    private lateinit var tvUsername: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvBio: TextView
    private lateinit var tvCreatedDate: TextView
    private lateinit var statusIndicator: View
    private lateinit var btnEditProfile: Button
    private lateinit var btnLogout: Button

    private lateinit var authRepository: AuthRepository
    private lateinit var prefsHelper: SharedPrefsHelper
    private lateinit var firestore: FirebaseFirestore

    private var currentUser: User? = null
    private var selectedAvatarId: Int = 12

    // Launcher để chọn avatar
    private val avatarSelectorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val avatarId = result.data?.getIntExtra(
                AvatarSelectorActivity.EXTRA_SELECTED_AVATAR_ID,
                selectedAvatarId
            ) ?: selectedAvatarId

            selectedAvatarId = avatarId
            ivProfileImage.setImageResource(AvatarManager.getAvatarResource(selectedAvatarId))
            updateUserAvatarInFirestore()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        authRepository = AuthRepository()
        prefsHelper = SharedPrefsHelper(this)
        firestore = FirebaseFirestore.getInstance()

        initViews()
        setupListeners()
        loadUserProfile()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        btnEdit = findViewById(R.id.btnEdit)
        btnChangePhoto = findViewById(R.id.btnChangePhoto)
        ivProfileImage = findViewById(R.id.ivProfileImage)
        tvUsername = findViewById(R.id.tvUsername)
        tvEmail = findViewById(R.id.tvEmail)
        tvStatus = findViewById(R.id.tvStatus)
        tvBio = findViewById(R.id.tvBio)
        tvCreatedDate = findViewById(R.id.tvCreatedDate)
        statusIndicator = findViewById(R.id.statusIndicator)
        btnEditProfile = findViewById(R.id.btnEditProfile)
        btnLogout = findViewById(R.id.btnLogout)
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnEdit.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        btnEditProfile.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        btnChangePhoto.setOnClickListener {
            openAvatarSelector()
        }

        btnLogout.setOnClickListener { showLogoutDialog() }
    }

    private fun openAvatarSelector() {
        val intent = Intent(this, AvatarSelectorActivity::class.java)
        intent.putExtra(AvatarSelectorActivity.EXTRA_CURRENT_AVATAR_ID, selectedAvatarId)
        avatarSelectorLauncher.launch(intent)
    }

    private fun loadUserProfile() {
        val userId = authRepository.getCurrentUserId()
        if (userId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy thông tin người dùng", Toast.LENGTH_SHORT).show()
            navigateToLogin()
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
                    selectedAvatarId = user.avatarId
                    displayUserInfo(user)
                } ?: run {
                    Toast.makeText(
                        this@ProfileActivity,
                        "Không tìm thấy thông tin người dùng",
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToLogin()
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@ProfileActivity,
                    "Lỗi tải thông tin: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun displayUserInfo(user: User) {
        tvUsername.text = user.username
        tvEmail.text = user.email
        tvBio.text = if (user.bio.isEmpty()) "Chưa có giới thiệu" else user.bio
        ivProfileImage.setImageResource(AvatarManager.getAvatarResource(user.avatarId))

        val isOnline = user.status == "online"
        tvStatus.text = if (isOnline) "Online" else "Offline"
        val statusColor = if (isOnline) R.color.green else R.color.gray
        tvStatus.setTextColor(getColor(statusColor))
        statusIndicator.backgroundTintList = getColorStateList(statusColor)

        try {
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            tvCreatedDate.text = dateFormat.format(Date(user.createAt))
        } catch (e: Exception) {
            tvCreatedDate.text = "N/A"
        }
    }

    private fun updateUserAvatarInFirestore() {
        val userId = authRepository.getCurrentUserId() ?: return

        firestore.collection(Constants.USERS_COLLECTION)
            .document(userId)
            .update("avatarId", selectedAvatarId)
            .addOnSuccessListener {
                Toast.makeText(this, "Cập nhật avatar thành công", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Lỗi cập nhật avatar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Đăng xuất")
            .setMessage("Bạn có chắc chắn muốn đăng xuất?")
            .setPositiveButton("Đăng xuất") { dialog, _ ->
                dialog.dismiss()
                logoutUser()
            }
            .setNegativeButton("Hủy") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun logoutUser() {
        lifecycleScope.launch {
            val result = authRepository.logout()
            result.onSuccess {
                prefsHelper.clearData()
                Toast.makeText(this@ProfileActivity, "Đã đăng xuất", Toast.LENGTH_SHORT).show()
                navigateToLogin()
            }
            result.onFailure { exception ->
                Toast.makeText(
                    this@ProfileActivity,
                    "Lỗi đăng xuất: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        loadUserProfile()
    }
}
