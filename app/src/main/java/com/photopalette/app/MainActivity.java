package com.photopalette.app;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_PICK_IMAGE = 1001;
    private static final int REQUEST_WRITE_STORAGE = 1002;
    private static final String PREFS = "photo_palette_prefs";

    private LinearLayout root;
    private PaletteCardView cardView;
    private ProgressBar progressBar;
    private EditText titleInput;
    private EditText signatureInput;
    private TextView metadataView;
    private Button minimalTemplateButton;
    private Button magazineTemplateButton;
    private Button cityTemplateButton;
    private Button originalRatioButton;
    private Button ratio45Button;
    private Button ratio34Button;
    private Button ratio11Button;
    private Button ratio916Button;
    private Button displayExifButton;
    private Button displayHexButton;
    private Button exportJpegButton;
    private Button exportPngButton;
    private Button exportButton;
    private String currentMetadataText = "";
    private PhotoMetadata currentMetadata = new PhotoMetadata("", "", "", "", "", "", "", "");
    private Bitmap currentBitmap;
    private int[] currentPalette = PaletteExtractor.FALLBACK.clone();
    private String currentTemplateId = PaletteCardView.TEMPLATE_MINIMAL;
    private String currentRatioId = PaletteCardView.RATIO_ORIGINAL;
    private boolean showExif = true;
    private boolean showHex = false;
    private boolean exportPng = false;
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        currentTemplateId = preferences.getString("templateId", PaletteCardView.TEMPLATE_MINIMAL);
        currentRatioId = preferences.getString("ratioId", PaletteCardView.RATIO_ORIGINAL);
        showExif = preferences.getBoolean("showExif", true);
        showHex = preferences.getBoolean("showHex", false);
        exportPng = preferences.getBoolean("exportPng", false);
        showHome();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (currentBitmap != null && !currentBitmap.isRecycled()) {
            currentBitmap.recycle();
        }
    }

    private void showHome() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(56), dp(28), dp(32));
        root.setBackgroundColor(0xFF121210);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("PhotoPalette");
        title.setTextSize(34);
        title.setTextColor(0xFFF5F0E6);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        root.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView subtitle = new TextView(this);
        subtitle.setText("把照片生成一张色彩作品卡");
        subtitle.setTextSize(17);
        subtitle.setTextColor(0xFFBDB6A9);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(10);
        root.addView(subtitle, subtitleParams);

        SpaceView space = new SpaceView(this);
        root.addView(space, new LinearLayout.LayoutParams(1, 0, 1));

        Button pickButton = new Button(this);
        pickButton.setAllCaps(false);
        pickButton.setText("选择照片");
        pickButton.setTextSize(17);
        pickButton.setTextColor(0xFF121210);
        pickButton.setBackground(pill(0xFFF5F0E6, 0, 0, dp(26)));
        pickButton.setOnClickListener(v -> openImagePicker());
        root.addView(pickButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        TextView privacy = new TextView(this);
        privacy.setText("照片仅在本地处理，不会上传到服务器。");
        privacy.setTextSize(13);
        privacy.setTextColor(0xFF8E887D);
        privacy.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        privacyParams.topMargin = dp(18);
        root.addView(privacy, privacyParams);
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        } catch (Exception exception) {
            Toast.makeText(this, "无法打开相册，请检查系统设置。", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_IMAGE) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            Uri imageUri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) {
            }
            loadSelectedImage(imageUri);
        }
    }

    private void loadSelectedImage(Uri imageUri) {
        showEditorLoading();
        new Thread(() -> {
            try {
                Bitmap bitmap = decodeBitmap(imageUri, 2200);
                int[] palette = PaletteExtractor.extract(bitmap);
                PhotoMetadata metadata = ExifMetadataReader.read(this, imageUri);
                runOnUiThread(() -> showEditor(bitmap, palette, metadata));
            } catch (Exception exception) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "图片无法读取，请重新选择。", Toast.LENGTH_SHORT).show();
                    showHome();
                });
            }
        }).start();
    }

    private Bitmap decodeBitmap(Uri imageUri, int targetSize) throws IOException {
        ContentResolver resolver = getContentResolver();
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = resolver.openInputStream(imageUri)) {
            BitmapFactory.decodeStream(input, null, bounds);
        }

        int maxSize = Math.max(bounds.outWidth, bounds.outHeight);
        int sampleSize = 1;
        while (maxSize / sampleSize > targetSize) {
            sampleSize *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try (InputStream input = resolver.openInputStream(imageUri)) {
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null) {
                throw new IOException("Bitmap decode returned null");
            }
            return bitmap;
        }
    }

    private void showEditorLoading() {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(0xFFFFFFFF);
        progressBar = new ProgressBar(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER);
        frame.addView(progressBar, params);
        setContentView(frame);
    }

    private void showEditor(Bitmap bitmap, int[] palette, PhotoMetadata metadata) {
        if (currentBitmap != null && currentBitmap != bitmap && !currentBitmap.isRecycled()) {
            currentBitmap.recycle();
        }
        currentBitmap = bitmap;
        currentPalette = palette == null ? PaletteExtractor.FALLBACK.clone() : palette.clone();
        currentMetadata = metadata == null ? new PhotoMetadata("", "", "", "", "", "", "", "") : metadata;
        currentMetadataText = metadata == null ? "" : metadata.displayText();

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(0xFFEAE5DC);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(26), dp(18), dp(24));
        scrollView.addView(root, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scrollView);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button backButton = new Button(this);
        backButton.setAllCaps(false);
        backButton.setText("返回");
        backButton.setTextColor(0xFFEEE8DC);
        backButton.setBackground(pill(0xFF1E1E1B, 0, 0, dp(18)));
        backButton.setOnClickListener(v -> showHome());
        topBar.addView(backButton, new LinearLayout.LayoutParams(dp(88), dp(44)));

        TextView editTitle = new TextView(this);
        editTitle.setText("编辑作品卡");
        editTitle.setTextColor(0xFF111111);
        editTitle.setTextSize(20);
        editTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        editTitle.setGravity(Gravity.CENTER);
        topBar.addView(editTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        SpaceView rightSpace = new SpaceView(this);
        topBar.addView(rightSpace, new LinearLayout.LayoutParams(dp(88), 1));

        cardView = new PaletteCardView(this);
        cardView.setPhoto(currentBitmap);
        cardView.setPalette(currentPalette);
        cardView.setMetadata(currentMetadata);
        cardView.setTemplateId(currentTemplateId);
        cardView.setRatioId(currentRatioId);
        cardView.setShowExif(showExif);
        cardView.setShowHex(showHex);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(22);
        root.addView(cardView, cardParams);

        titleInput = createInput("标题", "PHOTO PALETTE");
        signatureInput = createInput("签名", "Taorong");
        signatureInput.setText(preferences.getString("signature", ""));

        root.addView(titleInput, inputParams());
        root.addView(signatureInput, inputParams());

        addTemplateControls();
        addRatioControls();
        addDisplayControls();
        addExportControls();

        metadataView = new TextView(this);
        metadataView.setText(metadataSummary());
        metadataView.setTextSize(13);
        metadataView.setTextColor(0xFF5C574F);
        metadataView.setLineSpacing(dp(2), 1.0f);
        metadataView.setPadding(dp(14), dp(12), dp(14), dp(12));
        metadataView.setBackground(pill(0xFFF3EFE7, 0xFFD8D1C5, 1, dp(12)));
        root.addView(metadataView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextWatcher watcher = new SimpleWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                updateCardTexts();
            }
        };
        titleInput.addTextChangedListener(watcher);
        signatureInput.addTextChangedListener(watcher);
        updateCardTexts();

        exportButton = new Button(this);
        exportButton.setAllCaps(false);
        updateExportButton();
        exportButton.setTextSize(16);
        exportButton.setTextColor(0xFFF5F0E6);
        exportButton.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        exportButton.setBackground(pill(0xFF151512, 0, 0, dp(18)));
        exportButton.setOnClickListener(v -> exportCard());
        LinearLayout.LayoutParams exportParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        exportParams.topMargin = dp(18);
        root.addView(exportButton, exportParams);
    }

    private void addTemplateControls() {
        addSectionTitle("模板");
        LinearLayout row = createRow();
        minimalTemplateButton = optionButton("极简", PaletteCardView.TEMPLATE_MINIMAL.equals(currentTemplateId), v -> setTemplate(PaletteCardView.TEMPLATE_MINIMAL));
        magazineTemplateButton = optionButton("杂志", PaletteCardView.TEMPLATE_MAGAZINE.equals(currentTemplateId), v -> setTemplate(PaletteCardView.TEMPLATE_MAGAZINE));
        cityTemplateButton = optionButton("城市", PaletteCardView.TEMPLATE_CITY.equals(currentTemplateId), v -> setTemplate(PaletteCardView.TEMPLATE_CITY));
        row.addView(minimalTemplateButton);
        row.addView(magazineTemplateButton);
        row.addView(cityTemplateButton);
        root.addView(row);
    }

    private void addRatioControls() {
        addSectionTitle("比例");
        LinearLayout row = createRow();
        originalRatioButton = optionButton("原图", PaletteCardView.RATIO_ORIGINAL.equals(currentRatioId), v -> setRatio(PaletteCardView.RATIO_ORIGINAL));
        ratio45Button = optionButton("4:5", PaletteCardView.RATIO_4_5.equals(currentRatioId), v -> setRatio(PaletteCardView.RATIO_4_5));
        ratio34Button = optionButton("3:4", PaletteCardView.RATIO_3_4.equals(currentRatioId), v -> setRatio(PaletteCardView.RATIO_3_4));
        ratio11Button = optionButton("1:1", PaletteCardView.RATIO_1_1.equals(currentRatioId), v -> setRatio(PaletteCardView.RATIO_1_1));
        ratio916Button = optionButton("9:16", PaletteCardView.RATIO_9_16.equals(currentRatioId), v -> setRatio(PaletteCardView.RATIO_9_16));
        row.addView(originalRatioButton);
        row.addView(ratio45Button);
        row.addView(ratio34Button);
        row.addView(ratio11Button);
        row.addView(ratio916Button);
        root.addView(row);
    }

    private void addDisplayControls() {
        addSectionTitle("显示");
        LinearLayout row = createRow();
        displayExifButton = optionButton("EXIF 参数", showExif, v -> {
            showExif = !showExif;
            preferences.edit().putBoolean("showExif", showExif).apply();
            if (cardView != null) {
                cardView.setShowExif(showExif);
            }
            refreshOptionLabels();
        });
        displayHexButton = optionButton("HEX 色值", showHex, v -> {
            showHex = !showHex;
            preferences.edit().putBoolean("showHex", showHex).apply();
            if (cardView != null) {
                cardView.setShowHex(showHex);
            }
            refreshOptionLabels();
        });
        row.addView(displayExifButton);
        row.addView(displayHexButton);
        root.addView(row);
    }

    private void addExportControls() {
        addSectionTitle("导出");
        LinearLayout row = createRow();
        exportJpegButton = optionButton("JPEG", !exportPng, v -> {
            exportPng = false;
            preferences.edit().putBoolean("exportPng", exportPng).apply();
            updateExportButton();
            refreshOptionLabels();
        });
        exportPngButton = optionButton("PNG", exportPng, v -> {
            exportPng = true;
            preferences.edit().putBoolean("exportPng", exportPng).apply();
            updateExportButton();
            refreshOptionLabels();
        });
        row.addView(exportJpegButton);
        row.addView(exportPngButton);
        root.addView(row);
    }

    private void addSectionTitle(String value) {
        TextView title = new TextView(this);
        title.setText(value);
        title.setTextColor(0xFF222222);
        title.setTextSize(15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(18);
        root.addView(title, params);
    }

    private LinearLayout createRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private Button optionButton(String text, boolean selected, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(selected ? "✓ " + text : text);
        button.setTextSize(13);
        button.setTextColor(selected ? 0xFFF4EFE6 : 0xFF2C2A26);
        button.setBackground(pill(selected ? 0xFF20201D : 0xFFF7F3EC, 0xFFD8D1C5, 1, dp(18)));
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
        params.setMargins(dp(2), dp(6), dp(2), 0);
        button.setLayoutParams(params);
        return button;
    }

    private void setTemplate(String templateId) {
        currentTemplateId = templateId;
        preferences.edit().putString("templateId", templateId).apply();
        if (cardView != null) {
            cardView.setTemplateId(templateId);
        }
        refreshOptionLabels();
    }

    private void setRatio(String ratioId) {
        currentRatioId = ratioId;
        preferences.edit().putString("ratioId", ratioId).apply();
        if (cardView != null) {
            cardView.setRatioId(ratioId);
        }
        refreshOptionLabels();
    }

    private void refreshOptionLabels() {
        setOptionText(minimalTemplateButton, "极简", PaletteCardView.TEMPLATE_MINIMAL.equals(currentTemplateId));
        setOptionText(magazineTemplateButton, "杂志", PaletteCardView.TEMPLATE_MAGAZINE.equals(currentTemplateId));
        setOptionText(cityTemplateButton, "城市", PaletteCardView.TEMPLATE_CITY.equals(currentTemplateId));
        setOptionText(originalRatioButton, "原图", PaletteCardView.RATIO_ORIGINAL.equals(currentRatioId));
        setOptionText(ratio45Button, "4:5", PaletteCardView.RATIO_4_5.equals(currentRatioId));
        setOptionText(ratio34Button, "3:4", PaletteCardView.RATIO_3_4.equals(currentRatioId));
        setOptionText(ratio11Button, "1:1", PaletteCardView.RATIO_1_1.equals(currentRatioId));
        setOptionText(ratio916Button, "9:16", PaletteCardView.RATIO_9_16.equals(currentRatioId));
        setOptionText(displayExifButton, "EXIF 参数", showExif);
        setOptionText(displayHexButton, "HEX 色值", showHex);
        setOptionText(exportJpegButton, "JPEG", !exportPng);
        setOptionText(exportPngButton, "PNG", exportPng);
    }

    private void setOptionText(Button button, String text, boolean selected) {
        if (button != null) {
            button.setText(selected ? "✓ " + text : text);
            button.setTextColor(selected ? 0xFFF4EFE6 : 0xFF2C2A26);
            button.setBackground(pill(selected ? 0xFF20201D : 0xFFF7F3EC, 0xFFD8D1C5, 1, dp(18)));
        }
    }

    private void updateExportButton() {
        if (exportButton != null) {
            exportButton.setText(exportPng ? "导出 PNG 到相册" : "导出 JPEG 到相册");
        }
    }

    private EditText createInput(String label, String hint) {
        EditText input = new EditText(this);
        input.setHint(label + "：" + hint);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(0xFF171714);
        input.setHintTextColor(0xFF8A8478);
        input.setPadding(dp(14), 0, dp(14), 0);
        input.setBackground(pill(0xFFF7F3EC, 0xFFD8D1C5, 1, dp(14)));
        return input;
    }

    private LinearLayout.LayoutParams inputParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        params.topMargin = dp(14);
        return params;
    }

    private void updateCardTexts() {
        if (cardView == null) {
            return;
        }
        cardView.setTexts(
                titleInput == null ? "" : titleInput.getText().toString(),
                signatureInput == null ? "" : signatureInput.getText().toString()
        );
        if (signatureInput != null) {
            preferences.edit().putString("signature", signatureInput.getText().toString()).apply();
        }
    }

    private void exportCard() {
        if (Build.VERSION.SDK_INT <= 28 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_WRITE_STORAGE);
            return;
        }
        saveCurrentCard();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                saveCurrentCard();
            } else {
                Toast.makeText(this, "需要保存权限才能导出图片。", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveCurrentCard() {
        if (cardView == null) {
            return;
        }
        new Thread(() -> {
            Bitmap output = null;
            try {
                output = cardView.renderToBitmap();
                Uri uri = saveImage(output);
                runOnUiThread(() -> Toast.makeText(this, uri == null ? "导出失败，请稍后重试。" : "已保存到相册。", Toast.LENGTH_SHORT).show());
            } catch (Exception exception) {
                runOnUiThread(() -> Toast.makeText(this, "导出失败，请稍后重试。", Toast.LENGTH_SHORT).show());
            } finally {
                if (output != null && !output.isRecycled()) {
                    output.recycle();
                }
            }
        }).start();
    }

    private Uri saveImage(Bitmap bitmap) throws IOException {
        String extension = exportPng ? ".png" : ".jpg";
        String mimeType = exportPng ? "image/png" : "image/jpeg";
        Bitmap.CompressFormat format = exportPng ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG;
        int quality = exportPng ? 100 : 92;
        String fileName = "PhotoPalette_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + extension;
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, mimeType);
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PhotoPalette");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);

            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                return null;
            }
            try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                if (output == null || !bitmap.compress(format, quality, output)) {
                    return null;
                }
            }
            values.clear();
            values.put(MediaStore.Images.Media.IS_PENDING, 0);
            getContentResolver().update(uri, values, null, null);
            return uri;
        }

        File directory = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "PhotoPalette");
        if (!directory.exists() && !directory.mkdirs()) {
            return null;
        }
        File file = new File(directory, fileName);
        try (OutputStream output = new FileOutputStream(file)) {
            if (!bitmap.compress(format, quality, output)) {
                return null;
            }
        }
        Intent scanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(file));
        sendBroadcast(scanIntent);
        return Uri.fromFile(file);
    }

    private String metadataSummary() {
        StringBuilder builder = new StringBuilder();
        appendLine(builder, "地点/日期/相机", currentMetadata.displayText());
        appendLine(builder, "镜头", currentMetadata.lens);
        appendLine(builder, "参数", currentMetadata.exposureText());
        return builder.length() == 0 ? "未读取到 EXIF 信息，模板会自动隐藏空字段。" : builder.toString();
    }

    private static void appendLine(StringBuilder builder, String label, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        if (builder.length() > 0) {
            builder.append('\n');
        }
        builder.append(label).append("：").append(value.trim());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable pill(int fillColor, int strokeColor, int strokeWidthDp, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(radiusPx);
        if (strokeWidthDp > 0) {
            drawable.setStroke(dp(strokeWidthDp), strokeColor);
        }
        return drawable;
    }

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }

    private static final class SpaceView extends View {
        SpaceView(Activity activity) {
            super(activity);
        }
    }
}
