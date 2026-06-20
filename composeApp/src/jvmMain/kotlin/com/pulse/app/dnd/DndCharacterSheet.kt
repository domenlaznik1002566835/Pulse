// composeApp/src/jvmMain/kotlin/com/pulse/app/dnd/DndCharacterSheet.kt
package com.pulse.app.dnd

import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.graphics.TransformOrigin
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import kotlin.math.floor
import kotlin.math.sin

private val PanelBg = Color(0x15FFFFFF)
private val PanelBorder = Color(0x22FFFFFF)
private val TextFaded = Color(0x88FFFFFF)
private val TacticalShape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp)
private val ShieldShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

enum class AnimType { NONE, SPELL, ABILITY, CONSUMABLE }
data class ActiveAnim(val type: AnimType = AnimType.NONE, val level: Int = 0)

// Find your DndCharacterSheet function and update it to look like this:
@Composable
fun DndCharacterSheet(characterId: String?, onExit: () -> Unit) {
    var activeId by remember { mutableStateOf(characterId) }
    var isCreating by remember { mutableStateOf(characterId == null) }

    // NEW: State for the tactical dice roller
    var showDiceRoller by remember { mutableStateOf(false) }

    val accentColor = Color(0xFFDE004E)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedHolographicScanlines(accentColor)
        AnimatedGridBackground(accentColor)

        if (isCreating) {
            CharacterCreationView(accentColor, onCancel = onExit) { name ->
                val newChar = DndCharacter(name = name)
                CharacterDatabase.saveCharacter(newChar)
                activeId = newChar.id
                isCreating = false
            }
        } else {
            val char = CharacterDatabase.roster.find { it.id == activeId }
            if (char != null) {
                // NEW: Pass the toggle to the dashboard
                CharacterDashboardView(char, accentColor, onExit = onExit, onOpenRoller = { showDiceRoller = true })
            }
        }

        // NEW: The Dice Roller Overlay
        AnimatedVisibility(
            visible = showDiceRoller,
            enter = fadeIn(animationSpec = tween(300)) + scaleIn(initialScale = 0.9f, animationSpec = tween(300, easing = EaseOutExpo)),
            exit = fadeOut(animationSpec = tween(200)) + scaleOut(targetScale = 0.9f, animationSpec = tween(200))
        ) {
            TacticalDiceRoller(accentColor) { showDiceRoller = false }
        }
    }
}

@Composable
fun AnimatedGridBackground(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition()
    val panOffset by infiniteTransition.animateFloat(initialValue = 0f, targetValue = 40f, animationSpec = infiniteRepeatable(animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Restart))
    Canvas(modifier = Modifier.fillMaxSize().alpha(0.04f)) {
        val gridSize = 40.dp.toPx()
        val cols = (size.width / gridSize).toInt() + 2
        val rows = (size.height / gridSize).toInt() + 2
        for (i in -1..cols) drawLine(accentColor, Offset(i * gridSize + panOffset, 0f), Offset(i * gridSize + panOffset, size.height), 1f)
        for (j in -1..rows) drawLine(accentColor, Offset(0f, j * gridSize + panOffset), Offset(size.width, j * gridSize + panOffset), 1f)
    }
}
@Composable
fun AnimatedHolographicScanlines(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition()
    val scanY by infiniteTransition.animateFloat(initialValue = -1500f, targetValue = 3500f, animationSpec = infiniteRepeatable(animation = tween(12000, delayMillis = 3000, easing = LinearEasing), repeatMode = RepeatMode.Restart))
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(0.0f to Color.Transparent, 0.2f to accentColor.copy(alpha = 0.02f), 0.5f to accentColor.copy(alpha = 0.15f), 0.8f to accentColor.copy(alpha = 0.02f), 1.0f to Color.Transparent, startY = scanY, endY = scanY + 1000f))
    }
}

@Composable
fun CharacterCreationView(accentColor: Color, onCancel: () -> Unit, onCreated: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CHARACTER GENERATOR", fontSize = 14.sp, letterSpacing = 8.sp, color = accentColor, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(64.dp))
            BasicTextField(
                value = name, onValueChange = { if (!it.contains("\n")) name = it }, singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(accentColor), modifier = Modifier.width(600.dp).onKeyEvent {
                    if (it.key == Key.Enter && it.type == KeyEventType.KeyUp) { if (name.isNotBlank()) onCreated(name); true } else false
                },
                decorationBox = { innerTextField -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) { if (name.isEmpty()) Text("SUBJECT NAME", color = Color.White.copy(alpha = 0.1f), fontSize = 48.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center); innerTextField() } }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.width(500.dp).height(2.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, accentColor, Color.Transparent))))
            Spacer(modifier = Modifier.height(64.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onCancel) { Text("CANCEL", color = TextFaded, letterSpacing = 2.sp, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Box(modifier = Modifier.background(accentColor.copy(alpha = 0.1f), TacticalShape).border(1.dp, accentColor, TacticalShape).clip(TacticalShape).clickable { if (name.isNotBlank()) onCreated(name) }.padding(horizontal = 48.dp, vertical = 16.dp), contentAlignment = Alignment.Center) { Text("GENERATE", color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp) }
            }
        }
    }
}

@Composable
fun CharacterDashboardView(char: DndCharacter, accentColor: Color, onExit: () -> Unit, onOpenRoller: () -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("STATS", "BATTLE & MAGIC", "INVENTORY", "LORE", "CAMPAIGN MAP")
    var isLoaded by remember { mutableStateOf(false) }

    // NEW: Focus requester to capture keyboard shortcuts immediately
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        isLoaded = true
        focusRequester.requestFocus() // Grab focus so shortcuts work instantly
    }

    // DYNAMIC LEVEL-SCALING ANIMATION ENGINE
    var activeAnim by remember { mutableStateOf(ActiveAnim()) }
    val animProgress = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    val triggerAnim: (AnimType, Int) -> Unit = { type, level ->
        if (char.animationsEnabled && !animProgress.isRunning) {
            coroutineScope.launch {
                activeAnim = ActiveAnim(type, level)
                animProgress.snapTo(1f)
                val duration = when {
                    type == AnimType.SPELL && level == 9 -> 1600
                    type == AnimType.SPELL && level >= 6 -> 700
                    type == AnimType.SPELL && level >= 3 -> 500
                    type == AnimType.SPELL -> 400
                    type == AnimType.ABILITY -> 600
                    type == AnimType.CONSUMABLE -> 300
                    else -> 400
                }
                animProgress.animateTo(0f, tween(duration, easing = if(level == 9) LinearEasing else EaseOutExpo))
                activeAnim = ActiveAnim()
            }
        }
    }

    val p = animProgress.value
    val t = 1f - p

    val shakeOffset = if (p > 0f) {
        val intensity = when {
            activeAnim.type == AnimType.SPELL && activeAnim.level == 9 -> if (t in 0.6f..0.8f) 20f else 0f
            activeAnim.type == AnimType.SPELL && activeAnim.level >= 6 -> 8f
            activeAnim.type == AnimType.SPELL && activeAnim.level >= 3 && activeAnim.level < 6 -> 3f
            activeAnim.type == AnimType.ABILITY -> 2f
            else -> 0f
        }
        sin(p * 100f) * intensity
    } else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = shakeOffset }
                // NEW: Tactical Keyboard Shortcuts (ALT + Arrows, or ALT + Numbers)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    // Alt on Windows, Option on Mac
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.isAltPressed) {
                        when (keyEvent.key) {
                            Key.DirectionLeft -> { selectedTab = (selectedTab - 1).coerceAtLeast(0); true }
                            Key.DirectionRight -> { selectedTab = (selectedTab + 1).coerceAtMost(tabs.size - 1); true }
                            Key.One -> { selectedTab = 0; true }
                            Key.Two -> { selectedTab = 1; true }
                            Key.Three -> { selectedTab = 2; true }
                            Key.Four -> { selectedTab = 3; true }
                            else -> false
                        }
                    } else false
                }
                .padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            AnimatedVisibility(visible = isLoaded, enter = fadeIn(tween(600)) + slideInVertically { -20 }) { MasterHeaderRow(char, accentColor, onExit, onOpenRoller) }
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PanelBorder))
            Spacer(modifier = Modifier.height(16.dp))
            AnimatedVisibility(visible = isLoaded, enter = fadeIn(tween(600, delayMillis = 200))) {
                Row(modifier = Modifier.fillMaxWidth(), Arrangement.spacedBy(32.dp)) {
                    tabs.forEachIndexed { index, title ->
                        val active = selectedTab == index
                        val interactionSource = remember { MutableInteractionSource() }
                        val isHovered by interactionSource.collectIsHoveredAsState()
                        val textAlpha by animateFloatAsState(if (active) 1f else if (isHovered) 0.8f else 0.4f, tween(300))
                        val indicatorWidth by animateFloatAsState(if (active) 1f else if (isHovered) 0.5f else 0f, tween(300, easing = FastOutSlowInEasing))

                        Column(modifier = Modifier.clickable(interactionSource = interactionSource, indication = null) { selectedTab = index }.width(IntrinsicSize.Max)) {
                            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if(active) Color.White else Color.White.copy(alpha = textAlpha), letterSpacing = 1.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(modifier = Modifier.fillMaxWidth(indicatorWidth).height(2.dp).background(if (active) accentColor else Color.White.copy(alpha=0.5f)))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            // NEW: Smooth Fade Transition between Tabs
            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                Crossfade(targetState = selectedTab, animationSpec = tween(400), label = "Tab Fade") { activeTab ->
                    when (activeTab) {
                        0 -> ClassicSheetLayout(char, accentColor, isLoaded)
                        1 -> CombatAndMagicTab(char, accentColor, triggerAnim)
                        2 -> InventoryLoreTab(char, accentColor)
                        3 -> LoreAndChronicleTab(char, accentColor, triggerAnim)
                        // ADD THIS LINE:
                        4 -> CampaignAndMapTab(char, accentColor)
                    }
                }
            }
        }

        // EPIC DYNAMIC OVERLAY DRAWING (Pure Solid Colors)
        if (p > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (activeAnim.type) {
                    AnimType.SPELL -> {
                        val lvl = activeAnim.level
                        when {
                            lvl == 9 -> {
                                // OMNI-CLEAVE FINISHER (The Level 6 style evolved)
                                val bgDark = (sin(t * Math.PI).toFloat() * 0.8f).coerceIn(0f, 1f)
                                drawRect(Color.Black.copy(alpha = bgDark))

                                // The paths for the 5 rapid Cleaves (Start Offset to End Offset)
                                val CleavePaths = listOf(
                                    // Path 1: Top-Left to Bottom-Right
                                    Offset(-100f, h*0.1f) to Offset(w+100f, h*0.7f),
                                    // Path 2: Top-Right to Bottom-Left
                                    Offset(w+100f, h*0.2f) to Offset(-100f, h*0.8f),
                                    // Path 3: Bottom-Left to Top-Right
                                    Offset(-100f, h*0.9f) to Offset(w+100f, h*0.3f),
                                    // Path 4: Bottom-Right to Top-Left
                                    Offset(w+100f, h*0.8f) to Offset(-100f, h*0.1f),
                                    // Path 5: Horizontal Mid-Slash
                                    Offset(-100f, h*0.5f) to Offset(w+100f, h*0.55f)
                                )

                                // Phase 1: Rapid Flurry (Staggered Heavy Cleaves)
                                if (t < 0.75f) {
                                    val flurryP = (t / 0.75f).coerceIn(0f, 1f)
                                    CleavePaths.forEachIndexed { i, path ->
                                        val startTrigger = i * 0.12f
                                        if (flurryP > startTrigger) {
                                            // Each slash has its own local "p" that matches the lvl 6 look
                                            val localP = 1f - ((flurryP - startTrigger) * 4f).coerceIn(0f, 1f)
                                            if (localP > 0.1f) {
                                                val primary = if (i % 2 == 0) accentColor else Color.Cyan
                                                val secondary = if (i % 2 == 0) Color.Cyan else accentColor

                                                // Primary Heavy Slash
                                                drawLine(primary.copy(alpha = localP), path.first, path.second, (40f * localP).dp.toPx(), StrokeCap.Square)
                                                // Offset Echo Slash (The Lvl 6 signature)
                                                drawLine(secondary.copy(alpha = localP), Offset(path.first.x, path.first.y + 100f), Offset(path.second.x, path.second.y + 100f), (10f * localP).dp.toPx(), StrokeCap.Square)
                                            }
                                        }
                                    }
                                }

                                // Phase 2: THE GIGA CLEAVE (The Spectacle Finisher)
                                if (t > 0.65f) {
                                    val finisherP = 1f - ((t - 0.65f) / 0.35f).coerceIn(0f, 1f)
                                    // A massive, screen-spanning X that is even thicker than the rest

                                    // Final Slash 1 (Pink)
                                    drawLine(
                                        color = accentColor.copy(alpha = finisherP),
                                        start = Offset(-200f, -200f),
                                        end = Offset(w + 200f, h + 200f),
                                        strokeWidth = (100f * finisherP).dp.toPx(),
                                        cap = StrokeCap.Square
                                    )
                                    // Final Slash 2 (Cyan)
                                    drawLine(
                                        color = Color.Cyan.copy(alpha = finisherP),
                                        start = Offset(w + 200f, -200f),
                                        end = Offset(-200f, h + 200f),
                                        strokeWidth = (60f * finisherP).dp.toPx(),
                                        cap = StrokeCap.Square
                                    )
                                }
                            }
                            lvl >= 6 -> {
                                // HEAVY CLEAVE
                                val pInv = 1f - p
                                drawLine(accentColor.copy(alpha = p), Offset(-100f, h*0.2f), Offset(w+100f, h*0.8f), (40f * p).dp.toPx())
                                if (pInv > 0.2f) {
                                    drawLine(Color.Cyan.copy(alpha = p), Offset(-100f, h*0.4f), Offset(w+100f, h*0.9f), (10f * p).dp.toPx())
                                }
                            }
                            lvl >= 3 -> {
                                // DOUBLE CROSS (Solid Colors)
                                val sizeT = w * 0.6f * t
                                drawLine(accentColor.copy(alpha = p), Offset(w/2 - sizeT/2, h/2 - sizeT/2), Offset(w/2 + sizeT/2, h/2 + sizeT/2), (10f * p).dp.toPx())
                                drawLine(Color.Cyan.copy(alpha = p), Offset(w/2 + sizeT/2, h/2 - sizeT/2), Offset(w/2 - sizeT/2, h/2 + sizeT/2), (10f * p).dp.toPx())
                            }
                            lvl in 1..2 -> {
                                // SHARP SLASH (Solid White)
                                val slashLen = w * t * 2.5f
                                drawLine(Color.White.copy(alpha = p), Offset(0f, h/2 + 100f), Offset(slashLen, h/2 + 100f - slashLen*0.2f), 6.dp.toPx())
                            }
                            else -> {
                                // CANTRIP (Solid Cyan)
                                drawCircle(Color.Cyan.copy(alpha = p * 0.7f), radius = w * 0.15f * t, center = Offset(w/2, h/2), style = Stroke(4.dp.toPx()))
                            }
                        }
                    }
                    AnimType.ABILITY -> {
                        // Ascending Energy Sweep
                        val y = h - (h * t)
                        drawLine(accentColor.copy(alpha = p), Offset(0f, y), Offset(w, y), 8.dp.toPx())
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, accentColor.copy(alpha = p * 0.2f))), topLeft = Offset(0f, y), size = Size(w, h - y))
                    }
                    AnimType.CONSUMABLE -> {
                        // Minimal Pulse
                        drawCircle(Color.White.copy(alpha = p * 0.2f), radius = w * 0.5f * t, center = Offset(w/2, h/2))
                    }
                    else -> {}
                }
            }
        }
    }
}

