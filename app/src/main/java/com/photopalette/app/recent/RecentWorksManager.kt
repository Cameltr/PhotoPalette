package com.photopalette.app.recent

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** 简单的最近作品本地存档：缩略图保存到内部目录，元数据保存到 SharedPreferences。 */
class RecentWorksManager(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val thumbDir: File = File(context.filesDir, "recent_thumbs").also { if (!it.exists()) it.mkdirs() }

    fun list(): List<RecentWork> {
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                RecentWork(
                    imageUri = o.optString("imageUri", ""),
                    thumbPath = o.optString("thumbPath", ""),
                    title = o.optString("title", ""),
                    createdAt = o.optLong("createdAt", 0L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(imageUri: Uri, source: Bitmap, title: String) {
        val thumbFile = File(thumbDir, "thumb_${System.currentTimeMillis()}.jpg")
        try {
            val scaled = createThumbnail(source)
            FileOutputStream(thumbFile).use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            scaled.takeUnless { it === source || it.isRecycled }?.recycle()
        } catch (_: Exception) {
            return
        }
        val newWork = RecentWork(
            imageUri = imageUri.toString(),
            thumbPath = thumbFile.absolutePath,
            title = title,
            createdAt = System.currentTimeMillis(),
        )
        // 同 URI 去重，并保留前 MAX 条
        val existing = list().filter { it.imageUri != newWork.imageUri }
        val updated = (listOf(newWork) + existing).take(MAX)
        save(updated)
        // 清理多余缩略图
        existing.drop(MAX - 1).forEach { runCatching { File(it.thumbPath).delete() } }
    }

    fun loadThumbnail(path: String): Bitmap? {
        if (path.isEmpty()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    private fun createThumbnail(source: Bitmap): Bitmap {
        val target = THUMB_SIZE
        val width = source.width
        val height = source.height
        val side = minOf(width, height)
        val cropX = (width - side) / 2
        val cropY = (height - side) / 2
        val cropped = Bitmap.createBitmap(source, cropX, cropY, side, side)
        return Bitmap.createScaledBitmap(cropped, target, target, true).also {
            if (it !== cropped) cropped.recycle()
        }
    }

    private fun save(list: List<RecentWork>) {
        val array = JSONArray()
        list.forEach { work ->
            array.put(
                JSONObject().apply {
                    put("imageUri", work.imageUri)
                    put("thumbPath", work.thumbPath)
                    put("title", work.title)
                    put("createdAt", work.createdAt)
                },
            )
        }
        prefs.edit().putString(KEY_LIST, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "photopalette_recent"
        private const val KEY_LIST = "recent_list"
        private const val MAX = 6
        private const val THUMB_SIZE = 240
    }
}

data class RecentWork(
    val imageUri: String,
    val thumbPath: String,
    val title: String,
    val createdAt: Long,
)
