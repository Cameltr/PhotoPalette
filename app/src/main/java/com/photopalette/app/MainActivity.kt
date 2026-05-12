package com.photopalette.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity(), EditorControls.Listener {
    private lateinit var homePanel: View
    private lateinit var loadingPanel: FrameLayout
    private lateinit var editorPanel: ScrollView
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

    private lateinit var state: EditorState
    private lateinit var controls: EditorControls
    private lateinit var imageRepository: ImageRepository
    private lateinit var cardExporter: CardExporter

    private var currentMetadata = PhotoMetadata()
    private var currentBitmap: Bitmap? = null
    private var currentPalette = PaletteExtractor.FALLBACK.copyOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = EditorState(getSharedPreferences(PREFS, MODE_PRIVATE)).also { it.load() }
        imageRepository = ImageRepository(this)
        cardExporter = CardExporter(this)

        setContentView(R.layout.activity_main)
        bindViews()
        controls = EditorControls(this, state, this).also { it.bind() }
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
        loadingPanel = findViewById(R.id.loadingPanel)
        editorPanel = findViewById(R.id.editorPanel)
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
    }

    private fun bindEvents() {
        findViewById<Button>(R.id.pickButton).setOnClickListener { openImagePicker() }
        backButton.setOnClickListener { showHome() }
        themeToggleButton.setOnClickListener { toggleThemeMode() }
        controls.exportButton.setOnClickListener { exportCard() }
        controls.reExtractPaletteButton.setOnClickListener { reExtractPalette() }
        findViewById<TextView>(R.id.titleInput).addTextChangedListener(textWatcher { updateCardTexts() })
        findViewById<TextView>(R.id.signatureInput).addTextChangedListener(textWatcher { updateCardTexts() })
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
    }

    private fun showHome() {
        homePanel.visibility = View.VISIBLE
        loadingPanel.visibility = View.GONE
        editorPanel.visibility = View.GONE
    }

    private fun showLoading() {
        homePanel.visibility = View.GONE
        loadingPanel.visibility = View.VISIBLE
        editorPanel.visibility = View.GONE
    }

    private fun showEditor(loadedImage: LoadedImage) {
        currentBitmap?.takeIf { it !== loadedImage.bitmap && !it.isRecycled }?.recycle()
        currentBitmap = loadedImage.bitmap
        currentPalette = loadedImage.palette.copyOf()
        currentMetadata = loadedImage.metadata

        applyCardState()
        controls.restoreSignatureIfEmpty(state.savedSignature())
        controls.setMetadataText(metadataSummary())
        updateCardTexts()
        controls.refresh()

        homePanel.visibility = View.GONE
        loadingPanel.visibility = View.GONE
        editorPanel.visibility = View.VISIBLE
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
        thread {
            try {
                val loadedImage = imageRepository.loadImage(imageUri)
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

    override fun onExportFormatSelected(exportPng: Boolean) {
        state.setExportPng(exportPng)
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

    private fun reExtractPalette() {
        val bitmap = currentBitmap
        if (bitmap == null || bitmap.isRecycled) {
            Toast.makeText(this, "请先选择照片。", Toast.LENGTH_SHORT).show()
            return
        }

        controls.setReExtracting(true)
        thread {
            val palette = imageRepository.extractPalette(bitmap)
            runOnUiThread {
                currentPalette = palette.copyOf()
                cardView.setPalette(currentPalette)
                controls.setReExtracting(false)
                Toast.makeText(this, "色票已更新。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportCard() {
        if (Build.VERSION.SDK_INT <= 28 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_WRITE_STORAGE)
            return
        }
        saveCurrentCard()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                saveCurrentCard()
            } else {
                Toast.makeText(this, "需要保存权限才能导出图片。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveCurrentCard() {
        thread {
            var output: Bitmap? = null
            try {
                output = cardView.renderToBitmap()
                val uri = cardExporter.save(output, state.exportPng)
                runOnUiThread {
                    Toast.makeText(this, if (uri == null) "导出失败，请稍后重试。" else "已保存到相册。", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                runOnUiThread { Toast.makeText(this, "导出失败，请稍后重试。", Toast.LENGTH_SHORT).show() }
            } finally {
                output?.takeUnless { it.isRecycled }?.recycle()
            }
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
