@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")

package com.photopalette.app.editor

import android.Manifest
import android.app.AlertDialog
import android.app.Fragment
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
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.photopalette.app.R
import com.photopalette.app.export.CardExporter
import com.photopalette.app.exif.ExifMetadataReader
import com.photopalette.app.image.ImageRepository
import com.photopalette.app.image.LoadedImage
import com.photopalette.app.model.PhotoMetadata
import com.photopalette.app.palette.PaletteExtractor
import com.photopalette.app.recent.RecentWorksManager
import com.photopalette.app.settings.EditorState
import com.photopalette.app.template.PaletteCardView
import com.photopalette.app.ui.ThemedScreen
import kotlin.concurrent.thread

internal class EditorFragment : Fragment(), EditorControls.Listener, ThemedScreen {
    private lateinit var host: Host
    private lateinit var state: EditorState
    private lateinit var controls: EditorControls
    private lateinit var imageRepository: ImageRepository
    private lateinit var cardExporter: CardExporter
    private lateinit var recentWorksManager: RecentWorksManager
    private lateinit var rootView: View
    private lateinit var editorPanel: View
    private lateinit var editorContent: LinearLayout
    private lateinit var cardView: PaletteCardView
    private lateinit var backButton: Button
    private lateinit var editorTitle: TextView

    private var currentMetadata = PhotoMetadata()
    private var currentBitmap: Bitmap? = null
    private var currentPalette = PaletteExtractor.FALLBACK.copyOf()
    private var currentImageUri: Uri? = null
    private var isExporting = false
    private var pendingImage: PendingImage? = null

    override fun onAttach(context: Context) {
        super.onAttach(context)
        host = context as? Host
            ?: error("${context.javaClass.simpleName} must implement EditorFragment.Host")
        state = host.editorState()
        imageRepository = ImageRepository(context)
        cardExporter = CardExporter(context)
        recentWorksManager = RecentWorksManager(context)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        rootView = inflater.inflate(R.layout.fragment_editor, container, false)
        bindViews(rootView)
        controls = EditorControls(rootView, state, this).also { it.bind() }
        bindEvents(rootView)
        applyTheme(state.nightMode)
        pendingImage?.let { applyLoadedImage(it.imageUri, it.loadedImage) }
        return rootView
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (activity?.isChangingConfigurations != true) {
            currentBitmap?.takeUnless { it.isRecycled }?.recycle()
        }
    }

    fun setImage(imageUri: Uri, loadedImage: LoadedImage) {
        pendingImage = PendingImage(imageUri, loadedImage)
        if (::rootView.isInitialized) applyLoadedImage(imageUri, loadedImage)
    }

