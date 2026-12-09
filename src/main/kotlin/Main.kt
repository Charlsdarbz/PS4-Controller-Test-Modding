package me.koda

import me.koda.constants.ColorPresets
import me.koda.data.RGBColor
import me.koda.utils.ColorUtils
import org.lwjgl.sdl.SDL
import org.lwjgl.sdl.SDLEvents
import org.lwjgl.sdl.SDLGamepad
import org.lwjgl.sdl.SDLInit

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
fun main() {
    // init SDL Gamepad thing
    val success = SDLInit.SDL_Init(SDLInit.SDL_INIT_GAMEPAD);
    println("SDL Init: $success")


    // get all gamepads connected to the system
    val gamepads = SDLGamepad.SDL_GetGamepads()
    println("Gamepads" + gamepads)

    if (gamepads != null && gamepads.hasRemaining()) {
        val id = gamepads.get()
        // connect and identify gamepad
        val gamepad = SDLGamepad.SDL_OpenGamepad(id)

        println("Gamepad ID: $id")
        println("Gamepad: $gamepad")
        println("Controller name: ${SDLGamepad.SDL_GetGamepadName(gamepad)}")

        while (true) {
            SDLEvents.SDL_PumpEvents()
            val rainbow = ColorUtils.rainbowSine(System.currentTimeMillis() / 1000.0)



            val changedLEDColor = SDLGamepad.SDL_SetGamepadLED(
                gamepad,
                ColorPresets.FULL_DARK_BLUE.getRGBColor().red.toByte(),
                ColorPresets.FULL_DARK_BLUE.getRGBColor().green.toByte(),
                ColorPresets.FULL_DARK_BLUE.getRGBColor().blue.toByte()
            )

            Thread.sleep(10)
        }
    }



}