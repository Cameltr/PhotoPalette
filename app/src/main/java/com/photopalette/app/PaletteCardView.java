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
    private String locationDate = "";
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

    void setTexts(String title, String locationDate, String signature) {
        this.title = emptyToDefault(title, "PHOTO PALETTE");
        this.locationDate = trim(locationDate);
        this.signature = trim(signature);
        invalidate();
    }

    Bitmap renderToBitmap() {
        Bitmap bitmap = Bitmap.createBitmap(EXPORT_WIDTH, EXPORT_HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawCard(canvas, EXPORT_WIDTH, EXPORT_HEIGHT);
        return bitmap;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int availableWidth = MeasureSpec.getSize(widthMeasureSpec);
        int width = availableWidth > 0 ? availableWidth : dp(320);
        int height = Math.round(width * 1.25f);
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
        float imageHeight = 820f * scale;
        destinationRect.set(margin, imageTop, width - margin, imageTop + imageHeight);

        if (photo != null && !photo.isRecycled()) {
            computeCenterCrop(photo, destinationRect, sourceRect);
            canvas.drawBitmap(photo, sourceRect, destinationRect, imagePaint);
        } else {
            Paint placeholder = new Paint(Paint.ANTI_ALIAS_FLAG);
            placeholder.setColor(Color.rgb(238, 238, 238));
            canvas.drawRect(destinationRect, placeholder);
        }

        float paletteTop = 940f * scale;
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
        float titleY = 1098f * scale;
        String safeTitle = ellipsize(title, titlePaint, textWidth);
        canvas.drawText(safeTitle, margin, titleY, titlePaint);

        if (!locationDate.isEmpty()) {
            String safeLocationDate = ellipsize(locationDate, bodyPaint, textWidth);
            canvas.drawText(safeLocationDate, margin, titleY + 48f * scale, bodyPaint);
        }

        if (!signature.isEmpty()) {
            String safeSignature = ellipsize(signature, signaturePaint, textWidth * 0.62f);
            float signatureWidth = signaturePaint.measureText(safeSignature);
            canvas.drawText(safeSignature, width - margin - signatureWidth, height - 74f * scale, signaturePaint);
        }
    }

    private static void computeCenterCrop(Bitmap bitmap, RectF destination, Rect outSource) {
        int bitmapWidth = bitmap.getWidth();
        int bitmapHeight = bitmap.getHeight();
        float sourceRatio = bitmapWidth / (float) bitmapHeight;
        float destinationRatio = destination.width() / destination.height();

        if (sourceRatio > destinationRatio) {
            int cropWidth = Math.round(bitmapHeight * destinationRatio);
            int left = (bitmapWidth - cropWidth) / 2;
            outSource.set(left, 0, left + cropWidth, bitmapHeight);
        } else {
            int cropHeight = Math.round(bitmapWidth / destinationRatio);
            int top = (bitmapHeight - cropHeight) / 2;
            outSource.set(0, top, bitmapWidth, top + cropHeight);
        }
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
