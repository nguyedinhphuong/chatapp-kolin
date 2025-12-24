// File: activities/ImageViewerActivity.kt - LOCAL VERSION
package com.example.chatapp.activities

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.chatapp.R
import com.example.chatapp.utils.LocalStorageManager
import com.github.chrisbanes.photoview.PhotoView

class ImageViewerActivity : AppCompatActivity() {

    private lateinit var photoView: PhotoView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnBack: ImageView
    private lateinit var btnDownload: ImageView

    private var imagePath: String = ""
    private var isLocal: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_viewer)

        imagePath = intent.getStringExtra("imagePath") ?:
                intent.getStringExtra("imageUrl") ?: run {
            Toast.makeText(this, "Lỗi: Không có ảnh", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        isLocal = intent.getBooleanExtra("isLocal", true)

        initViews()
        setupListeners()
        loadImage()
    }

    private fun initViews() {
        photoView = findViewById(R.id.photoView)
        progressBar = findViewById(R.id.progressBar)
        btnBack = findViewById(R.id.btnBack)
        btnDownload = findViewById(R.id.btnDownload)
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnDownload.setOnClickListener {
            Toast.makeText(this, "Ảnh đã lưu trong app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadImage() {
        progressBar.visibility = View.VISIBLE

        try {
            if (isLocal) {
                // Load từ local storage
                val bitmap = LocalStorageManager.loadImage(this, imagePath)

                if (bitmap != null) {
                    photoView.setImageBitmap(bitmap)
                    progressBar.visibility = View.GONE
                } else {
                    Toast.makeText(this, "Không tìm thấy ảnh", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } else {
                // Nếu có URL từ internet (future)
                Toast.makeText(this, "URL images not supported yet", Toast.LENGTH_SHORT).show()
                finish()
            }
        } catch (e: Exception) {
            progressBar.visibility = View.GONE
            Toast.makeText(this, "Lỗi tải ảnh: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }
}