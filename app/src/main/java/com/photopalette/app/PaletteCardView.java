package com.photopalette.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;

public class PaletteCardView extends View {
    static final int EXPORT_WIDTH = 1080;

    static final String TEMPLATE_MINIMAL = "minimal_palette";
    static final String TEMPLATE_MAGAZINE = "magazine_sidebar";
    static final String TEMPLATE_CITY = "city_palette";

    static final String RATIO_ORIGINAL = "original";
    static final String RATIO_4_5 = "4:5";
    static final String RATIO_3_4 = "3:4";
    static final String RATIO_1_1 = "1:1";
    static final String RATIO_9_16 = "9:16";

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint palettePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint placeholderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint smallPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint signaturePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Rect sourceRect = new Rect();
    private final RectF destinationRect = new RectF();

    private Bitmap photo;
    private int[] palette = PaletteExtractor.FALLBACK.clone();
    private PhotoMetadata metadata = new PhotoMetadata("", "", "", "", "", "", "", "");
    private String title = "PHOTO PALETTE";
    private String signature = "";
    private String templateId = TEMPLATE_MINIMAL;
    private String ratioId = RATIO_ORIGINAL;
    private boolean showExif = true;
    private boolean showHex = false;

    public PaletteCardView(Context context) {
        super(context);
        init();
    }

    public PaletteCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    void setPhoto(Bitmap photo) {
        this.photo = photo;
        requestLayout();
        invalidate();
    }

    void setPalette(int[] palette) {
        if (palette != null && palette.length >= 5) {
            this.palette = palette.clone();
        } else {
            this.palette = PaletteExtractor.FALLBACK.clone();
        }
        invalidate();
    }

    void setMetadata(PhotoMetadata metadata) {
        this.metadata = metadata == null ? new PhotoMetadata("", "", "", "", "", "", "", "") : metadata;
        invalidate();
    }

    void setTexts(String title, String signature) {
        this.title = emptyToDefault(title, "PHOTO PALETTE");
        this.signature = trim(signature);
        invalidate();
    }

    void setTemplateId(String templateId) {
        this.templateId = emptyToDefault(templateId, TEMPLATE_MINIMAL);
        invalidate();
    }

    void setRatioId(String ratioId) {
        this.ratioId = emptyToDefault(ratioId, RATIO_ORIGINAL);
        requestLayout();
        invalidate();
    }

    void setShowExif(boolean showExif) {
        this.showExif = showExif;
        invalidate();
    }

    void setShowHex(boolean showHex) {
        this.showHex = showHex;
        invalidate();
    }

