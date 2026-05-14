package com.photopalette.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.photopalette.app.editor.EditorControls
import com.photopalette.app.export.CardExporter
import com.photopalette.app.image.ImageRepository
import com.photopalette.app.image.LoadedImage
import com.photopalette.app.model.PhotoMetadata
import com.photopalette.app.palette.PaletteExtractor
import com.photopalette.app.recent.RecentWork
import com.photopalette.app.recent.RecentWorksManager
import com.photopalette.app.settings.EditorState
import com.photopalette.app.settings.ProfileControls
import com.photopalette.app.template.PaletteCardView
import kotlin.concurrent.thread

class MainActivity : Activity(), EditorControls.Listener {
    private lateinit var homePanel: View
    private lateinit var profilePanel: ScrollView
    private lateinit var loadingPanel: FrameLayout
    private lateinit var editorPanel: ScrollView
    private lateinit var bottomNavBar: View
    private lateinit var editorContent: LinearLayout
    private lateinit var cardView: PaletteCardView
    private lateinit var homeKicker: TextView
    private lateinit var homeTitle: TextView
    private lateinit var homeSubtitle: TextView
    private lateinit var privacyText: TextView
    private lateinit var homeLensOuter: View
    private lateinit var homeLensInner: View
    private lateinit var backButton: Button
    private lateinit var editorTitle: TextView
    private lateinit var themeToggleButton: Button
    private lateinit var navHomeButton: TextView
    private lateinit var navProfileButton: TextView

    private lateinit var state: EditorState
    private lateinit var controls: EditorControls
    private lateinit var profileControls: ProfileControls
    private lateinit var imageRepository: ImageRepository
    private lateinit var cardExporter: CardExporter
    private lateinit var recentWorksManager: RecentWorksManager

    private val recentCardViews = arrayOfNulls<LinearLayout>(3)
    private val recentThumbViews = arrayOfNulls<ImageView>(3)
    private val recentTimeViews = arrayOfNulls<TextView>(3)

    private var currentMetadata = PhotoMetadata()
    private var currentBitmap: Bitmap? = null
    private var currentPalette = PaletteExtractor.FALLBACK.copyOf()
    private var currentImageUri: Uri? = null
    private var isExporting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = EditorState(getSharedPreferences(PREFS, MODE_PRIVATE)).also { it.load() }
        imageRepository = ImageRepository(this)
        cardExporter = CardExporter(this)
        recentWorksManager = RecentWorksManager(this)

