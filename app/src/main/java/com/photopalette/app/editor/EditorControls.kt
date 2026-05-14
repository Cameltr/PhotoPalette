package com.photopalette.app.editor

import android.app.Activity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.photopalette.app.R
import com.photopalette.app.model.PhotoMetadata
import com.photopalette.app.settings.EditorState
import com.photopalette.app.template.PaletteCardView

internal class EditorControls(
    private val activity: Activity,
    private val state: EditorState,
    private val listener: Listener,
) {
    private val titleInput: EditText = activity.findViewById(R.id.titleInput)
    private val placeInput: EditText = activity.findViewById(R.id.placeInput)
    private val dateInput: EditText = activity.findViewById(R.id.dateInput)
    private val cameraInput: EditText = activity.findViewById(R.id.cameraInput)
    private val lensInput: EditText = activity.findViewById(R.id.lensInput)
    private val focalLengthInput: EditText = activity.findViewById(R.id.focalLengthInput)
    private val apertureInput: EditText = activity.findViewById(R.id.apertureInput)
    private val shutterInput: EditText = activity.findViewById(R.id.shutterInput)
    private val isoInput: EditText = activity.findViewById(R.id.isoInput)
    private val signatureInput: EditText = activity.findViewById(R.id.signatureInput)
    val metadataView: TextView = activity.findViewById(R.id.metadataView)
    private val consolePanel: LinearLayout = activity.findViewById(R.id.consolePanel)
    private val subOptionPanel: LinearLayout = activity.findViewById(R.id.subOptionPanel)
    private val optionTabRow: LinearLayout = activity.findViewById(R.id.optionTabRow)
    private val controlTitle: TextView = activity.findViewById(R.id.controlTitle)

    val exportButton: Button = activity.findViewById(R.id.exportButton)
    val reExtractPaletteButton: Button = activity.findViewById(R.id.reExtractPaletteButton)

    private val minimalTemplateButton: TextView = activity.findViewById(R.id.minimalTemplateButton)
    private val magazineTemplateButton: TextView = activity.findViewById(R.id.magazineTemplateButton)
    private val cityTemplateButton: TextView = activity.findViewById(R.id.cityTemplateButton)
    private val exhibitionTemplateButton: TextView = activity.findViewById(R.id.exhibitionTemplateButton)
    private val originalRatioButton: TextView = activity.findViewById(R.id.originalRatioButton)
    private val ratio45Button: TextView = activity.findViewById(R.id.ratio45Button)
    private val ratio34Button: TextView = activity.findViewById(R.id.ratio34Button)
    private val ratio11Button: TextView = activity.findViewById(R.id.ratio11Button)
    private val ratio916Button: TextView = activity.findViewById(R.id.ratio916Button)
    private val displayExposureButton: TextView = activity.findViewById(R.id.displayExposureButton)
    private val displayLensButton: TextView = activity.findViewById(R.id.displayLensButton)
    private val displayCameraButton: TextView = activity.findViewById(R.id.displayCameraButton)
    private val displayHexButton: TextView = activity.findViewById(R.id.displayHexButton)
    private val paletteCount3Button: TextView = activity.findViewById(R.id.paletteCount3Button)
    private val paletteCount5Button: TextView = activity.findViewById(R.id.paletteCount5Button)
    private val paletteCount7Button: TextView = activity.findViewById(R.id.paletteCount7Button)
    private val paletteCount9Button: TextView = activity.findViewById(R.id.paletteCount9Button)
    private val exportJpegButton: TextView = activity.findViewById(R.id.exportJpegButton)
    private val exportPngButton: TextView = activity.findViewById(R.id.exportPngButton)
    private val exportQualityStandardButton: TextView = activity.findViewById(R.id.exportQualityStandardButton)
    private val exportQualityHighButton: TextView = activity.findViewById(R.id.exportQualityHighButton)
    private val exportQualityOriginalButton: TextView = activity.findViewById(R.id.exportQualityOriginalButton)
    private val tabTemplateButton: TextView = activity.findViewById(R.id.tabTemplateButton)
    private val tabRatioButton: TextView = activity.findViewById(R.id.tabRatioButton)
    private val tabDisplayButton: TextView = activity.findViewById(R.id.tabDisplayButton)
    private val tabInfoButton: TextView = activity.findViewById(R.id.tabInfoButton)
    private val tabExportButton: TextView = activity.findViewById(R.id.tabExportButton)

    private val templateRow: LinearLayout = activity.findViewById(R.id.templateRow)
    private val ratioRow: LinearLayout = activity.findViewById(R.id.ratioRow)
    private val displayRow: LinearLayout = activity.findViewById(R.id.displayRow)
    private val paletteCountRow: LinearLayout = activity.findViewById(R.id.paletteCountRow)
    private val infoRow: LinearLayout = activity.findViewById(R.id.infoRow)
    private val exportRow: LinearLayout = activity.findViewById(R.id.exportRow)
    private val exportQualityRow: LinearLayout = activity.findViewById(R.id.exportQualityRow)
    private val tabButtons = listOf(tabTemplateButton, tabRatioButton, tabDisplayButton, tabInfoButton, tabExportButton)

    fun bind() {
        allButtons().forEach { it.stateListAnimator = null }
        minimalTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_MINIMAL) }
        magazineTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_MAGAZINE) }
        cityTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_CITY) }
        exhibitionTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_MAGAZINE) }
        originalRatioButton.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_ORIGINAL) }
        ratio45Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_4_5) }
        ratio34Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_3_4) }
        ratio11Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_1_1) }
        ratio916Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_9_16) }
        displayExposureButton.setOnClickListener { listener.onExposureToggled() }
        displayLensButton.setOnClickListener { listener.onLensToggled() }
        displayCameraButton.setOnClickListener { listener.onCameraToggled() }
        displayHexButton.setOnClickListener { listener.onHexToggled() }
        paletteCount3Button.setOnClickListener { listener.onPaletteCountSelected(3) }
        paletteCount5Button.setOnClickListener { listener.onPaletteCountSelected(5) }
        paletteCount7Button.setOnClickListener { listener.onPaletteCountSelected(7) }
        paletteCount9Button.setOnClickListener { listener.onPaletteCountSelected(9) }
        exportJpegButton.setOnClickListener { listener.onExportFormatSelected(false) }
        exportPngButton.setOnClickListener { listener.onExportFormatSelected(true) }
        exportQualityStandardButton.setOnClickListener { listener.onExportQualitySelected(EditorState.EXPORT_QUALITY_STANDARD) }
        exportQualityHighButton.setOnClickListener { listener.onExportQualitySelected(EditorState.EXPORT_QUALITY_HIGH) }
        exportQualityOriginalButton.setOnClickListener { listener.onExportQualitySelected(EditorState.EXPORT_QUALITY_ORIGINAL) }
        tabTemplateButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_TEMPLATE) }
        tabRatioButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_RATIO) }
        tabDisplayButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_DISPLAY) }
        tabInfoButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_INFO) }
        tabExportButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_EXPORT) }
    }

    fun titleText(): String = titleInput.text?.toString().orEmpty()

    fun signatureText(): String = signatureInput.text?.toString().orEmpty()

    fun editableMetadata(): PhotoMetadata {
        return PhotoMetadata(
            place = placeInput.cleanText(),
            date = dateInput.cleanText(),
            camera = cameraInput.cleanText(),
            lens = lensInput.cleanText(),
            focalLength = focalLengthInput.cleanText(),
            aperture = apertureInput.cleanText(),
            shutter = shutterInput.cleanText(),
            iso = isoInput.cleanText(),
        )
    }

    fun setMetadataFields(metadata: PhotoMetadata) {
        placeInput.setText(metadata.place)
        dateInput.setText(metadata.date)
        cameraInput.setText(metadata.camera)
        lensInput.setText(metadata.lens)
        focalLengthInput.setText(metadata.focalLength)
        apertureInput.setText(metadata.aperture)
        shutterInput.setText(metadata.shutter)
        isoInput.setText(metadata.iso)
    }

    fun metadataInputs(): List<EditText> {
        return listOf(placeInput, dateInput, cameraInput, lensInput, focalLengthInput, apertureInput, shutterInput, isoInput)
    }

    fun restoreSignatureIfEmpty(signature: String) {
        if (signatureInput.text.isEmpty()) signatureInput.setText(signature)
    }

    fun setMetadataText(value: String) {
        metadataView.text = value
    }

    fun updateExportButton() {
        exportButton.text = "导出"
    }

    fun setReExtracting(value: Boolean) {
        reExtractPaletteButton.isEnabled = !value
        reExtractPaletteButton.text = if (value) "正在取色..." else "重新取色"
    }

    fun refresh() {
        refreshOptionLabels()
        applyOptionTab()
        updateExportButton()
    }

    fun applyTheme(nightMode: Boolean) {
        val consoleBackground = if (nightMode) R.drawable.bg_console else R.drawable.bg_console_day
        val inputBackground = if (nightMode) R.drawable.bg_input else R.drawable.bg_input_day
        val metaBackground = if (nightMode) R.drawable.bg_meta else R.drawable.bg_meta_day
        val subPanelBackground = if (nightMode) R.drawable.bg_sub_panel else R.drawable.bg_sub_panel_day
        val secondaryColor = if (nightMode) 0xFF8CA0A8.toInt() else 0xFF66737A.toInt()
        val sectionColor = if (nightMode) 0xFFB9C6CC.toInt() else 0xFF526169.toInt()
        val inputColor = if (nightMode) 0xFFEAF2F6.toInt() else 0xFF152025.toInt()
        val hintColor = if (nightMode) 0xFF66717B.toInt() else 0xFF8A969C.toInt()

        consolePanel.setBackgroundResource(consoleBackground)
        subOptionPanel.setBackgroundResource(subPanelBackground)
        titleInput.setBackgroundResource(inputBackground)
        signatureInput.setBackgroundResource(inputBackground)
        optionTabRow.setBackgroundResource(android.R.color.transparent)
        metadataView.setBackgroundResource(metaBackground)
        (listOf(titleInput, signatureInput) + metadataInputs()).forEach {
            it.setTextColor(inputColor)
            it.setHintTextColor(hintColor)
            it.setBackgroundResource(inputBackground)
        }
        metadataView.setTextColor(secondaryColor)
        controlTitle.setTextColor(sectionColor)
        refreshOptionLabels()
    }

    private fun refreshOptionLabels() {
        setOptionText(minimalTemplateButton, "极简", state.templateId == PaletteCardView.TEMPLATE_MINIMAL)
        setOptionText(magazineTemplateButton, "杂志", false)
        setOptionText(cityTemplateButton, "城市", state.templateId == PaletteCardView.TEMPLATE_CITY)
        setOptionText(exhibitionTemplateButton, "影展", state.templateId == PaletteCardView.TEMPLATE_MAGAZINE)
        setOptionText(originalRatioButton, "原图", state.ratioId == PaletteCardView.RATIO_ORIGINAL)
        setOptionText(ratio45Button, "4:5", state.ratioId == PaletteCardView.RATIO_4_5)
        setOptionText(ratio34Button, "3:4", state.ratioId == PaletteCardView.RATIO_3_4)
        setOptionText(ratio11Button, "1:1", state.ratioId == PaletteCardView.RATIO_1_1)
        setOptionText(ratio916Button, "9:16", state.ratioId == PaletteCardView.RATIO_9_16)
        setOptionText(displayExposureButton, "参数", state.showExposure)
        setOptionText(displayLensButton, "镜头", state.showLens)
        setOptionText(displayCameraButton, "相机", state.showCamera)
        setOptionText(displayHexButton, "HEX", state.showHex)
        setOptionText(paletteCount3Button, "3", state.paletteCount == 3)
        setOptionText(paletteCount5Button, "5", state.paletteCount == 5)
        setOptionText(paletteCount7Button, "7", state.paletteCount == 7)
        setOptionText(paletteCount9Button, "9", state.paletteCount == 9)
        setOptionText(exportJpegButton, "JPEG", !state.exportPng)
        setOptionText(exportPngButton, "PNG", state.exportPng)
        setOptionText(exportQualityStandardButton, "标准", state.exportQuality == EditorState.EXPORT_QUALITY_STANDARD)
        setOptionText(exportQualityHighButton, "高清", state.exportQuality == EditorState.EXPORT_QUALITY_HIGH)
        setOptionText(exportQualityOriginalButton, "原图优先", state.exportQuality == EditorState.EXPORT_QUALITY_ORIGINAL)
        setOptionText(tabTemplateButton, "模板", state.optionTab == EditorState.OPTION_TAB_TEMPLATE)
        setOptionText(tabRatioButton, "比例", state.optionTab == EditorState.OPTION_TAB_RATIO)
        setOptionText(tabDisplayButton, "显示", state.optionTab == EditorState.OPTION_TAB_DISPLAY)
        setOptionText(tabInfoButton, "信息", state.optionTab == EditorState.OPTION_TAB_INFO)
        setOptionText(tabExportButton, "导出", state.optionTab == EditorState.OPTION_TAB_EXPORT)
    }

    private fun applyOptionTab() {
        templateRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_TEMPLATE) android.view.View.VISIBLE else android.view.View.GONE
        ratioRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_RATIO) android.view.View.VISIBLE else android.view.View.GONE
        displayRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_DISPLAY) android.view.View.VISIBLE else android.view.View.GONE
        paletteCountRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_DISPLAY) android.view.View.VISIBLE else android.view.View.GONE
        infoRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_INFO) android.view.View.VISIBLE else android.view.View.GONE
        exportRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_EXPORT) android.view.View.VISIBLE else android.view.View.GONE
        exportQualityRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_EXPORT) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun setOptionText(view: TextView, text: String, selected: Boolean) {
        val isTab = view in tabButtons
        view.text = text
        view.setTextColor(
            when {
                selected && isTab -> 0xFF56DDFC.toInt()
                selected -> 0xFF56DDFC.toInt()
                isTab && state.nightMode -> 0xFF8EA4AE.toInt()
                isTab -> 0xFF6B7A81.toInt()
                state.nightMode -> 0xFFA9BAC1.toInt()
                else -> 0xFF51626A.toInt()
            },
        )
        view.setBackgroundResource(
            when {
                selected && isTab -> R.drawable.bg_tab_selected
                selected -> R.drawable.bg_option_chip
                isTab -> android.R.color.transparent
                else -> android.R.color.transparent
            },
        )
    }

    private fun allButtons(): List<View> {
        return listOf(
            exportButton,
            reExtractPaletteButton,
            minimalTemplateButton,
            magazineTemplateButton,
            cityTemplateButton,
            exhibitionTemplateButton,
            originalRatioButton,
            ratio45Button,
            ratio34Button,
            ratio11Button,
            ratio916Button,
            displayExposureButton,
            displayLensButton,
            displayCameraButton,
            displayHexButton,
            paletteCount3Button,
            paletteCount5Button,
            paletteCount7Button,
            paletteCount9Button,
            exportJpegButton,
            exportPngButton,
            exportQualityStandardButton,
            exportQualityHighButton,
            exportQualityOriginalButton,
            tabTemplateButton,
            tabRatioButton,
            tabDisplayButton,
            tabInfoButton,
            tabExportButton,
        )
    }

    private fun EditText.cleanText(): String = text?.toString()?.trim().orEmpty()

    interface Listener {
        fun onTemplateSelected(templateId: String)
        fun onRatioSelected(ratioId: String)
        fun onExposureToggled()
        fun onLensToggled()
        fun onCameraToggled()
        fun onHexToggled()
        fun onPaletteCountSelected(count: Int)
        fun onExportFormatSelected(exportPng: Boolean)
        fun onExportQualitySelected(quality: String)
        fun onOptionTabSelected(tab: String)
    }
}
