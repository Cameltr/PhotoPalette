package com.photopalette.app;

final class PhotoMetadata {
    final String place;
    final String date;
    final String camera;

    PhotoMetadata(String place, String date, String camera) {
        this.place = safe(place);
        this.date = safe(date);
        this.camera = safe(camera);
    }

    String displayText() {
        StringBuilder builder = new StringBuilder();
        append(builder, place);
        append(builder, date);
        append(builder, camera);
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
