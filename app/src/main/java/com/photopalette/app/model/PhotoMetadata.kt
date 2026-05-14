package com.photopalette.app.model

data class PhotoMetadata(
    val place: String = "",
    val date: String = "",
    val camera: String = "",
    val lens: String = "",
    val focalLength: String = "",
    val aperture: String = "",
    val shutter: String = "",
    val iso: String = "",
) {
    fun displayText(): String = joinNonEmpty(place, date, camera)

    fun deviceText(): String = joinNonEmpty(camera, lens)

    fun exposureText(): String = joinNonEmpty(focalLength, aperture, shutter, iso)

    fun templateInfoText(showExif: Boolean): String {
        return if (showExif) {
            joinNonEmpty(place, date, camera, exposureText())
        } else {
            joinNonEmpty(place, date)
        }
    }

    companion object {
        fun joinNonEmpty(vararg values: String): String {
            return values
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
        }
    }
}
