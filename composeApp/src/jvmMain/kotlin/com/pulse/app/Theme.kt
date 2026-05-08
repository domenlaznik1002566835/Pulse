// composeApp/src/jvmMain/kotlin/com/pulse.app/Theme.kt
package com.pulse.app

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// --- The Standard Pulse Dark Theme ---
private val DarkColorScheme = darkColorScheme(
    primary = PulseRedHex,                // All accent elements
    background = DarkGreyBackHex,         // The main window color
    surface = DarkGreySurfHex,            // The generic card color
    surfaceVariant = DarkGreySurfElevatedHex, // A brighter surface

    // Text colors mapped functionally
    onPrimary = Color.White,
    onBackground = WhiteHex,              // Big titles
    onSurface = WhiteHex,                  // Card titles
    onSurfaceVariant = LightGreyTextHex    // Subtitles/labels
)

@Composable
fun PulseTheme(
    // We force dark mode on for now to keep the image style
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}