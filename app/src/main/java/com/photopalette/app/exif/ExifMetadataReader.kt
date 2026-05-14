package com.photopalette.app.exif

import android.content.Context
import android.location.Geocoder
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.photopalette.app.model.PhotoMetadata
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

internal object ExifMetadataReader {
    fun read(context: Context, uri: Uri): PhotoMetadata {
        return try {
            context.contentResolver.openInputStream(uri).use { input ->
                if (input == null) return PhotoMetadata()
                val exif = ExifInterface(input)
                PhotoMetadata(
                    place = readPlace(context, exif),
                    date = formatDate(
                        firstNonEmpty(
                            exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
                            exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
                            exif.getAttribute(ExifInterface.TAG_DATETIME),
                        ),
                    ),
                    camera = formatCamera(
                        exif.getAttribute(ExifInterface.TAG_MAKE),
                        exif.getAttribute(ExifInterface.TAG_MODEL),
                    ),
                    lens = cleanup(exif.getAttribute(ExifInterface.TAG_LENS_MODEL)),
                    focalLength = formatFocalLength(exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)),
                    aperture = formatAperture(exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)),
                    shutter = formatShutter(exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)),
                    iso = formatIso(
                        firstNonEmpty(
                            @Suppress("DEPRECATION")
                            exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS),
                            exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY),
                        ),
                    ),
                )
            }
        } catch (_: Exception) {
            PhotoMetadata()
        }
    }

    private fun readPlace(context: Context, exif: ExifInterface): String {
        val latLong = exif.latLong ?: return ""
        val geocoded = reverseGeocode(context, latLong[0], latLong[1])
        return geocoded.ifEmpty { String.format(Locale.US, "%.5f, %.5f", latLong[0], latLong[1]) }
    }

    private fun reverseGeocode(context: Context, latitude: Double, longitude: Double): String {
        if (!Geocoder.isPresent()) return ""
        return try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(latitude, longitude, 1)
            val address = addresses?.firstOrNull() ?: return ""
            firstNonEmpty(
                address.locality,
                address.subAdminArea,
                address.adminArea,
                address.countryName,
            )
        } catch (_: Exception) {
            ""
        }
    }

    private fun formatDate(value: String): String {
        if (value.isEmpty()) return ""
        val patterns = arrayOf("yyyy:MM:dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss")
        for (pattern in patterns) {
            try {
                val parsed = SimpleDateFormat(pattern, Locale.US).parse(value)
                if (parsed != null) {
                    return SimpleDateFormat("yyyy.MM.dd", Locale.US).format(parsed)
                }
            } catch (_: ParseException) {
            }
        }
        return if (value.length >= 10) value.substring(0, 10).replace(':', '.') else value
    }

    private fun formatCamera(make: String?, model: String?): String {
        val safeMake = cleanup(make)
        val safeModel = cleanup(model)
        if (safeMake.isEmpty()) return safeModel
        if (safeModel.isEmpty()) return safeMake
        if (safeModel.lowercase(Locale.US).contains(safeMake.lowercase(Locale.US))) return safeModel
        return "$safeMake $safeModel"
    }

    private fun formatFocalLength(value: Double): String {
        if (value <= 0) return ""
        return if (kotlin.math.abs(value - value.roundToInt()) < 0.05) {
            "${value.roundToInt()}mm"
        } else {
            String.format(Locale.US, "%.1fmm", value)
        }
    }

    private fun formatAperture(value: Double): String {
        if (value <= 0) return ""
        return String.format(Locale.US, "f/%.1f", value).replace(".0", "")
    }

    private fun formatShutter(value: String?): String {
        val safe = cleanup(value)
        if (safe.isEmpty()) return ""
        val seconds = safe.toDoubleOrNull()
        if (seconds != null) {
            if (seconds > 0 && seconds < 1) return "1/${(1 / seconds).roundToInt()}s"
            if (seconds >= 1) return String.format(Locale.US, "%.1fs", seconds).replace(".0", "")
        }
        return if (safe.endsWith("s")) safe else "${safe}s"
    }

    private fun formatIso(value: String): String {
        val safe = cleanup(value)
        if (safe.isEmpty()) return ""
        return if (safe.uppercase(Locale.US).startsWith("ISO")) safe else "ISO $safe"
    }

    private fun cleanup(value: String?): String = value?.trim()?.replace(Regex("\\s+"), " ").orEmpty()

    private fun firstNonEmpty(vararg values: String?): String {
        return values.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
    }
}
