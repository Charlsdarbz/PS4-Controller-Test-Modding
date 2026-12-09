package me.koda.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import me.koda.utils.ColorUtils
import me.koda.utils.ControllerUtils
import me.koda.utils.EffectEngine
import me.koda.utils.LedInput
import me.koda.utils.MusicPlayer
import org.lwjgl.sdl.SDLEvents
import org.lwjgl.sdl.SDLGamepad
import org.lwjgl.sdl.SDLPower
import org.lwjgl.sdl.SDLSensor
import me.koda.data.RGBColor
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.math.sqrt
import org.lwjgl.system.MemoryStack

// music and the controller visual wrote by github-copilot, the rest of the code is written by me

// written by github-copilot: battery, motion sensor, tilt view and hot-plug helpers
private fun readSensor(handle: Long, type: Int): FloatArray? = MemoryStack.stackPush().use { stack ->
    val buf = stack.mallocFloat(3)
    if (SDLGamepad.SDL_GetGamepadSensorData(handle, type, buf)) floatArrayOf(buf.get(0), buf.get(1), buf.get(2)) else null
}

private fun readBattery(handle: Long): Pair<Int, Int> = MemoryStack.stackPush().use { stack ->
    val percent = stack.mallocInt(1)
    val state = SDLGamepad.SDL_GetGamepadPowerInfo(handle, percent)
    state to percent.get(0)
}

private fun batteryText(percent: Int, state: Int): String {
    val level = if (percent >= 0) "$percent%" else "unknown"
    return when (state) {
        SDLPower.SDL_POWERSTATE_CHARGING -> "$level (charging)"
        SDLPower.SDL_POWERSTATE_CHARGED -> "$level (charged)"
        SDLPower.SDL_POWERSTATE_ON_BATTERY -> level
        SDLPower.SDL_POWERSTATE_NO_BATTERY -> "wired"
        else -> level
    }
}

// written by github-copilot: owns the gamepad handle and reconnects when the controller is unplugged or plugged in
@Composable
fun ControllerApp() {
    var gamepad by remember { mutableStateOf(ControllerUtils.loadGamepad()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            SDLEvents.SDL_PumpEvents()
            val current = gamepad
            if (current != null && !SDLGamepad.SDL_GamepadConnected(current)) {
                gamepad = null
                delay(500)
                SDLGamepad.SDL_CloseGamepad(current)
            } else if (current == null) {
                gamepad = ControllerUtils.loadGamepad()
            }
            delay(1000)
        }
    }

    DisposableEffect(Unit) {
        onDispose { gamepad?.let { SDLGamepad.SDL_CloseGamepad(it) } }
    }

    val name = gamepad?.let { SDLGamepad.SDL_GetGamepadName(it) } ?: "None"
    ControllerUI(gamepad != null, controllerName = name, gamepad = gamepad)
}

private data class Finger(val down: Boolean, val x: Float, val y: Float)

private fun readFinger(handle: Long, index: Int): Finger = MemoryStack.stackPush().use { stack ->
    val down = stack.malloc(1)
    val x = stack.mallocFloat(1)
    val y = stack.mallocFloat(1)
    val ok = SDLGamepad.SDL_GetGamepadTouchpadFinger(handle, 0, index, down, x, y, null)
    Finger(ok && down.get(0).toInt() != 0, x.get(0), y.get(0))
}

// written by github-copilot: PS5 (DualSense) only helpers
private fun isDualSense(handle: Long) = SDLGamepad.SDL_GetGamepadType(handle) == SDLGamepad.SDL_GAMEPAD_TYPE_PS5

