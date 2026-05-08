// composeApp/src/jvmMain/kotlin/com/pulse/app/main.kt
package com.pulse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Point

fun main() = application {
    val windowState = rememberWindowState(
        position = WindowPosition.Aligned(Alignment.Center),
        width = 1100.dp,
        height = 750.dp
    )

    // Custom state to track our manual taskbar-safe maximize
    var isCustomMaximized by remember { mutableStateOf(false) }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Pulse",
        state = windowState,
        icon = painterResource("pulse_core.png"),
        undecorated = true,
        transparent = true // Keeping the slick design!
    ) {
        // We capture the raw JVM window to do precise positioning math
        val awtWindow = window

        // --- ROOT CONTAINER ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Drop the rounded corners if maximized so it sits flush against the monitor edges
                .clip(if (isCustomMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(20.dp))
                .background(Color(0xFF0D0D0D))
                .border(1.dp, Color.White.copy(alpha = 0.08f), if (isCustomMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(20.dp))
        ) {

            // --- 1. CUSTOM DRAG-TO-RESTORE BAR (Background) ---
            var dragStartMousePos by remember { mutableStateOf(Point(0, 0)) }
            var windowStartPos by remember { mutableStateOf(Point(0, 0)) }

            Box(modifier = Modifier
                .fillMaxWidth()
                .height(60.dp) // Generous hit-box for dragging
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            val mousePos = MouseInfo.getPointerInfo().location
                            if (isCustomMaximized) {
                                // Rip off screen: Un-maximize
                                isCustomMaximized = false
                                awtWindow.setSize(1100, 750)
                                // Snap the window center to the mouse so it doesn't teleport weirdly
                                awtWindow.setLocation(mousePos.x - 550, mousePos.y - 20)
                            }
                            dragStartMousePos = mousePos
                            windowStartPos = awtWindow.location
                        },
                        onDrag = { _, _ ->
                            // Update window position based on mouse movement
                            val currentMouse = MouseInfo.getPointerInfo().location
                            val dx = currentMouse.x - dragStartMousePos.x
                            val dy = currentMouse.y - dragStartMousePos.y
                            awtWindow.setLocation(windowStartPos.x + dx, windowStartPos.y + dy)
                        }
                    )
                }
            )

            // --- 2. YOUR APP UI (Foreground) ---
            App(
                onClose = ::exitApplication,
                onMinimize = { windowState.isMinimized = true },
                onMaximize = {
                    if (isCustomMaximized) {
                        // Restore Window
                        isCustomMaximized = false
                        awtWindow.setSize(1100, 750)
                        awtWindow.setLocationRelativeTo(null) // Snap back to center
                    } else {
                        // Maximize while RESPECTING THE TASKBAR
                        isCustomMaximized = true
                        val env = GraphicsEnvironment.getLocalGraphicsEnvironment()
                        val bounds = env.maximumWindowBounds // AWT magic: Screen size minus Taskbar
                        awtWindow.setBounds(bounds.x, bounds.y, bounds.width, bounds.height)
                    }
                }
            )
        }
    }
}