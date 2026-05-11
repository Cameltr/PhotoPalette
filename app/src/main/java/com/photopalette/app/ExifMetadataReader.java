package com.photopalette.app;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

final class ExifMetadataReader {
    private ExifMetadataReader() {
    }

    static PhotoMetadata read(Context context, Uri uri) {
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) {
                return empty();
            }
            ExifInterface exif = new ExifInterface(input);
            String date = formatDate(firstNonEmpty(
                    exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
                    exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
                    exif.getAttribute(ExifInterface.TAG_DATETIME)
            ));
            String camera = formatCamera(
                    exif.getAttribute(ExifInterface.TAG_MAKE),
                    exif.getAttribute(ExifInterface.TAG_MODEL)
            );
            String place = readPlace(context, exif);
            return new PhotoMetadata(place, date, camera);
        } catch (Exception ignored) {
            return empty();
        }
    }

    private static PhotoMetadata empty() {
        return new PhotoMetadata("", "", "");
    }

    private static String readPlace(Context context, ExifInterface exif) {
        double[] latLong = exif.getLatLong();
        if (latLong == null || latLong.length < 2) {
            return "";
        }

        String geocoded = reverseGeocode(context, latLong[0], latLong[1]);
        if (!geocoded.isEmpty()) {
            return geocoded;
        }
        return String.format(Locale.US, "%.5f, %.5f", latLong[0], latLong[1]);
    }

    private static String reverseGeocode(Context context, double latitude, double longitude) {
        if (!Geocoder.isPresent()) {
            return "";
        }
        try {
            Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses == null || addresses.isEmpty()) {
                return "";
            }
            Address address = addresses.get(0);
            return firstNonEmpty(
                    address.getLocality(),
                    address.getSubAdminArea(),
                    address.getAdminArea(),
                    address.getCountryName()
            );
        } catch (Exception ignored) {
            return "";
        }
    }

    private static String formatDate(String value) {
        if (value.isEmpty()) {
            return "";
        }
        String[] patterns = {"yyyy:MM:dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss"};
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat("yyyy.MM.dd", Locale.US).format(
                        new SimpleDateFormat(pattern, Locale.US).parse(value)
                );
            } catch (ParseException ignored) {
            }
        }
        return value.length() >= 10 ? value.substring(0, 10).replace(':', '.') : value;
    }

    private static String formatCamera(String make, String model) {
        String safeMake = cleanup(make);
        String safeModel = cleanup(model);
        if (safeMake.isEmpty()) {
            return safeModel;
        }
        if (safeModel.isEmpty()) {
            return safeMake;
        }
        if (safeModel.toLowerCase(Locale.US).contains(safeMake.toLowerCase(Locale.US))) {
            return safeModel;
        }
        return safeMake + " " + safeModel;
    }

    private static String cleanup(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private static String firstNonEmpty(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }
}