private val trackedButtons = linkedMapOf(
    "Cross" to SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH,
    "Circle" to SDLGamepad.SDL_GAMEPAD_BUTTON_EAST,
    "Square" to SDLGamepad.SDL_GAMEPAD_BUTTON_WEST,
    "Triangle" to SDLGamepad.SDL_GAMEPAD_BUTTON_NORTH,
    "Share" to SDLGamepad.SDL_GAMEPAD_BUTTON_BACK,
    "PS" to SDLGamepad.SDL_GAMEPAD_BUTTON_GUIDE,
    "Options" to SDLGamepad.SDL_GAMEPAD_BUTTON_START,
    "L3" to SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_STICK,
    "R3" to SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_STICK,
    "L1" to SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_SHOULDER,
    "R1" to SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER,
    "D-Up" to SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_UP,
    "D-Down" to SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN,
    "D-Left" to SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_LEFT,
    "D-Right" to SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_RIGHT,
    "Touchpad" to SDLGamepad.SDL_GAMEPAD_BUTTON_TOUCHPAD,
    // written by github-copilot: DualSense mic mute button
    "Mute" to SDLGamepad.SDL_GAMEPAD_BUTTON_MISC1,
)

@Composable
fun ControllerUI(isConnected: Boolean, controllerName: String = "Unknown Controller", gamepad: Long? = null) {
    var leftStickX by remember { mutableStateOf(0f) }
    var leftStickY by remember { mutableStateOf(0f) }
    var rightStickX by remember { mutableStateOf(0f) }
    var rightStickY by remember { mutableStateOf(0f) }
    var leftTrigger by remember { mutableStateOf(0f) }
    var rightTrigger by remember { mutableStateOf(0f) }
    var pressed by remember { mutableStateOf(emptySet<String>()) }
    var fingers by remember { mutableStateOf(emptyList<Finger>()) }
    // written by github-copilot
    val isPS5 = gamepad != null && isDualSense(gamepad)
    var adaptiveTriggers by remember { mutableStateOf(false) }
    val engine = remember(gamepad) { gamepad?.let { EffectEngine(it, MusicPlayer(), isPS5) } }
    val scope = rememberCoroutineScope()
    // written by github-copilot: battery and motion sensor state
    var batteryPercent by remember { mutableStateOf(-1) }
    var batteryState by remember { mutableStateOf(SDLPower.SDL_POWERSTATE_UNKNOWN) }
    var accel by remember { mutableStateOf(floatArrayOf(0f, 0f, 0f)) }
    var gyro by remember { mutableStateOf(floatArrayOf(0f, 0f, 0f)) }
    var hasMotion by remember { mutableStateOf(false) }
    var pressCounts by remember { mutableStateOf(emptyMap<String, Int>()) }
    var trails by remember { mutableStateOf(listOf<List<Offset>>(emptyList(), emptyList())) }

    LaunchedEffect(gamepad) {
        val handle = gamepad ?: return@LaunchedEffect
        val eng = engine ?: return@LaunchedEffect
        val music = eng.music
        var muteWasDown = false
        var prevPressed = emptySet<String>()
        var lastBatteryCheck = 0L
        hasMotion = SDLGamepad.SDL_GamepadHasSensor(handle, SDLSensor.SDL_SENSOR_ACCEL) &&
            SDLGamepad.SDL_GamepadHasSensor(handle, SDLSensor.SDL_SENSOR_GYRO)
        if (hasMotion) {
            SDLGamepad.SDL_SetGamepadSensorEnabled(handle, SDLSensor.SDL_SENSOR_ACCEL, true)
            SDLGamepad.SDL_SetGamepadSensorEnabled(handle, SDLSensor.SDL_SENSOR_GYRO, true)
        }
        try {
        while (isActive) {
            SDLEvents.SDL_PumpEvents()

            if (hasMotion) {
                // written by github-copilot: low-pass filter removes accelerometer noise
                readSensor(handle, SDLSensor.SDL_SENSOR_ACCEL)?.let { raw ->
                    accel = FloatArray(3) { accel[it] + (raw[it] - accel[it]) * 0.12f }
                }
                gyro = readSensor(handle, SDLSensor.SDL_SENSOR_GYRO) ?: gyro
            }
            val now = System.currentTimeMillis()
            if (now - lastBatteryCheck > 2000) {
                lastBatteryCheck = now
                val power = readBattery(handle)
                batteryState = power.first
                batteryPercent = power.second
            }
            val gyroMag = sqrt(gyro[0] * gyro[0] + gyro[1] * gyro[1] + gyro[2] * gyro[2])
            val lowBattery = batteryPercent in 0..15 && batteryState == SDLPower.SDL_POWERSTATE_ON_BATTERY

            val leftPosition = ControllerUtils.getLeftStickPosition(handle)
            val rightPosition = ControllerUtils.getRightStickPosition(handle)

            leftStickX = leftPosition.first
            leftStickY = leftPosition.second
            rightStickX = rightPosition.first
            rightStickY = rightPosition.second
            leftTrigger = (SDLGamepad.SDL_GetGamepadAxis(handle, SDLGamepad.SDL_GAMEPAD_AXIS_LEFT_TRIGGER) / 32767f).coerceIn(0f, 1f)
            rightTrigger = (SDLGamepad.SDL_GetGamepadAxis(handle, SDLGamepad.SDL_GAMEPAD_AXIS_RIGHT_TRIGGER) / 32767f).coerceIn(0f, 1f)
            pressed = trackedButtons.filterValues { SDLGamepad.SDL_GetGamepadButton(handle, it) }.keys

            fingers = if (SDLGamepad.SDL_GetNumGamepadTouchpads(handle) > 0) (0..1).map { readFinger(handle, it) } else emptyList()

            // written by github-copilot: Mute button toggles adaptive trigger resistance on PS5
            val muteDown = "Mute" in pressed
            if (isPS5 && muteDown && !muteWasDown) {
                adaptiveTriggers = !adaptiveTriggers
                eng.setAdaptiveTriggers(if (adaptiveTriggers) "Resistance" else "Triggers Off")
            }
            muteWasDown = muteDown

            // written by github-copilot: press counter and touchpad trails
            (pressed - prevPressed).forEach { pressCounts = pressCounts + (it to (pressCounts[it] ?: 0) + 1) }
            prevPressed = pressed
            trails = List(2) { i ->
                val f = fingers.getOrNull(i)
                if (f != null && f.down) (trails[i] + Offset(f.x, f.y)).takeLast(40) else emptyList()
            }

            music.update(pressed, fingers.map { it.down to it.x }, leftStickX, rightTrigger)

            val color = if (lowBattery) {
                // written by github-copilot: pulse red when the battery is low
                RGBColor((((sin(now / 250.0) + 1) / 2) * 255).toInt(), 0, 0)
            } else {
                eng.currentColor(LedInput(now / 1000.0, leftStickX, leftStickY, leftTrigger, rightTrigger, accel, gyroMag, fingers.firstOrNull { it.down }?.x ?: -1f))
            }
            eng.updateHaptics(leftTrigger, rightTrigger, gyroMag)
            ControllerUtils.setLEDColor(handle, color)
            delay(10)
        }
        } finally {
            eng.close()
        }
    }

    MaterialTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
        Row {
            Column {
                Text("Controller Modding", style = MaterialTheme.typography.h6)
                Text("Controller is ${if (isConnected) "connected" else "not connected"}", style = MaterialTheme.typography.body1)
                Text("Controller Name: $controllerName", style = MaterialTheme.typography.body1)
                // written by github-copilot
                Text("Battery: ${batteryText(batteryPercent, batteryState)}")
                Text("Presses: ${pressCounts.values.sum()}" + (pressCounts.maxByOrNull { it.value }?.let { "  (most: ${it.key} x${it.value})" } ?: ""))
                if (hasMotion) {
                    Text("Gyro: %.2f, %.2f, %.2f rad/s".format(gyro[0], gyro[1], gyro[2]))
                    Text("Accel: %.2f, %.2f, %.2f m/s²".format(accel[0], accel[1], accel[2]))
                }
                Spacer(Modifier.height(12.dp))
                Text("Left Stick: %.2f, %.2f".format(leftStickX, leftStickY))
                Text("Right Stick: %.2f, %.2f".format(rightStickX, rightStickY))
                Text("L2: %.2f  R2: %.2f".format(leftTrigger, rightTrigger))
                fingers.forEachIndexed { i, f ->
                    Text("Finger ${i + 1}: " + if (f.down) "%.2f, %.2f".format(f.x, f.y) else "-")
                }
                Spacer(Modifier.height(12.dp))
                // written by github-copilot: PS5 shows Create + Mute, PS4 shows Share only
                trackedButtons.keys.filter { isPS5 || it != "Mute" }.forEach { name ->
                    val label = if (isPS5 && name == "Share") "Create" else name
                    Text("$label: ${if (name in pressed) "PRESSED" else "-"}")
                }
                if (isPS5) Text("Adaptive triggers (Mute to toggle): ${if (adaptiveTriggers) "ON" else "OFF"}")
            }
            Spacer(Modifier.width(24.dp))
            // written by github-copilot: the whole controller drawing rotates with the real controller
            val roll = if (hasMotion) Math.toDegrees(atan2(accel[0].toDouble(), accel[2].toDouble())).toFloat() else 0f
            val pitch = if (hasMotion) Math.toDegrees(atan2(accel[1].toDouble(), accel[2].toDouble())).toFloat() else 0f
            ControllerVisual(pressed, fingers, leftStickX, leftStickY, rightStickX, rightStickY, leftTrigger, rightTrigger, roll, pitch, trails)
        }
        if (engine != null) {
            Spacer(Modifier.height(16.dp))
            EffectsPanel(engine, scope)
        }
        }
    }
}

