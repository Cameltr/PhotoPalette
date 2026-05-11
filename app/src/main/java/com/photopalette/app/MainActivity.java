package com.photopalette.app;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

    private LinearLayout root;
    private PaletteCardView cardView;
    private ProgressBar progressBar;
    private EditText titleInput;
    private EditText signatureInput;
    private TextView metadataView;
    private String currentMetadataText = "";
    private Bitmap currentBitmap;
    private int[] currentPalette = PaletteExtractor.FALLBACK.clone();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        root.setBackgroundColor(0xFFFFFFFF);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("PhotoPalette");
        title.setTextSize(34);
        title.setTextColor(0xFF111111);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        root.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView subtitle = new TextView(this);
        subtitle.setText("把照片生成一张色彩作品卡");
        subtitle.setTextSize(17);
        subtitle.setTextColor(0xFF555555);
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
        pickButton.setOnClickListener(v -> openImagePicker());
        root.addView(pickButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        TextView privacy = new TextView(this);
        privacy.setText("照片仅在本地处理，不会上传到服务器。");
        privacy.setTextSize(13);
        privacy.setTextColor(0xFF777777);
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
        currentMetadataText = metadata == null ? "" : metadata.displayText();

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(0xFFF5F5F5);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(28), dp(18), dp(24));
        scrollView.addView(root, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scrollView);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button backButton = new Button(this);
        backButton.setAllCaps(false);
        backButton.setText("返回");
        backButton.setOnClickListener(v -> showHome());
        topBar.addView(backButton, new LinearLayout.LayoutParams(dp(88), dp(44)));

        TextView editTitle = new TextView(this);
        editTitle.setText("编辑作品卡");
        editTitle.setTextColor(0xFF111111);
        editTitle.setTextSize(20);
        editTitle.setTypeface(null, 1);
        editTitle.setGravity(Gravity.CENTER);
        topBar.addView(editTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        SpaceView rightSpace = new SpaceView(this);
        topBar.addView(rightSpace, new LinearLayout.LayoutParams(dp(88), 1));

        cardView = new PaletteCardView(this);
        cardView.setPhoto(currentBitmap);
        cardView.setPalette(currentPalette);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(22);
        root.addView(cardView, cardParams);

        titleInput = createInput("标题", "PHOTO PALETTE");
        signatureInput = createInput("签名", "Taorong");

        root.addView(titleInput, inputParams());
        root.addView(signatureInput, inputParams());
        metadataView = new TextView(this);
        metadataView.setText(currentMetadataText.isEmpty() ? "未读取到地址、日期或相机型号，导出时将隐藏自动信息。" : "自动信息：" + currentMetadataText);
        metadataView.setTextSize(13);
        metadataView.setTextColor(0xFF666666);
        metadataView.setPadding(dp(4), dp(10), dp(4), 0);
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

        Button exportButton = new Button(this);
        exportButton.setAllCaps(false);
        exportButton.setText("导出 JPEG 到相册");
        exportButton.setTextSize(16);
        exportButton.setOnClickListener(v -> exportCard());
        LinearLayout.LayoutParams exportParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        exportParams.topMargin = dp(18);
        root.addView(exportButton, exportParams);
    }

    private EditText createInput(String label, String hint) {
        EditText input = new EditText(this);
        input.setHint(label + "：" + hint);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setPadding(dp(12), 0, dp(12), 0);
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
                currentMetadataText,
                signatureInput == null ? "" : signatureInput.getText().toString()
        );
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
                Uri uri = saveJpeg(output);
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

    private Uri saveJpeg(Bitmap bitmap) throws IOException {
        String fileName = "PhotoPalette_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PhotoPalette");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);

            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                return null;
            }
            try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                if (output == null || !bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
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
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
                return null;
            }
        }
        Intent scanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(file));
        sendBroadcast(scanIntent);
        return Uri.fromFile(file);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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
