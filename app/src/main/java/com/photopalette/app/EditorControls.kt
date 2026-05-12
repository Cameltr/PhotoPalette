package com.photopalette.app

import android.app.Activity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

internal class EditorControls(
    private val activity: Activity,
    private val state: EditorState,
    private val listener: Listener,
) {
    private val titleInput: EditText = activity.findViewById(R.id.titleInput)
    private val signatureInput: EditText = activity.findViewById(R.id.signatureInput)
    private val metadataView: TextView = activity.findViewById(R.id.metadataView)
    private val consolePanel: LinearLayout = activity.findViewById(R.id.consolePanel)
    private val subOptionPanel: LinearLayout = activity.findViewById(R.id.subOptionPanel)
    private val optionTabRow: LinearLayout = activity.findViewById(R.id.optionTabRow)
    private val controlTitle: TextView = activity.findViewById(R.id.controlTitle)

    val exportButton: Button = activity.findViewById(R.id.exportButton)
    val reExtractPaletteButton: Button = activity.findViewById(R.id.reExtractPaletteButton)

    private val minimalTemplateButton: Button = activity.findViewById(R.id.minimalTemplateButton)
    private val magazineTemplateButton: Button = activity.findViewById(R.id.magazineTemplateButton)
    private val cityTemplateButton: Button = activity.findViewById(R.id.cityTemplateButton)
    private val originalRatioButton: Button = activity.findViewById(R.id.originalRatioButton)
    private val ratio45Button: Button = activity.findViewById(R.id.ratio45Button)
    private val ratio34Button: Button = activity.findViewById(R.id.ratio34Button)
    private val ratio11Button: Button = activity.findViewById(R.id.ratio11Button)
    private val ratio916Button: Button = activity.findViewById(R.id.ratio916Button)
    private val displayExposureButton: Button = activity.findViewById(R.id.displayExposureButton)
    private val displayLensButton: Button = activity.findViewById(R.id.displayLensButton)
    private val displayCameraButton: Button = activity.findViewById(R.id.displayCameraButton)
    private val displayHexButton: Button = activity.findViewById(R.id.displayHexButton)
    private val exportJpegButton: Button = activity.findViewById(R.id.exportJpegButton)
    private val exportPngButton: Button = activity.findViewById(R.id.exportPngButton)
    private val tabTemplateButton: Button = activity.findViewById(R.id.tabTemplateButton)
    private val tabRatioButton: Button = activity.findViewById(R.id.tabRatioButton)
    private val tabDisplayButton: Button = activity.findViewById(R.id.tabDisplayButton)
    private val tabExportButton: Button = activity.findViewById(R.id.tabExportButton)

    private val templateRow: LinearLayout = activity.findViewById(R.id.templateRow)
    private val ratioRow: LinearLayout = activity.findViewById(R.id.ratioRow)
    private val displayRow: LinearLayout = activity.findViewById(R.id.displayRow)
    private val exportRow: LinearLayout = activity.findViewById(R.id.exportRow)
    private val tabButtons = listOf(tabTemplateButton, tabRatioButton, tabDisplayButton, tabExportButton)

    fun bind() {
        allButtons().forEach { it.stateListAnimator = null }
        minimalTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_MINIMAL) }
        magazineTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_MAGAZINE) }
        cityTemplateButton.setOnClickListener { listener.onTemplateSelected(PaletteCardView.TEMPLATE_CITY) }
        originalRatioButton.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_ORIGINAL) }
        ratio45Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_4_5) }
        ratio34Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_3_4) }
        ratio11Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_1_1) }
        ratio916Button.setOnClickListener { listener.onRatioSelected(PaletteCardView.RATIO_9_16) }
        displayExposureButton.setOnClickListener { listener.onExposureToggled() }
        displayLensButton.setOnClickListener { listener.onLensToggled() }
        displayCameraButton.setOnClickListener { listener.onCameraToggled() }
        displayHexButton.setOnClickListener { listener.onHexToggled() }
        exportJpegButton.setOnClickListener { listener.onExportFormatSelected(false) }
        exportPngButton.setOnClickListener { listener.onExportFormatSelected(true) }
        tabTemplateButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_TEMPLATE) }
        tabRatioButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_RATIO) }
        tabDisplayButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_DISPLAY) }
        tabExportButton.setOnClickListener { listener.onOptionTabSelected(EditorState.OPTION_TAB_EXPORT) }
    }

    fun titleText(): String = titleInput.text?.toString().orEmpty()

    fun signatureText(): String = signatureInput.text?.toString().orEmpty()

    fun restoreSignatureIfEmpty(signature: String) {
        if (signatureInput.text.isEmpty()) signatureInput.setText(signature)
    }

    fun setMetadataText(value: String) {
        metadataView.text = value
    }

    fun updateExportButton() {
        exportButton.text = if (state.exportPng) "导出 PNG" else "导出 JPEG"
    }

    fun setReExtracting(value: Boolean) {
        reExtractPaletteButton.isEnabled = !value
        reExtractPaletteButton.text = if (value) "正在提取..." else "重算色票"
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
        val tabbarBackground = if (nightMode) R.drawable.bg_bottom_tabbar else R.drawable.bg_bottom_tabbar_day
        val secondaryColor = if (nightMode) 0xFF8CA0A8.toInt() else 0xFF66737A.toInt()
        val sectionColor = if (nightMode) 0xFFB9C6CC.toInt() else 0xFF526169.toInt()
        val inputColor = if (nightMode) 0xFFEAF2F6.toInt() else 0xFF152025.toInt()
        val hintColor = if (nightMode) 0xFF66717B.toInt() else 0xFF8A969C.toInt()

        consolePanel.setBackgroundResource(consoleBackground)
        subOptionPanel.setBackgroundResource(subPanelBackground)
        titleInput.setBackgroundResource(inputBackground)
        signatureInput.setBackgroundResource(inputBackground)
        optionTabRow.setBackgroundResource(tabbarBackground)
        metadataView.setBackgroundResource(metaBackground)
        listOf(titleInput, signatureInput).forEach {
            it.setTextColor(inputColor)
            it.setHintTextColor(hintColor)
        }
        metadataView.setTextColor(secondaryColor)
        controlTitle.setTextColor(sectionColor)
        refreshOptionLabels()
    }

    private fun refreshOptionLabels() {
        setOptionText(minimalTemplateButton, "极简", state.templateId == PaletteCardView.TEMPLATE_MINIMAL)
        setOptionText(magazineTemplateButton, "杂志", state.templateId == PaletteCardView.TEMPLATE_MAGAZINE)
        setOptionText(cityTemplateButton, "城市", state.templateId == PaletteCardView.TEMPLATE_CITY)
        setOptionText(originalRatioButton, "原图", state.ratioId == PaletteCardView.RATIO_ORIGINAL)
        setOptionText(ratio45Button, "4:5", state.ratioId == PaletteCardView.RATIO_4_5)
        setOptionText(ratio34Button, "3:4", state.ratioId == PaletteCardView.RATIO_3_4)
        setOptionText(ratio11Button, "1:1", state.ratioId == PaletteCardView.RATIO_1_1)
        setOptionText(ratio916Button, "9:16", state.ratioId == PaletteCardView.RATIO_9_16)
        setOptionText(displayExposureButton, "参数", state.showExposure)
        setOptionText(displayLensButton, "镜头", state.showLens)
        setOptionText(displayCameraButton, "相机", state.showCamera)
        setOptionText(displayHexButton, "HEX", state.showHex)
        setOptionText(exportJpegButton, "JPEG", !state.exportPng)
        setOptionText(exportPngButton, "PNG", state.exportPng)
        setOptionText(tabTemplateButton, "模板", state.optionTab == EditorState.OPTION_TAB_TEMPLATE)
        setOptionText(tabRatioButton, "比例", state.optionTab == EditorState.OPTION_TAB_RATIO)
        setOptionText(tabDisplayButton, "显示", state.optionTab == EditorState.OPTION_TAB_DISPLAY)
        setOptionText(tabExportButton, "导出", state.optionTab == EditorState.OPTION_TAB_EXPORT)
    }

    private fun applyOptionTab() {
        templateRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_TEMPLATE) android.view.View.VISIBLE else android.view.View.GONE
        ratioRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_RATIO) android.view.View.VISIBLE else android.view.View.GONE
        displayRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_DISPLAY) android.view.View.VISIBLE else android.view.View.GONE
        exportRow.visibility = if (state.optionTab == EditorState.OPTION_TAB_EXPORT) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun setOptionText(button: Button, text: String, selected: Boolean) {
        val isTab = button in tabButtons
        button.text = text
        button.stateListAnimator = null
        button.setTextColor(
            when {
                selected -> 0xFF081015.toInt()
                isTab && state.nightMode -> 0xFF8EA4AE.toInt()
                isTab -> 0xFF6B7A81.toInt()
                state.nightMode -> 0xFFBFD0D7.toInt()
                else -> 0xFF51626A.toInt()
            },
        )
        button.setBackgroundResource(
            when {
                selected -> R.drawable.bg_button_dark
                isTab -> android.R.color.transparent
                state.nightMode -> R.drawable.bg_option_chip
                else -> R.drawable.bg_option_chip_day
            },
        )
    }

    private fun allButtons(): List<Button> {
        return listOf(
            exportButton,
            reExtractPaletteButton,
            minimalTemplateButton,
            magazineTemplateButton,
            cityTemplateButton,
            originalRatioButton,
            ratio45Button,
            ratio34Button,
            ratio11Button,
            ratio916Button,
            displayExposureButton,
            displayLensButton,
            displayCameraButton,
            displayHexButton,
            exportJpegButton,
            exportPngButton,
            tabTemplateButton,
            tabRatioButton,
            tabDisplayButton,
            tabExportButton,
        )
    }

    interface Listener {
        fun onTemplateSelected(templateId: String)
        fun onRatioSelected(ratioId: String)
        fun onExposureToggled()
        fun onLensToggled()
        fun onCameraToggled()
        fun onHexToggled()
        fun onExportFormatSelected(exportPng: Boolean)
        fun onOptionTabSelected(tab: String)
    }
}
