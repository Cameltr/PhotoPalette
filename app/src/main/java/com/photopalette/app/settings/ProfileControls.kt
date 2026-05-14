package com.photopalette.app.settings

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import com.photopalette.app.R
import com.photopalette.app.template.PaletteCardView

internal class ProfileControls(
    root: View,
    private val state: EditorState,
) {
    private val signatureInput: EditText = root.findViewById(R.id.profileSignatureInput)
    private val templateMinimal: TextView = root.findViewById(R.id.profileTemplateMinimal)
    private val templateMagazine: TextView = root.findViewById(R.id.profileTemplateMagazine)
    private val templateCity: TextView = root.findViewById(R.id.profileTemplateCity)
    private val ratio45: TextView = root.findViewById(R.id.profileRatio45)
    private val ratio34: TextView = root.findViewById(R.id.profileRatio34)
    private val ratio11: TextView = root.findViewById(R.id.profileRatio11)
    private val ratio916: TextView = root.findViewById(R.id.profileRatio916)
    private val showExif: TextView = root.findViewById(R.id.profileShowExif)
    private val showHex: TextView = root.findViewById(R.id.profileShowHex)
    private val qualityStandard: TextView = root.findViewById(R.id.profileQualityStandard)
    private val qualityHigh: TextView = root.findViewById(R.id.profileQualityHigh)
    private val qualityOriginal: TextView = root.findViewById(R.id.profileQualityOriginal)
    private var nightMode: Boolean = true

    fun bind() {
        signatureInput.setText(state.savedSignature())
        signatureInput.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    state.setSignature(s?.toString().orEmpty())
                }
            },
        )

        templateMinimal.setOnClickListener { state.setTemplateId(PaletteCardView.TEMPLATE_MINIMAL); refresh() }
        templateMagazine.setOnClickListener { state.setTemplateId(PaletteCardView.TEMPLATE_MAGAZINE); refresh() }
        templateCity.setOnClickListener { state.setTemplateId(PaletteCardView.TEMPLATE_CITY); refresh() }
        ratio45.setOnClickListener { state.setRatioId(PaletteCardView.RATIO_4_5); refresh() }
        ratio34.setOnClickListener { state.setRatioId(PaletteCardView.RATIO_3_4); refresh() }
        ratio11.setOnClickListener { state.setRatioId(PaletteCardView.RATIO_1_1); refresh() }
        ratio916.setOnClickListener { state.setRatioId(PaletteCardView.RATIO_9_16); refresh() }
        showExif.setOnClickListener { state.setExifVisible(!state.showExif); refresh() }
        showHex.setOnClickListener { state.setShowHex(!state.showHex); refresh() }
        qualityStandard.setOnClickListener { state.setExportQuality(EditorState.EXPORT_QUALITY_STANDARD); refresh() }
        qualityHigh.setOnClickListener { state.setExportQuality(EditorState.EXPORT_QUALITY_HIGH); refresh() }
        qualityOriginal.setOnClickListener { state.setExportQuality(EditorState.EXPORT_QUALITY_ORIGINAL); refresh() }
        refresh()
    }

    fun applyTheme(nightMode: Boolean) {
        this.nightMode = nightMode
        val inputBackground = if (nightMode) R.drawable.bg_input else R.drawable.bg_input_day
        signatureInput.setBackgroundResource(inputBackground)
        signatureInput.setTextColor(if (nightMode) 0xFFEAF2F6.toInt() else 0xFF152025.toInt())
        signatureInput.setHintTextColor(if (nightMode) 0xFF66717B.toInt() else 0xFF8A969C.toInt())
        refresh()
    }

    fun refresh() {
        setOption(templateMinimal, state.templateId == PaletteCardView.TEMPLATE_MINIMAL)
        setOption(templateMagazine, state.templateId == PaletteCardView.TEMPLATE_MAGAZINE)
        setOption(templateCity, state.templateId == PaletteCardView.TEMPLATE_CITY)
        setOption(ratio45, state.ratioId == PaletteCardView.RATIO_4_5)
        setOption(ratio34, state.ratioId == PaletteCardView.RATIO_3_4)
        setOption(ratio11, state.ratioId == PaletteCardView.RATIO_1_1)
        setOption(ratio916, state.ratioId == PaletteCardView.RATIO_9_16)
        setOption(showExif, state.showExif)
        setOption(showHex, state.showHex)
        setOption(qualityStandard, state.exportQuality == EditorState.EXPORT_QUALITY_STANDARD)
        setOption(qualityHigh, state.exportQuality == EditorState.EXPORT_QUALITY_HIGH)
        setOption(qualityOriginal, state.exportQuality == EditorState.EXPORT_QUALITY_ORIGINAL)
    }

    private fun setOption(view: TextView, selected: Boolean) {
        val activeColor = if (nightMode) 0xFF56DDFC.toInt() else 0xFF13798A.toInt()
        val inactiveColor = if (nightMode) 0xFFA9BAC1.toInt() else 0xFF51626A.toInt()
        val selectedBackground = if (nightMode) R.drawable.bg_option_chip else R.drawable.bg_option_chip_day
        view.setTextColor(if (selected) activeColor else inactiveColor)
        view.setBackgroundResource(if (selected) selectedBackground else android.R.color.transparent)
    }
}
