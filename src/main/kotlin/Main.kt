package me.koda

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import me.koda.ui.ControllerUI
import me.koda.utils.ControllerUtils
import org.lwjgl.sdl.SDLGamepad
import org.lwjgl.sdl.SDLInit

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
fun main() {
    // init SDL Gamepad thing
    val success = SDLInit.SDL_Init(SDLInit.SDL_INIT_GAMEPAD);

    if (!success) {
        println("SDL Init failed")
        return
    }
    val gamepad = ControllerUtils.loadGamepad()

    if (gamepad == null) {
        println("No gamepad found")
    } else {
        println("Game pad found: $gamepad")
    }



    // launch compose application thing
    try {
        application {
            Window(
                onCloseRequest = ::exitApplication,
                title = "Controller Modding"
            ) {
                ControllerUI(gamepad != null, controllerName = SDLGamepad.SDL_GetGamepadName(gamepad?.toLong() ?: 0L).toString(), gamepad = gamepad)
            }
        }
    } finally {
        gamepad?.let { SDLGamepad.SDL_CloseGamepad(it) }
        SDLInit.SDL_Quit()
    }

}

