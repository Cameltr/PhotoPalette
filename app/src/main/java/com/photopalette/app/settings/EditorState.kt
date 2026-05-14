package com.photopalette.app.settings

import android.content.SharedPreferences
import com.photopalette.app.palette.PaletteExtractor
import com.photopalette.app.template.PaletteCardView

internal class EditorState(private val preferences: SharedPreferences) {
    var templateId: String = PaletteCardView.TEMPLATE_MINIMAL
        private set
    var ratioId: String = PaletteCardView.RATIO_4_5
        private set
    var showExposure: Boolean = true
        private set
    var showLens: Boolean = true
        private set
    var showCamera: Boolean = true
        private set
    var showHex: Boolean = false
        private set
    val showExif: Boolean
        get() = showExposure && showLens && showCamera
    var paletteCount: Int = PaletteExtractor.DEFAULT_COLOR_COUNT
        private set
    var exportPng: Boolean = false
        private set
    var exportQuality: String = EXPORT_QUALITY_HIGH
        private set
    var nightMode: Boolean = true
        private set
    var optionTab: String = OPTION_TAB_TEMPLATE
        private set

    fun load() {
        templateId = preferences.getString(KEY_TEMPLATE_ID, PaletteCardView.TEMPLATE_MINIMAL) ?: PaletteCardView.TEMPLATE_MINIMAL
        ratioId = preferences.getString(KEY_RATIO_ID, PaletteCardView.RATIO_4_5) ?: PaletteCardView.RATIO_4_5
        val legacyExif = preferences.getBoolean(KEY_SHOW_EXIF_LEGACY, true)
        showExposure = preferences.getBoolean(KEY_SHOW_EXPOSURE, legacyExif)
        showLens = preferences.getBoolean(KEY_SHOW_LENS, legacyExif)
        showCamera = preferences.getBoolean(KEY_SHOW_CAMERA, legacyExif)
        showHex = preferences.getBoolean(KEY_SHOW_HEX, false)
        paletteCount = preferences.getInt(KEY_PALETTE_COUNT, PaletteExtractor.DEFAULT_COLOR_COUNT)
            .coerceIn(PaletteExtractor.MIN_COLOR_COUNT, PaletteExtractor.MAX_COLOR_COUNT)
        exportPng = preferences.getBoolean(KEY_EXPORT_PNG, false)
        exportQuality = preferences.getString(KEY_EXPORT_QUALITY, EXPORT_QUALITY_HIGH) ?: EXPORT_QUALITY_HIGH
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

    fun setShowHex(value: Boolean) {
        showHex = value
        preferences.edit().putBoolean(KEY_SHOW_HEX, showHex).apply()
    }

    fun setExifVisible(value: Boolean) {
        showExposure = value
        showLens = value
        showCamera = value
        preferences.edit()
            .putBoolean(KEY_SHOW_EXPOSURE, showExposure)
            .putBoolean(KEY_SHOW_LENS, showLens)
            .putBoolean(KEY_SHOW_CAMERA, showCamera)
            .apply()
    }

    fun setPaletteCount(value: Int) {
        paletteCount = value.coerceIn(PaletteExtractor.MIN_COLOR_COUNT, PaletteExtractor.MAX_COLOR_COUNT)
        preferences.edit().putInt(KEY_PALETTE_COUNT, paletteCount).apply()
    }

    fun setExportPng(value: Boolean) {
        exportPng = value
        preferences.edit().putBoolean(KEY_EXPORT_PNG, value).apply()
    }

    fun setExportQuality(value: String) {
        exportQuality = when (value) {
            EXPORT_QUALITY_STANDARD,
            EXPORT_QUALITY_HIGH,
            EXPORT_QUALITY_ORIGINAL -> value
            else -> EXPORT_QUALITY_HIGH
        }
        preferences.edit().putString(KEY_EXPORT_QUALITY, exportQuality).apply()
    }

    fun exportWidth(): Int {
        return when (exportQuality) {
            EXPORT_QUALITY_STANDARD -> 1080
            EXPORT_QUALITY_ORIGINAL -> 2160
            else -> 2160
        }
    }

    fun jpegQuality(): Int {
        return when (exportQuality) {
            EXPORT_QUALITY_STANDARD -> 90
            EXPORT_QUALITY_ORIGINAL -> 98
            else -> 94
        }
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
        const val OPTION_TAB_INFO = "info"
        const val OPTION_TAB_EXPORT = "export"
        const val EXPORT_QUALITY_STANDARD = "standard"
        const val EXPORT_QUALITY_HIGH = "high"
        const val EXPORT_QUALITY_ORIGINAL = "original"

        private const val KEY_TEMPLATE_ID = "templateId"
        private const val KEY_RATIO_ID = "ratioId"
        private const val KEY_SHOW_EXIF_LEGACY = "showExif"
        private const val KEY_SHOW_EXPOSURE = "showExposure"
        private const val KEY_SHOW_LENS = "showLens"
        private const val KEY_SHOW_CAMERA = "showCamera"
        private const val KEY_SHOW_HEX = "showHex"
        private const val KEY_PALETTE_COUNT = "paletteCount"
        private const val KEY_EXPORT_PNG = "exportPng"
        private const val KEY_EXPORT_QUALITY = "exportQuality"
        private const val KEY_NIGHT_MODE = "nightMode"
        private const val KEY_OPTION_TAB = "optionTab"
        private const val KEY_SIGNATURE = "signature"
    }
}