// --- MATH & CUSTOM VISUALS ---
@Composable
fun PerfectX(color: Color, modifier: Modifier = Modifier) { Canvas(modifier = modifier.size(10.dp)) { drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), 2.dp.toPx(), StrokeCap.Round); drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), 2.dp.toPx(), StrokeCap.Round) } }
@Composable
fun PerfectPlus(color: Color, modifier: Modifier = Modifier) { Canvas(modifier = modifier.size(12.dp)) { drawLine(color, Offset(size.width/2, 0f), Offset(size.width/2, size.height), 2.5.dp.toPx(), StrokeCap.Round); drawLine(color, Offset(0f, size.height/2), Offset(size.width, size.height/2), 2.5.dp.toPx(), StrokeCap.Round) } }
@Composable
fun PerfectMinus(color: Color, modifier: Modifier = Modifier) { Canvas(modifier = modifier.size(12.dp)) { drawLine(color, Offset(0f, size.height/2), Offset(size.width, size.height/2), 2.5.dp.toPx(), StrokeCap.Round) } }

@Composable
fun ChevronUp(color: Color, modifier: Modifier = Modifier) { Canvas(modifier = modifier.size(10.dp)) { val p = androidx.compose.ui.graphics.Path().apply { moveTo(0f, size.height); lineTo(size.width/2, 0f); lineTo(size.width, size.height) }; drawPath(p, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) } }
@Composable
fun ChevronDown(color: Color, modifier: Modifier = Modifier) { Canvas(modifier = modifier.size(10.dp)) { val p = androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(size.width/2, size.height); lineTo(size.width, 0f) }; drawPath(p, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) } }

@Composable
fun DiamondProficiencyToggle(isProficient: Boolean, activeColor: Color, onToggle: (Boolean) -> Unit) {
    val transition = updateTransition(targetState = isProficient, label = "DiamondToggle")
    val coreScale by transition.animateFloat(label = "CoreScale") { if (it) 1f else 0f }
    val coreAlpha by transition.animateFloat(label = "CoreAlpha") { if (it) 1f else 0f }
    Box(modifier = Modifier.size(18.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onToggle(!isProficient) }, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(12.dp).rotate(45f).border(1.2.dp, if (isProficient) activeColor else TextFaded.copy(alpha = 0.5f), RoundedCornerShape(1.dp)))
        if (isProficient) Box(modifier = Modifier.size(6.dp).rotate(45f).scale(coreScale).alpha(coreAlpha).background(activeColor, RoundedCornerShape(0.5.dp)))
    }
}

@Composable
fun SwapControls(onUp: () -> Unit, onDown: () -> Unit, canUp: Boolean, canDown: Boolean, accentColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
        if (canUp) {
            val srcUp = remember { MutableInteractionSource() }
            val hUp by srcUp.collectIsHoveredAsState()
            val cUp by animateColorAsState(if(hUp) accentColor else TextFaded, tween(300))
            Box(modifier = Modifier.size(16.dp).hoverable(srcUp).clickable { onUp() }, contentAlignment = Alignment.Center) { ChevronUp(cUp) }
        }
        if (canUp && canDown) Spacer(modifier = Modifier.height(4.dp))
        if (canDown) {
            val srcDn = remember { MutableInteractionSource() }
            val hDn by srcDn.collectIsHoveredAsState()
            val cDn by animateColorAsState(if(hDn) accentColor else TextFaded, tween(300))
            Box(modifier = Modifier.size(16.dp).hoverable(srcDn).clickable { onDown() }, contentAlignment = Alignment.Center) { ChevronDown(cDn) }
        }
    }
}

@Composable
fun SpellTypeIcon(type: SpellType, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(14.dp)) {
        when (type) {
            SpellType.DAMAGE -> { val path = androidx.compose.ui.graphics.Path().apply { moveTo(size.width/2, 0f); quadraticBezierTo(size.width, size.height/2, size.width/2, size.height); quadraticBezierTo(0f, size.height/2, size.width/2, 0f) }; drawPath(path, color) }
            SpellType.CONTROL -> { drawCircle(color, style = Stroke(2.dp.toPx()), radius = size.width/2); drawCircle(color, style = Stroke(1.dp.toPx()), radius = size.width/4) }
            SpellType.UTILITY -> { drawOval(color, style = Stroke(1.5.dp.toPx())); drawCircle(color, radius = size.width/4) }
            SpellType.ROLEPLAY -> { drawCircle(color, radius = size.width/3, center = Offset(size.width/3, size.height/3)); drawCircle(color, radius = size.width/4, center = Offset(size.width*0.75f, size.height*0.75f)) }
        }
    }
}

// --------------------------------------------------------------------------------------
// TAB 1: BATTLE & MAGIC
// --------------------------------------------------------------------------------------
@Composable
fun CombatAndMagicTab(char: DndCharacter, accentColor: Color, triggerAnim: (AnimType, Int) -> Unit) {
    val leftScrollState = rememberScrollState()
    val rightScrollState = rememberScrollState()

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(modifier = Modifier.weight(1f).verticalScroll(leftScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HitDiceTracker(char, accentColor, Modifier.weight(1f))
                DeathSavesTracker(char, Modifier.weight(1f), accentColor)
            }

            SectionHeader("EQUIPPED ARSENAL", Color.White)
            val equipped = char.weaponList.filter { it.isEquipped }
            if (equipped.isEmpty()) Text("No weapons currently equipped.", color = TextFaded, fontSize = 12.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            equipped.forEachIndexed { index, w -> WeaponCard(w, index, equipped.size, char, accentColor) }
            AddRowButton("+ ADD WEAPON", accentColor) { val list = char.weaponList.toMutableList(); list.add(WeaponItem(isEquipped = true, isEditing = true)); CharacterDatabase.updateCharacter(char.copy(weaponList = list)) }

            SectionHeader("QUICK CONSUMABLES", Color.White)
            char.consumablesList.forEachIndexed { index, item -> ConsumableRow(item, index, char.consumablesList.size, char, accentColor, triggerAnim) }
            AddRowButton("+ ADD CONSUMABLE", accentColor) { val list = char.consumablesList.toMutableList(); list.add(ConsumableItem(isEditing = true)); CharacterDatabase.updateCharacter(char.copy(consumablesList = list)) }

            SectionHeader("SPECIAL ABILITIES", Color.White)
            char.specialAbilitiesList.forEachIndexed { index, ability -> SpecialAbilityRow(ability, index, char.specialAbilitiesList.size, char, accentColor, triggerAnim) }
            AddRowButton("+ ADD ABILITY", accentColor) { val list = char.specialAbilitiesList.toMutableList(); list.add(SpecialAbility(isEditing = true)); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = list)) }

            SectionHeader("COMBAT NOTES & TACTICS", Color.White)
            AutoExpandingTextArea("Resistances, Immunities, Reminders", char.combatNotes ?: "", "ENTER NOTES...", Modifier.fillMaxWidth()) { CharacterDatabase.updateCharacter(char.copy(combatNotes = it)) }

            Spacer(modifier = Modifier.height(40.dp))
        }

        Column(modifier = Modifier.weight(1.3f).verticalScroll(rightScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CompactStatInput("SPELL ABILITY", char.spellAbility, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(spellAbility = it)) }
                CompactStatInput("SAVE DC", char.spellSaveDc, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(spellSaveDc = it)) }
                CompactStatInput("ATK BONUS", char.spellAtkBonus, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(spellAtkBonus = it)) }
            }
            for (level in 0..9) {
                val spellsForLevel = char.spellList.filter { it.level == level }
                SpellLevelBlock(char, level, spellsForLevel, accentColor, triggerAnim)
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun AddRowButton(text: String, accentColor: Color, onClick: () -> Unit) {
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.08f else 0.03f, tween(300))
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = bgAlpha)).hoverable(hoverSource).clickable { onClick() }.padding(12.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 10.sp, color = if(isHovered) accentColor else TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    }
}

@Composable
fun HitDiceTracker(char: DndCharacter, accentColor: Color, modifier: Modifier) {
    Column(modifier = modifier.background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)).padding(12.dp)) {
        Text("HIT DICE", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(value = char.hitDice, onValueChange = { CharacterDatabase.updateCharacter(char.copy(hitDice = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f))
            Text("USED: ", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold)
            BasicTextField(value = char.hitDiceUsed.toString(), onValueChange = { if(it.all{c->c.isDigit()}) CharacterDatabase.updateCharacter(char.copy(hitDiceUsed = it.toIntOrNull()?:0)) }, textStyle = TextStyle(color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(accentColor), modifier = Modifier.width(30.dp))
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha=0.05f)).clickable { CharacterDatabase.updateCharacter(char.copy(hitDiceUsed = char.hitDiceUsed + 1)) }, contentAlignment = Alignment.Center) { PerfectPlus(Color.White.copy(alpha=0.8f)) }
        }
    }
}

@Composable
fun DeathSavesTracker(char: DndCharacter, modifier: Modifier, accentColor: Color) {
    Column(modifier = modifier.background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)).padding(12.dp)) {
        Text("DEATH SAVES", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SUCC", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                for(i in 0..2) {
                    val filled = i < char.deathSaveSuccesses
                    Box(modifier = Modifier.size(10.dp).rotate(45f).background(if(filled) Color.White else Color.Transparent).border(1.dp, Color.White.copy(alpha=0.3f)).clickable { val v = if(filled) char.deathSaveSuccesses-1 else char.deathSaveSuccesses+1; CharacterDatabase.updateCharacter(char.copy(deathSaveSuccesses = v)) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FAIL", fontSize = 9.sp, color = accentColor, fontWeight = FontWeight.Bold)
                for(i in 0..2) {
                    val filled = i < char.deathSaveFailures
                    Box(modifier = Modifier.size(10.dp).rotate(45f).background(if(filled) accentColor else Color.Transparent).border(1.dp, accentColor.copy(alpha=0.3f)).clickable { val v = if(filled) char.deathSaveFailures-1 else char.deathSaveFailures+1; CharacterDatabase.updateCharacter(char.copy(deathSaveFailures = v)) })
                }
            }
        }
    }
}

@Composable
fun WeaponCard(weapon: WeaponItem, index: Int, total: Int, char: DndCharacter, accentColor: Color) {
    val src = remember { MutableInteractionSource() }
    val hov by src.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if(hov) 0.08f else 0.03f, tween(300))

    Row(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha=bgAlpha), TacticalShape).border(1.dp, Color.White.copy(alpha = 0.05f), TacticalShape).hoverable(src).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (weapon.isEditing) {
            SwapControls({ swapWeapons(char, weapon, -1, true) }, { swapWeapons(char, weapon, 1, true) }, index > 0, index < total - 1, accentColor)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicTextField(value = weapon.name, onValueChange = { updateWeapon(char, weapon.copy(name = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), decorationBox = { inner -> Box { if(weapon.name.isEmpty()) Text("Weapon Name...", color=TextFaded); inner() } })
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha=0.1f)))
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MiniTraitBox("ATK BONUS", weapon.atkBonus, "+0", Modifier.weight(1f), Color.White) { updateWeapon(char, weapon.copy(atkBonus = it)) }
                    MiniTraitBox("DAMAGE", weapon.damage, "1d8+0", Modifier.weight(1f), Color.White) { updateWeapon(char, weapon.copy(damage = it)) }
                    MiniTraitBox("TYPE", weapon.dmgType, "Slashing", Modifier.weight(1f), Color.White) { updateWeapon(char, weapon.copy(dmgType = it)) }
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(weapon.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("ATK: ", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold); Text(weapon.atkBonus, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("DMG: ", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold); Text(weapon.damage, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("TYPE: ", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold); Text(weapon.dmgType, color = TextFaded, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).clickable { updateWeapon(char, weapon.copy(isEditing = !weapon.isEditing)) }, contentAlignment = Alignment.Center) { Icon(if (weapon.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp)) }
        Spacer(modifier = Modifier.width(8.dp))
        val srcStow = remember { MutableInteractionSource() }
        val hStow by srcStow.collectIsHoveredAsState()
        val cStow by animateColorAsState(if(hStow) accentColor else Color.White.copy(alpha=0.05f), tween(300))
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(cStow).hoverable(srcStow).clickable { updateWeapon(char, weapon.copy(isEquipped = false, isEditing = false)) }, contentAlignment = Alignment.Center) { Text("STOW", fontSize = 8.sp, color = if(hStow) Color.White else TextFaded, fontWeight = FontWeight.Black) }
    }
}

@Composable
fun ConsumableRow(item: ConsumableItem, index: Int, total: Int, char: DndCharacter, accentColor: Color, triggerAnim: (AnimType, Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (item.isEditing) {
            SwapControls({ val l=char.consumablesList.toMutableList(); Collections.swap(l, index, index-1); CharacterDatabase.updateCharacter(char.copy(consumablesList=l)) }, { val l=char.consumablesList.toMutableList(); Collections.swap(l, index, index+1); CharacterDatabase.updateCharacter(char.copy(consumablesList=l)) }, index>0, index<total-1, accentColor)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicTextField(value = item.name, onValueChange = { val l = char.consumablesList.toMutableList(); l[index] = item.copy(name = it); CharacterDatabase.updateCharacter(char.copy(consumablesList = l)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth(), decorationBox = { inner -> Box{ if(item.name.isEmpty()) Text("Item Name", color=TextFaded); inner() } })
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha=0.1f)).padding(vertical = 4.dp))
                BasicTextField(value = item.effect, onValueChange = { val l = char.consumablesList.toMutableList(); l[index] = item.copy(effect = it); CharacterDatabase.updateCharacter(char.copy(consumablesList = l)) }, textStyle = TextStyle(color = TextFaded, fontSize = 11.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth(), decorationBox = { inner -> Box{ if(item.effect.isEmpty()) Text("Effect", color=TextFaded); inner() } })
            }
        } else {
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) { Text(item.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold); Spacer(modifier = Modifier.height(2.dp)); Text(item.effect, color = TextFaded, fontSize = 11.sp) }
        }
        Icon(if(item.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp).clickable { val l = char.consumablesList.toMutableList(); l[index] = item.copy(isEditing = !item.isEditing); CharacterDatabase.updateCharacter(char.copy(consumablesList = l)) })
        Spacer(modifier = Modifier.width(16.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).clickable {
            if (item.amount > 0) {
                val l = char.consumablesList.toMutableList(); l[index] = item.copy(amount = item.amount - 1); CharacterDatabase.updateCharacter(char.copy(consumablesList = l))
                triggerAnim(AnimType.CONSUMABLE, 0)
            }
        }, contentAlignment = Alignment.Center) { PerfectMinus(Color.White) }
        BasicTextField(value = item.amount.toString(), onValueChange = { if(it.all{c->c.isDigit()}) { val l = char.consumablesList.toMutableList(); l[index] = item.copy(amount = it.toIntOrNull()?:0); CharacterDatabase.updateCharacter(char.copy(consumablesList = l)) } }, textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(32.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).clickable { val l = char.consumablesList.toMutableList(); l[index] = item.copy(amount = item.amount + 1); CharacterDatabase.updateCharacter(char.copy(consumablesList = l)) }, contentAlignment = Alignment.Center) { PerfectPlus(Color.White) }
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { val l = char.consumablesList.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(consumablesList = l)) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
    }
}

