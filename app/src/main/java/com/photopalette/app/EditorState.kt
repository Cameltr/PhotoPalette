package com.photopalette.app

import android.content.SharedPreferences

internal class EditorState(private val preferences: SharedPreferences) {
    var templateId: String = PaletteCardView.TEMPLATE_MINIMAL
        private set
    var ratioId: String = PaletteCardView.RATIO_ORIGINAL
        private set
    var showExposure: Boolean = true
        private set
    var showLens: Boolean = true
        private set
    var showCamera: Boolean = true
        private set
    var showHex: Boolean = true
        private set
    var exportPng: Boolean = false
        private set
    var nightMode: Boolean = true
        private set
    var optionTab: String = OPTION_TAB_TEMPLATE
        private set

    fun load() {
        templateId = PaletteCardView.TEMPLATE_MINIMAL
        ratioId = preferences.getString(KEY_RATIO_ID, PaletteCardView.RATIO_ORIGINAL) ?: PaletteCardView.RATIO_ORIGINAL
        val legacyExif = preferences.getBoolean(KEY_SHOW_EXIF_LEGACY, true)
        showExposure = preferences.getBoolean(KEY_SHOW_EXPOSURE, legacyExif)
        showLens = preferences.getBoolean(KEY_SHOW_LENS, legacyExif)
        showCamera = preferences.getBoolean(KEY_SHOW_CAMERA, legacyExif)
        showHex = preferences.getBoolean(KEY_SHOW_HEX, true)
        exportPng = preferences.getBoolean(KEY_EXPORT_PNG, false)
        nightMode = preferences.getBoolean(KEY_NIGHT_MODE, true)
        optionTab = preferences.getString(KEY_OPTION_TAB, OPTION_TAB_TEMPLATE) ?: OPTION_TAB_TEMPLATE
    }

    fun setTemplateId(value: String) {
        templateId = value
        preferences.edit().putString(KEY_TEMPLATE_ID, value).apply()
    }

    fun setRatioId(value: String) {
        ratioId = value
        preferences.edit().putString(KEY_RATIO_ID, value).apply()
    }

    fun toggleExposure(): Boolean {
        showExposure = !showExposure
        preferences.edit().putBoolean(KEY_SHOW_EXPOSURE, showExposure).apply()
        return showExposure
    }

    fun toggleLens(): Boolean {
        showLens = !showLens
        preferences.edit().putBoolean(KEY_SHOW_LENS, showLens).apply()
        return showLens
    }

    fun toggleCamera(): Boolean {
        showCamera = !showCamera
        preferences.edit().putBoolean(KEY_SHOW_CAMERA, showCamera).apply()
        return showCamera
    }

    fun toggleHex(): Boolean {
        showHex = !showHex
        preferences.edit().putBoolean(KEY_SHOW_HEX, showHex).apply()
        return showHex
    }

    fun setExportPng(value: Boolean) {
        exportPng = value
        preferences.edit().putBoolean(KEY_EXPORT_PNG, value).apply()
    }

    fun toggleNightMode(): Boolean {
        nightMode = !nightMode
        preferences.edit().putBoolean(KEY_NIGHT_MODE, nightMode).apply()
        return nightMode
    }

    fun setOptionTab(value: String) {
        optionTab = value
        preferences.edit().putString(KEY_OPTION_TAB, value).apply()
    }

    fun savedSignature(): String = preferences.getString(KEY_SIGNATURE, "").orEmpty()

    fun setSignature(value: String) {
        preferences.edit().putString(KEY_SIGNATURE, value).apply()
    }

    companion object {
        const val OPTION_TAB_TEMPLATE = "template"
        const val OPTION_TAB_RATIO = "ratio"
        const val OPTION_TAB_DISPLAY = "display"
        const val OPTION_TAB_EXPORT = "export"

        private const val KEY_TEMPLATE_ID = "templateId"
        private const val KEY_RATIO_ID = "ratioId"
        private const val KEY_SHOW_EXIF_LEGACY = "showExif"
        private const val KEY_SHOW_EXPOSURE = "showExposure"
        private const val KEY_SHOW_LENS = "showLens"
        private const val KEY_SHOW_CAMERA = "showCamera"
        private const val KEY_SHOW_HEX = "showHex"
        private const val KEY_EXPORT_PNG = "exportPng"
        private const val KEY_NIGHT_MODE = "nightMode"
        private const val KEY_OPTION_TAB = "optionTab"
        private const val KEY_SIGNATURE = "signature"
    }
}
