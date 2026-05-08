// composeApp/src/jvmMain/kotlin/com/pulse/app/App.kt
package com.pulse.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

import com.pulse.app.dnd.DndMenuScreen
import com.pulse.app.dnd.DndCharacterSheet

enum class Screen { SPLASH, MAIN_MENU, DND_TRACKER, DND_SHEET, CYBERPUNK_TRACKER, SETTINGS }

private val LocalDarkGlassHex = Color(0x66222222)

data class GameSystem(val title: String, val subtitle: String, val targetScreen: Screen, val accentColor: Color)

@Composable
fun WindowScope.App(onClose: () -> Unit, onMinimize: () -> Unit, onMaximize: () -> Unit) {
    var currentScreen by remember { mutableStateOf(Screen.SPLASH) }

    // Uses the Character's hidden UUID now, so names can be edited freely!
    var activeCharacterId by remember { mutableStateOf<String?>(null) }

    PulseTheme {
        val topGlowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)

        Surface(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp)), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxWidth().height(250.dp).align(Alignment.TopCenter)) {
                    drawRect(brush = Brush.verticalGradient(colors = listOf(topGlowColor, Color.Transparent)))
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    CustomTitleBar(onClose = onClose, onMinimize = onMinimize, onMaximize = onMaximize, onNavigate = { screen -> currentScreen = screen })

                    Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                        Crossfade(targetState = currentScreen, animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)) { screen ->
                            when (screen) {
                                Screen.SPLASH -> SplashScreen(onLoadingComplete = { currentScreen = Screen.MAIN_MENU })
                                Screen.MAIN_MENU -> MainMenuScreen(onNavigate = { newScreen -> currentScreen = newScreen })

                                Screen.DND_TRACKER -> DndMenuScreen(
                                    onNavigateBack = { currentScreen = Screen.MAIN_MENU },
                                    onCreateNew = {
                                        activeCharacterId = null
                                        currentScreen = Screen.DND_SHEET
                                    },
                                    onOpenCharacter = { id ->
                                        activeCharacterId = id
                                        currentScreen = Screen.DND_SHEET
                                    }
                                )

                                Screen.DND_SHEET -> DndCharacterSheet(
                                    characterId = activeCharacterId,
                                    onExit = { currentScreen = Screen.DND_TRACKER }
                                )

                                Screen.CYBERPUNK_TRACKER -> TextScreenMock("Cyberpunk TCG Area")
                                Screen.SETTINGS -> TextScreenMock("Global Settings")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WindowScope.CustomTitleBar(onClose: () -> Unit, onMinimize: () -> Unit, onMaximize: () -> Unit, onNavigate: (Screen) -> Unit) {
    WindowDraggableArea {
        Row(modifier = Modifier.fillMaxWidth().height(48.dp).background(Brush.verticalGradient(colors = listOf(Color.White.copy(alpha = 0.04f), Color.Transparent))).drawBehind { drawLine(color = Color.White.copy(alpha = 0.08f), start = Offset(0f, size.height), end = Offset(size.width, size.height), strokeWidth = 1.dp.toPx()) }.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painter = painterResource("pulse_pure_small.png"), contentDescription = "Pulse App Icon", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("PULSE", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(modifier = Modifier.width(32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                GlobalNavLink("MODULES", onClick = { onNavigate(Screen.MAIN_MENU) })
                GlobalNavLink("SETTINGS", onClick = { onNavigate(Screen.SETTINGS) })
            }
            Spacer(modifier = Modifier.weight(1f))
            Box(modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).clickable { onMinimize() }, contentAlignment = Alignment.Center) { Box(modifier = Modifier.width(10.dp).height(1.5.dp).background(Color.White.copy(alpha = 0.6f))) }
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).clickable { onMaximize() }, contentAlignment = Alignment.Center) { Box(modifier = Modifier.size(10.dp).border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(2.dp))) }
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { Text("✕", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun GlobalNavLink(text: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val alpha by animateFloatAsState(if (isHovered) 1f else 0.4f, tween(200))
    Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = Color.White.copy(alpha = alpha), modifier = Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick))
}

@Composable
fun MainMenuScreen(onNavigate: (Screen) -> Unit) {
    val gameSystems = listOf(GameSystem("D&D 5e", "Characters, Stats, Abilities & Lore", Screen.DND_TRACKER, Color(0xFFDE004E)), GameSystem("Cyberpunk TCG", "Deck Management & Match Tracking", Screen.CYBERPUNK_TRACKER, Color(0xFF00E5FF)))
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(200); isVisible = true }
    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(800)) + slideInHorizontally(tween(800, easing = FastOutSlowInEasing)) { -50 }) {
            Row(modifier = Modifier.padding(start = 48.dp, top = 32.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                Spacer(modifier = Modifier.width(12.dp))
                Text("LOCAL TRACKERS // 02 DETECTED", fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 340.dp), contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 24.dp, bottom = 48.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(gameSystems) { index, system ->
                val interactionSource = remember { MutableInteractionSource() }
                val isHovered by interactionSource.collectIsHoveredAsState()
                var cardVisible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(300L + (index * 150L)); cardVisible = true }
                AnimatedVisibility(visible = cardVisible, enter = fadeIn(tween(600)) + slideInVertically(tween(600, easing = FastOutSlowInEasing)) { 50 }, modifier = Modifier.zIndex(if (isHovered) 1f else 0f)) {
                    StylizedGameCard(title = system.title, subtitle = system.subtitle, accentColor = system.accentColor, interactionSource = interactionSource, isHovered = isHovered, onClick = { onNavigate(system.targetScreen) })
                }
            }
        }
    }
}