@Composable
fun SpecialAbilityRow(item: SpecialAbility, index: Int, total: Int, char: DndCharacter, accentColor: Color, triggerAnim: (AnimType, Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if(item.isEditing) {
            SwapControls({ val l=char.specialAbilitiesList.toMutableList(); Collections.swap(l, index, index-1); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList=l)) }, { val l=char.specialAbilitiesList.toMutableList(); Collections.swap(l, index, index+1); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList=l)) }, index>0, index<total-1, accentColor)
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(value = item.name, onValueChange = { val l = char.specialAbilitiesList.toMutableList(); l[index] = item.copy(name = it); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = l)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f), decorationBox = { inner -> Box{ if(item.name.isEmpty()) Text("Ability Name", color=TextFaded); inner() } })
        } else {
            Spacer(modifier = Modifier.width(4.dp))
            Text(item.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }

        Icon(if(item.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp).clickable { val l = char.specialAbilitiesList.toMutableList(); l[index] = item.copy(isEditing = !item.isEditing); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = l)) })
        Spacer(modifier = Modifier.width(16.dp))

        if(item.isEditing) {
            Text("MAX:", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold)
            BasicTextField(value = item.maxUses, onValueChange = { if(it.all{c->c.isDigit()}) { val l = char.specialAbilitiesList.toMutableList(); l[index] = item.copy(maxUses = it); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = l)) } }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(28.dp))
            Spacer(modifier = Modifier.width(8.dp))

            // LONG REST TOGGLE
            val lrSrc = remember { MutableInteractionSource() }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(interactionSource = lrSrc, indication = null) {
                val l = char.specialAbilitiesList.toMutableList()
                l[index] = item.copy(resetsOnLongRest = !item.resetsOnLongRest)
                CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = l))
            }) {
                Box(modifier = Modifier.size(10.dp).background(if (item.resetsOnLongRest) accentColor else Color.Transparent, CircleShape).border(1.dp, accentColor, CircleShape))
                Spacer(modifier = Modifier.width(4.dp))
                Text("RST", fontSize = 8.sp, color = TextFaded, fontWeight = FontWeight.Bold)
            }
        } else {
            val max = item.maxUses.toIntOrNull() ?: 0
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until max) {
                    val isUsed = i < item.used
                    val pipScale by animateFloatAsState(if (isUsed) 0.8f else 1f, tween(300, easing = EaseOutBack))
                    val pipAlpha by animateFloatAsState(if (isUsed) 0.2f else 1f, tween(300))
                    Box(modifier = Modifier.scale(pipScale).size(14.dp).clip(CircleShape).background(if (isUsed) Color.Transparent else accentColor.copy(alpha=pipAlpha)).border(1.dp, if(isUsed) TextFaded else accentColor, CircleShape).clickable {
                        val n = if(isUsed) item.used-1 else item.used+1; val l = char.specialAbilitiesList.toMutableList(); l[index] = item.copy(used = n); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = l))
                        if (!isUsed) triggerAnim(AnimType.ABILITY, 0)
                    })
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { val l = char.specialAbilitiesList.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(specialAbilitiesList = l)) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
    }
}

@Composable
fun SpellLevelBlock(char: DndCharacter, level: Int, spells: List<SpellItem>, accentColor: Color, triggerAnim: (AnimType, Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.01f), RoundedCornerShape(12.dp)).border(1.dp, Color.White.copy(alpha = 0.03f), RoundedCornerShape(12.dp)).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (level == 0) "CANTRIPS" else "LEVEL $level SPELLS", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 2.sp)
            if (level > 0) {
                val slotData = char.spellSlotsMap[level] ?: SpellSlotData()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(value = slotData.max, onValueChange = { if(it.all { c->c.isDigit() }) { val newMap = char.spellSlotsMap.toMutableMap(); newMap[level] = slotData.copy(max = it); CharacterDatabase.updateCharacter(char.copy(spellSlotsMap = newMap)) }}, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(20.dp))
                    Text("SLOTS", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    val maxSlots = slotData.max.toIntOrNull() ?: 0

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val chunkedSlots = (0 until maxSlots).chunked(10)
                        chunkedSlots.forEach { chunk ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                chunk.forEach { i ->
                                    val isUsed = i < slotData.used
                                    val scale by animateFloatAsState(if(isUsed) 0.8f else 1f, tween(300, easing = EaseOutBack))
                                    Box(modifier = Modifier.scale(scale).size(14.dp).clip(CircleShape).background(if (isUsed) Color.Transparent else accentColor).border(1.dp, if(isUsed) TextFaded else accentColor, CircleShape).clickable {
                                        val newUsed = if (isUsed) slotData.used - 1 else slotData.used + 1; val newMap = char.spellSlotsMap.toMutableMap(); newMap[level] = slotData.copy(used = newUsed)
                                        CharacterDatabase.updateCharacter(char.copy(spellSlotsMap = newMap))
                                        if (!isUsed) triggerAnim(AnimType.SPELL, level)
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        spells.forEachIndexed { index, spell ->
            SpellDataShard(spell, index, spells.size, accentColor,
                onUpdate = { updatedSpell -> val newList = char.spellList.toMutableList(); val i = newList.indexOfFirst { it.id == spell.id }; if (i != -1) newList[i] = updatedSpell; CharacterDatabase.updateCharacter(char.copy(spellList = newList)) },
                onDelete = { val newList = char.spellList.toMutableList(); newList.removeIf { it.id == spell.id }; CharacterDatabase.updateCharacter(char.copy(spellList = newList)) },
                onSwap = { offset ->
                    val list = char.spellList.toMutableList(); val actualIndex = list.indexOfFirst { it.id == spell.id }
                    val levelIndices = list.indices.filter { list[it].level == level }; val currentLevelIndex = levelIndices.indexOf(actualIndex)
                    if (currentLevelIndex != -1 && (currentLevelIndex + offset) in levelIndices.indices) { Collections.swap(list, actualIndex, levelIndices[currentLevelIndex + offset]); CharacterDatabase.updateCharacter(char.copy(spellList = list)) }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        AddRowButton("+ ADD SPELL", accentColor) { val newList = char.spellList.toMutableList(); newList.add(SpellItem(level = level, isEditing = true)); CharacterDatabase.updateCharacter(char.copy(spellList = newList)) }
    }
}

// "THE TACTICAL SHARD" UX FOR SPELLS
@Composable
fun SpellDataShard(spell: SpellItem, index: Int, totalInLevel: Int, accentColor: Color, onUpdate: (SpellItem) -> Unit, onDelete: () -> Unit, onSwap: (Int) -> Unit) {
    val typeColor = when(spell.type) { SpellType.DAMAGE -> Color(0xFFFF4444); SpellType.CONTROL -> Color(0xFFAA00FF); SpellType.UTILITY -> Color(0xFF00C851); SpellType.ROLEPLAY -> Color(0xFFFFBB33) }

    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if(isHovered) 0.08f else 0.04f, tween(300))

    Column(modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(6.dp))
        .background(Color.White.copy(alpha = bgAlpha))
        .drawWithContent {
            drawContent()
            drawRect(color = typeColor, topLeft = Offset.Zero, size = Size(4.dp.toPx(), size.height))
        }
        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if(spell.isEditing) SwapControls({ onSwap(-1) }, { onSwap(1) }, index>0, index<totalInLevel-1, accentColor)
            if(spell.isEditing) Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(typeColor.copy(alpha = 0.2f)).border(1.dp, typeColor, CircleShape).clickable { if(spell.isEditing) { val nextType = SpellType.values()[(spell.type.ordinal + 1) % SpellType.values().size]; onUpdate(spell.copy(type = nextType)) } }, contentAlignment = Alignment.Center) { SpellTypeIcon(spell.type, typeColor, Modifier.scale(0.8f)) }
            Spacer(modifier = Modifier.width(12.dp))

            if (spell.isEditing) BasicTextField(value = spell.name, onValueChange = { onUpdate(spell.copy(name = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f), decorationBox = { inner -> Box{ if(spell.name.isEmpty()) Text("Spell Name", color=TextFaded); inner() } })
            else Text(spell.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))

            if(!spell.isEditing) Icon(Icons.Default.Info, null, tint = if(isHovered) Color.White else TextFaded, modifier = Modifier.size(20.dp).hoverable(hoverSource))
            Spacer(modifier = Modifier.width(16.dp))

            Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { onUpdate(spell.copy(isEditing = !spell.isEditing)) }, contentAlignment = Alignment.Center) { Icon(if (spell.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp)) }
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { onDelete() }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
        }
        AnimatedVisibility(visible = spell.isEditing || isHovered, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(modifier = Modifier.padding(top = 12.dp, start = 32.dp, end = 24.dp, bottom = 4.dp)) {
                Text(if(spell.isEditing) spell.type.name + " (Click Icon to Change)" else spell.type.name, fontSize = 9.sp, color = typeColor, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(6.dp))
                if(spell.isEditing) BasicTextField(value = spell.desc, onValueChange = { onUpdate(spell.copy(desc = it)) }, textStyle = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp).background(Color.White.copy(alpha=0.03f), RoundedCornerShape(4.dp)).padding(8.dp))
                else Text(spell.desc.ifEmpty { "No description provided." }, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

// --------------------------------------------------------------------------------------
// TAB 2: INVENTORY & LORE (REFINED & MINIMAL)
// --------------------------------------------------------------------------------------
@Composable
fun InventoryLoreTab(char: DndCharacter, accentColor: Color) {
    val leftScrollState = rememberScrollState()
    val rightScrollState = rememberScrollState()
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(modifier = Modifier.weight(1.3f).verticalScroll(leftScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            SectionHeader("STOWED WEAPONS", TextFaded)
            val stowed = char.weaponList.filter { !it.isEquipped }
            if (stowed.isEmpty()) Text("No weapons stowed.", color = TextFaded, fontSize = 12.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            stowed.forEachIndexed { index, w -> StowedWeaponRow(w, index, stowed.size, char, accentColor) }

            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader("BACKPACK & GEAR", Color.White)
            val categories = char.inventoryList.map { it.category }.distinct().ifEmpty { listOf("Gear") }
            categories.forEach { cat ->
                Text(cat.uppercase(), fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(8.dp))
                val catItems = char.inventoryList.filter { it.category == cat }
                catItems.forEachIndexed { index, item -> InventoryItemRow(item, index, catItems.size, char, accentColor) }
                Spacer(modifier = Modifier.height(16.dp))
            }
            AddRowButton("+ ADD INVENTORY ITEM", accentColor) { val newList = char.inventoryList.toMutableList(); newList.add(InventoryItem(isEditing = true)); CharacterDatabase.updateCharacter(char.copy(inventoryList = newList)) }
            Spacer(modifier = Modifier.height(40.dp))
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rightScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            SectionHeader("WEALTH", Color.White)
            MinimalCurrencyRow(char)
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun StowedWeaponRow(weapon: WeaponItem, index: Int, totalStowed: Int, char: DndCharacter, accentColor: Color) {
    Row(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(alpha=0.05f), RoundedCornerShape(8.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if(weapon.isEditing) SwapControls({ swapWeapons(char, weapon, -1, false) }, { swapWeapons(char, weapon, 1, false) }, index>0, index<totalStowed-1, accentColor)
        Spacer(modifier = Modifier.width(12.dp))
        if(weapon.isEditing) BasicTextField(value = weapon.name, onValueChange = { updateWeapon(char, weapon.copy(name = it)) }, textStyle = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f))
        else Text(weapon.name, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Icon(if(weapon.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp).clickable { updateWeapon(char, weapon.copy(isEditing = !weapon.isEditing)) })
        Spacer(modifier = Modifier.width(16.dp))
        val src = remember { MutableInteractionSource() }
        val hov by src.collectIsHoveredAsState()
        val cBtn by animateColorAsState(if(hov) accentColor else Color.White.copy(alpha=0.05f), tween(300))
        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(cBtn).hoverable(src).clickable { updateWeapon(char, weapon.copy(isEquipped = true, isEditing = false)) }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("EQUIP", fontSize = 9.sp, color = if(hov) Color.White else TextFaded, fontWeight = FontWeight.Black) }
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { val list = char.weaponList.toMutableList(); list.removeIf { it.id == weapon.id }; CharacterDatabase.updateCharacter(char.copy(weaponList = list)) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
    }
}

@Composable
fun InventoryItemRow(item: InventoryItem, index: Int, totalInCat: Int, char: DndCharacter, accentColor: Color) {
    Row(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha=0.05f), RoundedCornerShape(6.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if(item.isEditing) {
            SwapControls({ val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id == item.id }; val catInds = l.indices.filter { l[it].category == item.category }; val ci = catInds.indexOf(i); if(ci>0) { Collections.swap(l, i, catInds[ci-1]); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) } }, { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id == item.id }; val catInds = l.indices.filter { l[it].category == item.category }; val ci = catInds.indexOf(i); if(ci<catInds.size-1) { Collections.swap(l, i, catInds[ci+1]); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) } }, index>0, index<totalInCat-1, accentColor)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicTextField(value = item.name, onValueChange = { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id==item.id }; if(i!=-1) l[i]=item.copy(name=it); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth(), decorationBox = { inner -> Box{ if(item.name.isEmpty()) Text("Item Name", color=TextFaded); inner() } })
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha=0.1f)).padding(vertical = 4.dp))
                BasicTextField(value = item.category, onValueChange = { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id==item.id }; if(i!=-1) l[i]=item.copy(category=it); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) }, textStyle = TextStyle(color = TextFaded, fontSize = 10.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth(), decorationBox = { inner -> Box{ if(item.category.isEmpty()) Text("Category", color=TextFaded); inner() } })
            }
        } else {
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) { Text(item.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium); Spacer(modifier = Modifier.height(2.dp)); Text(item.category, color = TextFaded, fontSize = 10.sp) }
        }
        Icon(if(item.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp).clickable { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id==item.id }; if(i!=-1) l[i]=item.copy(isEditing = !item.isEditing); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) })
        Spacer(modifier = Modifier.width(16.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).clickable { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id==item.id }; val v = item.amount.toIntOrNull()?:0; if(i!=-1 && v>0) l[i]=item.copy(amount=(v-1).toString()); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) }, contentAlignment = Alignment.Center) { PerfectMinus(Color.White) }
        BasicTextField(value = item.amount, onValueChange = { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id==item.id }; if(i!=-1) l[i]=item.copy(amount=it); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(32.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).clickable { val l = char.inventoryList.toMutableList(); val i = l.indexOfFirst { it.id==item.id }; val v = item.amount.toIntOrNull()?:0; if(i!=-1) l[i]=item.copy(amount=(v+1).toString()); CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) }, contentAlignment = Alignment.Center) { PerfectPlus(Color.White) }
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { val l = char.inventoryList.toMutableList(); l.removeIf { it.id==item.id }; CharacterDatabase.updateCharacter(char.copy(inventoryList = l)) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
    }
}

