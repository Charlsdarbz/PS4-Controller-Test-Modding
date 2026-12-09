package me.koda

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import me.koda.ui.ControllerApp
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
    // launch compose application thing (the UI handles hot-plugging the controller)
    try {
        application {
            Window(
                onCloseRequest = ::exitApplication,
                title = "Controller Modding"
            ) {
                ControllerApp()
            }
        }
    } finally {
        SDLInit.SDL_Quit()
    }

}

