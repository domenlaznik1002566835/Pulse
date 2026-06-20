// composeApp/src/jvmMain/kotlin/com/pulse/app/dnd/DndMenuScreen.kt
package com.pulse.app.dnd

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import java.util.UUID

val LocalDarkGlassHex = Color(0x66222222)

data class SkillData(val value: String = "+0", val isProficient: Boolean = false)

enum class SpellType { DAMAGE, CONTROL, UTILITY, ROLEPLAY }
enum class CurrencyType { CP, SP, EP, GP, PP }

data class WeaponItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "New Weapon", val atkBonus: String = "+0", val damage: String = "1d4",
    val dmgType: String = "Slashing", val isEquipped: Boolean = false, val isEditing: Boolean = false
)

data class SpellItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "New Spell", val type: SpellType = SpellType.DAMAGE,
    val desc: String = "Enter spell details here...", val level: Int = 0,
    val isEditing: Boolean = false
)

data class ConsumableItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Health Potion", val amount: Int = 1, val effect: String = "2d4+2 HP",
    val isEditing: Boolean = false
)

data class SpecialAbility(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val maxUses: String = "1",
    val used: Int = 0,
    val isEditing: Boolean = false,
    val resetsOnLongRest: Boolean = true
)

data class InventoryItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "New Item", val category: String = "Gear", val amount: String = "1",
    val isEditing: Boolean = false
)

data class SpellSlotData(val max: String = "0", val used: Int = 0)

data class DndCharacter(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "", val charClass: String = "", val level: String = "1",
    val race: String = "", val background: String = "", val alignment: String = "", val xp: String = "0",

    val conditions: List<String> = emptyList(),

    val str: String = "10", val dex: String = "10", val con: String = "10",
    val int: String = "10", val wis: String = "10", val cha: String = "10",

    val saveStr: SkillData = SkillData(), val saveDex: SkillData = SkillData(), val saveCon: SkillData = SkillData(),
    val saveInt: SkillData = SkillData(), val saveWis: SkillData = SkillData(), val saveCha: SkillData = SkillData(),

    val acrobatics: SkillData = SkillData(), val animalHandling: SkillData = SkillData(), val arcana: SkillData = SkillData(),
    val athletics: SkillData = SkillData(), val deception: SkillData = SkillData(), val history: SkillData = SkillData(),
    val insight: SkillData = SkillData(), val intimidation: SkillData = SkillData(), val investigation: SkillData = SkillData(),
    val medicine: SkillData = SkillData(), val nature: SkillData = SkillData(), val perception: SkillData = SkillData(),
    val performance: SkillData = SkillData(), val persuasion: SkillData = SkillData(), val religion: SkillData = SkillData(),
    val sleightOfHand: SkillData = SkillData(), val stealth: SkillData = SkillData(), val survival: SkillData = SkillData(),

    val hpMax: String = "10", val hpCurrent: String = "10", val hpTemp: String = "0",
    val armorClass: String = "10", val initiative: String = "0", val speed: String = "30",

    val hitDice: String = "1d8", val hitDiceUsed: Int = 0,
    val deathSaveSuccesses: Int = 0, val deathSaveFailures: Int = 0,

    val inspiration: String = "0", val profBonus: String = "+2", val passiveWisdom: String = "10",

    val age: String = "", val height: String = "", val weight: String = "",
    val eyes: String = "", val skin: String = "", val hair: String = "",
    val traits: String = "", val ideals: String = "", val bonds: String = "", val flaws: String = "",
    val features: String = "", val proficiencies: String = "",

    val food: String = "5", val water: String = "5",

    val spellAbility: String = "INT", val spellSaveDc: String = "10", val spellAtkBonus: String = "+2",

    val weaponList: List<WeaponItem> = listOf(WeaponItem(name = "Longsword", atkBonus = "+5", damage = "1d8+3", dmgType = "Slashing", isEquipped = true)),
    val spellList: List<SpellItem> = emptyList(),
    val spellSlotsMap: Map<Int, SpellSlotData> = (1..9).associateWith { SpellSlotData() },
    var combatNotes: String = "",
    var animationsEnabled: Boolean = true,

    val consumablesList: List<ConsumableItem> = listOf(ConsumableItem(name = "Potion of Healing", amount = 3, effect = "Heals 2d4+2 HP")),
    val specialAbilitiesList: List<SpecialAbility> = emptyList(),
    val inventoryList: List<InventoryItem> = listOf(InventoryItem(name = "50ft Rope", category = "Gear", amount = "1")),

    val cp: String = "0", val sp: String = "0", val ep: String = "0", val gp: String = "15", val pp: String = "0",

    val isNewButton: Boolean = false,

    val backstory: String = "",
    val activeDirectives: String = "",
    val timeline: List<TimelineEvent> = emptyList(),
    val factions: List<FactionItem> = emptyList(),

    val campaignData: CampaignData = CampaignData()
)

data class TimelineEvent(
    val id: String = java.util.UUID.randomUUID().toString(),
    val year: String = "",
    val description: String = "",
    val isEditing: Boolean = false
)

data class FactionItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val affinity: Float = 0f, // Range: -100f (Hostile) to 100f (Allied)
    val notes: String = "",
    val isEditing: Boolean = false
)

// --- CAMPAIGN & MAP DATA MODELS ---
data class CampaignNote(val id: String = java.util.UUID.randomUUID().toString(), val title: String = "", val content: String = "", val category: String = "NPC", val isEditing: Boolean = false)
data class Quest(val id: String = java.util.UUID.randomUUID().toString(), val title: String = "", val details: String = "", val isCompleted: Boolean = false, val isEditing: Boolean = false)