fun updateWeapon(char: DndCharacter, updated: WeaponItem) {
    val list = char.weaponList.toMutableList()
    val i = list.indexOfFirst { it.id == updated.id }
    if (i != -1) list[i] = updated
    CharacterDatabase.updateCharacter(char.copy(weaponList = list))
}
fun swapWeapons(char: DndCharacter, weapon: WeaponItem, offset: Int, equippedOnly: Boolean) {
    val list = char.weaponList.toMutableList()
    val i = list.indexOfFirst { it.id == weapon.id }
    val subsetIndices = list.indices.filter { list[it].isEquipped == equippedOnly }
    val currentIndex = subsetIndices.indexOf(i)
    if (currentIndex != -1 && (currentIndex + offset) in subsetIndices.indices) { Collections.swap(list, i, subsetIndices[currentIndex + offset]); CharacterDatabase.updateCharacter(char.copy(weaponList = list)) }
}

@Composable
fun MinimalCurrencyRow(char: DndCharacter) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CompactStatInput("PP", char.pp, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(pp = it)) }
        CompactStatInput("GP", char.gp, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(gp = it)) }
        CompactStatInput("EP", char.ep, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(ep = it)) }
        CompactStatInput("SP", char.sp, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(sp = it)) }
        CompactStatInput("CP", char.cp, Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(cp = it)) }
    }
}

@Composable
fun CompactStatInput(label: String, value: String, modifier: Modifier = Modifier, inputColor: Color, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.08f else 0.03f, tween(300))
    Column(modifier = modifier.background(Color.White.copy(alpha=bgAlpha), RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(alpha=0.05f), RoundedCornerShape(8.dp)).hoverable(interactionSource).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(6.dp))
        BasicTextField(value = value, onValueChange = { if(it.all{c->c.isDigit()}) onValueChange(it) }, textStyle = TextStyle(color = inputColor, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(inputColor), modifier = Modifier.fillMaxWidth())
    }
}

// --------------------------------------------------------------------------------------
// TAB 0: CLASSIC SHEET
// --------------------------------------------------------------------------------------
@Composable
fun ClassicSheetLayout(char: DndCharacter, accentColor: Color, isLoaded: Boolean) {
    val scrollState = rememberScrollState()
    Row(modifier = Modifier.fillMaxSize().verticalScroll(scrollState), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        AnimatedVisibility(visible = isLoaded, enter = fadeIn(tween(600, delayMillis = 300)) + slideInVertically { 50 }, modifier = Modifier.width(110.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CoreStatWidget("STR", "Strength", char.str, accentColor) { CharacterDatabase.updateCharacter(char.copy(str = it)) }
                CoreStatWidget("DEX", "Dexterity", char.dex, accentColor) { CharacterDatabase.updateCharacter(char.copy(dex = it)) }
                CoreStatWidget("CON", "Constitution", char.con, accentColor) { CharacterDatabase.updateCharacter(char.copy(con = it)) }
                CoreStatWidget("INT", "Intelligence", char.int, accentColor) { CharacterDatabase.updateCharacter(char.copy(int = it)) }
                CoreStatWidget("WIS", "Wisdom", char.wis, accentColor) { CharacterDatabase.updateCharacter(char.copy(wis = it)) }
                CoreStatWidget("CHA", "Charisma", char.cha, accentColor) { CharacterDatabase.updateCharacter(char.copy(cha = it)) }
            }
        }
        AnimatedVisibility(visible = isLoaded, enter = fadeIn(tween(600, delayMillis = 400)) + slideInVertically { 50 }, modifier = Modifier.weight(1f)) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Bottom) {
                    InspirationDiamond(char.inspiration, accentColor) { CharacterDatabase.updateCharacter(char.copy(inspiration = it)) }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(PanelBorder).padding(bottom = 12.dp))
                    CompactValueText("PROFICIENCY", char.profBonus) { CharacterDatabase.updateCharacter(char.copy(profBonus = it)) }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(PanelBorder).padding(bottom = 12.dp))
                    CompactValueText("PASSIVE WIS", char.passiveWisdom) { CharacterDatabase.updateCharacter(char.copy(passiveWisdom = it)) }
                }
                Spacer(modifier = Modifier.height(32.dp))
                SectionHeader("SAVING THROWS", accentColor)
                TacticalSkillRow("Strength", char.saveStr.value, char.saveStr.isProficient, accentColor, onValueChange = { CharacterDatabase.updateCharacter(char.copy(saveStr = char.saveStr.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(saveStr = char.saveStr.copy(isProficient = it))) })
                TacticalSkillRow("Dexterity", char.saveDex.value, char.saveDex.isProficient, accentColor, onValueChange = { CharacterDatabase.updateCharacter(char.copy(saveDex = char.saveDex.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(saveDex = char.saveDex.copy(isProficient = it))) })
                TacticalSkillRow("Constitution", char.saveCon.value, char.saveCon.isProficient, accentColor, onValueChange = { CharacterDatabase.updateCharacter(char.copy(saveCon = char.saveCon.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(saveCon = char.saveCon.copy(isProficient = it))) })
                TacticalSkillRow("Intelligence", char.saveInt.value, char.saveInt.isProficient, accentColor, onValueChange = { CharacterDatabase.updateCharacter(char.copy(saveInt = char.saveInt.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(saveInt = char.saveInt.copy(isProficient = it))) })
                TacticalSkillRow("Wisdom", char.saveWis.value, char.saveWis.isProficient, accentColor, onValueChange = { CharacterDatabase.updateCharacter(char.copy(saveWis = char.saveWis.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(saveWis = char.saveWis.copy(isProficient = it))) })
                TacticalSkillRow("Charisma", char.saveCha.value, char.saveCha.isProficient, accentColor, onValueChange = { CharacterDatabase.updateCharacter(char.copy(saveCha = char.saveCha.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(saveCha = char.saveCha.copy(isProficient = it))) })
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader("SKILLS", accentColor)
                TacticalSkillRow("Acrobatics", char.acrobatics.value, char.acrobatics.isProficient, accentColor, "Dex", onValueChange = { CharacterDatabase.updateCharacter(char.copy(acrobatics = char.acrobatics.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(acrobatics = char.acrobatics.copy(isProficient = it))) })
                TacticalSkillRow("Animal Handling", char.animalHandling.value, char.animalHandling.isProficient, accentColor, "Wis", onValueChange = { CharacterDatabase.updateCharacter(char.copy(animalHandling = char.animalHandling.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(animalHandling = char.animalHandling.copy(isProficient = it))) })
                TacticalSkillRow("Arcana", char.arcana.value, char.arcana.isProficient, accentColor, "Int", onValueChange = { CharacterDatabase.updateCharacter(char.copy(arcana = char.arcana.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(arcana = char.arcana.copy(isProficient = it))) })
                TacticalSkillRow("Athletics", char.athletics.value, char.athletics.isProficient, accentColor, "Str", onValueChange = { CharacterDatabase.updateCharacter(char.copy(athletics = char.athletics.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(athletics = char.athletics.copy(isProficient = it))) })
                TacticalSkillRow("Deception", char.deception.value, char.deception.isProficient, accentColor, "Cha", onValueChange = { CharacterDatabase.updateCharacter(char.copy(deception = char.deception.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(deception = char.deception.copy(isProficient = it))) })
                TacticalSkillRow("History", char.history.value, char.history.isProficient, accentColor, "Int", onValueChange = { CharacterDatabase.updateCharacter(char.copy(history = char.history.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(history = char.history.copy(isProficient = it))) })
                TacticalSkillRow("Insight", char.insight.value, char.insight.isProficient, accentColor, "Wis", onValueChange = { CharacterDatabase.updateCharacter(char.copy(insight = char.insight.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(insight = char.insight.copy(isProficient = it))) })
                TacticalSkillRow("Intimidation", char.intimidation.value, char.intimidation.isProficient, accentColor, "Cha", onValueChange = { CharacterDatabase.updateCharacter(char.copy(intimidation = char.intimidation.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(intimidation = char.intimidation.copy(isProficient = it))) })
                TacticalSkillRow("Investigation", char.investigation.value, char.investigation.isProficient, accentColor, "Int", onValueChange = { CharacterDatabase.updateCharacter(char.copy(investigation = char.investigation.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(investigation = char.investigation.copy(isProficient = it))) })
                TacticalSkillRow("Medicine", char.medicine.value, char.medicine.isProficient, accentColor, "Wis", onValueChange = { CharacterDatabase.updateCharacter(char.copy(medicine = char.medicine.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(medicine = char.medicine.copy(isProficient = it))) })
                TacticalSkillRow("Nature", char.nature.value, char.nature.isProficient, accentColor, "Int", onValueChange = { CharacterDatabase.updateCharacter(char.copy(nature = char.nature.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(nature = char.nature.copy(isProficient = it))) })
                TacticalSkillRow("Perception", char.perception.value, char.perception.isProficient, accentColor, "Wis", onValueChange = { CharacterDatabase.updateCharacter(char.copy(perception = char.perception.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(perception = char.perception.copy(isProficient = it))) })
                TacticalSkillRow("Performance", char.performance.value, char.performance.isProficient, accentColor, "Cha", onValueChange = { CharacterDatabase.updateCharacter(char.copy(performance = char.performance.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(performance = char.performance.copy(isProficient = it))) })
                TacticalSkillRow("Persuasion", char.persuasion.value, char.persuasion.isProficient, accentColor, "Cha", onValueChange = { CharacterDatabase.updateCharacter(char.copy(persuasion = char.persuasion.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(persuasion = char.persuasion.copy(isProficient = it))) })
                TacticalSkillRow("Religion", char.religion.value, char.religion.isProficient, accentColor, "Int", onValueChange = { CharacterDatabase.updateCharacter(char.copy(religion = char.religion.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(religion = char.religion.copy(isProficient = it))) })
                TacticalSkillRow("Sleight of Hand", char.sleightOfHand.value, char.sleightOfHand.isProficient, accentColor, "Dex", onValueChange = { CharacterDatabase.updateCharacter(char.copy(sleightOfHand = char.sleightOfHand.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(sleightOfHand = char.sleightOfHand.copy(isProficient = it))) })
                TacticalSkillRow("Stealth", char.stealth.value, char.stealth.isProficient, accentColor, "Dex", onValueChange = { CharacterDatabase.updateCharacter(char.copy(stealth = char.stealth.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(stealth = char.stealth.copy(isProficient = it))) })
                TacticalSkillRow("Survival", char.survival.value, char.survival.isProficient, accentColor, "Wis", onValueChange = { CharacterDatabase.updateCharacter(char.copy(survival = char.survival.copy(value = it))) }, onProfToggle = { CharacterDatabase.updateCharacter(char.copy(survival = char.survival.copy(isProficient = it))) })
            }
        }
        AnimatedVisibility(visible = isLoaded, enter = fadeIn(tween(600, delayMillis = 500)) + slideInVertically { 50 }, modifier = Modifier.weight(1.3f)) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                SectionHeader("PHYSICAL TRAITS", accentColor)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MiniTraitBox("AGE", char.age, "---", Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(age = it)) }; MiniTraitBox("HEIGHT", char.height, "---", Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(height = it)) }; MiniTraitBox("WEIGHT", char.weight, "---", Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(weight = it)) } }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MiniTraitBox("EYES", char.eyes, "---", Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(eyes = it)) }; MiniTraitBox("SKIN", char.skin, "---", Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(skin = it)) }; MiniTraitBox("HAIR", char.hair, "---", Modifier.weight(1f), Color.White) { CharacterDatabase.updateCharacter(char.copy(hair = it)) } }
                SectionHeader("IDENTITY", accentColor)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { AutoExpandingTextArea("Personality Traits", char.traits, "ENTER TRAITS...", Modifier.weight(1f)) { CharacterDatabase.updateCharacter(char.copy(traits = it)) }; AutoExpandingTextArea("Ideals", char.ideals, "ENTER IDEALS...", Modifier.weight(1f)) { CharacterDatabase.updateCharacter(char.copy(ideals = it)) } }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { AutoExpandingTextArea("Bonds", char.bonds, "ENTER BONDS...", Modifier.weight(1f)) { CharacterDatabase.updateCharacter(char.copy(bonds = it)) }; AutoExpandingTextArea("Flaws", char.flaws, "ENTER FLAWS...", Modifier.weight(1f)) { CharacterDatabase.updateCharacter(char.copy(flaws = it)) } }
                SectionHeader("PROFICIENCIES & LANGUAGES", accentColor)
                AutoExpandingTextArea("Other Proficiencies", char.proficiencies, "LANGUAGES, TOOLS, WEAPONS...", Modifier.fillMaxWidth()) { CharacterDatabase.updateCharacter(char.copy(proficiencies = it)) }
                SectionHeader("RESOURCES", accentColor)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { ResourceTracker("RATIONS", char.food, accentColor, Modifier.weight(1f)) { CharacterDatabase.updateCharacter(char.copy(food = it)) }; ResourceTracker("WATERSKINS", char.water, Color.White, Modifier.weight(1f)) { CharacterDatabase.updateCharacter(char.copy(water = it)) } }
                SectionHeader("FEATURES & TRAITS", accentColor)
                AutoExpandingTextArea("Class Features", char.features, "SPECIAL ABILITIES & FEATS...", Modifier.fillMaxWidth()) { CharacterDatabase.updateCharacter(char.copy(features = it)) }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

// --- SHARED COMPONENTS ---
@Composable
fun AutoExpandingTextArea(label: String, value: String, placeholder: String, modifier: Modifier, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.18f else 0.12f, tween(300))
    Column(modifier = modifier.background(Color.White.copy(alpha = bgAlpha), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp)).hoverable(interactionSource).padding(12.dp)) {
        Text(label, fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(6.dp))
        BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, lineHeight = 20.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).wrapContentHeight(), decorationBox = { innerTextField -> if (value.isEmpty()) Text(placeholder, color = Color.White.copy(alpha = 0.15f), fontSize = 13.sp); innerTextField() })
    }
}
@Composable
fun TacticalSkillRow(name: String, value: String, isProficient: Boolean, accentColor: Color, attr: String = "", onValueChange: (String) -> Unit, onProfToggle: (Boolean) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hoverAlpha by animateFloatAsState(if (isHovered) 0.08f else 0f, tween(300))

    val activeColor = if (isProficient) Color.Cyan else accentColor
    val textColor = if (isProficient) Color.Cyan else Color.White

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(32.dp).background(Color.White.copy(alpha = hoverAlpha), RoundedCornerShape(4.dp)).hoverable(interactionSource).padding(horizontal = 4.dp)) {
        DiamondProficiencyToggle(isProficient, activeColor, onProfToggle)
        Spacer(modifier = Modifier.width(8.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.width(36.dp).height(24.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape)) { BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), cursorBrush = SolidColor(textColor), modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)) }
        Spacer(modifier = Modifier.width(8.dp))
        Text(name, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
        if (attr.isNotEmpty()) { Spacer(modifier = Modifier.width(6.dp)); Text("($attr)", fontSize = 11.sp, color = TextFaded) }
    }
}
@Composable
fun MiniTraitBox(label: String, value: String, placeholder: String, modifier: Modifier, focusColor: Color = Color.White, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.2f else 0.12f, tween(300))
    Column(modifier = modifier.background(Color.White.copy(alpha = bgAlpha), RoundedCornerShape(4.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(4.dp)).hoverable(interactionSource).padding(8.dp)) {
        Text(label, fontSize = 9.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(2.dp))
        BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = focusColor, fontSize = 13.sp, fontWeight = FontWeight.Medium), cursorBrush = SolidColor(focusColor), modifier = Modifier.fillMaxWidth(), decorationBox = { innerTextField -> if (value.isEmpty()) Text(placeholder, color = Color.White.copy(alpha = 0.2f), fontSize = 11.sp); innerTextField() })
    }
}
@Composable
fun InspirationDiamond(value: String, accentColor: Color, onValueChange: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(28.dp).clip(CircleShape).clickable { val v = value.toIntOrNull() ?: 0; onValueChange((v - 1).coerceAtLeast(0).toString()) }, contentAlignment = Alignment.Center) { PerfectMinus(Color.White) }
            Spacer(modifier = Modifier.width(8.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(58.dp)) { Box(modifier = Modifier.size(40.dp).rotate(45f).background(PanelBg).border(1.dp, accentColor)); BasicTextField(value = value, onValueChange = { if(it.all { c -> c.isDigit()}) onValueChange(it) }, textStyle = TextStyle(color = accentColor, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(accentColor), modifier = Modifier.width(36.dp)) }
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(28.dp).clip(CircleShape).clickable { val v = value.toIntOrNull() ?: 0; onValueChange((v + 1).toString()) }, contentAlignment = Alignment.Center) { PerfectPlus(accentColor) }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("INSPIRATION", fontSize = 9.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
@Composable
fun ConditionChip(value: String, onValueChange: (String) -> Unit, onRemove: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.3f else 0.1f, tween(300))
    Row(modifier = Modifier.background(Color.White.copy(alpha = bgAlpha), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha=0.2f), RoundedCornerShape(6.dp)).hoverable(interactionSource).padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 30.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.size(16.dp).clip(CircleShape).clickable { onRemove() }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.8f)) }
    }
}
@Composable
fun ResourceTracker(label: String, value: String, accentColor: Color, modifier: Modifier, onValueChange: (String) -> Unit) {
    Row(modifier = modifier.background(Color(0x0AFFFFFF), RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextFaded, modifier = Modifier.weight(1f), letterSpacing = 1.sp)
        Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { val v = value.toIntOrNull() ?: 0; onValueChange((v - 1).coerceAtLeast(0).toString()) }, contentAlignment = Alignment.Center) { PerfectMinus(Color.White) }
        BasicTextField(value = value, onValueChange = { if(it.all { c -> c.isDigit()}) onValueChange(it) }, textStyle = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(36.dp))
        Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.3f)).clickable { val v = value.toIntOrNull() ?: 0; onValueChange((v + 1).toString()) }, contentAlignment = Alignment.Center) { PerfectPlus(accentColor) }
    }
}
@Composable
fun SectionHeader(title: String, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Black, color = color, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent))))
    }
}
@Composable
fun CompactValueText(label: String, value: String, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(if (isHovered) 1.05f else 1f, tween(300))
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.hoverable(interactionSource).scale(scale)) {
        BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 30.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 9.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
fun getModifier(score: String): String { val num = score.toIntOrNull() ?: 10; val mod = floor((num - 10) / 2.0).toInt(); return if (mod >= 0) "+$mod" else "$mod" }
@Composable
fun CoreStatWidget(shortLabel: String, longLabel: String, score: String, accentColor: Color, onScoreChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val glowAlpha by animateFloatAsState(if (isHovered) 0.2f else 0.05f, tween(300))
    Column(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = glowAlpha), TacticalShape).border(1.dp, PanelBorder, TacticalShape).hoverable(interactionSource).padding(top = 16.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(shortLabel, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 1.sp)
        Text(longLabel, fontSize = 9.sp, color = TextFaded, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(getModifier(score), fontSize = 38.sp, fontWeight = FontWeight.Black, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), CircleShape).border(1.dp, PanelBorder, CircleShape).padding(horizontal = 16.dp, vertical = 4.dp), contentAlignment = Alignment.Center) { BasicTextField(value = score, onValueChange = onScoreChange, textStyle = TextStyle(color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), cursorBrush = SolidColor(accentColor), modifier = Modifier.width(30.dp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)) }
    }
}

