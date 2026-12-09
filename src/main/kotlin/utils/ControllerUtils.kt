package me.koda.utils

import me.koda.constants.ColorPresets
import me.koda.data.RGBColor
import org.lwjgl.sdl.SDLGamepad
import org.lwjgl.sdl.SDLStdinc.SDL_free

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

    fun rumble(gamepad: Long, strength: Int, duration: Int) {
        SDLGamepad.SDL_RumbleGamepad(
            gamepad,
            strength.toShort(), strength.toShort(),
            duration
        )
    }

    fun loadGamepad(): Long? {
        val gamepads = SDLGamepad.SDL_GetGamepads() ?: return null

        try {
            if (!gamepads.hasRemaining()) return null

            val id = gamepads.get(gamepads.position())
            val gamepad = SDLGamepad.SDL_OpenGamepad(id)

            return gamepad.takeIf { it != 0L }
        } finally {
            SDL_free(gamepads)
        }
    }


    fun getLeftStickPosition(gamepad: Long): Pair<Float, Float> {
        val x = SDLGamepad.SDL_GetGamepadAxis(gamepad, SDLGamepad.SDL_GAMEPAD_AXIS_LEFTX)
        val y = SDLGamepad.SDL_GetGamepadAxis(gamepad, SDLGamepad.SDL_GAMEPAD_AXIS_LEFTY)
        return Pair(x / 32768f, y / 32768f)

    }

    fun getRightStickPosition(gamepad: Long): Pair<Float, Float> {
        val x = SDLGamepad.SDL_GetGamepadAxis(gamepad, SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTX)
        val y = SDLGamepad.SDL_GetGamepadAxis(gamepad, SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTY)

        return Pair(x / 32768f, y / 32768f)
    }


}