@Composable
private fun ControllerVisual(
    pressed: Set<String>,
    fingers: List<Finger>,
    lx: Float, ly: Float, rx: Float, ry: Float,
    lt: Float, rt: Float,
    roll: Float = 0f, pitch: Float = 0f,
    trails: List<List<Offset>> = emptyList(),
) {
    val off = Color(0xFF9E9E9E)
    val on = Color(0xFF29B6F6)
    val body = Color(0xFF263238)

    Canvas(modifier = Modifier.size(520.dp, 340.dp).graphicsLayer {
        rotationZ = -roll
        rotationX = pitch
        cameraDistance = 24f * density
    }) {
        fun DrawScope.btn(name: String, c: Offset, r: Float = 16.dp.toPx()) {
            drawCircle(if (name in pressed) on else off, r, c)
            drawCircle(Color.Black, r, c, style = Stroke(2f))
        }

        fun DrawScope.rect(name: String, topLeft: Offset, size: Size) {
            drawRect(if (name in pressed) on else off, topLeft, size)
            drawRect(Color.Black, topLeft, size, style = Stroke(2f))
        }

        fun DrawScope.stick(center: Offset, x: Float, y: Float, click: String) {
            val radius = 38.dp.toPx()
            drawCircle(Color.DarkGray, radius, center)
            drawCircle(Color.Black, radius, center, style = Stroke(2f))
            val knob = Offset(center.x + x * radius * 0.6f, center.y + y * radius * 0.6f)
            drawLine(Color.White, center, knob, 3f)
            drawCircle(if (click in pressed) on else Color.LightGray, 16.dp.toPx(), knob)
        }

        val w = size.width
        val h = size.height

        drawRoundRect(
            body, Offset(40.dp.toPx(), 70.dp.toPx()), Size(w - 80.dp.toPx(), h - 110.dp.toPx()),
            CornerRadius(60.dp.toPx())
        )

        rect("L1", Offset(50.dp.toPx(), 40.dp.toPx()), Size(90.dp.toPx(), 16.dp.toPx()))
        rect("R1", Offset(w - 140.dp.toPx(), 40.dp.toPx()), Size(90.dp.toPx(), 16.dp.toPx()))
        val triggerH = 28.dp.toPx()
        val triggerW = 40.dp.toPx()
        val ltX = 60.dp.toPx()
        val rtX = w - 100.dp.toPx()
        drawRect(off, Offset(ltX, 4.dp.toPx()), Size(triggerW, triggerH))
        drawRect(on, Offset(ltX, 4.dp.toPx() + triggerH * (1 - lt)), Size(triggerW, triggerH * lt))
        drawRect(off, Offset(rtX, 4.dp.toPx()), Size(triggerW, triggerH))
        drawRect(on, Offset(rtX, 4.dp.toPx() + triggerH * (1 - rt)), Size(triggerW, triggerH * rt))

        rect("Touchpad", Offset(w / 2 - 60.dp.toPx(), 80.dp.toPx()), Size(120.dp.toPx(), 60.dp.toPx()))
        val padTL = Offset(w / 2 - 60.dp.toPx(), 80.dp.toPx())
        val padSize = Size(120.dp.toPx(), 60.dp.toPx())
        trails.forEachIndexed { i, trail ->
            trail.zipWithNext().forEachIndexed { n, (a, b) ->
                val alpha = (n + 1f) / trail.size
                val col = (if (i == 0) Color(0xFFFF7043) else Color(0xFF66BB6A)).copy(alpha = alpha)
                drawLine(col, Offset(padTL.x + a.x * padSize.width, padTL.y + a.y * padSize.height),
                    Offset(padTL.x + b.x * padSize.width, padTL.y + b.y * padSize.height), 4f)
            }
        }
        fingers.forEachIndexed { i, f ->
            if (f.down) {
                val c = Offset(padTL.x + f.x * padSize.width, padTL.y + f.y * padSize.height)
                drawCircle(if (i == 0) Color(0xFFFF7043) else Color(0xFF66BB6A), 8.dp.toPx(), c)
            }
        }
        btn("Share", Offset(w / 2 - 90.dp.toPx(), 95.dp.toPx()), 8.dp.toPx())
        btn("Options", Offset(w / 2 + 90.dp.toPx(), 95.dp.toPx()), 8.dp.toPx())
        btn("PS", Offset(w / 2, 220.dp.toPx()), 12.dp.toPx())

        val dc = Offset(110.dp.toPx(), 130.dp.toPx())
        val d = 28.dp.toPx()
        btn("D-Up", Offset(dc.x, dc.y - d), 12.dp.toPx())
        btn("D-Down", Offset(dc.x, dc.y + d), 12.dp.toPx())
        btn("D-Left", Offset(dc.x - d, dc.y), 12.dp.toPx())
        btn("D-Right", Offset(dc.x + d, dc.y), 12.dp.toPx())

        val fc = Offset(w - 110.dp.toPx(), 130.dp.toPx())
        btn("Triangle", Offset(fc.x, fc.y - d))
        btn("Cross", Offset(fc.x, fc.y + d))
        btn("Square", Offset(fc.x - d, fc.y))
        btn("Circle", Offset(fc.x + d, fc.y))

        stick(Offset(w / 2 - 70.dp.toPx(), 240.dp.toPx()), lx, ly, "L3")
        stick(Offset(w / 2 + 70.dp.toPx(), 240.dp.toPx()), rx, ry, "R3")
    }
}


// written by github-copilot: clickable effect buttons
@Composable
private fun EffectGroup(title: String, effects: Map<String, () -> Unit>) {
    Text(title, style = MaterialTheme.typography.subtitle1)
    effects.entries.chunked(6).forEach { row ->
        Row {
            row.forEach { (name, action) ->
                Button(
                    onClick = action,
                    contentPadding = ButtonDefaults.ContentPadding,
                    modifier = Modifier.padding(end = 6.dp, bottom = 6.dp)
                ) { Text(name) }
            }
        }
    }
}

// written by github-copilot
@Composable
private fun EffectsPanel(engine: EffectEngine, scope: CoroutineScope) {
    fun run(effects: Map<String, suspend () -> Unit>) = effects.mapValues { (_, block) -> { scope.launch { block() }; Unit } }

    EffectGroup("LED modes", engine.ledModes.mapValues { (name, _) -> { engine.ledMode = name } })
    EffectGroup("Continuous haptics", engine.hapticModes)
    EffectGroup("Rumble", run(engine.rumbleEffects))
    EffectGroup("Music", run(engine.musicEffects))
    if (engine.isPS5) EffectGroup("PS5 only", run(engine.ps5Effects))
}
