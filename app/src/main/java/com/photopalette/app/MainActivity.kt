package com.photopalette.app

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var homePanel: View
    private lateinit var loadingPanel: FrameLayout
    private lateinit var editorPanel: ScrollView
    private lateinit var cardView: PaletteCardView
    private lateinit var titleInput: EditText
    private lateinit var signatureInput: EditText
    private lateinit var metadataView: TextView
    private lateinit var minimalTemplateButton: Button
    private lateinit var magazineTemplateButton: Button
    private lateinit var cityTemplateButton: Button
    private lateinit var originalRatioButton: Button
    private lateinit var ratio45Button: Button
    private lateinit var ratio34Button: Button
    private lateinit var ratio11Button: Button
    private lateinit var ratio916Button: Button
    private lateinit var displayExposureButton: Button
    private lateinit var displayLensButton: Button
    private lateinit var displayCameraButton: Button
    private lateinit var displayHexButton: Button
    private lateinit var exportJpegButton: Button
    private lateinit var exportPngButton: Button
    private lateinit var exportButton: Button
    private lateinit var reExtractPaletteButton: Button
    private lateinit var preferences: SharedPreferences

    private var currentMetadata = PhotoMetadata()
    private var currentBitmap: Bitmap? = null
    private var currentPalette = PaletteExtractor.FALLBACK.copyOf()
    private var currentTemplateId = PaletteCardView.TEMPLATE_MINIMAL
    private var currentRatioId = PaletteCardView.RATIO_ORIGINAL
    private var showExposure = true
    private var showLens = true
    private var showCamera = true
    private var showHex = true
    private var exportPng = false
    private var currentOptionTab = OPTION_TAB_TEMPLATE
    private lateinit var tabTemplateButton: Button
    private lateinit var tabRatioButton: Button
    private lateinit var tabDisplayButton: Button
    private lateinit var tabExportButton: Button
    private lateinit var templateRow: View
    private lateinit var ratioRow: View
    private lateinit var displayRow: View
    private lateinit var exportRow: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE)
        currentTemplateId = PaletteCardView.TEMPLATE_MINIMAL
        currentRatioId = preferences.getString("ratioId", PaletteCardView.RATIO_ORIGINAL) ?: PaletteCardView.RATIO_ORIGINAL
        // Migration: legacy single "showExif" key now maps to all three sub-toggles.
        val legacyExif = preferences.getBoolean("showExif", true)
        showExposure = preferences.getBoolean("showExposure", legacyExif)
        showLens = preferences.getBoolean("showLens", legacyExif)
        showCamera = preferences.getBoolean("showCamera", legacyExif)
        showHex = preferences.getBoolean("showHex", true)
        exportPng = preferences.getBoolean("exportPng", false)
        currentOptionTab = preferences.getString("optionTab", OPTION_TAB_RATIO) ?: OPTION_TAB_RATIO
        if (currentOptionTab == OPTION_TAB_TEMPLATE) currentOptionTab = OPTION_TAB_RATIO

        setContentView(R.layout.activity_main)
        bindViews()
        bindEvents()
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
        cardView = findViewById(R.id.cardView)
        titleInput = findViewById(R.id.titleInput)
        signatureInput = findViewById(R.id.signatureInput)
        metadataView = findViewById(R.id.metadataView)
        minimalTemplateButton = findViewById(R.id.minimalTemplateButton)
        magazineTemplateButton = findViewById(R.id.magazineTemplateButton)
        cityTemplateButton = findViewById(R.id.cityTemplateButton)
        originalRatioButton = findViewById(R.id.originalRatioButton)
        ratio45Button = findViewById(R.id.ratio45Button)
        ratio34Button = findViewById(R.id.ratio34Button)
        ratio11Button = findViewById(R.id.ratio11Button)
        ratio916Button = findViewById(R.id.ratio916Button)
        displayExposureButton = findViewById(R.id.displayExposureButton)
        displayLensButton = findViewById(R.id.displayLensButton)
        displayCameraButton = findViewById(R.id.displayCameraButton)
        displayHexButton = findViewById(R.id.displayHexButton)
        exportJpegButton = findViewById(R.id.exportJpegButton)
        exportPngButton = findViewById(R.id.exportPngButton)
        exportButton = findViewById(R.id.exportButton)
        reExtractPaletteButton = findViewById(R.id.reExtractPaletteButton)
        tabTemplateButton = findViewById(R.id.tabTemplateButton)
        tabRatioButton = findViewById(R.id.tabRatioButton)
        tabDisplayButton = findViewById(R.id.tabDisplayButton)
        tabExportButton = findViewById(R.id.tabExportButton)
        templateRow = findViewById(R.id.templateRow)
        ratioRow = findViewById(R.id.ratioRow)
        displayRow = findViewById(R.id.displayRow)
        exportRow = findViewById(R.id.exportRow)
    }

    private fun bindEvents() {
        findViewById<Button>(R.id.pickButton).setOnClickListener { openImagePicker() }
        findViewById<Button>(R.id.backButton).setOnClickListener { showHome() }

        titleInput.addTextChangedListener(textWatcher { updateCardTexts() })
        signatureInput.addTextChangedListener(textWatcher { updateCardTexts() })

        minimalTemplateButton.setOnClickListener { setMinimalTemplate() }
        originalRatioButton.setOnClickListener { setRatio(PaletteCardView.RATIO_ORIGINAL) }
        ratio45Button.setOnClickListener { setRatio(PaletteCardView.RATIO_4_5) }
        ratio34Button.setOnClickListener { setRatio(PaletteCardView.RATIO_3_4) }
        ratio11Button.setOnClickListener { setRatio(PaletteCardView.RATIO_1_1) }
        ratio916Button.setOnClickListener { setRatio(PaletteCardView.RATIO_9_16) }
        displayExposureButton.setOnClickListener {
            showExposure = !showExposure
            preferences.edit().putBoolean("showExposure", showExposure).apply()
            cardView.setShowExposure(showExposure)
            refreshOptionLabels()
        }
        displayLensButton.setOnClickListener {
            showLens = !showLens
            preferences.edit().putBoolean("showLens", showLens).apply()
            cardView.setShowLens(showLens)
            refreshOptionLabels()
        }
        displayCameraButton.setOnClickListener {
            showCamera = !showCamera
            preferences.edit().putBoolean("showCamera", showCamera).apply()
            cardView.setShowCamera(showCamera)
            refreshOptionLabels()
        }
        displayHexButton.setOnClickListener {
            showHex = !showHex
            preferences.edit().putBoolean("showHex", showHex).apply()
            cardView.setShowHex(showHex)
            refreshOptionLabels()
        }
        reExtractPaletteButton.setOnClickListener { reExtractPalette() }
        exportJpegButton.setOnClickListener { setExportPng(false) }
        exportPngButton.setOnClickListener { setExportPng(true) }
        exportButton.setOnClickListener { exportCard() }

        tabRatioButton.setOnClickListener { setOptionTab(OPTION_TAB_RATIO) }
        tabDisplayButton.setOnClickListener { setOptionTab(OPTION_TAB_DISPLAY) }
        tabExportButton.setOnClickListener { setOptionTab(OPTION_TAB_EXPORT) }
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

    private fun showEditor(bitmap: Bitmap, palette: IntArray, metadata: PhotoMetadata) {
        currentBitmap?.takeIf { it !== bitmap && !it.isRecycled }?.recycle()
        currentBitmap = bitmap
        currentPalette = palette.copyOf()
        currentMetadata = metadata

        cardView.setPhoto(bitmap)
        cardView.setPalette(currentPalette)
        cardView.setMetadata(currentMetadata)
        cardView.setTemplateId(currentTemplateId)
        cardView.setRatioId(currentRatioId)
        cardView.setShowExposure(showExposure)
        cardView.setShowLens(showLens)
        cardView.setShowCamera(showCamera)
        cardView.setShowHex(showHex)

        if (signatureInput.text.isEmpty()) {
            signatureInput.setText(preferences.getString("signature", "").orEmpty())
        }
        metadataView.text = metadataSummary()
        updateCardTexts()
        refreshOptionLabels()
        applyOptionTab()
        updateExportButton()

        homePanel.visibility = View.GONE
        loadingPanel.visibility = View.GONE
        editorPanel.visibility = View.VISIBLE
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
                val bitmap = decodeBitmap(imageUri, 2200)
                val palette = PaletteExtractor.extract(bitmap)
                val metadata = ExifMetadataReader.read(this, imageUri)
                runOnUiThread { showEditor(bitmap, palette, metadata) }
            } catch (_: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "图片无法读取，请重新选择。", Toast.LENGTH_SHORT).show()
                    showHome()
                }
            }
        }
    }

    @Throws(IOException::class)
    private fun decodeBitmap(imageUri: Uri, targetSize: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(imageUri).use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }

        val maxSize = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSize / sampleSize > targetSize) sampleSize *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        contentResolver.openInputStream(imageUri).use { input ->
            return BitmapFactory.decodeStream(input, null, options) ?: throw IOException("Bitmap decode returned null")
        }
    }

    private fun setMinimalTemplate() {
        currentTemplateId = PaletteCardView.TEMPLATE_MINIMAL
        preferences.edit().putString("templateId", currentTemplateId).apply()
        cardView.setTemplateId(currentTemplateId)
        refreshOptionLabels()
    }

    private fun setRatio(ratioId: String) {
        currentRatioId = ratioId
        preferences.edit().putString("ratioId", ratioId).apply()
        cardView.setRatioId(ratioId)
        refreshOptionLabels()
    }

    private fun setExportPng(value: Boolean) {
        exportPng = value
        preferences.edit().putBoolean("exportPng", exportPng).apply()
        updateExportButton()
        refreshOptionLabels()
    }

    private fun updateCardTexts() {
        cardView.setTexts(titleInput.text?.toString().orEmpty(), signatureInput.text?.toString().orEmpty())
        preferences.edit().putString("signature", signatureInput.text?.toString().orEmpty()).apply()
    }

    private fun reExtractPalette() {
        val bitmap = currentBitmap
        if (bitmap == null || bitmap.isRecycled) {
            Toast.makeText(this, "请先选择照片。", Toast.LENGTH_SHORT).show()
            return
        }

        reExtractPaletteButton.isEnabled = false
        reExtractPaletteButton.text = "正在提取..."
        thread {
            val palette = PaletteExtractor.extract(bitmap)
            runOnUiThread {
                currentPalette = palette.copyOf()
                cardView.setPalette(currentPalette)
                reExtractPaletteButton.isEnabled = true
                reExtractPaletteButton.text = "重新提取色票"
                Toast.makeText(this, "色票已更新。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun refreshOptionLabels() {
        setOptionText(minimalTemplateButton, "极简", currentTemplateId == PaletteCardView.TEMPLATE_MINIMAL)
        setOptionText(magazineTemplateButton, "杂志", currentTemplateId == PaletteCardView.TEMPLATE_MAGAZINE)
        setOptionText(cityTemplateButton, "城市", currentTemplateId == PaletteCardView.TEMPLATE_CITY)
        setOptionText(originalRatioButton, "原图", currentRatioId == PaletteCardView.RATIO_ORIGINAL)
        setOptionText(ratio45Button, "4:5", currentRatioId == PaletteCardView.RATIO_4_5)
        setOptionText(ratio34Button, "3:4", currentRatioId == PaletteCardView.RATIO_3_4)
        setOptionText(ratio11Button, "1:1", currentRatioId == PaletteCardView.RATIO_1_1)
        setOptionText(ratio916Button, "9:16", currentRatioId == PaletteCardView.RATIO_9_16)
        setOptionText(displayExposureButton, "参数", showExposure)
        setOptionText(displayLensButton, "镜头", showLens)
        setOptionText(displayCameraButton, "相机", showCamera)
        setOptionText(displayHexButton, "HEX", showHex)
        setOptionText(exportJpegButton, "JPEG", !exportPng)
        setOptionText(exportPngButton, "PNG", exportPng)
        setOptionText(tabTemplateButton, "模板", currentOptionTab == OPTION_TAB_TEMPLATE)
        setOptionText(tabRatioButton, "比例", currentOptionTab == OPTION_TAB_RATIO)
        setOptionText(tabDisplayButton, "显示", currentOptionTab == OPTION_TAB_DISPLAY)
        setOptionText(tabExportButton, "导出", currentOptionTab == OPTION_TAB_EXPORT)
    }

    private fun setOptionTab(tab: String) {
        currentOptionTab = tab
        preferences.edit().putString("optionTab", tab).apply()
        applyOptionTab()
        refreshOptionLabels()
    }

    private fun applyOptionTab() {
        templateRow.visibility = View.GONE
        ratioRow.visibility = if (currentOptionTab == OPTION_TAB_RATIO) View.VISIBLE else View.GONE
        displayRow.visibility = if (currentOptionTab == OPTION_TAB_DISPLAY) View.VISIBLE else View.GONE
        exportRow.visibility = if (currentOptionTab == OPTION_TAB_EXPORT) View.VISIBLE else View.GONE
    }

    private fun setOptionText(button: Button, text: String, selected: Boolean) {
        button.text = if (selected) "✓ $text" else text
        button.setTextColor(if (selected) 0xFFF4EFE6.toInt() else 0xFF2C2A26.toInt())
        button.setBackgroundResource(if (selected) R.drawable.bg_button_dark else R.drawable.bg_button_light)
    }

    private fun updateExportButton() {
        exportButton.text = if (exportPng) "导出 PNG 到相册" else "导出 JPEG 到相册"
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
                val uri = saveImage(output)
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

    @Throws(IOException::class)
    private fun saveImage(bitmap: Bitmap): Uri? {
        val extension = if (exportPng) ".png" else ".jpg"
        val mimeType = if (exportPng) "image/png" else "image/jpeg"
        val format = if (exportPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val quality = if (exportPng) 100 else 92
        val fileName = "PhotoPalette_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}$extension"

        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PhotoPalette")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            contentResolver.openOutputStream(uri).use { output ->
                if (output == null || !bitmap.compress(format, quality, output)) return null
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            contentResolver.update(uri, values, null, null)
            return uri
        }

        @Suppress("DEPRECATION")
        val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "PhotoPalette")
        if (!directory.exists() && !directory.mkdirs()) return null
        val file = File(directory, fileName)
        FileOutputStream(file).use { output: OutputStream ->
            if (!bitmap.compress(format, quality, output)) return null
        }
        @Suppress("DEPRECATION")
        sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(file)))
        return Uri.fromFile(file)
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

    companion object {
        private const val REQUEST_PICK_IMAGE = 1001
        private const val REQUEST_WRITE_STORAGE = 1002
        private const val PREFS = "photo_palette_prefs"
        private const val OPTION_TAB_TEMPLATE = "template"
        private const val OPTION_TAB_RATIO = "ratio"
        private const val OPTION_TAB_DISPLAY = "display"
        private const val OPTION_TAB_EXPORT = "export"
    }
}
