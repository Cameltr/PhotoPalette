package com.photopalette.app.image

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.photopalette.app.settings.EditorState
import kotlin.concurrent.thread

internal class ImageSelectionController(
    private val activity: Activity,
    private val state: EditorState,
    private val imageRepository: ImageRepository,
    private val listener: Listener,
) {
    fun openImagePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, REQUEST_PICK_IMAGE)
        } catch (_: Exception) {
            Toast.makeText(activity, "无法打开相册，请检查系统设置。", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        if (requestCode != REQUEST_PICK_IMAGE) return false
        if (resultCode != Activity.RESULT_OK || data?.data == null) return true
        val imageUri = data.data ?: return true
        try {
            activity.contentResolver.takePersistableUriPermission(imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
        }
        loadImage(imageUri)
        return true
    }

    fun loadImage(imageUri: Uri) {
        listener.onImageLoadStarted()
        thread {
            try {
                val loadedImage = imageRepository.loadImage(imageUri, colorCount = state.paletteCount)
                activity.runOnUiThread { listener.onImageLoaded(imageUri, loadedImage) }
            } catch (_: Exception) {
                activity.runOnUiThread {
                    Toast.makeText(activity, "图片无法读取，请重新选择。", Toast.LENGTH_SHORT).show()
                    listener.onImageLoadFailed()
                }
            }
        }
    }

    interface Listener {
        fun onImageLoadStarted()
        fun onImageLoaded(imageUri: Uri, loadedImage: LoadedImage)
        fun onImageLoadFailed()
    }

    companion object {
        const val REQUEST_PICK_IMAGE = 1001
    }
}
