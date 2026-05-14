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
        val dark = nightMode
        backgroundPaint.color = if (dark) 0xFF101413.toInt() else blendColors(visiblePalette().last(), Color.WHITE, 0.08f)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        setTextColors(
            if (dark) 0xFFF5F1E8.toInt() else 0xFF141414.toInt(),
            if (dark) 0xFFC7C1B6.toInt() else 0xFF56524B.toInt(),
            if (dark) 0xFF8F887D.toInt() else 0xFF80786E.toInt(),
            if (dark) 0xFFF5F1E8.toInt() else 0xFF1E1E1E.toInt(),
        )
        titlePaint.textSize = 42f * scale
        bodyPaint.textSize = 22f * scale
        smallPaint.textSize = 17f * scale
        signaturePaint.textSize = 23f * scale

        val outerMargin = 48f * scale
        val frameRect = RectF(outerMargin, 42f * scale, width - outerMargin, height - 38f * scale)
        accentPaint.color = if (dark) 0xFF151A18.toInt() else 0xFFFFFCF5.toInt()
        canvas.drawRect(frameRect, accentPaint)
        drawStrokeRect(canvas, frameRect, if (dark) 0xFF303832.toInt() else 0xFFDDD5C8.toInt(), 1.1f * scale)

        val contentLeft = frameRect.left + 30f * scale
        val contentRight = frameRect.right - 30f * scale
        val infoReserved = (if (showHex) 326f else 266f) * scale
        val imageTop = frameRect.top + 36f * scale
        val paletteHeight = 18f * scale
        val imageBottom = max(imageTop + 180f * scale, frameRect.bottom - infoReserved)
        val imageRect = RectF(contentLeft, imageTop, contentRight, imageBottom)
        drawPhotoInRegion(canvas, imageRect)

        val paletteTop = imageRect.bottom + 26f * scale
        drawSegmentedPalette(canvas, contentLeft, paletteTop, contentLeft + (contentRight - contentLeft) * 0.86f, paletteHeight, 0f, showHex, scale)

        val titleTop = paletteTop + paletteHeight + (if (showHex) 46f else 32f) * scale
        val titleHeight = drawTextBlock(canvas, title, titlePaint, contentLeft, titleTop, contentRight, 2)
        val metaTop = titleTop + titleHeight + 16f * scale
        drawSingleLine(canvas, compactMetadataLine(), bodyPaint, contentLeft, metaTop + bodyPaint.textSize, contentRight)
        drawSingleLine(canvas, "LOCAL COLOR STUDY", smallPaint, contentLeft, frameRect.bottom - 30f * scale, contentRight)
        drawSignature(canvas, width, height, contentLeft, scale)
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

        titlePaint.textSize = 44f * scale
        bodyPaint.textSize = 23f * scale
        smallPaint.textSize = 17f * scale
        signaturePaint.textSize = 22f * scale

        val margin = 58f * scale
        val railWidth = 76f * scale
        val imageTop = 128f * scale
        val imageLeft = margin
        val imageRight = width - margin - railWidth - 26f * scale
        val footerTop = height - 190f * scale
        val imageBottom = max(imageTop + 180f * scale, footerTop - 42f * scale)
        val imageRect = RectF(imageLeft, imageTop, imageRight, imageBottom)

        accentPaint.color = if (dark) 0xFF12191D.toInt() else 0xFFE9EEF0.toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), 30f * scale, accentPaint)
        accentPaint.color = visiblePalette().first()
        canvas.drawCircle(width - margin - 16f * scale, 74f * scale, 17f * scale, accentPaint)

        rulePaint.color = if (dark) 0xFF26343A.toInt() else 0xFFD7DEE1.toInt()
        rulePaint.strokeWidth = 1.2f * scale
        canvas.drawLine(margin, 82f * scale, width - margin - 54f * scale, 82f * scale, rulePaint)
        drawSingleLine(canvas, "PHOTO PALETTE / CHROMA STUDY", smallPaint, margin, 70f * scale, width - margin)
        drawSingleLine(canvas, "NO. " + hex(visiblePalette().first()).removePrefix("#"), smallPaint, margin, 106f * scale, width - margin)

        accentPaint.color = if (dark) 0xFF11181C.toInt() else 0xFFECEFF0.toInt()
        canvas.drawRect(imageRect.left - 18f * scale, imageRect.top - 18f * scale, imageRect.right + 18f * scale, imageRect.bottom + 18f * scale, accentPaint)
        drawPhotoInRegion(canvas, imageRect)

        val railLeft = width - margin - railWidth
        val railTop = imageRect.top - 18f * scale
        val railBottom = imageRect.bottom + 18f * scale
        drawVerticalPaletteRail(canvas, railLeft, railTop, railLeft + railWidth, railBottom, 4f * scale, showHex, scale)

        val titleTop = footerTop
        val titleHeight = drawTextBlock(canvas, title, titlePaint, margin, titleTop, width - margin, 2)
        rulePaint.color = if (dark) 0xFF2F3B40.toInt() else 0xFFD5DEE2.toInt()
        val ruleY = titleTop + titleHeight + 18f * scale
        canvas.drawLine(margin, ruleY, width - margin, ruleY, rulePaint)
        drawSingleLine(canvas, compactMetadataLine(), bodyPaint, margin, ruleY + 34f * scale, width - margin)
        drawSingleLine(canvas, "EXTRACTED FROM IMAGE COLOR FIELD", smallPaint, margin, ruleY + 62f * scale, width - margin)

        accentPaint.color = visiblePalette().last()
        canvas.drawRect(width - margin - 110f * scale, height - 84f * scale, width - margin, height - 76f * scale, accentPaint)
        drawSignature(canvas, width, height, margin, scale)
    }

    private fun drawCity(canvas: Canvas, width: Int, height: Int, scale: Float) {
        backgroundPaint.color = if (nightMode) 0xFF1B1813.toInt() else 0xFFEDE4D5.toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        setTextColors(
            if (nightMode) 0xFFF6EEDC.toInt() else 0xFF171A17.toInt(),
            if (nightMode) 0xFFCFC3AE.toInt() else 0xFF5D5A50.toInt(),
            if (nightMode) 0xFF9E927D.toInt() else 0xFF7A7162.toInt(),
            if (nightMode) 0xFFF6EEDC.toInt() else 0xFF171A17.toInt(),
        )
        titlePaint.textSize = 43f * scale
        bodyPaint.textSize = 22f * scale
        smallPaint.textSize = 17f * scale
        signaturePaint.textSize = 22f * scale

        val margin = 58f * scale
        val paperRect = RectF(34f * scale, 34f * scale, width - 34f * scale, height - 34f * scale)
        accentPaint.color = if (nightMode) 0xFF252016.toInt() else 0xFFF8EFE0.toInt()
        canvas.drawRect(paperRect, accentPaint)

        val imageShellTop = 78f * scale
        val textReserved = (if (showHex) 430f else 384f) * scale
        val imageShellBottom = max(imageShellTop + 240f * scale, height - textReserved)
        val imageShell = RectF(margin, imageShellTop, width - margin, imageShellBottom)
        val rotation = if (ratioId == RATIO_1_1) -1.2f else -2.4f
        val save = canvas.save()
        canvas.rotate(rotation, imageShell.centerX(), imageShell.centerY())
        accentPaint.color = withAlpha(Color.BLACK, if (nightMode) 64 else 28)
        canvas.drawRect(imageShell.left + 12f * scale, imageShell.top + 14f * scale, imageShell.right + 12f * scale, imageShell.bottom + 14f * scale, accentPaint)
        accentPaint.color = if (nightMode) 0xFF30291F.toInt() else 0xFFFFFAEF.toInt()
        canvas.drawRect(imageShell, accentPaint)
        drawStrokeRect(canvas, imageShell, if (nightMode) 0xFF4B4133.toInt() else 0xFFD5C5AD.toInt(), 1.2f * scale)
        val photoInset = 24f * scale
        drawPhotoInRegion(canvas, RectF(imageShell.left + photoInset, imageShell.top + photoInset, imageShell.right - photoInset, imageShell.bottom - photoInset))
        canvas.restoreToCount(save)

        drawTape(canvas, RectF(margin - 8f * scale, imageShellTop - 16f * scale, margin + 106f * scale, imageShellTop + 16f * scale), -8f, visiblePalette().getOrElse(2) { visiblePalette().first() }, scale)
        drawTape(canvas, RectF(width - margin - 116f * scale, imageShellBottom - 24f * scale, width - margin - 18f * scale, imageShellBottom + 10f * scale), 6f, visiblePalette().getOrElse(0) { visiblePalette().last() }, scale)

        val textTop = imageShellBottom + 50f * scale
        val heading = if (metadata.place.isNotEmpty()) "${metadata.place.uppercase()} PALETTE" else "TODAY'S PALETTE"
        drawSingleLine(canvas, "CITY WALK / COLOR MEMORY", smallPaint, margin, textTop, width - margin)
        val titleHeight = drawTextBlock(canvas, title.ifBlank { heading }, titlePaint, margin, textTop + 24f * scale, width - margin, 2)
        drawSingleLine(canvas, compactMetadataLine(), bodyPaint, margin, textTop + 36f * scale + titleHeight, width - margin)

        val paletteTop = textTop + 72f * scale + titleHeight
        drawSegmentedPalette(canvas, margin, paletteTop, width - margin, 44f * scale, 8f * scale, showHex, scale)
        drawSignature(canvas, width, height, margin, scale)
    }

    private fun drawSegmentedPalette(canvas: Canvas, left: Float, top: Float, right: Float, height: Float, gap: Float, drawHex: Boolean, scale: Float) {
        val colors = visiblePalette()
        val totalGap = gap * (colors.size - 1)
        val swatchWidth = max(1f, (right - left - totalGap) / colors.size)
        colors.forEachIndexed { index, color ->
            palettePaint.color = color
            val swatchLeft = left + (swatchWidth + gap) * index
            val swatchRight = swatchLeft + swatchWidth
            canvas.drawRect(swatchLeft, top, swatchRight, top + height, palettePaint)
            if (drawHex) {
                drawSingleLine(canvas, hex(color), smallPaint, swatchLeft, top + height + 26f * scale, swatchRight - 8f * scale)
            }
            if (recordSwatchHits) {
                swatchHits += SwatchHit(index, RectF(swatchLeft, top, swatchRight, top + height))
            }
        }
    }

    private fun drawVerticalPaletteRail(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, gap: Float, drawHex: Boolean, scale: Float) {
        val colors = visiblePalette()
        val totalGap = gap * (colors.size - 1)
        val swatchHeight = max(1f, (bottom - top - totalGap) / colors.size)
        val originalSmallColor = smallPaint.color
        colors.forEachIndexed { index, color ->
            palettePaint.color = color
            val swatchTop = top + (swatchHeight + gap) * index
            val swatchBottom = swatchTop + swatchHeight
            canvas.drawRect(left, swatchTop, right, swatchBottom, palettePaint)
            if (drawHex && swatchHeight > 32f * scale) {
                smallPaint.color = readableTextColor(color)
                drawSingleLine(canvas, hex(color), smallPaint, left + 8f * scale, swatchBottom - 14f * scale, right - 8f * scale)
            }
            if (recordSwatchHits) {
                swatchHits += SwatchHit(index, RectF(left, swatchTop, right, swatchBottom))
            }
        }
        smallPaint.color = originalSmallColor
    }

    private fun drawTape(canvas: Canvas, rect: RectF, degrees: Float, color: Int, scale: Float) {
        val save = canvas.save()
        canvas.rotate(degrees, rect.centerX(), rect.centerY())
        accentPaint.color = withAlpha(color, 218)
        canvas.drawRect(rect, accentPaint)
        rulePaint.color = withAlpha(Color.WHITE, 62)
        rulePaint.strokeWidth = 1f * scale
        canvas.drawLine(rect.left + 8f * scale, rect.centerY(), rect.right - 8f * scale, rect.centerY(), rulePaint)
        canvas.restoreToCount(save)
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

    private fun compactMetadataLine(): String {
        val primary = PhotoMetadata.joinNonEmpty(metadata.place, metadata.date)
        val technical = PhotoMetadata.joinNonEmpty(
            if (showCamera) metadata.camera else "",
            if (showLens) metadata.lens else "",
            if (showExposure) metadata.exposureText() else "",
        )
        return PhotoMetadata.joinNonEmpty(primary, technical).ifEmpty { "LOCAL COLOR STUDY" }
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

    private fun drawStrokeRect(canvas: Canvas, rect: RectF, color: Int, strokeWidth: Float) {
        val previousStyle = rulePaint.style
        rulePaint.style = Paint.Style.STROKE
        rulePaint.color = color
        rulePaint.strokeWidth = strokeWidth
        canvas.drawRect(rect, rulePaint)
        rulePaint.style = previousStyle
    }

    private fun blendColors(foreground: Int, background: Int, amount: Float): Int {
        val ratio = amount.coerceIn(0f, 1f)
        val inverse = 1f - ratio
        return Color.rgb(
            (Color.red(foreground) * ratio + Color.red(background) * inverse).roundToInt(),
            (Color.green(foreground) * ratio + Color.green(background) * inverse).roundToInt(),
            (Color.blue(foreground) * ratio + Color.blue(background) * inverse).roundToInt(),
        )
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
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
