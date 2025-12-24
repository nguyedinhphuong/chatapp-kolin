// File: fragments/ProfileFragment.kt
package com.example.chatapp.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.chatapp.R
import com.example.chatapp.activities.AvatarSelectorActivity
import com.example.chatapp.activities.EditProfileActivity
import com.example.chatapp.activities.LoginActivity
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

class ProfileFragment : Fragment() {

    private lateinit var ivProfileImage: ImageView
    private lateinit var btnChangePhoto: ImageView
    private lateinit var tvUsername: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvBio: TextView
    private lateinit var tvFriendsCount: TextView
    private lateinit var tvPostsCount: TextView
    private lateinit var tvStatus: TextView
    private lateinit var statusIndicator: View
    private lateinit var tvCreatedDate: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var btnLogout: Button

    private lateinit var authRepository: AuthRepository
    private lateinit var prefsHelper: SharedPrefsHelper
    private lateinit var firestore: FirebaseFirestore

    private var currentUser: User? = null
    private var selectedAvatarId: Int = 12

    private val avatarSelectorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val avatarId = result.data?.getIntExtra(
                AvatarSelectorActivity.EXTRA_SELECTED_AVATAR_ID,
                selectedAvatarId
            ) ?: selectedAvatarId

            selectedAvatarId = avatarId
            ivProfileImage.setImageResource(AvatarManager.getAvatarResource(selectedAvatarId))
            updateUserAvatarInFirestore()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)

        authRepository = AuthRepository()
        prefsHelper = SharedPrefsHelper(requireContext())
        firestore = FirebaseFirestore.getInstance()

        setupListeners()
        loadUserProfile()
    }

    private fun initViews(view: View) {
        ivProfileImage = view.findViewById(R.id.ivProfileImage)
        btnChangePhoto = view.findViewById(R.id.btnChangePhoto)
        tvUsername = view.findViewById(R.id.tvUsername)
        tvEmail = view.findViewById(R.id.tvEmail)
        tvBio = view.findViewById(R.id.tvBio)
        tvFriendsCount = view.findViewById(R.id.tvFriendsCount)
        tvPostsCount = view.findViewById(R.id.tvPostsCount)
        tvStatus = view.findViewById(R.id.tvStatus)
        statusIndicator = view.findViewById(R.id.statusIndicator)
        tvCreatedDate = view.findViewById(R.id.tvCreatedDate)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnLogout = view.findViewById(R.id.btnLogout)
    }

    private fun setupListeners() {
        btnChangePhoto.setOnClickListener {
            openAvatarSelector()
        }

        btnEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }

        btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun openAvatarSelector() {
        val intent = Intent(requireContext(), AvatarSelectorActivity::class.java)
        intent.putExtra(AvatarSelectorActivity.EXTRA_CURRENT_AVATAR_ID, selectedAvatarId)
        avatarSelectorLauncher.launch(intent)
    }

    private fun loadUserProfile() {
        val userId = authRepository.getCurrentUserId()
        if (userId == null) {
            Toast.makeText(context, "Lỗi: Không tìm thấy thông tin người dùng", Toast.LENGTH_SHORT).show()
            navigateToLogin()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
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
                        context,
                        "Không tìm thấy thông tin người dùng",
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToLogin()
                }

            } catch (e: Exception) {
                Toast.makeText(
                    context,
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

        // Stats
        tvFriendsCount.text = "${user.friendsCount}\nBạn bè"
        tvPostsCount.text = "${user.postsCount}\nBài viết"

        // Status
        val isOnline = user.status == "online"
        tvStatus.text = if (isOnline) "Online" else "Offline"
        val statusColor = if (isOnline) R.color.green else R.color.gray
        tvStatus.setTextColor(resources.getColor(statusColor, null))
        statusIndicator.backgroundTintList = resources.getColorStateList(statusColor, null)

        // Created date
        try {
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            tvCreatedDate.text = "Tham gia: ${dateFormat.format(Date(user.createAt))}"
        } catch (e: Exception) {
            tvCreatedDate.text = "Tham gia: N/A"
        }
    }

    private fun updateUserAvatarInFirestore() {
        val userId = authRepository.getCurrentUserId() ?: return

        firestore.collection(Constants.USERS_COLLECTION)
            .document(userId)
            .update("avatarId", selectedAvatarId)
            .addOnSuccessListener {
                Toast.makeText(context, "Cập nhật avatar thành công", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Lỗi cập nhật avatar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showLogoutDialog() {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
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
        viewLifecycleOwner.lifecycleScope.launch {
            val result = authRepository.logout()
            result.onSuccess {
                prefsHelper.clearData()
                Toast.makeText(context, "Đã đăng xuất", Toast.LENGTH_SHORT).show()
                navigateToLogin()
            }
            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi đăng xuất: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun navigateToLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onResume() {
        super.onResume()
        loadUserProfile()
    }
}