    override fun applyTheme(nightMode: Boolean) {
        if (!::rootView.isInitialized) return
        val editorBackground = if (nightMode) R.drawable.bg_editor else R.drawable.bg_editor_day
        val titleColor = if (nightMode) 0xFFEAF2F6.toInt() else 0xFF152025.toInt()
        val iconButtonBackground = if (nightMode) R.drawable.bg_icon_button else R.drawable.bg_icon_button_day
        editorPanel.setBackgroundResource(editorBackground)
        backButton.setBackgroundResource(iconButtonBackground)
        backButton.setCompoundDrawablesWithIntrinsicBounds(
            activity.getDrawable(if (nightMode) R.drawable.ic_back else R.drawable.ic_back_day),
            null,
            null,
            null,
        )
        backButton.stateListAnimator = null
        editorTitle.setTextColor(titleColor)
        cardView.setNightMode(nightMode)
        controls.applyTheme(nightMode)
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

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_WRITE_STORAGE) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            saveCurrentCard()
        } else {
            Toast.makeText(activity, "导出失败，请检查相册权限或稍后重试。", Toast.LENGTH_SHORT).show()
        }
    }

    private fun bindViews(root: View) {
        editorPanel = root.findViewById(R.id.editorPanel)
        editorContent = root.findViewById(R.id.editorContent)
        cardView = root.findViewById(R.id.cardView)
        backButton = root.findViewById(R.id.backButton)
        editorTitle = root.findViewById(R.id.editorTitle)
    }

    private fun bindEvents(root: View) {
        backButton.setOnClickListener { host.onEditorBackRequested() }
        controls.exportButton.setOnClickListener { exportCard() }
        controls.reExtractPaletteButton.setOnClickListener { reExtractPalette() }
        controls.metadataView.setOnLongClickListener {
            resetExifFromPhoto()
            true
        }
        cardView.setOnSwatchClickListener { color -> copyHexToClipboard(color) }
        root.findViewById<TextView>(R.id.titleInput).addTextChangedListener(textWatcher { updateCardTexts() })
        root.findViewById<TextView>(R.id.signatureInput).addTextChangedListener(textWatcher { updateCardTexts() })
        controls.metadataInputs().forEach { input ->
            input.addTextChangedListener(textWatcher { updateMetadataFromInputs() })
        }
    }

    private fun applyLoadedImage(imageUri: Uri, loadedImage: LoadedImage) {
        currentBitmap?.takeIf { it !== loadedImage.bitmap && !it.isRecycled }?.recycle()
        currentImageUri = imageUri
        currentBitmap = loadedImage.bitmap
        currentPalette = loadedImage.palette.copyOf()
        currentMetadata = loadedImage.metadata

        controls.setMetadataFields(currentMetadata)
        applyCardState()
        controls.restoreSignatureIfEmpty(state.savedSignature())
        controls.setMetadataText(metadataSummary())
        updateCardTexts()
        controls.refresh()
        pendingImage = null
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
            Toast.makeText(activity, "请先选择照片。", Toast.LENGTH_SHORT).show()
            return
        }

        controls.setReExtracting(true)
        thread {
            val palette = imageRepository.extractPalette(bitmap, state.paletteCount)
            runWhenAttached {
                currentPalette = palette.copyOf()
                cardView.setPalette(currentPalette)
                controls.setReExtracting(false)
                Toast.makeText(activity, "色票已更新。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportCard() {
        if (isExporting) return
        if (Build.VERSION.SDK_INT <= 28 && activity.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_WRITE_STORAGE)
            return
        }
        controls.exportButton.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        saveCurrentCard()
    }

    private fun copyHexToClipboard(color: Int) {
        val hex = String.format("#%06X", 0xFFFFFF and color)
        val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("PhotoPalette HEX", hex))
            cardView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            Toast.makeText(activity, "已复制 $hex", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(activity, "复制失败：$hex", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetExifFromPhoto() {
        val uri = currentImageUri ?: return
        val context = activity.applicationContext
        Toast.makeText(activity, "正在重新读取 EXIF...", Toast.LENGTH_SHORT).show()
        thread {
            val refreshed = try {
                ExifMetadataReader.read(context, uri)
            } catch (_: Exception) {
                PhotoMetadata()
            }
            runWhenAttached {
                currentMetadata = refreshed
                controls.setMetadataFields(currentMetadata)
                cardView.setMetadata(currentMetadata)
                controls.setMetadataText(metadataSummary())
                Toast.makeText(activity, "已重置为照片 EXIF。", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun recordRecentWork() {
        val uri = currentImageUri ?: return
        val source = currentBitmap?.takeUnless { it.isRecycled } ?: return
        val title = rootView.findViewById<TextView>(R.id.titleInput).text.toString().ifBlank { "未命名作品" }
        thread {
            recentWorksManager.add(uri, source, title)
            runWhenAttached { host.onRecentWorkRecorded() }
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
                runWhenAttached {
                    if (uri == null) {
                        Toast.makeText(activity, "导出失败，请检查相册权限或稍后重试。", Toast.LENGTH_SHORT).show()
                    } else {
                        controls.exportButton.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        recordRecentWork()
                        showExportSuccessDialog(uri)
                    }
                }
            } catch (_: Exception) {
                runWhenAttached {
                    Toast.makeText(activity, "导出失败，请检查相册权限或稍后重试。", Toast.LENGTH_SHORT).show()
                }
            } finally {
                output?.takeUnless { it.isRecycled }?.recycle()
                runWhenAttached {
                    isExporting = false
                    controls.exportButton.isEnabled = true
                    controls.exportButton.text = originalText
                }
            }
        }
    }

    private fun showExportSuccessDialog(uri: Uri) {
        AlertDialog.Builder(activity)
            .setTitle("已保存到相册")
            .setMessage("作品卡已导出，可以继续编辑、分享，或返回首页。")
            .setNegativeButton("返回首页") { _, _ -> host.onEditorBackRequested() }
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
            clipData = ClipData.newUri(activity.contentResolver, "PhotoPalette", uri)
        }
        try {
            startActivity(Intent.createChooser(intent, "分享 PhotoPalette 作品卡"))
        } catch (_: Exception) {
            Toast.makeText(activity, "无法打开分享面板。", Toast.LENGTH_SHORT).show()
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

    private fun runWhenAttached(block: () -> Unit) {
        val hostActivity = activity ?: return
        hostActivity.runOnUiThread {
            if (isAdded && ::rootView.isInitialized) block()
        }
    }

    private data class PendingImage(
        val imageUri: Uri,
        val loadedImage: LoadedImage,
    )

    interface Host {
        fun editorState(): EditorState
        fun onEditorBackRequested()
        fun onRecentWorkRecorded()
    }

    companion object {
        private const val REQUEST_WRITE_STORAGE = 1002
    }
}
