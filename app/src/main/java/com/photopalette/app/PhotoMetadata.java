package com.photopalette.app;

final class PhotoMetadata {
    final String place;
    final String date;
    final String camera;
    final String lens;
    final String focalLength;
    final String aperture;
    final String shutter;
    final String iso;

    PhotoMetadata(String place, String date, String camera, String lens, String focalLength, String aperture, String shutter, String iso) {
        this.place = safe(place);
        this.date = safe(date);
        this.camera = safe(camera);
        this.lens = safe(lens);
        this.focalLength = safe(focalLength);
        this.aperture = safe(aperture);
        this.shutter = safe(shutter);
        this.iso = safe(iso);
    }

    String displayText() {
        StringBuilder builder = new StringBuilder();
        append(builder, place);
        append(builder, date);
        append(builder, camera);
        return builder.toString();
    }

    String deviceText() {
        StringBuilder builder = new StringBuilder();
        append(builder, camera);
        append(builder, lens);
        return builder.toString();
    }

    String exposureText() {
        StringBuilder builder = new StringBuilder();
        append(builder, focalLength);
        append(builder, aperture);
        append(builder, shutter);
        append(builder, iso);
        return builder.toString();
    }

    String templateInfoText(boolean showExif) {
        StringBuilder builder = new StringBuilder();
        append(builder, place);
        append(builder, date);
        if (showExif) {
            append(builder, camera);
            append(builder, exposureText());
        }
        return builder.toString();
    }

    private static void append(StringBuilder builder, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        if (builder.length() > 0) {
            builder.append(" · ");
        }
        builder.append(value.trim());
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
