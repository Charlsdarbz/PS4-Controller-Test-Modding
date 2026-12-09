
package me.koda.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import me.koda.utils.ControllerUtils
import org.lwjgl.sdl.SDLEvents
import org.lwjgl.sdl.SDLGamepad

@Composable
fun ControllerUI(isConnected: Boolean, controllerName: String = "Unknown Controller", gamepad: Long? = null) {
    var leftStickX by remember { mutableStateOf(0f) }
    var leftStickY by remember { mutableStateOf(0f) }
    var rightStickX by remember { mutableStateOf(0f) }
    var rightStickY by remember { mutableStateOf(0f) }

    LaunchedEffect(gamepad) {
        val handle = gamepad ?: return@LaunchedEffect

        while (isActive) {
            SDLEvents.SDL_PumpEvents()

            val leftPosition = ControllerUtils.getLeftStickPosition(handle)
            val rightPosition = ControllerUtils.getRightStickPosition(handle)

            leftStickX = leftPosition.first
            leftStickY = leftPosition.second
            rightStickX = rightPosition.first
            rightStickY = rightPosition.second


            delay(16)
        }
    }

    MaterialTheme {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            Text("Controller Modding", style = MaterialTheme.typography.h6)
            Text("Controller is ${if (isConnected) "connected" else "not connected"}", style = MaterialTheme.typography.body1)
            Text("Controller Name: $controllerName", style = MaterialTheme.typography.body1)
            Text(" ")
            Text("Left Stick X: $leftStickX")
            Text("Left Stick Y: $leftStickY")
            Text(" ")
            Text("Right Stick X: $rightStickX")
            Text("Right Stick Y: $rightStickY")
            Text(" ")
            Text("❎ Pressed: ${SDLGamepad.SDL_GetGamepadButton(gamepad!!.toLong(), 0)}")
            Text("🔼 Pressed: ${SDLGamepad.SDL_GetGamepadButton(gamepad!!.toLong(), 3)}")
            Text("⭕ Pressed: ${SDLGamepad.SDL_GetGamepadButton(gamepad!!.toLong(), 1)}")
            Text("🟦 Pressed: ${SDLGamepad.SDL_GetGamepadButton(gamepad!!.toLong(), 2)}")


        }
    }
}