        setContentView(R.layout.activity_main)
        bindViews()
        controls = EditorControls(this, state, this).also { it.bind() }
        profileControls = ProfileControls(this, state).also { it.bind() }
        bindEvents()
        applyTopInsets()
        applyThemeMode()
        showHome()
    }

    override fun onDestroy() {
        super.onDestroy()
        currentBitmap?.takeUnless { it.isRecycled }?.recycle()
    }

    private fun bindViews() {
        homePanel = findViewById(R.id.homePanel)
        profilePanel = findViewById(R.id.profilePanel)
        loadingPanel = findViewById(R.id.loadingPanel)
        editorPanel = findViewById(R.id.editorPanel)
        bottomNavBar = findViewById(R.id.bottomNavBar)
        editorContent = findViewById(R.id.editorContent)
        cardView = findViewById(R.id.cardView)
        homeKicker = findViewById(R.id.homeKicker)
        homeTitle = findViewById(R.id.homeTitle)
        homeSubtitle = findViewById(R.id.homeSubtitle)
        privacyText = findViewById(R.id.privacyText)
        homeLensOuter = findViewById(R.id.homeLensOuter)
        homeLensInner = findViewById(R.id.homeLensInner)
        backButton = findViewById(R.id.backButton)
        editorTitle = findViewById(R.id.editorTitle)
        themeToggleButton = findViewById(R.id.themeToggleButton)
        navHomeButton = findViewById(R.id.navHomeButton)
        navProfileButton = findViewById(R.id.navProfileButton)
        recentCardViews[0] = findViewById(R.id.recentCard1)
        recentCardViews[1] = findViewById(R.id.recentCard2)
        recentCardViews[2] = findViewById(R.id.recentCard3)
        recentThumbViews[0] = findViewById(R.id.recentThumb1)
        recentThumbViews[1] = findViewById(R.id.recentThumb2)
        recentThumbViews[2] = findViewById(R.id.recentThumb3)
        recentTimeViews[0] = findViewById(R.id.recentTime1)
        recentTimeViews[1] = findViewById(R.id.recentTime2)
        recentTimeViews[2] = findViewById(R.id.recentTime3)
    }

    private fun bindEvents() {
        findViewById<Button>(R.id.pickButton).setOnClickListener { openImagePicker() }
        findViewById<Button>(R.id.homeAddButton).setOnClickListener { openImagePicker() }
        navHomeButton.setOnClickListener { showHome() }
        navProfileButton.setOnClickListener { showProfile() }
        backButton.setOnClickListener { showHome() }
        themeToggleButton.setOnClickListener { toggleThemeMode() }
        controls.exportButton.setOnClickListener { exportCard() }
        controls.reExtractPaletteButton.setOnClickListener { reExtractPalette() }
        controls.metadataView.setOnLongClickListener {
            resetExifFromPhoto()
            true
        }
        cardView.setOnSwatchClickListener { color -> copyHexToClipboard(color) }
        findViewById<TextView>(R.id.titleInput).addTextChangedListener(textWatcher { updateCardTexts() })
        findViewById<TextView>(R.id.signatureInput).addTextChangedListener(textWatcher { updateCardTexts() })
        controls.metadataInputs().forEach { input ->
            input.addTextChangedListener(textWatcher { updateMetadataFromInputs() })
        }
    }

    private fun applyTopInsets() {
        val statusBarHeight = resources.getIdentifier("status_bar_height", "dimen", "android")
            .takeIf { it > 0 }
            ?.let { resources.getDimensionPixelSize(it) }
            ?: 0
        editorContent.setPadding(
            editorContent.paddingLeft,
            statusBarHeight + dp(22),
            editorContent.paddingRight,
            editorContent.paddingBottom,
        )
    }

    private fun toggleThemeMode() {
        state.toggleNightMode()
        applyThemeMode()
    }

    private fun applyThemeMode() {
        val editorBackground = if (state.nightMode) R.drawable.bg_editor else R.drawable.bg_editor_day
        val homeBackground = if (state.nightMode) R.drawable.bg_home else R.drawable.bg_home_day
        val titleColor = if (state.nightMode) 0xFFEAF2F6.toInt() else 0xFF152025.toInt()
        val homeTitleColor = if (state.nightMode) 0xFFF2F7F9.toInt() else 0xFF172229.toInt()
        val homeSecondaryColor = if (state.nightMode) 0xFF94A7AF.toInt() else 0xFF5F7078.toInt()
        val homeMutedColor = if (state.nightMode) 0xFF6F8189.toInt() else 0xFF7B8C94.toInt()
        val lensBackground = if (state.nightMode) R.drawable.bg_lens_ring else R.drawable.bg_lens_ring_day
        val iconButtonBackground = if (state.nightMode) R.drawable.bg_icon_button else R.drawable.bg_icon_button_day
        homePanel.setBackgroundResource(homeBackground)
        profilePanel.setBackgroundResource(homeBackground)
        loadingPanel.setBackgroundResource(homeBackground)
        editorPanel.setBackgroundResource(editorBackground)
        homeLensOuter.setBackgroundResource(lensBackground)
        homeLensInner.setBackgroundResource(lensBackground)
        homeKicker.setTextColor(if (state.nightMode) 0xFF7BDCF6.toInt() else 0xFF32899D.toInt())
        homeTitle.setTextColor(homeTitleColor)
        homeSubtitle.setTextColor(homeSecondaryColor)
        privacyText.setTextColor(homeMutedColor)
        backButton.setBackgroundResource(iconButtonBackground)
        backButton.setCompoundDrawablesWithIntrinsicBounds(
            getDrawable(if (state.nightMode) R.drawable.ic_back else R.drawable.ic_back_day),
            null,
            null,
            null,
        )
        backButton.stateListAnimator = null
        themeToggleButton.setBackgroundResource(iconButtonBackground)
        themeToggleButton.stateListAnimator = null
        editorTitle.setTextColor(titleColor)
        themeToggleButton.contentDescription = if (state.nightMode) "切换白天模式" else "切换黑夜模式"
        themeToggleButton.setCompoundDrawablesWithIntrinsicBounds(
            getDrawable(
                when {
                    state.nightMode -> R.drawable.ic_moon
                    else -> R.drawable.ic_sun
                },
            ),
            null,
            null,
            null,
        )
        cardView.setNightMode(state.nightMode)
        controls.applyTheme(state.nightMode)
        profileControls.applyTheme(state.nightMode)
    }

    private fun showHome() {
        homePanel.visibility = View.VISIBLE
        profilePanel.visibility = View.GONE
        loadingPanel.visibility = View.GONE
        editorPanel.visibility = View.GONE
        bottomNavBar.visibility = View.VISIBLE
        updateBottomNav(true)
        refreshRecentWorks()
    }

    private fun showProfile() {
        profileControls.refresh()
        homePanel.visibility = View.GONE
        profilePanel.visibility = View.VISIBLE
        loadingPanel.visibility = View.GONE
        editorPanel.visibility = View.GONE
        bottomNavBar.visibility = View.VISIBLE
        updateBottomNav(false)
    }

    private fun showLoading() {
        homePanel.visibility = View.GONE
        profilePanel.visibility = View.GONE
        loadingPanel.visibility = View.VISIBLE
        editorPanel.visibility = View.GONE
        bottomNavBar.visibility = View.GONE
    }

    private fun showEditor(loadedImage: LoadedImage) {
        currentBitmap?.takeIf { it !== loadedImage.bitmap && !it.isRecycled }?.recycle()
        currentBitmap = loadedImage.bitmap
        currentPalette = loadedImage.palette.copyOf()
        currentMetadata = loadedImage.metadata

        controls.setMetadataFields(currentMetadata)
        applyCardState()
        controls.restoreSignatureIfEmpty(state.savedSignature())
        controls.setMetadataText(metadataSummary())
        updateCardTexts()
        controls.refresh()

        homePanel.visibility = View.GONE
        profilePanel.visibility = View.GONE
        loadingPanel.visibility = View.GONE
        editorPanel.visibility = View.VISIBLE
        bottomNavBar.visibility = View.GONE
    }

    private fun updateBottomNav(homeSelected: Boolean) {
        navHomeButton.setTextColor(if (homeSelected) 0xFF56DDFC.toInt() else 0xFF8EA4AE.toInt())
        navProfileButton.setTextColor(if (homeSelected) 0xFF8EA4AE.toInt() else 0xFF56DDFC.toInt())
        navHomeButton.setBackgroundResource(if (homeSelected) R.drawable.bg_nav_item_selected else android.R.color.transparent)
        navProfileButton.setBackgroundResource(if (homeSelected) android.R.color.transparent else R.drawable.bg_nav_item_selected)
    }

    private fun applyCardState() {
        cardView.setPhoto(currentBitmap)
        cardView.setPalette(currentPalette)
        cardView.setMetadata(currentMetadata)
        cardView.setTemplateId(state.templateId)
        cardView.setRatioId(state.ratioId)
        cardView.setShowExposure(state.showExposure)
        cardView.setShowLens(state.showLens)
        cardView.setShowCamera(state.showCamera)
        cardView.setShowHex(state.showHex)
        cardView.setPaletteCount(state.paletteCount)
        cardView.setNightMode(state.nightMode)
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQUEST_PICK_IMAGE)
        } catch (_: Exception) {
            Toast.makeText(this, "无法打开相册，请检查系统设置。", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Uses legacy Activity result API for framework-only implementation.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PICK_IMAGE) return
        if (resultCode != RESULT_OK || data?.data == null) return
        val imageUri = data.data ?: return
        try {
            contentResolver.takePersistableUriPermission(imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
        }
        loadSelectedImage(imageUri)
    }

    private fun loadSelectedImage(imageUri: Uri) {
        showLoading()
        currentImageUri = imageUri
        thread {
            try {
                val loadedImage = imageRepository.loadImage(imageUri, colorCount = state.paletteCount)
                runOnUiThread { showEditor(loadedImage) }
            } catch (_: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "图片无法读取，请重新选择。", Toast.LENGTH_SHORT).show()
                    showHome()
                }
            }
        }
    }

    override fun onTemplateSelected(templateId: String) {
        state.setTemplateId(templateId)
        cardView.setTemplateId(templateId)
        controls.refresh()
    }

    override fun onRatioSelected(ratioId: String) {
        state.setRatioId(ratioId)
        cardView.setRatioId(ratioId)
        controls.refresh()
    }

    override fun onExposureToggled() {
        cardView.setShowExposure(state.toggleExposure())
        controls.refresh()
    }

    override fun onLensToggled() {
        cardView.setShowLens(state.toggleLens())
        controls.refresh()
    }

    override fun onCameraToggled() {
        cardView.setShowCamera(state.toggleCamera())
        controls.refresh()
    }

    override fun onHexToggled() {
        cardView.setShowHex(state.toggleHex())
        controls.refresh()
    }

    override fun onPaletteCountSelected(count: Int) {
        state.setPaletteCount(count)
        cardView.setPaletteCount(state.paletteCount)
        reExtractPalette()
        controls.refresh()
    }

    override fun onExportFormatSelected(exportPng: Boolean) {
        state.setExportPng(exportPng)
        controls.refresh()
    }

    override fun onExportQualitySelected(quality: String) {
        state.setExportQuality(quality)
        controls.refresh()
    }

    override fun onOptionTabSelected(tab: String) {
        state.setOptionTab(tab)
        controls.refresh()
    }

    private fun updateCardTexts() {
        cardView.setTexts(controls.titleText(), controls.signatureText())
        state.setSignature(controls.signatureText())
    }

    private fun updateMetadataFromInputs() {
        currentMetadata = controls.editableMetadata()
        cardView.setMetadata(currentMetadata)
        controls.setMetadataText(metadataSummary())
    }

    private fun reExtractPalette() {
        val bitmap = currentBitmap
        if (bitmap == null || bitmap.isRecycled) {
            Toast.makeText(this, "请先选择照片。", Toast.LENGTH_SHORT).show()
            return
        }

        controls.setReExtracting(true)
        thread {
            val palette = imageRepository.extractPalette(bitmap, state.paletteCount)
            runOnUiThread {
                currentPalette = palette.copyOf()
                cardView.setPalette(currentPalette)
                controls.setReExtracting(false)
                Toast.makeText(this, "色票已更新。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportCard() {
        if (isExporting) return
        if (Build.VERSION.SDK_INT <= 28 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_WRITE_STORAGE)
            return
        }
        controls.exportButton.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        saveCurrentCard()
    }

    private fun copyHexToClipboard(color: Int) {
        val hex = String.format("#%06X", 0xFFFFFF and color)
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("PhotoPalette HEX", hex))
            cardView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            Toast.makeText(this, "已复制 $hex", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "复制失败：$hex", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetExifFromPhoto() {
        val uri = currentImageUri ?: return
        Toast.makeText(this, "正在重新读取 EXIF...", Toast.LENGTH_SHORT).show()
        thread {
            val refreshed = try {
                com.photopalette.app.exif.ExifMetadataReader.read(this, uri)
            } catch (_: Exception) {
                PhotoMetadata()
            }
            runOnUiThread {
                currentMetadata = refreshed
                controls.setMetadataFields(currentMetadata)
                cardView.setMetadata(currentMetadata)
                controls.setMetadataText(metadataSummary())
                Toast.makeText(this, "已重置为照片 EXIF。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun recordRecentWork() {
        val uri = currentImageUri ?: return
        val source = currentBitmap?.takeUnless { it.isRecycled } ?: return
        val title = findViewById<TextView>(R.id.titleInput).text.toString().ifBlank { "未命名作品" }
        thread {
            recentWorksManager.add(uri, source, title)
            runOnUiThread { refreshRecentWorks() }
        }
    }

    private fun refreshRecentWorks() {
        val items = recentWorksManager.list()
        val now = System.currentTimeMillis()
        for (i in 0 until 3) {
            val card = recentCardViews[i] ?: continue
            val thumb = recentThumbViews[i] ?: continue
            val timeView = recentTimeViews[i] ?: continue
            val item = items.getOrNull(i)
            if (item == null) {
                thumb.setImageDrawable(null)
                timeView.text = when (i) {
                    0 -> "暂无作品"
                    1 -> "点击下方按钮开始"
                    else -> "作品将自动收藏"
                }
                card.alpha = 0.55f
                card.setOnClickListener { openImagePicker() }
            } else {
                val bitmap = recentWorksManager.loadThumbnail(item.thumbPath)
                if (bitmap != null) thumb.setImageBitmap(bitmap) else thumb.setImageDrawable(null)
                timeView.text = formatRelativeTime(now, item.createdAt)
                card.alpha = 1f
                card.setOnClickListener {
                    val savedUri = runCatching { Uri.parse(item.imageUri) }.getOrNull()
                    if (savedUri != null) {
                        loadSelectedImage(savedUri)
                    } else {
                        Toast.makeText(this, "原图不可访问，请重新选择。", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun formatRelativeTime(now: Long, then: Long): String {
        val diff = now - then
        return when {
            diff < 60_000L -> "刚刚"
            diff < 3_600_000L -> "${diff / 60_000L} 分钟前"
            diff < 86_400_000L -> "${diff / 3_600_000L} 小时前"
            diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
            else -> "更早"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                saveCurrentCard()
            } else {
                Toast.makeText(this, "导出失败，请检查相册权限或稍后重试。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveCurrentCard() {
        if (isExporting) return
        isExporting = true
        val originalText = controls.exportButton.text
        controls.exportButton.isEnabled = false
        controls.exportButton.text = "导出中..."
        thread {
            var output: Bitmap? = null
            try {
                output = cardView.renderToBitmap(state.exportWidth())
                val uri = cardExporter.save(output, state.exportPng, state.jpegQuality())
                runOnUiThread {
                    if (uri == null) {
                        Toast.makeText(this, "导出失败，请检查相册权限或稍后重试。", Toast.LENGTH_SHORT).show()
                    } else {
                        controls.exportButton.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        recordRecentWork()
                        showExportSuccessDialog(uri)
                    }
                }
            } catch (_: Exception) {
                runOnUiThread { Toast.makeText(this, "导出失败，请检查相册权限或稍后重试。", Toast.LENGTH_SHORT).show() }
            } finally {
                output?.takeUnless { it.isRecycled }?.recycle()
                runOnUiThread {
                    isExporting = false
                    controls.exportButton.isEnabled = true
                    controls.exportButton.text = originalText
                }
            }
        }
    }

    private fun showExportSuccessDialog(uri: Uri) {
        AlertDialog.Builder(this)
            .setTitle("已保存到相册")
            .setMessage("作品卡已导出，可以继续编辑、分享，或返回首页。")
            .setNegativeButton("返回首页") { _, _ -> showHome() }
            .setNeutralButton("继续编辑", null)
            .setPositiveButton("分享") { _, _ -> shareExport(uri) }
            .show()
    }

    private fun shareExport(uri: Uri) {
        val mimeType = if (state.exportPng) "image/png" else "image/jpeg"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(contentResolver, "PhotoPalette", uri)
        }
        try {
            startActivity(Intent.createChooser(intent, "分享 PhotoPalette 作品卡"))
        } catch (_: Exception) {
            Toast.makeText(this, "无法打开分享面板。", Toast.LENGTH_SHORT).show()
        }
    }

    private fun metadataSummary(): String {
        val lines = buildList {
            addLine("地点/日期/相机", currentMetadata.displayText())
            addLine("镜头", currentMetadata.lens)
            addLine("参数", currentMetadata.exposureText())
        }
        return lines.joinToString("\n").ifEmpty { "未读取到 EXIF 信息，模板会自动隐藏空字段。" }
    }

    private fun MutableList<String>.addLine(label: String, value: String) {
        if (value.isNotBlank()) add("$label：${value.trim()}")
    }

    private fun textWatcher(afterChanged: () -> Unit): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = afterChanged()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_PICK_IMAGE = 1001
        private const val REQUEST_WRITE_STORAGE = 1002
        private const val PREFS = "photo_palette_prefs"
    }
}
