package me.koda.utils

import me.koda.data.RGBColor

object ColorUtils {

    private const val WAVE_OFFSET = 1.0
    private const val RGB_MAX_VALUE = 255.0
    private const val RGB_SCALE = RGB_MAX_VALUE / 2.0

    private const val GREEN_PHASE_SHIFT = 2.0 * Math.PI / 3.0
    private const val BLUE_PHASE_SHIFT = 4.0 * Math.PI / 3.0

    fun rainbowSine(time: Double, brightness:Double): RGBColor {
        val red = ((Math.sin(time) + WAVE_OFFSET) * RGB_SCALE * brightness).toInt()
        val green = ((Math.sin(time + GREEN_PHASE_SHIFT) + WAVE_OFFSET) * RGB_SCALE * brightness).toInt()
        val blue = ((Math.sin(time + BLUE_PHASE_SHIFT) + WAVE_OFFSET) * RGB_SCALE * brightness).toInt()

        return RGBColor(red, green, blue)
    }

    fun rainbowSine(time: Double): RGBColor {
        return rainbowSine(time, 1.0)
    }

}