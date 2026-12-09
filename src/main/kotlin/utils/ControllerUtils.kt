package me.koda.utils

import me.koda.constants.ColorPresets
import me.koda.data.RGBColor
import org.lwjgl.sdl.SDLGamepad

object ControllerUtils {

    fun setLEDColor(gamepad:Long,color: RGBColor): Boolean {
        val changedLEDColor = SDLGamepad.SDL_SetGamepadLED(
            gamepad,
            color.red.toByte(),
            color.green.toByte(),
            color.blue.toByte()
        )
        return changedLEDColor
    }

    fun setLEDColor(gamepad:Long, color: ColorPresets): Boolean {
        return setLEDColor(gamepad, color.getRGBColor())
    }


}