@Composable
fun RestButton(label: String, color: Color, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val isHovered by src.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.15f else 0.05f)
    Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha=bgAlpha)).hoverable(src).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Black, color = if(isHovered) color else TextFaded, letterSpacing = 1.sp)
    }
}

// Master Header Row
@Composable
fun MasterHeaderRow(char: DndCharacter, accentColor: Color, onExit: () -> Unit, onOpenRoller: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.padding(end = 24.dp, top = 8.dp)) {
            val src = remember { MutableInteractionSource() }
            val hov by src.collectIsHoveredAsState()
            val bg by animateFloatAsState(if(hov) 0.1f else 0.05f, tween(300))
            IconButton(onClick = onExit, modifier = Modifier.size(36.dp).background(Color.White.copy(alpha=bg), CircleShape).border(1.dp, PanelBorder, CircleShape).hoverable(src)) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) }
        }
        Column(modifier = Modifier.weight(1f)) {
            BasicTextField(value = char.name, onValueChange = { CharacterDatabase.updateCharacter(char.copy(name = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black), cursorBrush = SolidColor(accentColor), modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BioPill("CLASS", char.charClass) { CharacterDatabase.updateCharacter(char.copy(charClass = it)) }
                BioPill("LVL", char.level) { CharacterDatabase.updateCharacter(char.copy(level = it)) }
                BioPill("RACE", char.race) { CharacterDatabase.updateCharacter(char.copy(race = it)) }
                BioPill("BACKGROUND", char.background) { CharacterDatabase.updateCharacter(char.copy(background = it)) }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CONDITIONS:", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold)
                char.conditions.forEachIndexed { index, cond -> ConditionChip(cond, onValueChange = { newVal -> val l = char.conditions.toMutableList(); l[index] = newVal; CharacterDatabase.updateCharacter(char.copy(conditions = l)) }, onRemove = { val l = char.conditions.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(conditions = l)) }) }
                val srcAdd = remember { MutableInteractionSource() }
                val hovAdd by srcAdd.collectIsHoveredAsState()
                val bgAdd by animateFloatAsState(if(hovAdd) 0.15f else 0.05f, tween(300))
                Box(modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha=bgAdd)).hoverable(srcAdd).clickable { val l = char.conditions.toMutableList(); l.add("New Condition"); CharacterDatabase.updateCharacter(char.copy(conditions = l)) }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("+ ADD", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Bold) }

                Spacer(modifier = Modifier.width(16.dp))

                val srcAnim = remember { MutableInteractionSource() }
                val hovAnim by srcAnim.collectIsHoveredAsState()
                val bgAnim by animateFloatAsState(if(hovAnim) 0.15f else 0.05f, tween(300))
                val colorAnim = if (char.animationsEnabled) accentColor else TextFaded
                Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha=bgAnim)).hoverable(srcAnim).clickable {
                    CharacterDatabase.updateCharacter(char.copy(animationsEnabled = !char.animationsEnabled))
                }.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("VFX: ${if(char.animationsEnabled) "ON" else "OFF"}", fontSize = 9.sp, color = colorAnim, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(modifier = Modifier.background(PanelBg, TacticalShape).border(1.dp, PanelBorder, TacticalShape).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CombatShieldBox("AC", char.armorClass) { CharacterDatabase.updateCharacter(char.copy(armorClass = it)) }
                CombatSquareBox("INIT", char.initiative) { CharacterDatabase.updateCharacter(char.copy(initiative = it)) }
                CombatSquareBox("SPEED", char.speed) { CharacterDatabase.updateCharacter(char.copy(speed = it)) }
            }
            Box(modifier = Modifier.width(1.dp).height(50.dp).background(PanelBorder))

            // LONG REST BUTTON
            RestButton("LONG REST", accentColor) {
                val newAbs = char.specialAbilitiesList.map { if (it.resetsOnLongRest) it.copy(used = 0) else it }
                val newSpells = char.spellSlotsMap.mapValues { it.value.copy(used = 0) }
                CharacterDatabase.updateCharacter(char.copy(
                    specialAbilitiesList = newAbs.toMutableList(),
                    spellSlotsMap = newSpells.toMutableMap(),
                    hpCurrent = char.hpMax,
                    hitDiceUsed = 0
                ))
            }

            // THE NEW QUANTUM ROLL BUTTON
            Spacer(modifier = Modifier.width(8.dp))
            RestButton("QUANTUM ROLL", Color.Cyan) {
                onOpenRoller()
            }

            Box(modifier = Modifier.width(1.dp).height(50.dp).background(PanelBorder))
            HpModule(char, accentColor)
        }
    }
}

@Composable
fun HpModule(char: DndCharacter, accentColor: Color) {
    var hpDelta by remember { mutableStateOf("") }
    val current = char.hpCurrent.toFloatOrNull() ?: 0f
    val max = char.hpMax.toFloatOrNull() ?: 1f
    val hpPercentage = (current / max).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = hpPercentage, tween(300))
    val infiniteTransition = rememberInfiniteTransition()
    val pulseAlpha by infiniteTransition.animateFloat(initialValue = 0.1f, targetValue = 0.4f, animationSpec = infiniteRepeatable(animation = tween(800), repeatMode = RepeatMode.Reverse))
    val bgModifier = if (hpPercentage <= 0.25f) Modifier.background(accentColor.copy(alpha = pulseAlpha), RoundedCornerShape(12.dp)).padding(8.dp) else Modifier.padding(8.dp)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = bgModifier) {
        Column(modifier = Modifier.width(140.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text("HP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (hpPercentage <= 0.25f) accentColor else TextFaded)
                Row(verticalAlignment = Alignment.Bottom) {
                    BasicTextField(value = char.hpCurrent, onValueChange = { CharacterDatabase.updateCharacter(char.copy(hpCurrent = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.End), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 30.dp))
                    Text("/", fontSize = 14.sp, color = TextFaded, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp))
                    BasicTextField(value = char.hpMax, onValueChange = { CharacterDatabase.updateCharacter(char.copy(hpMax = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 20.dp).padding(bottom = 2.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)) { Box(modifier = Modifier.fillMaxWidth(animatedProgress).fillMaxHeight().background(if (hpPercentage <= 0.25f) accentColor else Color.White, CircleShape)) }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicTextField(value = hpDelta, onValueChange = { if (it.all { c -> c.isDigit() }) hpDelta = it }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(40.dp).background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(4.dp)).padding(4.dp).onKeyEvent { if (it.key == Key.Enter && it.type == KeyEventType.KeyUp) { true } else false })
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { val amt = hpDelta.toIntOrNull() ?: 0; val cur = char.hpCurrent.toIntOrNull() ?: 0; CharacterDatabase.updateCharacter(char.copy(hpCurrent = (cur - amt).coerceAtLeast(0).toString())); hpDelta = "" }, contentAlignment = Alignment.Center) { PerfectMinus(Color.White) }
                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)).clickable { val amt = hpDelta.toIntOrNull() ?: 0; val cur = char.hpCurrent.toIntOrNull() ?: 0; val m = char.hpMax.toIntOrNull() ?: 0; CharacterDatabase.updateCharacter(char.copy(hpCurrent = (cur + amt).coerceAtMost(m).toString())); hpDelta = "" }, contentAlignment = Alignment.Center) { PerfectPlus(Color.White) }
            }
        }
    }
}
@Composable
fun BioPill(label: String, value: String, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.15f else 0.05f, tween(300))
    Row(modifier = Modifier.background(Color.White.copy(alpha = bgAlpha), CircleShape).border(1.dp, PanelBorder, CircleShape).hoverable(interactionSource).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$label: ", fontSize = 9.sp, color = TextFaded, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 1.dp))
        BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 30.dp))
    }
}
@Composable
fun CombatShieldBox(label: String, value: String, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val glow by animateFloatAsState(if (isHovered) 0.3f else 0.1f, tween(300))
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.hoverable(interactionSource)) {
        Box(modifier = Modifier.size(54.dp).background(Color.Black.copy(alpha = 0.2f), ShieldShape).border(2.dp, Color.White.copy(alpha = glow), ShieldShape), contentAlignment = Alignment.Center) { BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 20.dp)) }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold)
    }
}
@Composable
fun CombatSquareBox(label: String, value: String, onValueChange: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bgAlpha by animateFloatAsState(if (isHovered) 0.15f else 0.05f, tween(300))
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.hoverable(interactionSource)) {
        Box(modifier = Modifier.size(54.dp).background(Color.White.copy(alpha = bgAlpha), CutCornerShape(8.dp)).border(1.dp, PanelBorder, CutCornerShape(8.dp)), contentAlignment = Alignment.Center) { BasicTextField(value = value, onValueChange = onValueChange, textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 20.dp)) }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold)
    }
}