// UPGRADED: Now stores a list of points for smooth freehand drawing
data class MapPath(val id: String = java.util.UUID.randomUUID().toString(), val points: List<Offset>, val color: Color = Color.Cyan, val width: Float = 3f)

data class MapPin(val id: String = java.util.UUID.randomUUID().toString(), val position: Offset, val title: String = "New Intel", val details: String = "", val color: Color = Color.Yellow, val isEditing: Boolean = false)

data class TacticalMapData(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Sector Alpha",
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f,
    val imagePath: String = "",
    val paths: List<MapPath> = emptyList(), // REPLACED 'lines' with 'paths'
    val pins: List<MapPin> = emptyList()
)

data class CampaignData(
    val mainObjective: String = "",
    val quests: List<Quest> = emptyList(),
    val notes: List<CampaignNote> = emptyList(),
    val maps: List<TacticalMapData> = listOf(TacticalMapData())
)

object CharacterDatabase {
    private val _roster = mutableStateListOf(
        DndCharacter(name = "Valerius Bloodbane", charClass = "Paladin", level = "5", hpMax = "45", hpCurrent = "45", str = "16", conditions = listOf("Aura of Protection")),
        DndCharacter(name = "Elara Moonwhisper", charClass = "Rogue", level = "4", hpMax = "32", hpCurrent = "28", dex = "18", conditions = emptyList())
    )
    val roster: List<DndCharacter> get() = _roster
    fun saveCharacter(newChar: DndCharacter) { _roster.add(0, newChar) }
    fun getCharacter(id: String): DndCharacter? { return _roster.find { it.id == id } }
    fun updateCharacter(updatedChar: DndCharacter) { val i = _roster.indexOfFirst { it.id == updatedChar.id }; if (i != -1) _roster[i] = updatedChar }
}

@Composable
fun DndMenuScreen(onNavigateBack: () -> Unit, onCreateNew: () -> Unit, onOpenCharacter: (String) -> Unit) {
    val accentColor = Color(0xFFDE004E)
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(150); isVisible = true }
    val gridItems = listOf(DndCharacter(name = "CREATE NEW", isNewButton = true)) + CharacterDatabase.roster

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.padding(start = 48.dp, top = 24.dp, bottom = 32.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)).clickable { onNavigateBack() }.border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp)) }
            Spacer(modifier = Modifier.width(24.dp))
            Column {
                Text("D&D 5e // MODULE", fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = accentColor)
                Text("Character Vault", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
        LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 280.dp), contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 24.dp, bottom = 48.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(gridItems) { index, char ->
                val interactionSource = remember { MutableInteractionSource() }
                val isHovered by interactionSource.collectIsHoveredAsState()
                var cardVisible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(200L + (index * 100L)); cardVisible = true }
                AnimatedVisibility(visible = cardVisible, enter = fadeIn(tween(600)) + slideInVertically { 50 }, modifier = Modifier.zIndex(if (isHovered) 1f else 0f)) {
                    CharacterGlassCard(char, accentColor, interactionSource, isHovered, onClick = { if (char.isNewButton) onCreateNew() else onOpenCharacter(char.id) })
                }
            }
        }
    }
}

@Composable
fun CharacterGlassCard(character: DndCharacter, accentColor: Color, interactionSource: MutableInteractionSource, isHovered: Boolean, onClick: () -> Unit, radius: Dp = 16.dp) {
    val scale by animateFloatAsState(if (isHovered) 1.05f else 1.0f, tween(300, easing = FastOutSlowInEasing))
    val borderAlpha by animateFloatAsState(if (isHovered) 0.5f else 0.1f, tween(300))
    val shineOffset by animateFloatAsState(if (isHovered) 1000f else -500f, tween(if (isHovered) 1500 else 400))

    Box(modifier = Modifier.fillMaxWidth().height(160.dp).scale(scale)) {
        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(radius)).clickable(interactionSource = interactionSource, indication = null, onClick = onClick)) {
            Surface(color = LocalDarkGlassHex, modifier = Modifier.fillMaxSize()) { }
            if (character.isNewButton) {
                Canvas(modifier = Modifier.fillMaxSize()) { drawRoundRect(color = Color.White.copy(alpha = borderAlpha), size = size, cornerRadius = CornerRadius(radius.toPx()), style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 20f)))) }
                Column(modifier = Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    Text("+", fontSize = 48.sp, color = Color.White.copy(alpha = if (isHovered) 0.8f else 0.3f))
                    Text(character.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize().alpha(0.3f)) { drawRect(Brush.linearGradient(listOf(accentColor.copy(alpha = 0.2f), Color.Transparent))) }
                Canvas(modifier = Modifier.fillMaxSize()) { drawRect(brush = Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.08f), Color.Transparent), start = Offset(shineOffset, 0f), end = Offset(shineOffset + 300f, size.height))) }
                Canvas(modifier = Modifier.fillMaxSize()) { drawRoundRect(color = Color.White.copy(alpha = borderAlpha), size = size, cornerRadius = CornerRadius(radius.toPx()), style = Stroke(width = if (isHovered) 1.5.dp.toPx() else 1.dp.toPx())) }
                Column(modifier = Modifier.fillMaxSize().padding(24.dp), Arrangement.Bottom) {
                    Text(character.name.ifBlank { "Unnamed" }, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Level ${character.level} ${character.charClass}", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                    Text("HP: ${character.hpCurrent}/${character.hpMax}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accentColor.copy(alpha = 0.8f))
                }
            }
        }
    }
}