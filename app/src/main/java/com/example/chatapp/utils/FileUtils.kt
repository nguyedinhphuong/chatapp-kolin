// File: utils/FileUtils.kt
package com.example.chatapp.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream

object FileUtils {

    // ============================================================================
    // COMPRESS IMAGE
    // ============================================================================

    fun compressImage(context: Context, uri: Uri, quality: Int = 80): ByteArray? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            // Resize nếu ảnh quá lớn
            val resizedBitmap = if (bitmap.width > 1920 || bitmap.height > 1920) {
                val ratio = 1920.0 / maxOf(bitmap.width, bitmap.height)
                val newWidth = (bitmap.width * ratio).toInt()
                val newHeight = (bitmap.height * ratio).toInt()
                Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
            } else {
                bitmap
            }

            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            val result = outputStream.toByteArray()

            if (bitmap != resizedBitmap) bitmap.recycle()
            resizedBitmap.recycle()
            outputStream.close()

            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // CREATE THUMBNAIL
    // ============================================================================

    fun createThumbnail(context: Context, uri: Uri, size: Int = 300): ByteArray? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            val ratio = size.toFloat() / maxOf(bitmap.width, bitmap.height)
            val newWidth = (bitmap.width * ratio).toInt()
            val newHeight = (bitmap.height * ratio).toInt()

            val thumbnail = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)

            val outputStream = ByteArrayOutputStream()
            thumbnail.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            val result = outputStream.toByteArray()

            bitmap.recycle()
            thumbnail.recycle()
            outputStream.close()

            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // GET FILE NAME
    // ============================================================================

    fun getFileName(context: Context, uri: Uri): String {
        var fileName = "file"

        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return fileName
    }

    // ============================================================================
    // GET FILE SIZE
    // ============================================================================

    fun getFileSize(context: Context, uri: Uri): Long {
        var fileSize = 0L

        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0) {
                        fileSize = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return fileSize
    }

    // ============================================================================
    // GET FILE TYPE
    // ============================================================================

    fun getFileType(fileName: String): String {
        val extension = fileName.substringAfterLast(".", "")

        return when (extension.lowercase()) {
            "pdf" -> "pdf"
            "doc", "docx" -> "doc"
            "xls", "xlsx" -> "xls"
            "ppt", "pptx" -> "ppt"
            "txt" -> "txt"
            "jpg", "jpeg", "png", "gif" -> "image"
            "mp4", "avi", "mkv" -> "video"
            "mp3", "wav" -> "audio"
            "zip", "rar" -> "archive"
            else -> "file"
        }
    }

    // ============================================================================
    // FORMAT FILE SIZE
    // ============================================================================

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }

    // ============================================================================
    // READ FILE AS BYTES
    // ============================================================================

    fun readFileAsBytes(context: Context, uri: Uri): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.readBytes()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // VALIDATE FILE SIZE
    // ============================================================================

    fun isFileSizeValid(fileSize: Long, maxSizeMB: Int = 10): Boolean {
        val maxSizeBytes = maxSizeMB * 1024 * 1024
        return fileSize <= maxSizeBytes
    }

    // ============================================================================
    // VALIDATE IMAGE FILE
    // ============================================================================

    fun isImageFile(fileName: String): Boolean {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return extension in listOf("jpg", "jpeg", "png", "gif", "webp")
    }
}