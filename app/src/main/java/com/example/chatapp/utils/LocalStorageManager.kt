// File: utils/LocalStorageManager.kt
package com.example.chatapp.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalStorageManager {

    private const val IMAGES_DIR = "images"
    private const val THUMBNAILS_DIR = "thumbnails"
    private const val FILES_DIR = "files"

    // ============================================================================
    // SAVE IMAGE
    // ============================================================================

    fun saveImage(context: Context, imageBytes: ByteArray): String? {
        return try {
            val imagesDir = File(context.filesDir, IMAGES_DIR)
            if (!imagesDir.exists()) {
                imagesDir.mkdirs()
            }

            val fileName = "${UUID.randomUUID()}.jpg"
            val file = File(imagesDir, fileName)

            FileOutputStream(file).use { outputStream ->
                outputStream.write(imageBytes)
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // SAVE THUMBNAIL
    // ============================================================================

    fun saveThumbnail(context: Context, thumbnailBytes: ByteArray): String? {
        return try {
            val thumbnailsDir = File(context.filesDir, THUMBNAILS_DIR)
            if (!thumbnailsDir.exists()) {
                thumbnailsDir.mkdirs()
            }

            val fileName = "${UUID.randomUUID()}_thumb.jpg"
            val file = File(thumbnailsDir, fileName)

            FileOutputStream(file).use { outputStream ->
                outputStream.write(thumbnailBytes)
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // SAVE FILE
    // ============================================================================

    fun saveFile(context: Context, fileUri: Uri, fileName: String): String? {
        return try {
            val filesDir = File(context.filesDir, FILES_DIR)
            if (!filesDir.exists()) {
                filesDir.mkdirs()
            }

            // Generate unique filename
            val extension = fileName.substringAfterLast(".", "")
            val uniqueFileName = "${UUID.randomUUID()}.$extension"
            val file = File(filesDir, uniqueFileName)

            // Copy file
            context.contentResolver.openInputStream(fileUri)?.use { inputStream ->
                FileOutputStream(file).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // LOAD IMAGE
    // ============================================================================

    fun loadImage(context: Context, imagePath: String): Bitmap? {
        return try {
            if (imagePath.isEmpty()) return null

            val file = File(imagePath)
            if (!file.exists()) return null

            BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // LOAD THUMBNAIL
    // ============================================================================

    fun loadThumbnail(context: Context, thumbnailPath: String): Bitmap? {
        return try {
            if (thumbnailPath.isEmpty()) return null

            val file = File(thumbnailPath)
            if (!file.exists()) return null

            BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // DELETE FILE
    // ============================================================================

    fun deleteFile(context: Context, filePath: String): Boolean {
        return try {
            if (filePath.isEmpty()) return false

            val file = File(filePath)
            if (!file.exists()) return false

            file.delete()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ============================================================================
    // GET FILE
    // ============================================================================

    fun getFile(context: Context, filePath: String): File? {
        return try {
            if (filePath.isEmpty()) return null

            val file = File(filePath)
            if (!file.exists()) return null

            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ============================================================================
    // CLEAR ALL IMAGES
    // ============================================================================

    fun clearAllImages(context: Context): Boolean {
        return try {
            val imagesDir = File(context.filesDir, IMAGES_DIR)
            if (imagesDir.exists()) {
                imagesDir.deleteRecursively()
            }

            val thumbnailsDir = File(context.filesDir, THUMBNAILS_DIR)
            if (thumbnailsDir.exists()) {
                thumbnailsDir.deleteRecursively()
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ============================================================================
    // CLEAR ALL FILES
    // ============================================================================

    fun clearAllFiles(context: Context): Boolean {
        return try {
            val filesDir = File(context.filesDir, FILES_DIR)
            if (filesDir.exists()) {
                filesDir.deleteRecursively()
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ============================================================================
    // GET STORAGE SIZE
    // ============================================================================

    fun getStorageSize(context: Context): Long {
        var totalSize = 0L

        try {
            val imagesDir = File(context.filesDir, IMAGES_DIR)
            if (imagesDir.exists()) {
                totalSize += imagesDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
            }

            val thumbnailsDir = File(context.filesDir, THUMBNAILS_DIR)
            if (thumbnailsDir.exists()) {
                totalSize += thumbnailsDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
            }

            val filesDir = File(context.filesDir, FILES_DIR)
            if (filesDir.exists()) {
                totalSize += filesDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return totalSize
    }

    // ============================================================================
    // FILE EXISTS
    // ============================================================================

    fun fileExists(filePath: String): Boolean {
        return try {
            if (filePath.isEmpty()) return false
            File(filePath).exists()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}