// --------------------------------------------------------------------------------------
// TAB 3: LORE & CHRONICLE
// --------------------------------------------------------------------------------------
@Composable
fun LoreAndChronicleTab(char: DndCharacter, accentColor: Color, triggerAnim: (AnimType, Int) -> Unit) {
    val leftScrollState = rememberScrollState()
    val rightScrollState = rememberScrollState()

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        // LEFT COLUMN: Text Lore & Mission Directives
        Column(modifier = Modifier.weight(1f).verticalScroll(leftScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {

            // FIXED: Changed Color.Cyan to Color.White to match other headers
            SectionHeader("ACTIVE DIRECTIVES", Color.White)
            AutoExpandingTextArea(
                label = "Current Goals & Motivations",
                value = char.activeDirectives,
                placeholder = "WHAT IS YOUR CURRENT MISSION?",
                modifier = Modifier.fillMaxWidth()
            ) { CharacterDatabase.updateCharacter(char.copy(activeDirectives = it)) }

            Spacer(modifier = Modifier.height(8.dp))

            SectionHeader("ORIGIN ARCHIVE", Color.White)
            AutoExpandingTextArea(
                label = "Background & History",
                value = char.backstory,
                placeholder = "RECORD ORIGIN DATA...",
                modifier = Modifier.fillMaxWidth()
            ) { CharacterDatabase.updateCharacter(char.copy(backstory = it)) }

            Spacer(modifier = Modifier.height(40.dp))
        }

        // RIGHT COLUMN: The Timeline & Faction Matrix
        Column(modifier = Modifier.weight(1.3f).verticalScroll(rightScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {

            // FACTIONS & AFFINITY
            SectionHeader("FACTION AFFINITY MATRIX", Color.White)
            if (char.factions.isEmpty()) {
                Text("No relationships tracked.", color = TextFaded, fontSize = 12.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
            char.factions.forEachIndexed { index, faction ->
                FactionRow(faction, index, char, accentColor)
            }
            AddRowButton("+ TRACK NEW RELATIONSHIP", accentColor) {
                val list = char.factions.toMutableList(); list.add(FactionItem(isEditing = true))
                CharacterDatabase.updateCharacter(char.copy(factions = list))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // THE CHRONICLE (TIMELINE)
            SectionHeader("THE CHRONICLE", Color.White)
            Column(modifier = Modifier.fillMaxWidth().drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.1f),
                    start = Offset(24.dp.toPx(), 0f),
                    end = Offset(24.dp.toPx(), size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }) {
                char.timeline.forEachIndexed { index, event ->
                    TimelineEventRow(event, index, char, accentColor)
                }
            }
            AddRowButton("+ LOG TIMELINE EVENT", accentColor) {
                val list = char.timeline.toMutableList(); list.add(TimelineEvent(isEditing = true))
                CharacterDatabase.updateCharacter(char.copy(timeline = list))
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun FactionRow(faction: FactionItem, index: Int, char: DndCharacter, accentColor: Color) {
    val levels = listOf(-100f, -50f, 0f, 50f, 100f)
    val snappedAffinity = levels.minByOrNull { kotlin.math.abs(it - faction.affinity) } ?: 0f

    val targetColor = when (snappedAffinity) {
        -100f -> accentColor
        -50f -> accentColor.copy(alpha = 0.6f)
        50f -> Color.Cyan.copy(alpha = 0.6f)
        100f -> Color.Cyan
        else -> Color.White.copy(alpha = 0.7f)
    }
    val animatedColor by animateColorAsState(targetColor, tween(500))

    Column(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(8.dp)).border(1.dp, animatedColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (faction.isEditing) {
                BasicTextField(
                    value = faction.name,
                    onValueChange = { val l = char.factions.toMutableList(); l[index] = faction.copy(name = it); CharacterDatabase.updateCharacter(char.copy(factions = l)) },
                    // FIXED: Dropped FontWeight to Bold
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f),
                    decorationBox = { inner -> Box { if(faction.name.isEmpty()) Text("Faction/NPC Name...", color=TextFaded); inner() } }
                )
            } else {
                // FIXED: Dropped FontWeight to Bold and removed letterSpacing
                Text(faction.name, color = animatedColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.width(16.dp))
            val status = when (snappedAffinity) { -100f -> "HOSTILE"; -50f -> "UNFRIENDLY"; 50f -> "FRIENDLY"; 100f -> "ALLIED"; else -> "NEUTRAL" }
            Text(status, color = animatedColor.copy(alpha = 0.8f), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)

            Spacer(modifier = Modifier.width(16.dp))
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { val l = char.factions.toMutableList(); l[index] = faction.copy(isEditing = !faction.isEditing); CharacterDatabase.updateCharacter(char.copy(factions = l)) }, contentAlignment = Alignment.Center) { Icon(if (faction.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp)) }
            if (faction.isEditing) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { val l = char.factions.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(factions = l)) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // FIXED: Now passes 'isEditing' down to the selector
        TacticalAffinitySelector(
            value = faction.affinity,
            accentColor = accentColor,
            isEditing = faction.isEditing,
            onValueChange = { newValue ->
                val l = char.factions.toMutableList()
                l[index] = faction.copy(affinity = newValue)
                CharacterDatabase.updateCharacter(char.copy(factions = l))
            }
        )

        AnimatedVisibility(visible = faction.isEditing) {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                BasicTextField(
                    value = faction.notes,
                    onValueChange = { val l = char.factions.toMutableList(); l[index] = faction.copy(notes = it); CharacterDatabase.updateCharacter(char.copy(factions = l)) },
                    textStyle = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp).background(Color.White.copy(alpha=0.03f), RoundedCornerShape(4.dp)).padding(8.dp),
                    decorationBox = { inner -> Box { if(faction.notes.isEmpty()) Text("Affiliation notes...", color=TextFaded, fontSize=12.sp); inner() } }
                )
            }
        }
    }
}


@Composable
fun TacticalAffinitySelector(value: Float, accentColor: Color, isEditing: Boolean, onValueChange: (Float) -> Unit) {
    val levels = listOf(-100f, -50f, 0f, 50f, 100f)
    val labels = listOf("HOSTILE", "UNFRIEND", "NEUTRAL", "FRIENDLY", "ALLIED")

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        levels.forEachIndexed { index, level ->
            val closestLevel = levels.minByOrNull { kotlin.math.abs(it - value) } ?: 0f
            val isActive = closestLevel == level

            val baseColor = when (level) {
                -100f -> accentColor
                -50f -> accentColor.copy(alpha = 0.6f)
                0f -> Color.White
                50f -> Color.Cyan.copy(alpha = 0.6f)
                100f -> Color.Cyan
                else -> Color.White
            }

            val targetAlpha = if (isActive) 1f else 0.05f
            val animatedAlpha by animateFloatAsState(targetValue = targetAlpha, tween(300, easing = EaseOutExpo))

            val src = remember { MutableInteractionSource() }
            val isHovered by src.collectIsHoveredAsState()

            // FIXED: Only apply the hover glow if we are actually in edit mode
            val hoverAlpha by animateFloatAsState(if(isEditing && isHovered && !isActive) 0.3f else animatedAlpha, tween(200))

            // Build the modifier dynamically to only include click logic if editing
            var boxModifier = Modifier
                .weight(1f)
                .height(24.dp)
                .clip(CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp))
                .background(baseColor.copy(alpha = hoverAlpha))
                .border(1.dp, baseColor.copy(alpha = if (isActive) 0.8f else 0.1f), CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp))

            if (isEditing) {
                boxModifier = boxModifier
                    .hoverable(src)
                    .clickable { onValueChange(level) }
            }

            Box(
                modifier = boxModifier,
                contentAlignment = Alignment.Center
            ) {
                // FIXED: Only show the label on hover if we are in edit mode
                if (isActive || (isEditing && isHovered)) {
                    val textColor = if (isActive && level == 0f) Color.Black else if (isActive) Color.White else baseColor
                    Text(
                        text = labels[index],
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineEventRow(event: TimelineEvent, index: Int, char: DndCharacter, accentColor: Color) {
    val src = remember { MutableInteractionSource() }
    val isHovered by src.collectIsHoveredAsState()
    val dotScale by animateFloatAsState(if (isHovered) 1.5f else 1f, tween(300, easing = EaseOutBack))
    val glowAlpha by animateFloatAsState(if (isHovered) 0.5f else 0f, tween(300))

    Row(modifier = Modifier.fillMaxWidth().hoverable(src).padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        // The Timeline Dot
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.size(12.dp).scale(dotScale).background(Color.Black, CircleShape).border(2.dp, if(isHovered) Color.Cyan else Color.White.copy(alpha = 0.5f), CircleShape))
            // Inner glow when hovered
            Box(modifier = Modifier.size(24.dp).scale(dotScale).background(Brush.radialGradient(listOf(Color.Cyan.copy(alpha = glowAlpha), Color.Transparent)), CircleShape))
        }

        // The Event Content
        Column(modifier = Modifier.weight(1f).background(Color.White.copy(alpha = if(isHovered) 0.04f else 0.01f), TacticalShape).padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                if (event.isEditing) {
                    BasicTextField(
                        value = event.year,
                        onValueChange = { val l = char.timeline.toMutableList(); l[index] = event.copy(year = it); CharacterDatabase.updateCharacter(char.copy(timeline = l)) },
                        textStyle = TextStyle(color = Color.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp),
                        cursorBrush = SolidColor(Color.Cyan), modifier = Modifier.width(100.dp),
                        decorationBox = { inner -> Box { if(event.year.isEmpty()) Text("YEAR/DATE", color=TextFaded, fontSize = 12.sp); inner() } }
                    )
                } else {
                    Text(event.year.ifEmpty { "UNKNOWN DATE" }, color = Color.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }

                // Controls
                Row {
                    Icon(if (event.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(14.dp).clickable { val l = char.timeline.toMutableList(); l[index] = event.copy(isEditing = !event.isEditing); CharacterDatabase.updateCharacter(char.copy(timeline = l)) })
                    if (event.isEditing) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowDropDown, null, tint = accentColor, modifier = Modifier.size(14.dp).clickable { val l = char.timeline.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(timeline = l)) }) // Using ArrowDropDown as a stand-in delete button or you can use PerfectX
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (event.isEditing) {
                BasicTextField(
                    value = event.description,
                    onValueChange = { val l = char.timeline.toMutableList(); l[index] = event.copy(description = it); CharacterDatabase.updateCharacter(char.copy(timeline = l)) },
                    textStyle = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 20.sp),
                    cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(event.description.ifEmpty { "No record found." }, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
    }
}

// --------------------------------------------------------------------------------------
// TACTICAL DICE ROLLER (QUANTUM DECRYPTION UI)
// --------------------------------------------------------------------------------------
enum class DiceType(val sides: Int, val label: String) {
    D4(4, "D4"), D6(6, "D6"), D8(8, "D8"), D10(10, "D10"), D12(12, "D12"), D20(20, "D20"), D100(100, "D100")
}

data class RolledDie(val type: DiceType, val result: Int, val isDropped: Boolean = false)

@Composable
fun TacticalDiceRoller(accentColor: Color, onClose: () -> Unit) {
    var pool by remember { mutableStateOf(listOf<DiceType>()) }
    var isRolling by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<RolledDie>?>(null) }
    var advState by remember { mutableStateOf(0) } // 0 = Normal, 1 = Advantage, -1 = Disadvantage

    // The "hacking" effect value that cycles randomly while rolling
    var scrambleValue by remember { mutableStateOf(0) }
    LaunchedEffect(isRolling) {
        if (isRolling) {
            val endTime = System.currentTimeMillis() + 600 // 600ms of "decryption"
            while (System.currentTimeMillis() < endTime) {
                scrambleValue = (1..20).random()
                delay(30)
            }
            // Execute actual roll
            val finalRolls = pool.map { RolledDie(it, (1..it.sides).random()) }.toMutableList()

            // Handle Adv/Disadv if exactly one D20 is in the pool
            if (pool.size == 1 && pool.first() == DiceType.D20 && advState != 0) {
                val secondRoll = (1..20).random()
                val firstRoll = finalRolls[0].result
                if (advState == 1) { // Advantage
                    if (secondRoll > firstRoll) {
                        finalRolls[0] = finalRolls[0].copy(isDropped = true)
                        finalRolls.add(RolledDie(DiceType.D20, secondRoll))
                    } else {
                        finalRolls.add(RolledDie(DiceType.D20, secondRoll, isDropped = true))
                    }
                } else { // Disadvantage
                    if (secondRoll < firstRoll) {
                        finalRolls[0] = finalRolls[0].copy(isDropped = true)
                        finalRolls.add(RolledDie(DiceType.D20, secondRoll))
                    } else {
                        finalRolls.add(RolledDie(DiceType.D20, secondRoll, isDropped = true))
                    }
                }
            }
            results = finalRolls
            isRolling = false
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() }, contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.width(600.dp).background(Color(0xFF0A0A0A), TacticalShape).border(1.dp, PanelBorder, TacticalShape).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { /* Consume clicks inside */ }.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {

            // HEADER
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("QUANTUM ROLL ENGINE", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable { onClose() }, contentAlignment = Alignment.Center) { PerfectX(TextFaded) }
            }
            Spacer(modifier = Modifier.height(24.dp))

            // ADV / DISADV TOGGLES (Pink = Disadv, Cyan = Adv)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RollConditionToggle("DISADVANTAGE", advState == -1, accentColor) { advState = if(advState == -1) 0 else -1; pool = listOf(DiceType.D20) }
                RollConditionToggle("STANDARD", advState == 0, Color.White) { advState = 0 }
                RollConditionToggle("ADVANTAGE", advState == 1, Color.Cyan) { advState = if(advState == 1) 0 else 1; pool = listOf(DiceType.D20) }
            }
            Spacer(modifier = Modifier.height(32.dp))

            // DICE SELECTOR RACK
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DiceType.values().forEach { type ->
                    DiceSelectButton(type, accentColor) {
                        if(advState != 0) advState = 0 // Break adv/disadv if adding multiple random dice
                        pool = pool + type
                        results = null
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))

            // CURRENT POOL (Retains the anti-clipping padding)
            Box(modifier = Modifier.fillMaxWidth().height(130.dp).background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp)).clickable { pool = emptyList(); results = null }, contentAlignment = Alignment.Center) {
                if (pool.isEmpty()) {
                    Text("CLICK DICE TO BUILD POOL. CLICK HERE TO CLEAR.", color = TextFaded.copy(alpha = 0.5f), fontSize = 10.sp, letterSpacing = 2.sp)
                } else {
                    // FIXED: Added Alignment.CenterHorizontally to the spacedBy arrangement
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (results == null && !isRolling) {
                            pool.forEach { type ->
                                Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) { WireframeDie(type, Color.White.copy(alpha = 0.5f)); Text(type.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            }
                        } else {
                            // RESULTS DISPLAY
                            val displayResults = results ?: pool.map { RolledDie(it, scrambleValue) }
                            displayResults.forEach { die ->
                                AnimatedDiceResult(die, isRolling, scrambleValue, accentColor)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // TOTAL SUM
            val total = results?.filter { !it.isDropped }?.sumOf { it.result } ?: 0
            if (results != null && !isRolling) {
                Text("TOTAL SUM", fontSize = 10.sp, color = TextFaded, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(total.toString(), fontSize = 48.sp, color = Color.White, fontWeight = FontWeight.Black)
            } else {
                Spacer(modifier = Modifier.height(70.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // EXECUTE BUTTON (Main UI color is Pink/accentColor)
            val src = remember { MutableInteractionSource() }
            val isHovered by src.collectIsHoveredAsState()
            Box(modifier = Modifier.fillMaxWidth().height(48.dp).background(if (pool.isEmpty()) PanelBg else if(isHovered) accentColor else Color.White.copy(alpha = 0.1f), TacticalShape).border(1.dp, if (pool.isEmpty()) PanelBorder else accentColor, TacticalShape).hoverable(src).clickable { if (pool.isNotEmpty() && !isRolling) isRolling = true }, contentAlignment = Alignment.Center) {
                Text(if(isRolling) "DECRYPTING..." else "EXECUTE ROLL", fontSize = 14.sp, color = if(pool.isEmpty()) TextFaded else if(isHovered) Color.Black else accentColor, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            }
        }
    }
}

@Composable
fun AnimatedDiceResult(die: RolledDie, isRolling: Boolean, scrambleValue: Int, accentColor: Color) {
    val displayNum = if (isRolling) (scrambleValue % die.type.sides) + 1 else die.result
    val isCrit = !isRolling && die.result == die.type.sides
    val isFail = !isRolling && die.result == 1

    val targetScale = if (isCrit) 1.25f else if (die.isDropped) 0.7f else 1f
    val scale by animateFloatAsState(targetScale, tween(400, easing = EaseOutBack))

    // Cyan for max roll, Pink (accentColor) for nat 1
    val baseColor = if (die.isDropped) TextFaded.copy(alpha = 0.3f) else if (isCrit) Color.Cyan else if (isFail) accentColor else Color.White

    val shakeTransition = rememberInfiniteTransition()
    val shakeOffset by shakeTransition.animateFloat(initialValue = -3f, targetValue = 3f, animationSpec = infiniteRepeatable(tween(50, easing = LinearEasing), RepeatMode.Reverse))
    val xOffset = if (isFail) shakeOffset else 0f

    Box(modifier = Modifier.size(60.dp).scale(scale).graphicsLayer { translationX = xOffset }.alpha(if (die.isDropped) 0.4f else 1f), contentAlignment = Alignment.Center) {
        WireframeDie(die.type, baseColor)
        Text(displayNum.toString(), color = baseColor, fontSize = if (isCrit) 24.sp else 18.sp, fontWeight = FontWeight.Black)
        if (die.isDropped) {
            Box(modifier = Modifier.size(40.dp).background(Color.Transparent)) { PerfectX(accentColor) } // Pink X for dropped
        }
    }
}

@Composable
fun RollConditionToggle(label: String, isActive: Boolean, activeColor: Color, onClick: () -> Unit) {
    val alpha = if (isActive) 1f else 0.3f
    Box(modifier = Modifier.border(1.dp, activeColor.copy(alpha = alpha), RoundedCornerShape(4.dp)).background(activeColor.copy(alpha = if (isActive) 0.2f else 0f), RoundedCornerShape(4.dp)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(label, fontSize = 10.sp, color = activeColor.copy(alpha = alpha), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
fun DiceSelectButton(type: DiceType, accentColor: Color, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val isHovered by src.collectIsHoveredAsState()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.hoverable(src).clickable { onClick() }) {
        // Hover glows Pink
        val color = if (isHovered) accentColor else Color.White.copy(alpha = 0.6f)
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            WireframeDie(type, color)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(type.label, fontSize = 9.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun WireframeDie(type: DiceType, color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)

        when (type) {
            DiceType.D4 -> {
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w/2, h*0.1f); lineTo(w*0.9f, h*0.9f); lineTo(w*0.1f, h*0.9f); close(); moveTo(w/2, h*0.1f); lineTo(w/2, h*0.7f); moveTo(w*0.9f, h*0.9f); lineTo(w/2, h*0.7f); moveTo(w*0.1f, h*0.9f); lineTo(w/2, h*0.7f) }
                drawPath(p, color, style = stroke)
            }
            DiceType.D6 -> {
                drawRect(color, Offset(w*0.1f, h*0.1f), Size(w*0.8f, h*0.8f), style = stroke)
                drawRect(color.copy(alpha=0.3f), Offset(w*0.2f, h*0.2f), Size(w*0.6f, h*0.6f), style = stroke)
                drawLine(color, Offset(w*0.1f, h*0.1f), Offset(w*0.2f, h*0.2f), stroke.width)
                drawLine(color, Offset(w*0.9f, h*0.1f), Offset(w*0.8f, h*0.2f), stroke.width)
                drawLine(color, Offset(w*0.1f, h*0.9f), Offset(w*0.2f, h*0.8f), stroke.width)
                drawLine(color, Offset(w*0.9f, h*0.9f), Offset(w*0.8f, h*0.8f), stroke.width)
            }
            DiceType.D8 -> {
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w/2, h*0.05f); lineTo(w*0.95f, h/2); lineTo(w/2, h*0.95f); lineTo(w*0.05f, h/2); close(); moveTo(w*0.05f, h/2); lineTo(w*0.95f, h/2); moveTo(w/2, h*0.05f); lineTo(w/2, h*0.95f) }
                drawPath(p, color, style = stroke)
            }
            DiceType.D10, DiceType.D100 -> { // Kite shape
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w/2, h*0.05f); lineTo(w*0.9f, h*0.4f); lineTo(w/2, h*0.95f); lineTo(w*0.1f, h*0.4f); close(); moveTo(w/2, h*0.05f); lineTo(w/2, h*0.95f); moveTo(w*0.1f, h*0.4f); lineTo(w*0.9f, h*0.4f) }
                drawPath(p, color, style = stroke)
            }
            DiceType.D12 -> { // Pentagon outline
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w/2, h*0.05f); lineTo(w*0.95f, h*0.35f); lineTo(w*0.8f, h*0.95f); lineTo(w*0.2f, h*0.95f); lineTo(w*0.05f, h*0.35f); close(); drawCircle(color, radius = w*0.3f, center = Offset(w/2, h/2), style = stroke) }
                drawPath(p, color, style = stroke)
            }
            DiceType.D20 -> { // Hexagon outline with inner triangles
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w/2, h*0.05f); lineTo(w*0.9f, h*0.25f); lineTo(w*0.9f, h*0.75f); lineTo(w/2, h*0.95f); lineTo(w*0.1f, h*0.75f); lineTo(w*0.1f, h*0.25f); close(); moveTo(w*0.1f, h*0.25f); lineTo(w*0.9f, h*0.25f); moveTo(w*0.1f, h*0.75f); lineTo(w*0.9f, h*0.75f); moveTo(w/2, h*0.05f); lineTo(w/2, h*0.95f) }
                drawPath(p, color, style = stroke)
            }
        }
    }
}

// --------------------------------------------------------------------------------------
// TAB 4: CAMPAIGN & TACTICAL MAP
// --------------------------------------------------------------------------------------

enum class MapTool { PAN, DRAW_LINE, ERASE, PIN }

@Composable
fun CampaignAndMapTab(char: DndCharacter, accentColor: Color) {
    val leftScrollState = rememberScrollState()
    var activeMapIndex by remember { mutableStateOf(0) }

    // Safety check to ensure we don't crash if maps are deleted
    if (activeMapIndex >= char.campaignData.maps.size) { activeMapIndex = 0 }
    val currentMap = char.campaignData.maps.getOrNull(activeMapIndex)

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {

        // LEFT COLUMN: Objectives & Notes
        Column(modifier = Modifier.weight(0.8f).verticalScroll(leftScrollState).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            SectionHeader("PRIMARY DIRECTIVE", accentColor)
            AutoExpandingTextArea("Main Campaign Objective", char.campaignData.mainObjective, "WHAT IS THE ULTIMATE GOAL?", Modifier.fillMaxWidth()) {
                CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(mainObjective = it)))
            }

            SectionHeader("ACTIVE QUESTS", Color.White)
            char.campaignData.quests.forEachIndexed { index, quest -> QuestRow(quest, index, char, accentColor) }
            AddRowButton("+ ADD QUEST", accentColor) {
                val list = char.campaignData.quests.toMutableList(); list.add(Quest(isEditing = true))
                CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(quests = list)))
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectionHeader("INTEL LOGS", Color.White)
            char.campaignData.notes.forEachIndexed { index, note -> NoteRow(note, index, char, accentColor) }
            AddRowButton("+ ADD INTEL", accentColor) {
                val list = char.campaignData.notes.toMutableList(); list.add(CampaignNote(isEditing = true))
                CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(notes = list)))
            }
            Spacer(modifier = Modifier.height(40.dp))
        }

        // RIGHT COLUMN: The Map Engine & Selector
        Column(modifier = Modifier.weight(1.5f).fillMaxHeight()) {

            // MAP TABS / SELECTOR
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                char.campaignData.maps.forEachIndexed { index, map ->
                    val isActive = index == activeMapIndex
                    val bgColor = if (isActive) accentColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f)
                    val borderColor = if (isActive) accentColor else Color.White.copy(alpha = 0.1f)
                    Box(modifier = Modifier.background(bgColor, RoundedCornerShape(4.dp)).border(1.dp, borderColor, RoundedCornerShape(4.dp)).clickable { activeMapIndex = index }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(map.name.ifEmpty { "Unnamed Map" }, color = if (isActive) Color.White else TextFaded, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
                Box(modifier = Modifier.background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(4.dp)).clickable {
                    val newMaps = char.campaignData.maps.toMutableList()
                    newMaps.add(TacticalMapData(name = "MAP 0${newMaps.size + 1}"))
                    CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(maps = newMaps)))
                    activeMapIndex = newMaps.size - 1
                }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("+ NEW MAP", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            // THE MAP
            if (currentMap != null) {
                TacticalMapModule(
                    mapData = currentMap,
                    accentColor = accentColor,
                    onUpdateMap = { updatedMap ->
                        val maps = char.campaignData.maps.toMutableList()
                        val idx = maps.indexOfFirst { it.id == updatedMap.id }
                        if (idx != -1) {
                            maps[idx] = updatedMap
                            CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(maps = maps)))
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun QuestRow(quest: Quest, index: Int, char: DndCharacter, accentColor: Color) {
    var expanded by remember { mutableStateOf(quest.isEditing) }
    val bgColor by animateColorAsState(if (quest.isCompleted) Color.White.copy(alpha = 0.02f) else Color.White.copy(alpha = 0.05f))
    val lineColor = if (quest.isCompleted) TextFaded else accentColor

    Column(modifier = Modifier.fillMaxWidth().background(bgColor, RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha=0.05f), RoundedCornerShape(6.dp)).padding(12.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DiamondProficiencyToggle(quest.isCompleted, accentColor) {
                val l = char.campaignData.quests.toMutableList(); l[index] = quest.copy(isCompleted = it)
                CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(quests = l)))
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (quest.isEditing) {
                BasicTextField(value = quest.title, onValueChange = { val l = char.campaignData.quests.toMutableList(); l[index] = quest.copy(title = it); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(quests = l))) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f), decorationBox = { inner -> Box{ if(quest.title.isEmpty()) Text("Quest Title...", color=TextFaded); inner() } })
            } else {
                Text(quest.title.ifEmpty { "Unknown Quest" }, color = if(quest.isCompleted) TextFaded else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textDecoration = if(quest.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
            }
            Icon(if (quest.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp).clickable { val l = char.campaignData.quests.toMutableList(); l[index] = quest.copy(isEditing = !quest.isEditing); expanded = true; CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(quests = l))) })
            if(quest.isEditing) {
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.size(20.dp).clip(CircleShape).clickable { val l = char.campaignData.quests.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(quests = l))) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
            }
        }

        AnimatedVisibility(visible = expanded || quest.isEditing) {
            Column(modifier = Modifier.padding(top = 12.dp, start = 28.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(lineColor.copy(alpha = 0.2f)).padding(bottom = 8.dp))
                Spacer(modifier = Modifier.height(8.dp))
                if (quest.isEditing) {
                    BasicTextField(value = quest.details, onValueChange = { val l = char.campaignData.quests.toMutableList(); l[index] = quest.copy(details = it); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(quests = l))) }, textStyle = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp))
                } else {
                    Text(quest.details.ifEmpty { "No specific details logged." }, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
fun NoteRow(note: CampaignNote, index: Int, char: DndCharacter, accentColor: Color) {
    var expanded by remember { mutableStateOf(note.isEditing) }
    Column(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp)).border(1.dp, Color.White.copy(alpha=0.05f), RoundedCornerShape(6.dp)).padding(12.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.background(Color.Black.copy(alpha=0.3f), CutCornerShape(4.dp)).border(1.dp, Color.White.copy(alpha=0.1f), CutCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                if (note.isEditing) {
                    BasicTextField(value = note.category, onValueChange = { val l = char.campaignData.notes.toMutableList(); l[index] = note.copy(category = it.take(8).uppercase()); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(notes = l))) }, textStyle = TextStyle(color = Color.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Black), cursorBrush = SolidColor(Color.Cyan), modifier = Modifier.width(50.dp))
                } else {
                    Text(note.category, color = Color.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (note.isEditing) {
                BasicTextField(value = note.title, onValueChange = { val l = char.campaignData.notes.toMutableList(); l[index] = note.copy(title = it); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(notes = l))) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f), decorationBox = { inner -> Box{ if(note.title.isEmpty()) Text("Subject...", color=TextFaded); inner() } })
            } else {
                Text(note.title.ifEmpty { "Unknown Entry" }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
            Icon(if (note.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(16.dp).clickable { val l = char.campaignData.notes.toMutableList(); l[index] = note.copy(isEditing = !note.isEditing); expanded = true; CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(notes = l))) })
            if(note.isEditing) {
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.size(20.dp).clip(CircleShape).clickable { val l = char.campaignData.notes.toMutableList(); l.removeAt(index); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(notes = l))) }, contentAlignment = Alignment.Center) { PerfectX(Color.White.copy(alpha = 0.3f)) }
            }
        }
        AnimatedVisibility(visible = expanded || note.isEditing) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                if (note.isEditing) {
                    BasicTextField(value = note.content, onValueChange = { val l = char.campaignData.notes.toMutableList(); l[index] = note.copy(content = it); CharacterDatabase.updateCharacter(char.copy(campaignData = char.campaignData.copy(notes = l))) }, textStyle = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp))
                } else {
                    Text(note.content.ifEmpty { "Data corrupted or empty." }, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
fun TacticalMapModule(mapData: TacticalMapData, accentColor: Color, onUpdateMap: (TacticalMapData) -> Unit) {
    var activeTool by remember { mutableStateOf(MapTool.PAN) }
    // DEFAULT COLOR IS NOW ACCENT (PINK)
    var selectedColor by remember { mutableStateOf(accentColor) }

    val palette = listOf(accentColor, Color.Cyan, Color.Yellow, Color(0xFF00E676), Color.White, Color(0xFFFF3D00))

    // UI rendering state (Fast)
    var localScale by remember(mapData.id) { mutableStateOf(mapData.zoom) }
    var localOffset by remember(mapData.id) { mutableStateOf(Offset(mapData.panX, mapData.panY)) }
    var currentFreehandPath by remember { mutableStateOf<List<Offset>>(emptyList()) }

    // Safely capture the latest state for gestures
    val currentScale by rememberUpdatedState(localScale)
    val currentOffset by rememberUpdatedState(localOffset)
    val currentMapData by rememberUpdatedState(mapData)
    val currentSelectedColor by rememberUpdatedState(selectedColor)

    // Background Image loader
    var bgImage by remember(mapData.imagePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(mapData.imagePath) {
        if (mapData.imagePath.isNotEmpty()) {
            try { bgImage = Image.makeFromEncoded(File(mapData.imagePath).readBytes()).toComposeImageBitmap() }
            catch (e: Exception) { bgImage = null }
        } else { bgImage = null }
    }

    // PERFORMANCE FIX: Debounce database saves to stop UI lag during panning/zooming
    LaunchedEffect(localScale, localOffset) {
        delay(300)
        if (localScale != mapData.zoom || localOffset.x != mapData.panX || localOffset.y != mapData.panY) {
            onUpdateMap(mapData.copy(zoom = localScale, panX = localOffset.x, panY = localOffset.y))
        }
    }

    val gridSize = 40f

    fun screenToLogical(screenOffset: Offset): Offset {
        return Offset((screenOffset.x - currentOffset.x) / currentScale, (screenOffset.y - currentOffset.y) / currentScale)
    }

    // Advanced math to see if a swipe hit a freehand path segment
    fun isPointNearPath(pt: Offset, path: MapPath, threshold: Float): Boolean {
        for (i in 0 until path.points.size - 1) {
            val start = path.points[i]
            val end = path.points[i+1]
            val l2 = (end.x - start.x) * (end.x - start.x) + (end.y - start.y) * (end.y - start.y)
            var t = if (l2 == 0f) 0f else ((pt.x - start.x) * (end.x - start.x) + (pt.y - start.y) * (end.y - start.y)) / l2
            t = t.coerceIn(0f, 1f)
            val projX = start.x + t * (end.x - start.x)
            val projY = start.y + t * (end.y - start.y)
            val dist = kotlin.math.sqrt((pt.x - projX)*(pt.x - projX) + (pt.y - projY)*(pt.y - projY))
            if (dist < threshold) return true
        }
        return false
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))) {

        // TOP BAR
        Column(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                BasicTextField(value = mapData.name, onValueChange = { onUpdateMap(mapData.copy(name = it)) }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.width(150.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MapToolButton("PAN", activeTool == MapTool.PAN, accentColor) { activeTool = MapTool.PAN }
                    MapToolButton("DRAW", activeTool == MapTool.DRAW_LINE, selectedColor) { activeTool = MapTool.DRAW_LINE }
                    MapToolButton("ERASE", activeTool == MapTool.ERASE, Color(0xFFFF4444)) { activeTool = MapTool.ERASE }
                    MapToolButton("PIN", activeTool == MapTool.PIN, selectedColor) { activeTool = MapTool.PIN }
                }
            }

            // TOOL OPTIONS & COLORS
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (activeTool == MapTool.DRAW_LINE || activeTool == MapTool.PIN) {
                        Text("COLOR:", fontSize = 9.sp, color = TextFaded, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            palette.forEach { col ->
                                val isSel = selectedColor == col
                                Box(modifier = Modifier.size(20.dp).background(col.copy(alpha = if(isSel) 1f else 0.5f), CircleShape).border(if(isSel) 2.dp else 1.dp, if(isSel) Color.White else Color.White.copy(alpha=0.3f), CircleShape).clickable { selectedColor = col }, contentAlignment = Alignment.Center) {
                                    if (isSel) Box(modifier = Modifier.size(8.dp).background(Color.Black.copy(alpha=0.4f), CircleShape))
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.background(Color.Black.copy(alpha=0.3f), RoundedCornerShape(4.dp)).border(1.dp, Color.White.copy(alpha=0.1f), RoundedCornerShape(4.dp))) {
                        Box(modifier = Modifier.clickable { localScale = (localScale - 0.2f).coerceAtLeast(0.2f) }.padding(8.dp)) { Text("-", color=Color.White, fontWeight=FontWeight.Black) }
                        Box(modifier = Modifier.padding(8.dp)) { Text("ZOOM", fontSize=9.sp, color=TextFaded) }
                        Box(modifier = Modifier.clickable { localScale = (localScale + 0.2f).coerceAtMost(5f) }.padding(8.dp)) { Text("+", color=Color.White, fontWeight=FontWeight.Black) }
                    }
                    Box(modifier = Modifier.background(Color.White.copy(alpha=0.05f), RoundedCornerShape(4.dp)).border(1.dp, Color.White.copy(alpha=0.2f), RoundedCornerShape(4.dp)).clickable {
                        val newPath = openImagePicker(); if (newPath != null) { onUpdateMap(mapData.copy(imagePath = newPath)) }
                    }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("IMPORT BG", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // CANVAS AREA
        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
            .pointerHoverIcon(if (activeTool == MapTool.PAN) PointerIcon.Hand else PointerIcon.Default)
            .pointerInput(mapData.id) { // Fixes zoom wheel for new maps
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Scroll) {
                            val delta = event.changes.first().scrollDelta.y
                            val zoomFactor = if (delta > 0) 0.9f else 1.1f
                            val newScale = (currentScale * zoomFactor).coerceIn(0.2f, 5f)
                            val scaleRatio = newScale / currentScale
                            val centroid = event.changes.first().position

                            localOffset = currentOffset + (currentOffset - centroid) * (scaleRatio - 1f)
                            localScale = newScale
                        }
                    }
                }
            }
            // CRITICAL FIX: mapData.id ensures switching maps resets the gesture logic completely
            .pointerInput(activeTool, mapData.id) {
                if (activeTool == MapTool.PAN) {
                    detectTransformGestures { centroid: Offset, pan: Offset, zoom: Float, _ ->
                        val newScale = (currentScale * zoom).coerceIn(0.2f, 5f)
                        val scaleRatio = newScale / currentScale
                        // Added * 1.5f for faster panning
                        val speedAdjustedPan = Offset(pan.x * 1.5f, pan.y * 1.5f)

                        localOffset = currentOffset + speedAdjustedPan + (currentOffset - centroid) * (scaleRatio - 1f)
                        localScale = newScale
                    }
                } else if (activeTool == MapTool.DRAW_LINE) {
                    detectDragGestures(
                        onDragStart = { rawStart: Offset -> currentFreehandPath = listOf(screenToLogical(rawStart)) },
                        onDrag = { change: PointerInputChange, _: Offset ->
                            val newPoint = screenToLogical(change.position)
                            currentFreehandPath = currentFreehandPath + newPoint
                        },
                        onDragEnd = {
                            if (currentFreehandPath.size > 1) {
                                val newPath = MapPath(points = currentFreehandPath, color = currentSelectedColor)
                                onUpdateMap(currentMapData.copy(paths = currentMapData.paths + newPath))
                            }
                            currentFreehandPath = emptyList()
                        }
                    )
                } else if (activeTool == MapTool.ERASE) {
                    // SWIPE TO ERASE
                    detectDragGestures { change, _ ->
                        val logTap = screenToLogical(change.position)
                        val eraseThreshold = 25f / currentScale
                        // Only erases paths, totally ignores pins for safety!
                        val updatedPaths = currentMapData.paths.filterNot { isPointNearPath(logTap, it, eraseThreshold) }
                        if (updatedPaths.size != currentMapData.paths.size) {
                            onUpdateMap(currentMapData.copy(paths = updatedPaths))
                        }
                    }
                } else if (activeTool == MapTool.PIN) {
                    detectTapGestures(onTap = { tap: Offset ->
                        val logTap = screenToLogical(tap)
                        val newPin = MapPin(position = logTap, color = currentSelectedColor, isEditing = true)
                        onUpdateMap(currentMapData.copy(pins = currentMapData.pins + newPin))
                        activeTool = MapTool.PAN
                    })
                }
            }
        ) {

            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer(
                scaleX = localScale, scaleY = localScale,
                translationX = localOffset.x, translationY = localOffset.y,
                transformOrigin = TransformOrigin(0f, 0f)
            )) {

                bgImage?.let { bmp -> drawImage(image = bmp, topLeft = Offset.Zero) }

                val startX = ((-localOffset.x) / localScale / gridSize).toInt() - 2
                val startY = ((-localOffset.y) / localScale / gridSize).toInt() - 2
                for (i in 0..50) {
                    val lx = (startX + i) * gridSize
                    val ly = (startY + i) * gridSize
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(lx, -10000f), Offset(lx, 10000f), 1f/localScale)
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(-10000f, ly), Offset(10000f, ly), 1f/localScale)
                }

                // Smoothly draw saved paths
                mapData.paths.forEach { path ->
                    for (i in 0 until path.points.size - 1) {
                        drawLine(path.color, path.points[i], path.points[i+1], path.width.dp.toPx() / localScale, StrokeCap.Round)
                    }
                }

                // Draw active drawing path
                if (currentFreehandPath.size > 1) {
                    for (i in 0 until currentFreehandPath.size - 1) {
                        drawLine(selectedColor.copy(alpha=0.7f), currentFreehandPath[i], currentFreehandPath[i+1], 3.dp.toPx() / localScale, StrokeCap.Round)
                    }
                }
            }

            mapData.pins.forEach { pin ->
                val screenX = (pin.position.x * localScale) + localOffset.x
                val screenY = (pin.position.y * localScale) + localOffset.y

                Box(modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(screenX.toInt() - 12.dp.toPx().toInt(), screenY.toInt() - 12.dp.toPx().toInt()) }) {
                    TacticalPinView(pin, onUpdate = { newPin ->
                        val newPins = mapData.pins.toMutableList()
                        val i = newPins.indexOfFirst{ it.id == pin.id }
                        if (i != -1) { newPins[i] = newPin; onUpdateMap(mapData.copy(pins = newPins)) }
                    }, onDelete = {
                        val newPins = mapData.pins.filterNot { it.id == pin.id }
                        onUpdateMap(mapData.copy(pins = newPins))
                    })
                }
            }
        }
    }
}

@Composable
fun TacticalPinView(pin: MapPin, onUpdate: (MapPin) -> Unit, onDelete: () -> Unit) {
    var showPopup by remember { mutableStateOf(pin.isEditing) }
    var confirmDelete by remember { mutableStateOf(false) } // DELETE SAFETY STATE

    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(initialValue = 1f, targetValue = 2.5f, animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Restart))
    val pulseAlpha by infiniteTransition.animateFloat(initialValue = 0.8f, targetValue = 0f, animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Restart))

    Box(modifier = Modifier.wrapContentSize()) {

        Box(modifier = Modifier.size(24.dp).clickable { showPopup = !showPopup; confirmDelete = false }, contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.size(16.dp).scale(pulseScale).border(1.dp, pin.color.copy(alpha = pulseAlpha), CircleShape))
            Box(modifier = Modifier.size(8.dp).background(pin.color, CircleShape).border(1.dp, Color.Black, CircleShape))
        }

        AnimatedVisibility(visible = showPopup, modifier = Modifier.padding(start = 24.dp, top = 24.dp).width(200.dp).zIndex(10f)) {
            Column(modifier = Modifier.background(Color.Black.copy(alpha = 0.9f), CutCornerShape(topEnd = 8.dp, bottomStart = 8.dp)).border(1.dp, pin.color.copy(alpha=0.5f), CutCornerShape(topEnd = 8.dp, bottomStart = 8.dp)).padding(12.dp)) {

                if (confirmDelete) {
                    // SAFETY DIALOG
                    Text("DELETE PIN?", color = Color(0xFFFF4444), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.background(Color.White.copy(alpha=0.1f), RoundedCornerShape(4.dp)).clickable { confirmDelete = false }.padding(horizontal = 12.dp, vertical = 4.dp)) { Text("NO", fontSize = 10.sp, color = Color.White) }
                        Box(modifier = Modifier.background(Color(0xFFFF4444).copy(alpha=0.3f), RoundedCornerShape(4.dp)).border(1.dp, Color(0xFFFF4444), RoundedCornerShape(4.dp)).clickable { onDelete() }.padding(horizontal = 12.dp, vertical = 4.dp)) { Text("YES", fontSize = 10.sp, color = Color(0xFFFF4444), fontWeight = FontWeight.Bold) }
                    }
                } else {
                    // STANDARD VIEW
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        if (pin.isEditing) {
                            BasicTextField(value = pin.title, onValueChange = { onUpdate(pin.copy(title = it)) }, textStyle = TextStyle(color = pin.color, fontSize = 12.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(pin.color), modifier = Modifier.weight(1f))
                        } else {
                            Text(pin.title, color = pin.color, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if(pin.isEditing) Icons.Default.ArrowBack else Icons.Default.Edit, null, tint = TextFaded, modifier = Modifier.size(14.dp).clickable { onUpdate(pin.copy(isEditing = !pin.isEditing)) })
                            if (pin.isEditing) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).clickable { confirmDelete = true }, contentAlignment = Alignment.Center) { PerfectX(Color(0xFFFF4444)) }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha=0.2f)).padding(vertical = 4.dp))

                    if (pin.isEditing) {
                        BasicTextField(value = pin.details, onValueChange = { onUpdate(pin.copy(details = it)) }, textStyle = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 30.dp), decorationBox = { inner -> Box{ if(pin.details.isEmpty()) Text("Notes...", color=TextFaded, fontSize=10.sp); inner() } })
                    } else {
                        if (pin.details.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(pin.details, color = Color.White.copy(alpha=0.8f), fontSize = 10.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapToolButton(label: String, isActive: Boolean, activeColor: Color, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val isHovered by src.collectIsHoveredAsState()
    val bgColor by animateColorAsState(if(isActive) activeColor.copy(alpha=0.2f) else if(isHovered) Color.White.copy(alpha=0.1f) else Color.Transparent)
    val borderColor by animateColorAsState(if(isActive) activeColor else if(isHovered) Color.White.copy(alpha=0.3f) else Color.White.copy(alpha=0.1f))

    Box(modifier = Modifier.background(bgColor, RoundedCornerShape(4.dp)).border(1.dp, borderColor, RoundedCornerShape(4.dp)).hoverable(src).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Black, color = if(isActive) activeColor else Color.White.copy(alpha = 0.7f), letterSpacing = 1.sp)
    }
}

// Place this at the VERY BOTTOM of DndCharacterSheet.kt, outside of any composables!
fun openImagePicker(): String? {
    // 1. Create the native OS file dialog
    val dialog = java.awt.FileDialog(null as java.awt.Frame?, "Select Map Image", java.awt.FileDialog.LOAD)

    // 2. Set the file filter
    dialog.file = "*.png;*.jpg;*.jpeg"
    dialog.isVisible = true

    // 3. Safely grab the results and force them to be Strings
    val file = dialog.file as? String
    val dir = dialog.directory as? String

    // 4. Return the combined absolute path
    return if (file != null && dir != null) {
        java.io.File(dir, file).absolutePath
    } else {
        null
    }
}