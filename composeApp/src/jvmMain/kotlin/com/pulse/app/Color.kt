// composeApp/src/jvmMain/kotlin/com/pulse.app/Color.kt
package com.pulse.app

import androidx.compose.ui.graphics.Color

// --- Pulse Specific Color Codes (Flexibility starts here) ---

// This is your deep red primary color
val PulseRedHex = Color(0xFFDE004E)

// A generic dark palette modeled strictly after your image
val DarkGreyBackHex = Color(0xFF121212) // Background in image
val DarkGreySurfHex = Color(0xFF1E1E1E) // Cards/Items in image
val DarkGreySurfElevatedHex = Color(0xFF242424) // Brighter cards
val DarkGreySurfGlassHex = Color(0x66222222) // Translucent/Blur background color

val WhiteHex = Color(0xFFFFFFFF) // High-emphasis text
val LightGreyTextHex = Color(0xFFA0A0A0) // Medium-emphasis text/labels