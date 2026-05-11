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
    static final int EXPORT_HEIGHT = 1350;

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint palettePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint signaturePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Rect sourceRect = new Rect();
    private final RectF destinationRect = new RectF();

    private Bitmap photo;
    private int[] palette = PaletteExtractor.FALLBACK.clone();
    private String title = "PHOTO PALETTE";
    private String metadata = "";
    private String signature = "";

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

    void setTexts(String title, String metadata, String signature) {
        this.title = emptyToDefault(title, "PHOTO PALETTE");
        this.metadata = trim(metadata);
        this.signature = trim(signature);
        invalidate();
    }

    Bitmap renderToBitmap() {
        int exportHeight = Math.max(1, Math.round(EXPORT_WIDTH * measuredCardRatio()));
        Bitmap bitmap = Bitmap.createBitmap(EXPORT_WIDTH, exportHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawCard(canvas, EXPORT_WIDTH, exportHeight);
        return bitmap;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int availableWidth = MeasureSpec.getSize(widthMeasureSpec);
        int width = availableWidth > 0 ? availableWidth : dp(320);
        int height = Math.round(width * measuredCardRatio());
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawCard(canvas, getWidth(), getHeight());
    }

    private void init() {
        backgroundPaint.setColor(Color.WHITE);
        titlePaint.setColor(Color.rgb(20, 20, 20));
        titlePaint.setFakeBoldText(true);
        bodyPaint.setColor(Color.rgb(90, 90, 90));
        signaturePaint.setColor(Color.rgb(35, 35, 35));
    }

    private void drawCard(Canvas canvas, int width, int height) {
        canvas.drawRect(0, 0, width, height, backgroundPaint);

        float scale = width / (float) EXPORT_WIDTH;
        float margin = 72f * scale;
        float imageTop = 72f * scale;
        float imageWidth = width - margin * 2f;
        float imageHeight = imageWidth * photoAspectHeightRatio();
        destinationRect.set(margin, imageTop, width - margin, imageTop + imageHeight);

        if (photo != null && !photo.isRecycled()) {
            sourceRect.set(0, 0, photo.getWidth(), photo.getHeight());
            canvas.drawBitmap(photo, sourceRect, destinationRect, imagePaint);
        } else {
            Paint placeholder = new Paint(Paint.ANTI_ALIAS_FLAG);
            placeholder.setColor(Color.rgb(238, 238, 238));
            canvas.drawRect(destinationRect, placeholder);
        }

        float paletteTop = destinationRect.bottom + 48f * scale;
        float paletteHeight = 72f * scale;
        float paletteWidth = width - margin * 2f;
        float swatchWidth = paletteWidth / 5f;
        for (int i = 0; i < 5; i++) {
            palettePaint.setColor(palette[i]);
            canvas.drawRect(
                    margin + swatchWidth * i,
                    paletteTop,
                    margin + swatchWidth * (i + 1),
                    paletteTop + paletteHeight,
                    palettePaint
            );
        }

        titlePaint.setTextSize(38f * scale);
        bodyPaint.setTextSize(27f * scale);
        signaturePaint.setTextSize(25f * scale);

        float textWidth = width - margin * 2f;
        float titleY = paletteTop + paletteHeight + 86f * scale;
        String safeTitle = ellipsize(title, titlePaint, textWidth);
        canvas.drawText(safeTitle, margin, titleY, titlePaint);

        if (!metadata.isEmpty()) {
            String safeMetadata = ellipsize(metadata, bodyPaint, textWidth);
            canvas.drawText(safeMetadata, margin, titleY + 48f * scale, bodyPaint);
        }

        if (!signature.isEmpty()) {
            String safeSignature = ellipsize(signature, signaturePaint, textWidth * 0.62f);
            float signatureWidth = signaturePaint.measureText(safeSignature);
            canvas.drawText(safeSignature, width - margin - signatureWidth, height - 74f * scale, signaturePaint);
        }
    }

    private float measuredCardRatio() {
        float horizontalMarginRatio = 144f / EXPORT_WIDTH;
        float imageWidthRatio = 1f - horizontalMarginRatio;
        float fixedHeightRatio = (72f + 48f + 72f + 86f + 120f) / EXPORT_WIDTH;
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
