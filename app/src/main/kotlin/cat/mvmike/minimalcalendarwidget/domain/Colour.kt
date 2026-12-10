// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

sealed class Colour {

    data class Hex(
        val value: String
    ) : Colour()

    data class Resource(
        val value: Int
    ) : Colour()
}

fun Int.toHexColour() = Colour.Hex(
    String.format(java.util.Locale.ENGLISH, "#%08X", 0xFF000000.toInt() or this)
)

private const val GOLDEN_RATIO_HUE_DEGREES = 137.508f
private const val FALLBACK_SATURATION = 0.9f
private const val FALLBACK_BRIGHTNESS = 0.9f

/**
 * Deterministic colour derived from a calendar id. Used when neither the user nor the
 * calendar provider defines a colour, so it stays stable across redraws.
 */
fun deterministicColour(calendarId: Int): Colour.Hex {
    val hue = (calendarId * GOLDEN_RATIO_HUE_DEGREES).mod(360f)
    return Colour.Hex("#FF${hsvToRgbHex(hue, FALLBACK_SATURATION, FALLBACK_BRIGHTNESS)}")
}

private fun hsvToRgbHex(
    hue: Float,
    saturation: Float,
    brightness: Float
): String {
    val hueSector = hue / 60f
    val chromaSecondComponent = hueSector - hueSector.toInt()
    val p = brightness * (1f - saturation)
    val q = brightness * (1f - saturation * chromaSecondComponent)
    val t = brightness * (1f - saturation * (1f - chromaSecondComponent))
    val (red, green, blue) = when (hueSector.toInt() % 6) {
        0 -> Triple(brightness, t, p)
        1 -> Triple(q, brightness, p)
        2 -> Triple(p, brightness, t)
        3 -> Triple(p, q, brightness)
        4 -> Triple(t, p, brightness)
        else -> Triple(brightness, p, q)
    }
    return String.format(
        java.util.Locale.ENGLISH,
        "%02X%02X%02X",
        (red * 255f).toInt(),
        (green * 255f).toInt(),
        (blue * 255f).toInt()
    )
}