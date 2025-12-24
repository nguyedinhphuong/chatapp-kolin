package com.example.chatapp.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.adapters.AvatarAdapter
import com.example.chatapp.utils.AvatarManager

class AvatarSelectorActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var btnBack: ImageView
    private lateinit var avatarAdapter: AvatarAdapter

    private var currentAvatarId: Int = 12

    companion object {
        const val EXTRA_CURRENT_AVATAR_ID = "current_avatar_id"
        const val EXTRA_SELECTED_AVATAR_ID = "selected_avatar_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avatar_selector)

        currentAvatarId = intent.getIntExtra(EXTRA_CURRENT_AVATAR_ID, 12)

        initViews()
        setupRecyclerView()
        setupListeners()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        btnBack = findViewById(R.id.btnBack)
    }

    private fun setupRecyclerView() {
        avatarAdapter = AvatarAdapter(currentAvatarId) { avatarItem ->
            selectAvatar(avatarItem.id)
        }

        recyclerView.apply {
            layoutManager = GridLayoutManager(this@AvatarSelectorActivity, 3)
            adapter = avatarAdapter
        }

        avatarAdapter.submitList(AvatarManager.AVATARS)
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun selectAvatar(avatarId: Int) {
        val resultIntent = Intent()
        resultIntent.putExtra(EXTRA_SELECTED_AVATAR_ID, avatarId)
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}