    Bitmap renderToBitmap() {
        int exportHeight = Math.max(1, Math.round(EXPORT_WIDTH * cardRatio()));
        Bitmap bitmap = Bitmap.createBitmap(EXPORT_WIDTH, exportHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawCard(canvas, EXPORT_WIDTH, exportHeight);
        return bitmap;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int availableWidth = MeasureSpec.getSize(widthMeasureSpec);
        int width = availableWidth > 0 ? availableWidth : dp(320);
        int height = Math.round(width * cardRatio());
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawCard(canvas, getWidth(), getHeight());
    }

    private void init() {
        backgroundPaint.setColor(Color.WHITE);
        placeholderPaint.setColor(Color.rgb(238, 238, 238));
        titlePaint.setColor(Color.rgb(18, 18, 18));
        titlePaint.setFakeBoldText(true);
        bodyPaint.setColor(Color.rgb(78, 78, 78));
        smallPaint.setColor(Color.rgb(110, 110, 110));
        signaturePaint.setColor(Color.rgb(30, 30, 30));
    }

    private void drawCard(Canvas canvas, int width, int height) {
        canvas.drawRect(0, 0, width, height, backgroundPaint);
        float scale = width / (float) EXPORT_WIDTH;
        configureText(scale);

        if (TEMPLATE_MAGAZINE.equals(templateId)) {
            drawMagazine(canvas, width, height, scale);
        } else if (TEMPLATE_CITY.equals(templateId)) {
            drawCity(canvas, width, height, scale);
        } else {
            drawMinimal(canvas, width, height, scale);
        }
    }

    private void drawMinimal(Canvas canvas, int width, int height, float scale) {
        float margin = 72f * scale;
        float imageTop = 72f * scale;
        float paletteHeight = 72f * scale;
        float imageBottom = height - (showHex ? 322f : 282f) * scale;
        if (imageBottom < imageTop + 160f * scale) {
            imageBottom = imageTop + 160f * scale;
        }
        RectF imageRect = new RectF(margin, imageTop, width - margin, imageBottom);
        drawPhotoFit(canvas, imageRect);

        float paletteTop = imageRect.bottom + 42f * scale;
        drawHorizontalPalette(canvas, margin, paletteTop, width - margin, paletteHeight, showHex, scale);

        float titleY = paletteTop + paletteHeight + (showHex ? 88f : 62f) * scale;
        drawSingleLine(canvas, title, titlePaint, margin, titleY, width - margin);

        String info = metadata.templateInfoText(showExif);
        if (!info.isEmpty()) {
            drawSingleLine(canvas, info, bodyPaint, margin, titleY + 48f * scale, width - margin);
        }
        drawSignature(canvas, width, height, margin, scale);
    }

    private void drawMagazine(Canvas canvas, int width, int height, float scale) {
        float margin = 54f * scale;
        float gutter = 28f * scale;
        float sideWidth = 260f * scale;
        RectF imageRect = new RectF(margin, margin, width - margin - sideWidth - gutter, height - margin);
        drawPhotoFit(canvas, imageRect);

        float sideLeft = width - margin - sideWidth;
        drawSingleLine(canvas, title, titlePaint, sideLeft, margin + 44f * scale, width - margin);
        String placeDate = join(metadata.place, metadata.date);
        if (!placeDate.isEmpty()) {
            drawSingleLine(canvas, placeDate, bodyPaint, sideLeft, margin + 92f * scale, width - margin);
        }

        float paletteTop = margin + 138f * scale;
        float swatchHeight = Math.min(86f * scale, (height - paletteTop - 310f * scale) / 5f);
        for (int i = 0; i < 5; i++) {
            palettePaint.setColor(palette[i]);
            canvas.drawRect(sideLeft, paletteTop + i * swatchHeight, width - margin, paletteTop + (i + 1) * swatchHeight, palettePaint);
            if (showHex) {
                drawSingleLine(canvas, hex(palette[i]), smallPaint, sideLeft, paletteTop + (i + 1) * swatchHeight + 22f * scale, width - margin);
            }
        }

        float infoY = height - 220f * scale;
        if (showExif) {
            drawSingleLine(canvas, metadata.deviceText(), bodyPaint, sideLeft, infoY, width - margin);
            drawSingleLine(canvas, metadata.exposureText(), smallPaint, sideLeft, infoY + 38f * scale, width - margin);
        }
        if (!signature.isEmpty()) {
            drawSingleLine(canvas, signature, signaturePaint, sideLeft, height - 78f * scale, width - margin);
        }
    }

    private void drawCity(Canvas canvas, int width, int height, float scale) {
        float margin = 70f * scale;
        String heading = !metadata.place.isEmpty() ? metadata.place + " Palette" : "Today's Palette";
        drawSingleLine(canvas, emptyToDefault(title, heading), titlePaint, margin, 96f * scale, width - margin);

        float imageTop = 142f * scale;
        float imageBottom = height - 300f * scale;
        if (imageBottom < imageTop + 160f * scale) {
            imageBottom = imageTop + 160f * scale;
        }
        RectF imageRect = new RectF(margin, imageTop, width - margin, imageBottom);
        drawPhotoFit(canvas, imageRect);

        float paletteTop = imageRect.bottom + 42f * scale;
        drawHorizontalPalette(canvas, margin, paletteTop, width - margin, 76f * scale, showHex, scale);

        float bottomY = paletteTop + (showHex ? 138f : 104f) * scale;
        drawSingleLine(canvas, join(metadata.date, metadata.exposureText()), bodyPaint, margin, bottomY, width - margin);
        drawSignature(canvas, width, height, margin, scale);
    }

    private void drawHorizontalPalette(Canvas canvas, float left, float top, float right, float height, boolean drawHex, float scale) {
        float swatchWidth = (right - left) / 5f;
        for (int i = 0; i < 5; i++) {
            palettePaint.setColor(palette[i]);
            canvas.drawRect(left + swatchWidth * i, top, left + swatchWidth * (i + 1), top + height, palettePaint);
            if (drawHex) {
                drawSingleLine(canvas, hex(palette[i]), smallPaint, left + swatchWidth * i, top + height + 26f * scale, left + swatchWidth * (i + 1) - 8f * scale);
            }
        }
    }

    private void drawPhotoFit(Canvas canvas, RectF target) {
        canvas.drawRect(target, placeholderPaint);
        if (photo == null || photo.isRecycled() || photo.getWidth() <= 0 || photo.getHeight() <= 0) {
            return;
        }
        float sourceRatio = photo.getWidth() / (float) photo.getHeight();
        float targetRatio = target.width() / target.height();
        RectF fitted = new RectF(target);
        if (sourceRatio > targetRatio) {
            float fittedHeight = target.width() / sourceRatio;
            fitted.top = target.centerY() - fittedHeight / 2f;
            fitted.bottom = target.centerY() + fittedHeight / 2f;
        } else {
            float fittedWidth = target.height() * sourceRatio;
            fitted.left = target.centerX() - fittedWidth / 2f;
            fitted.right = target.centerX() + fittedWidth / 2f;
        }
        sourceRect.set(0, 0, photo.getWidth(), photo.getHeight());
        destinationRect.set(fitted);
        canvas.drawBitmap(photo, sourceRect, destinationRect, imagePaint);
    }

    private void drawSignature(Canvas canvas, int width, int height, float margin, float scale) {
        if (signature.isEmpty()) {
            return;
        }
        String safeSignature = ellipsize(signature, signaturePaint, (width - margin * 2f) * 0.62f);
        float signatureWidth = signaturePaint.measureText(safeSignature);
        canvas.drawText(safeSignature, width - margin - signatureWidth, height - 66f * scale, signaturePaint);
    }

    private void drawSingleLine(Canvas canvas, String value, TextPaint paint, float left, float baseline, float right) {
        String safeValue = ellipsize(value, paint, Math.max(0, right - left));
        if (!safeValue.isEmpty()) {
            canvas.drawText(safeValue, left, baseline, paint);
        }
    }

    private void configureText(float scale) {
        titlePaint.setTextSize(38f * scale);
        bodyPaint.setTextSize(27f * scale);
        smallPaint.setTextSize(19f * scale);
        signaturePaint.setTextSize(25f * scale);
    }

    private float cardRatio() {
        if (RATIO_4_5.equals(ratioId)) {
            return 5f / 4f;
        }
        if (RATIO_3_4.equals(ratioId)) {
            return 4f / 3f;
        }
        if (RATIO_1_1.equals(ratioId)) {
            return 1f;
        }
        if (RATIO_9_16.equals(ratioId)) {
            return 16f / 9f;
        }
        float horizontalMarginRatio = 144f / EXPORT_WIDTH;
        float imageWidthRatio = 1f - horizontalMarginRatio;
        float fixedHeightRatio = 420f / EXPORT_WIDTH;
        return fixedHeightRatio + imageWidthRatio * photoAspectHeightRatio();
    }

    private float photoAspectHeightRatio() {
        if (photo == null || photo.isRecycled() || photo.getWidth() <= 0) {
            return 820f / 936f;
        }
        return photo.getHeight() / (float) photo.getWidth();
    }

    private String ellipsize(String value, TextPaint paint, float maxWidth) {
        CharSequence result = TextUtils.ellipsize(trim(value), paint, maxWidth, TextUtils.TruncateAt.END);
        return result == null ? "" : result.toString();
    }

    private String emptyToDefault(String value, String fallback) {
        String trimmed = trim(value);
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String join(String first, String second) {
        String a = trim(first);
        String b = trim(second);
        if (a.isEmpty()) {
            return b;
        }
        if (b.isEmpty()) {
            return a;
        }
        return a + " · " + b;
    }

    private static String hex(int color) {
        return String.format("#%06X", 0xFFFFFF & color);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
