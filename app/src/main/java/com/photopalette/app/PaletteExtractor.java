package com.photopalette.app;

import android.graphics.Bitmap;
import android.graphics.Color;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class PaletteExtractor {
    static final int[] FALLBACK = {
            Color.rgb(17, 17, 17),
            Color.rgb(68, 68, 68),
            Color.rgb(136, 136, 136),
            Color.rgb(204, 204, 204),
            Color.rgb(245, 245, 245)
    };

    private PaletteExtractor() {
    }

    static int[] extract(Bitmap source) {
        if (source == null || source.isRecycled()) {
            return FALLBACK.clone();
        }

        int sampleWidth = 96;
        int sampleHeight = Math.max(1, Math.round(source.getHeight() * (sampleWidth / (float) source.getWidth())));
        Bitmap sampled = Bitmap.createScaledBitmap(source, sampleWidth, sampleHeight, true);
        Map<Integer, Bucket> buckets = new HashMap<>();

        for (int y = 0; y < sampled.getHeight(); y++) {
            for (int x = 0; x < sampled.getWidth(); x++) {
                int color = sampled.getPixel(x, y);
                if (Color.alpha(color) < 200) {
                    continue;
                }
                int r = Color.red(color);
                int g = Color.green(color);
                int b = Color.blue(color);
                int key = quantize(r) << 16 | quantize(g) << 8 | quantize(b);
                Bucket bucket = buckets.get(key);
                if (bucket == null) {
                    bucket = new Bucket();
                    buckets.put(key, bucket);
                }
                bucket.count++;
                bucket.r += r;
                bucket.g += g;
                bucket.b += b;
            }
        }

        if (sampled != source) {
            sampled.recycle();
        }

        List<Bucket> candidates = new ArrayList<>(buckets.values());
        candidates.sort((a, b) -> Integer.compare(b.score(), a.score()));

        List<Integer> selected = new ArrayList<>();
        for (Bucket bucket : candidates) {
            int color = bucket.color();
            if (isFarEnough(color, selected)) {
                selected.add(color);
            }
            if (selected.size() == 5) {
                break;
            }
        }

        for (Bucket bucket : candidates) {
            if (selected.size() == 5) {
                break;
            }
            selected.add(bucket.color());
        }

        if (selected.isEmpty()) {
            return FALLBACK.clone();
        }
        while (selected.size() < 5) {
            selected.add(FALLBACK[selected.size()]);
        }

        selected.sort((a, b) -> Float.compare(luminance(a), luminance(b)));
        int[] result = new int[5];
        for (int i = 0; i < 5; i++) {
            result[i] = selected.get(i);
        }
        return result;
    }

    private static int quantize(int value) {
        return value / 32;
    }

    private static boolean isFarEnough(int color, List<Integer> selected) {
        for (int existing : selected) {
            int dr = Color.red(color) - Color.red(existing);
            int dg = Color.green(color) - Color.green(existing);
            int db = Color.blue(color) - Color.blue(existing);
            if ((dr * dr + dg * dg + db * db) < 2200) {
                return false;
            }
        }
        return true;
    }

    private static float luminance(int color) {
        return Color.red(color) * 0.299f + Color.green(color) * 0.587f + Color.blue(color) * 0.114f;
    }

    private static final class Bucket {
        int count;
        long r;
        long g;
        long b;

        int color() {
            if (count == 0) {
                return Color.GRAY;
            }
            return Color.rgb((int) (r / count), (int) (g / count), (int) (b / count));
        }

        int score() {
            int color = color();
            int max = Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color)));
            int min = Math.min(Color.red(color), Math.min(Color.green(color), Color.blue(color)));
            int saturationBoost = max - min;
            return count * 10 + saturationBoost;
        }
    }
}