@Composable
fun StylizedGameCard(title: String, subtitle: String, accentColor: Color, interactionSource: MutableInteractionSource, isHovered: Boolean, onClick: () -> Unit, radius: Dp = 16.dp) {
    val scale by animateFloatAsState(targetValue = if (isHovered) 1.04f else 1.0f, animationSpec = tween(400, easing = FastOutSlowInEasing))
    val borderAlpha by animateFloatAsState(targetValue = if (isHovered) 0.4f else 0.08f, animationSpec = tween(400))
    val glowAlpha by animateFloatAsState(targetValue = if (isHovered) 0.35f else 0.0f, animationSpec = tween(500))
    val shineOffset by animateFloatAsState(targetValue = if (isHovered) 2000f else -500f, animationSpec = tween(durationMillis = if (isHovered) 2000 else 400, easing = FastOutSlowInEasing))
    val glowRadiusAnim by animateFloatAsState(targetValue = if (isHovered) 120f else 60f, animationSpec = tween(500))
    val vignetteBackgroundColor = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
    Box(modifier = Modifier.fillMaxWidth().height(180.dp).scale(scale)) {
        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(radius)).clickable(interactionSource = interactionSource, indication = null, onClick = onClick)) {
            Surface(color = LocalDarkGlassHex, modifier = Modifier.fillMaxSize()) { }
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize().alpha(0.6f)) { drawRect(Brush.linearGradient(colors = listOf(accentColor.copy(alpha = 0.3f), Color.Transparent))) }
                Canvas(modifier = Modifier.fillMaxSize()) { drawRect(Brush.radialGradient(colors = listOf(Color.Transparent, vignetteBackgroundColor), radius = size.width * 0.8f, center = Offset(size.width * 0.2f, size.height * 0.5f))) }
            }
            Canvas(modifier = Modifier.fillMaxSize()) { drawRect(brush = Brush.linearGradient(colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.08f), Color.Transparent), start = Offset(shineOffset, 0f), end = Offset(shineOffset + 300f, size.height))) }
            Canvas(modifier = Modifier.fillMaxSize()) { drawRoundRect(color = Color.White.copy(alpha = borderAlpha), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()), style = Stroke(width = if (isHovered) 1.5.dp.toPx() else 1.dp.toPx())) }
            Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Bottom) {
                Box(modifier = Modifier.width(24.dp).height(3.dp).clip(CircleShape).background(accentColor.copy(alpha = if (isHovered) 1f else 0.5f)))
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Canvas(modifier = Modifier.fillMaxSize().align(Alignment.BottomEnd)) { drawCircle(brush = Brush.radialGradient(colors = listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent), center = Offset(size.width, size.height), radius = glowRadiusAnim.dp.toPx()), radius = glowRadiusAnim.dp.toPx(), center = Offset(size.width, size.height)) }
        }
    }
}

