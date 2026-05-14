package com.photopalette.app.template

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.photopalette.app.model.PhotoMetadata
import com.photopalette.app.palette.PaletteExtractor
import kotlin.math.max
import kotlin.math.roundToInt

class PaletteCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val palettePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(238, 238, 238) }
    private val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(18, 18, 18)
        isFakeBoldText = true
    }
    private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(78, 78, 78) }
    private val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(110, 110, 110) }
    private val signaturePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 30, 30) }
    private val sourceRect = Rect()
    private val destinationRect = RectF()
    private val swatchHits = mutableListOf<SwatchHit>()
    private var swatchClickListener: ((Int) -> Unit)? = null
    private var pressedSwatchIndex: Int = -1
    private val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private var pressDownX = 0f
    private var pressDownY = 0f

    private var photo: Bitmap? = null
    private var palette = PaletteExtractor.FALLBACK.copyOf()
    private var metadata = PhotoMetadata()
    private var title = "PHOTO PALETTE"
    private var signature = ""
    private var templateId = TEMPLATE_MINIMAL
    private var ratioId = RATIO_ORIGINAL
    private var showExposure = true
    private var showLens = true
    private var showCamera = true
    private var showHex = false
    private var paletteCount = PaletteExtractor.DEFAULT_COLOR_COUNT
    private var nightMode = true
    private var recordSwatchHits: Boolean = false

    fun setPhoto(photo: Bitmap?) {
        this.photo = photo
        requestLayout()
        invalidate()
    }

    fun setPalette(palette: IntArray?) {
        this.palette = if (palette != null && palette.isNotEmpty()) palette.copyOf() else PaletteExtractor.FALLBACK.copyOf()
        invalidate()
    }

    fun setMetadata(metadata: PhotoMetadata?) {
        this.metadata = metadata ?: PhotoMetadata()
        invalidate()
    }

    fun setTexts(title: String?, signature: String?) {
        this.title = title?.trim()?.ifEmpty { "PHOTO PALETTE" } ?: "PHOTO PALETTE"
        this.signature = signature?.trim().orEmpty()
        invalidate()
    }

    fun setTemplateId(templateId: String?) {
        this.templateId = templateId?.ifEmpty { TEMPLATE_MINIMAL } ?: TEMPLATE_MINIMAL
        invalidate()
    }

    fun setRatioId(ratioId: String?) {
        this.ratioId = ratioId?.ifEmpty { RATIO_ORIGINAL } ?: RATIO_ORIGINAL
        requestLayout()
        invalidate()
    }

    fun setShowExposure(showExposure: Boolean) {
        this.showExposure = showExposure
        invalidate()
    }

    fun setShowLens(showLens: Boolean) {
        this.showLens = showLens
        invalidate()
    }

    fun setShowCamera(showCamera: Boolean) {
        this.showCamera = showCamera
        invalidate()
    }

    fun setShowHex(showHex: Boolean) {
        this.showHex = showHex
        invalidate()
    }

    fun setPaletteCount(paletteCount: Int) {
        this.paletteCount = paletteCount.coerceIn(PaletteExtractor.MIN_COLOR_COUNT, PaletteExtractor.MAX_COLOR_COUNT)
        invalidate()
    }

    fun setNightMode(nightMode: Boolean) {
        this.nightMode = nightMode
        invalidate()
    }

    fun setOnSwatchClickListener(listener: ((Int) -> Unit)?) {
        this.swatchClickListener = listener
        isClickable = listener != null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (swatchClickListener == null || swatchHits.isEmpty()) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressDownX = event.x
                pressDownY = event.y
                pressedSwatchIndex = swatchAt(event.x, event.y)
                return pressedSwatchIndex >= 0 || super.onTouchEvent(event)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - pressDownX
                val dy = event.y - pressDownY
                if (dx * dx + dy * dy > touchSlop * touchSlop) pressedSwatchIndex = -1
            }
            MotionEvent.ACTION_UP -> {
                val released = swatchAt(event.x, event.y)
                if (released >= 0 && released == pressedSwatchIndex) {
                    swatchClickListener?.invoke(visiblePalette()[released])
                    performClick()
                    pressedSwatchIndex = -1
                    return true
                }
                pressedSwatchIndex = -1
            }
            MotionEvent.ACTION_CANCEL -> pressedSwatchIndex = -1
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun swatchAt(x: Float, y: Float): Int {
        for (hit in swatchHits) {
            if (hit.rect.contains(x, y)) return hit.index
        }
        return -1
    }

    fun renderToBitmap(outputWidth: Int = EXPORT_WIDTH): Bitmap {
        val safeWidth = outputWidth.coerceAtLeast(EXPORT_WIDTH)
        val exportHeight = max(1, (safeWidth * cardRatio()).roundToInt())
        return Bitmap.createBitmap(safeWidth, exportHeight, Bitmap.Config.ARGB_8888).also {
            val previous = recordSwatchHits
            recordSwatchHits = false
            try {
                drawCard(Canvas(it), safeWidth, exportHeight)
            } finally {
                recordSwatchHits = previous
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val availableWidth = MeasureSpec.getSize(widthMeasureSpec)
        val width = if (availableWidth > 0) availableWidth else dp(320)
        setMeasuredDimension(width, (width * cardRatio()).roundToInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        recordSwatchHits = true
        swatchHits.clear()
        drawCard(canvas, width, height)
    }

    private fun drawCard(canvas: Canvas, width: Int, height: Int) {
        val scale = width / EXPORT_WIDTH.toFloat()
        configureText(scale)
        when (templateId) {
            TEMPLATE_MAGAZINE -> drawChromaMagazine(canvas, width, height, scale)
            TEMPLATE_CITY -> drawCity(canvas, width, height, scale)
            else -> drawMinimal(canvas, width, height, scale)
        }
    }

    private fun drawMinimal(canvas: Canvas, width: Int, height: Int, scale: Float) {
        backgroundPaint.color = Color.WHITE
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        setTextColors(0xFF121212.toInt(), 0xFF4E4E4E.toInt(), 0xFF6E6E6E.toInt(), 0xFF1E1E1E.toInt())

        val margin = 72f * scale
        val imageTop = 72f * scale
        val paletteHeight = 72f * scale
        val infoLines = metadataInfoLines()
        val infoReserved = (if (showHex) 322f else 282f) * scale + infoLines.size * 30f * scale
        var imageBottom = height - infoReserved
        if (imageBottom < imageTop + 160f * scale) imageBottom = imageTop + 160f * scale
        val imageRect = RectF(margin, imageTop, width - margin, imageBottom)
        drawPhotoInRegion(canvas, imageRect)

        val paletteTop = imageRect.bottom + 42f * scale
        drawHorizontalPalette(canvas, margin, paletteTop, width - margin, paletteHeight, showHex, scale)

        val titleY = paletteTop + paletteHeight + (if (showHex) 88f else 62f) * scale
        drawSingleLine(canvas, title, titlePaint, margin, titleY, width - margin)
        var infoY = titleY + 26f * scale
        infoLines.forEach { line ->
            drawSingleLine(canvas, line, bodyPaint, margin, infoY, width - margin)
            infoY += 28f * scale
        }
        drawSignature(canvas, width, height, margin, scale)
    }

    private fun drawChromaMagazine(canvas: Canvas, width: Int, height: Int, scale: Float) {
        val dark = nightMode
        backgroundPaint.color = if (dark) Color.rgb(9, 11, 13) else Color.rgb(248, 248, 246)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        setTextColors(
            if (dark) 0xFFF3F6F6.toInt() else 0xFF111416.toInt(),
            if (dark) 0xFFB9C2C5.toInt() else 0xFF4C565A.toInt(),
            if (dark) 0xFF78868C.toInt() else 0xFF7A8589.toInt(),
            if (dark) 0xFFEAF0F1.toInt() else 0xFF171A1C.toInt(),
        )

        val margin = 70f * scale
        val railWidth = 68f * scale
        val imageTop = 142f * scale
        val imageLeft = margin
        val imageRight = width - margin - railWidth - 28f * scale
        val infoLines = metadataInfoLines()
        val footerTop = height - (178f + infoLines.size * 24f) * scale
        var imageBottom = footerTop - 54f * scale
        if (imageBottom < imageTop + 180f * scale) imageBottom = imageTop + 180f * scale
        val imageRect = RectF(imageLeft, imageTop, imageRight, imageBottom)

        accentPaint.color = if (dark) 0xFF12191D.toInt() else 0xFFE9EEF0.toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), 34f * scale, accentPaint)
        accentPaint.color = palette[0]
        canvas.drawCircle(width - margin - 20f * scale, 78f * scale, 18f * scale, accentPaint)

        rulePaint.color = if (dark) 0xFF26343A.toInt() else 0xFFD7DEE1.toInt()
        rulePaint.strokeWidth = 1.2f * scale
        canvas.drawLine(margin, 82f * scale, width - margin - 58f * scale, 82f * scale, rulePaint)
        drawSingleLine(canvas, "PHOTO PALETTE / CHROMA STUDY", smallPaint, margin, 72f * scale, width - margin)

        accentPaint.color = if (dark) 0xFF11181C.toInt() else 0xFFECEFF0.toInt()
        canvas.drawRect(imageRect.left - 18f * scale, imageRect.top - 18f * scale, imageRect.right + 18f * scale, imageRect.bottom + 18f * scale, accentPaint)
        drawPhotoInRegion(canvas, imageRect)

        val railLeft = width - margin - railWidth
        val railTop = imageRect.top - 18f * scale
        val railBottom = imageRect.bottom + 18f * scale
        val colors = visiblePalette()
        val swatchHeight = (railBottom - railTop) / colors.size
        colors.forEachIndexed { index, color ->
            palettePaint.color = color
            val top = railTop + index * swatchHeight
            val swatchBottom = top + swatchHeight - 3f * scale
            canvas.drawRect(railLeft, top, railLeft + railWidth, swatchBottom, palettePaint)
            if (showHex) {
                smallPaint.color = readableTextColor(color)
                drawSingleLine(canvas, hex(color), smallPaint, railLeft + 8f * scale, top + swatchHeight - 16f * scale, railLeft + railWidth - 8f * scale)
                smallPaint.color = if (dark) 0xFF78868C.toInt() else 0xFF7A8589.toInt()
            }
            if (recordSwatchHits) {
                swatchHits += SwatchHit(index, RectF(railLeft, top, railLeft + railWidth, swatchBottom))
            }
        }

        val titleTop = footerTop
        drawTextBlock(canvas, title, titlePaint, margin, titleTop, width - margin, 2)
        rulePaint.color = if (dark) 0xFF2F3B40.toInt() else 0xFFD5DEE2.toInt()
        canvas.drawLine(margin, titleTop + 82f * scale, width - margin, titleTop + 82f * scale, rulePaint)

        var infoY = titleTop + 122f * scale
        infoLines.forEach { line ->
            drawSingleLine(canvas, line, bodyPaint, margin, infoY, width - margin)
            infoY += 28f * scale
        }
        if (infoLines.isEmpty()) {
            drawSingleLine(canvas, PhotoMetadata.joinNonEmpty(metadata.place, metadata.date).ifEmpty { "LOCAL COLOR ANALYSIS" }, bodyPaint, margin, infoY, width - margin)
        }

        accentPaint.color = visiblePalette().last()
        canvas.drawRect(width - margin - 110f * scale, height - 84f * scale, width - margin, height - 76f * scale, accentPaint)
        drawSignature(canvas, width, height, margin, scale)
    }

    private fun drawMagazine(canvas: Canvas, width: Int, height: Int, scale: Float) {
        backgroundPaint.color = Color.rgb(18, 18, 17)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        setTextColors(0xFFF6F2E8.toInt(), 0xFFCEC8BC.toInt(), 0xFF9C968C.toInt(), 0xFFF6F2E8.toInt())

        val margin = 50f * scale
        val gutter = 34f * scale
        val sideWidth = max(282f * scale, width * 0.28f)
        val imageRect = RectF(margin, margin + 62f * scale, width - margin - sideWidth - gutter, height - margin)
        rulePaint.color = Color.rgb(246, 242, 232)
        rulePaint.strokeWidth = 1.4f * scale
        canvas.drawLine(margin, margin, width - margin, margin, rulePaint)
        drawSingleLine(canvas, "PHOTO PALETTE / EDITORIAL", smallPaint, margin, margin + 34f * scale, width - margin)
        drawPhotoInRegion(canvas, imageRect)

        val sideLeft = width - margin - sideWidth
        drawTextBlock(canvas, title, titlePaint, sideLeft, margin + 70f * scale, width - margin, 3)
        palettePaint.color = visiblePalette().getOrElse(3) { visiblePalette().last() }
        canvas.drawRect(sideLeft, margin + 188f * scale, sideLeft + 52f * scale, margin + 198f * scale, palettePaint)
        PhotoMetadata.joinNonEmpty(metadata.place, metadata.date).takeIf { it.isNotEmpty() }?.let {
            drawTextBlock(canvas, it, bodyPaint, sideLeft, margin + 230f * scale, width - margin, 2)
        }

        val paletteTop = margin + 330f * scale
        val swatchHeight = max(52f * scale, kotlin.math.min(78f * scale, (height - paletteTop - 330f * scale) / 5f))
        val colors = visiblePalette()
        repeat(colors.size) { index ->
            palettePaint.color = colors[index]
            val top = paletteTop + index * (swatchHeight + 8f * scale)
            canvas.drawRect(sideLeft, top, width - margin, top + swatchHeight, palettePaint)
            if (showHex) {
                smallPaint.color = readableTextColor(colors[index])
                drawSingleLine(canvas, hex(colors[index]), smallPaint, sideLeft + 12f * scale, top + swatchHeight - 18f * scale, width - margin)
                smallPaint.color = Color.rgb(156, 150, 140)
            }
        }

        val infoLines = metadataInfoLines()
        val lineHeight = 30f * scale
        val infoBlockHeight = infoLines.size * lineHeight
        val infoTop = height - (if (signature.isNotEmpty()) 112f else 78f) * scale - infoBlockHeight
        rulePaint.color = Color.rgb(80, 78, 72)
        canvas.drawLine(sideLeft, infoTop - 20f * scale, width - margin, infoTop - 20f * scale, rulePaint)
        var y = infoTop
        infoLines.forEach { line ->
            drawSingleLine(canvas, line, bodyPaint, sideLeft, y, width - margin)
            y += lineHeight
        }
        if (signature.isNotEmpty()) {
            drawSingleLine(canvas, signature, signaturePaint, sideLeft, height - 78f * scale, width - margin)
        }
    }

    private fun drawCity(canvas: Canvas, width: Int, height: Int, scale: Float) {
        backgroundPaint.color = Color.rgb(241, 238, 230)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        setTextColors(0xFF181C1A.toInt(), 0xFF50524C.toInt(), 0xFF767469.toInt(), 0xFF181C1A.toInt())

        val margin = 68f * scale
        val heading = if (metadata.place.isNotEmpty()) "${metadata.place} Palette" else "Today's Palette"
        drawSingleLine(canvas, "CITY COLOR STUDY", smallPaint, margin, 66f * scale, width - margin)
        drawTextBlock(canvas, title.ifEmpty { heading }, titlePaint, margin, 98f * scale, width - margin, 2)
        palettePaint.color = visiblePalette().getOrElse(2) { visiblePalette().last() }
        canvas.drawCircle(width - margin - 22f * scale, 72f * scale, 20f * scale, palettePaint)

        val infoLines = metadataInfoLines()
        val infoBlockHeight = infoLines.size * 30f * scale
        val imageTop = 184f * scale
        var imageBottom = height - 240f * scale - infoBlockHeight
        if (imageBottom < imageTop + 160f * scale) imageBottom = imageTop + 160f * scale
        val imageRect = RectF(margin, imageTop, width - margin, imageBottom)
        rulePaint.color = Color.rgb(222, 217, 207)
        canvas.drawRect(imageRect.left - 16f * scale, imageRect.top - 16f * scale, imageRect.right + 16f * scale, imageRect.bottom + 16f * scale, rulePaint)
        drawPhotoInRegion(canvas, imageRect)

        val paletteTop = imageRect.bottom + 46f * scale
        drawHorizontalPalette(canvas, margin, paletteTop, width - margin, 78f * scale, showHex, scale)
        var infoY = paletteTop + (if (showHex) 138f else 104f) * scale
        infoLines.forEach { line ->
            drawSingleLine(canvas, line, bodyPaint, margin, infoY, width - margin)
            infoY += 28f * scale
        }
        drawSingleLine(canvas, metadata.place, smallPaint, margin, height - 66f * scale, width - margin)
        drawSignature(canvas, width, height, margin, scale)
    }

    private fun drawHorizontalPalette(canvas: Canvas, left: Float, top: Float, right: Float, height: Float, drawHex: Boolean, scale: Float) {
        val colors = visiblePalette()
        val swatchWidth = (right - left) / colors.size
        colors.forEachIndexed { index, color ->
            palettePaint.color = color
            val swatchLeft = left + swatchWidth * index
            val swatchRight = left + swatchWidth * (index + 1)
            canvas.drawRect(swatchLeft, top, swatchRight, top + height, palettePaint)
            if (drawHex) {
                drawSingleLine(canvas, hex(color), smallPaint, swatchLeft, top + height + 26f * scale, swatchRight - 8f * scale)
            }
            if (recordSwatchHits) {
                swatchHits += SwatchHit(index, RectF(swatchLeft, top, swatchRight, top + height))
            }
        }
    }

    private fun visiblePalette(): IntArray {
        val targetCount = paletteCount.coerceIn(PaletteExtractor.MIN_COLOR_COUNT, PaletteExtractor.MAX_COLOR_COUNT)
        return IntArray(targetCount) { index -> palette.getOrElse(index) { PaletteExtractor.FALLBACK[index % PaletteExtractor.FALLBACK.size] } }
    }

    private fun drawPhotoInRegion(canvas: Canvas, target: RectF) {
        canvas.drawRect(target, placeholderPaint)
        val bitmap = photo
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return
        if (ratioId == RATIO_ORIGINAL) {
            // Original ratio: card already follows photo aspect, fit the photo into the region.
            drawPhotoFit(canvas, bitmap, target)
        } else {
            // Fixed poster ratio: fill the region using center-crop so the poster ratio is stable.
            drawPhotoCenterCrop(canvas, bitmap, target)
        }
    }

    private fun drawPhotoFit(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        val sourceRatio = bitmap.width / bitmap.height.toFloat()
        val targetRatio = target.width() / target.height()
        val fitted = RectF(target)
        if (sourceRatio > targetRatio) {
            val fittedHeight = target.width() / sourceRatio
            fitted.top = target.centerY() - fittedHeight / 2f
            fitted.bottom = target.centerY() + fittedHeight / 2f
        } else {
            val fittedWidth = target.height() * sourceRatio
            fitted.left = target.centerX() - fittedWidth / 2f
            fitted.right = target.centerX() + fittedWidth / 2f
        }
        sourceRect.set(0, 0, bitmap.width, bitmap.height)
        destinationRect.set(fitted)
        canvas.drawBitmap(bitmap, sourceRect, destinationRect, imagePaint)
    }

    private fun drawPhotoCenterCrop(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        val sourceRatio = bitmap.width / bitmap.height.toFloat()
        val targetRatio = target.width() / target.height()
        val src = Rect()
        if (sourceRatio > targetRatio) {
            // Photo is wider than target: crop left/right
            val cropWidth = (bitmap.height * targetRatio).roundToInt()
            val cropX = ((bitmap.width - cropWidth) / 2f).roundToInt()
            src.set(cropX, 0, cropX + cropWidth, bitmap.height)
        } else {
            // Photo is taller than target: crop top/bottom
            val cropHeight = (bitmap.width / targetRatio).roundToInt()
            val cropY = ((bitmap.height - cropHeight) / 2f).roundToInt()
            src.set(0, cropY, bitmap.width, cropY + cropHeight)
        }
        val save = canvas.save()
        canvas.clipRect(target)
        destinationRect.set(target)
        canvas.drawBitmap(bitmap, src, destinationRect, imagePaint)
        canvas.restoreToCount(save)
    }

    private fun metadataInfoLines(): List<String> {
        val lines = mutableListOf<String>()
        // Each enabled section occupies its own line: 参数 / 镜头 / 相机
        if (showExposure) metadata.exposureText().takeIf { it.isNotEmpty() }?.let { lines += it }
        if (showLens) metadata.lens.takeIf { it.isNotEmpty() }?.let { lines += it }
        if (showCamera) metadata.camera.takeIf { it.isNotEmpty() }?.let { lines += it }
        return lines
    }

    private fun drawSignature(canvas: Canvas, width: Int, height: Int, margin: Float, scale: Float) {
        if (signature.isEmpty()) return
        val safeSignature = ellipsize(signature, signaturePaint, (width - margin * 2f) * 0.62f)
        canvas.drawText(safeSignature, width - margin - signaturePaint.measureText(safeSignature), height - 66f * scale, signaturePaint)
    }

    private fun drawSingleLine(canvas: Canvas, value: String, paint: TextPaint, left: Float, baseline: Float, right: Float) {
        val safeValue = ellipsize(value, paint, max(0f, right - left))
        if (safeValue.isNotEmpty()) canvas.drawText(safeValue, left, baseline, paint)
    }

    private fun drawTextBlock(canvas: Canvas, value: String, paint: TextPaint, left: Float, top: Float, right: Float, maxLines: Int): Float {
        val safeValue = value.trim()
        if (safeValue.isEmpty() || right <= left) return 0f
        val layout = StaticLayout.Builder
            .obtain(safeValue, 0, safeValue.length, paint, max(1, (right - left).roundToInt()))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.05f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun configureText(scale: Float) {
        titlePaint.textSize = 38f * scale
        bodyPaint.textSize = 27f * scale
        smallPaint.textSize = 19f * scale
        signaturePaint.textSize = 25f * scale
    }

    private fun setTextColors(title: Int, body: Int, small: Int, signature: Int) {
        titlePaint.color = title
        bodyPaint.color = body
        smallPaint.color = small
        signaturePaint.color = signature
    }

    private fun cardRatio(): Float {
        return when (ratioId) {
            RATIO_4_5 -> 5f / 4f
            RATIO_3_4 -> 4f / 3f
            RATIO_1_1 -> 1f
            RATIO_9_16 -> 16f / 9f
            else -> {
                val imageWidthRatio = 1f - 144f / EXPORT_WIDTH
                val fixedHeightRatio = 420f / EXPORT_WIDTH
                fixedHeightRatio + imageWidthRatio * photoAspectHeightRatio()
            }
        }
    }

    private fun photoAspectHeightRatio(): Float {
        val bitmap = photo
        return if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0) {
            820f / 936f
        } else {
            bitmap.height / bitmap.width.toFloat()
        }
    }

    private fun ellipsize(value: String, paint: TextPaint, maxWidth: Float): String {
        return TextUtils.ellipsize(value.trim(), paint, maxWidth, TextUtils.TruncateAt.END)?.toString().orEmpty()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private data class SwatchHit(val index: Int, val rect: RectF)

    companion object {
        const val EXPORT_WIDTH = 1080
        const val TEMPLATE_MINIMAL = "minimal_palette"
        const val TEMPLATE_MAGAZINE = "magazine_sidebar"
        const val TEMPLATE_CITY = "city_palette"
        const val RATIO_ORIGINAL = "original"
        const val RATIO_4_5 = "4:5"
        const val RATIO_3_4 = "3:4"
        const val RATIO_1_1 = "1:1"
        const val RATIO_9_16 = "9:16"

        private fun hex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)

        private fun readableTextColor(backgroundColor: Int): Int {
            val luminance = (Color.red(backgroundColor) * 0.299f + Color.green(backgroundColor) * 0.587f + Color.blue(backgroundColor) * 0.114f).roundToInt()
            return if (luminance > 145) Color.rgb(25, 25, 25) else Color.WHITE
        }
    }
}
