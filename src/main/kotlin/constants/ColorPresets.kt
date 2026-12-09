package me.koda.constants

import me.koda.data.RGBColor

enum class ColorPresets(rgbColor: RGBColor) {
    FULL_DARK_RED(RGBColor(158, 2, 2)),
    FULL_DARK_GREEN(RGBColor(2, 158, 2)),
    FULL_DARK_BLUE(RGBColor(2, 2, 158)),

    FULL_WHITE(RGBColor(255, 255, 255)),

    // just turns off the LED light on the controller it seems
    FULL_BLACK(RGBColor(0, 0, 0));

    val rgbColor: RGBColor = rgbColor

    fun getRGBColor(): RGBColor = rgbColor

    /* saves me from having to call getRGBColor() and
     * then converting it to a byte every time I want to change the color of the controller LED light
     */
    fun getRGBColorAsByteArray(): ByteArray
        = byteArrayOf(rgbColor.red.toByte(), rgbColor.green.toByte(), rgbColor.blue.toByte())

}