@Composable
fun SplashScreen(onLoadingComplete: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition()
    val primaryColor = MaterialTheme.colorScheme.primary
    val pulseScale by infiniteTransition.animateFloat(initialValue = 0.95f, targetValue = 1.05f, animationSpec = infiniteRepeatable(animation = tween(1500, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse))
    val floatY by infiniteTransition.animateFloat(initialValue = -6f, targetValue = 6f, animationSpec = infiniteRepeatable(animation = tween(2000, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse))
    val rotationOuter by infiniteTransition.animateFloat(initialValue = 0f, targetValue = 360f, animationSpec = infiniteRepeatable(animation = tween(8000, easing = LinearEasing), repeatMode = RepeatMode.Restart))
    val rotationInner by infiniteTransition.animateFloat(initialValue = 360f, targetValue = 0f, animationSpec = infiniteRepeatable(animation = tween(12000, easing = LinearEasing), repeatMode = RepeatMode.Restart))
    val cursorAlpha by infiniteTransition.animateFloat(initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(animation = tween(500, easing = LinearEasing), repeatMode = RepeatMode.Reverse))
    var progress by remember { mutableStateOf(0f) }
    val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(durationMillis = 1500, easing = LinearOutSlowInEasing))
    LaunchedEffect(Unit) { launch { progress = 1f }; withContext(Dispatchers.IO) { DatabaseManager.init(); delay(2.5.seconds) }; onLoadingComplete() }
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().scale(pulseScale).offset(y = floatY.dp)) { GlowBackground(color = primaryColor.copy(alpha = 0.1f)) }
        Box(modifier = Modifier.align(Alignment.Center).offset(y = floatY.dp).scale(pulseScale), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(200.dp)) { rotate(rotationInner) { drawArc(color = primaryColor.copy(alpha = 0.4f), startAngle = 45f, sweepAngle = 90f, useCenter = false, style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f)))); drawArc(color = primaryColor.copy(alpha = 0.4f), startAngle = 225f, sweepAngle = 90f, useCenter = false, style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f)))) } }
            Canvas(modifier = Modifier.size(240.dp)) { rotate(rotationOuter) { drawArc(color = primaryColor.copy(alpha = 0.15f), startAngle = 0f, sweepAngle = 140f, useCenter = false, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)); drawArc(color = primaryColor.copy(alpha = 0.15f), startAngle = 180f, sweepAngle = 140f, useCenter = false, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)) } }
            Image(painter = painterResource("pulse_pure.png"), contentDescription = "Pulse Main Logo", modifier = Modifier.size(140.dp))
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(start = 32.dp, bottom = 40.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(text = "PULSE // SYSTEM INITIALIZATION", fontSize = 10.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface); Box(modifier = Modifier.padding(start = 4.dp).size(width = 8.dp, height = 12.dp).background(primaryColor.copy(alpha = cursorAlpha))) }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "v0.1.0 Alpha", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = primaryColor.copy(alpha = 0.8f))
        }
        Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.Transparent)) { Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(animatedProgress).background(Brush.horizontalGradient(colors = listOf(primaryColor.copy(alpha = 0.1f), primaryColor)))) }
    }
}

@Composable
fun TextScreenMock(title: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp)) { Column { Text(title, fontSize = 42.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground); Text("Design in progress...", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}

@Composable
fun GlowBackground(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) { drawCircle(brush = Brush.radialGradient(colors = listOf(color, Color.Transparent), center = center, radius = size.minDimension * 0.5f, tileMode = TileMode.Clamp), radius = size.minDimension * 0.5f, center = center) }
}