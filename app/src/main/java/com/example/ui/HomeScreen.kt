package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BotDifficulty
import com.example.model.CameraPerspective
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.OperatorSkin
import com.example.model.Team
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import com.example.ui.theme.ArmorBorder
import com.example.ui.theme.ArmorSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MythicGold
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VanguardBlue
import com.example.ui.theme.VoidObsidian
import kotlin.math.sin

private data class LobbyEmber(val xFrac: Float, val speed: Float, val phase: Float, val radius: Float)

@Composable
fun HomeScreen(
    selectedWeapon: WeaponType,
    selectedDifficulty: BotDifficulty,
    selectedTeam: Team,
    selectedScoreLimit: Int,
    settings: GameSettings,
    onSelectWeapon: (WeaponType) -> Unit,
    onSelectSkin: (WeaponSkin) -> Unit,
    onSelectOperator: (OperatorSkin) -> Unit,
    onSelectMap: (GameMapId) -> Unit,
    onUpdatePlayerName: (String) -> Unit,
    onTogglePerspective: () -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onSelectTeam: (Team) -> Unit,
    onSelectScoreLimit: (Int) -> Unit,
    onDeployOffline: () -> Unit,
    onOpenHotspot: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeOperator = settings.operatorSkin
    val activeMap = settings.selectedMap
    val activeSkin = settings.skinFor(selectedWeapon)
    val weaponSkins = remember(selectedWeapon) { WeaponSkin.forWeapon(selectedWeapon) }
    val activeWeaponImg = if (selectedWeapon == WeaponType.SNIPER) {
        R.drawable.weapon_sniper_lotus
    } else {
        R.drawable.weapon_shotgun_devil
    }

    var showNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(settings.playerName) { mutableStateOf(settings.playerName) }

    val infiniteTransition = rememberInfiniteTransition(label = "lobby_embers")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_cycle"
    )
    val embers = remember {
        List(18) { idx ->
            LobbyEmber(
                xFrac = ((idx * 41 + 11) % 100) / 100f,
                speed = 0.55f + (idx % 5) * 0.2f,
                phase = (idx * 0.17f) % 1f,
                radius = 1.6f + (idx % 3) * 0.9f
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
    ) {
        // Full-bleed Warzone Backdrop with smoked glass readability scrim
        Image(
            painter = painterResource(R.drawable.img_lobby_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.38f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xCC090C12),
                            activeOperator.uiAccent.copy(alpha = 0.14f),
                            Color(0xEB07090E)
                        )
                    )
                )
        )

        // Subtle atmospheric embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            embers.forEach { e ->
                val yProg = (e.phase + animProgress * e.speed) % 1f
                val y = h * (1f - yProg)
                val drift = sin((yProg * 6.283f + e.phase * 10f).toDouble()).toFloat() * 14f
                val x = w * e.xFrac + drift
                val alpha = (sin(yProg * Math.PI).toFloat()).coerceIn(0f, 1f) * 0.45f
                drawCircle(
                    color = activeOperator.uiAccent.copy(alpha = alpha),
                    radius = e.radius * 2.0f,
                    center = Offset(x, y)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // === TOP BAR: Clean Identity, Custom Name Editor, View Toggle & Settings ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.call_of_fire_icon_1795866606194),
                        contentDescription = "Call of Fire",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.4.dp, MythicGold.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    )
                    Column {
                        Text(
                            text = "CALL OF FIRE",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            letterSpacing = 2.0.sp
                        )
                        Text(
                            text = "${activeMap.displayName} • ${settings.targetFps} FPS • GYRO ${settings.gyroMode.label.uppercase()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = TextSecondary
                        )
                    }

                    // Editable Player Callsign Pill right in Lobby!
                    Surface(
                        modifier = Modifier
                            .clickable {
                                draftName = settings.playerName
                                showNameDialog = true
                            }
                            .testTag("lobby_name_button"),
                        color = Color(0xB3121822),
                        border = BorderStroke(1.2.dp, activeOperator.uiAccent.copy(alpha = 0.75f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MythicGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = settings.playerName,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Icon(Icons.Default.Edit, contentDescription = "Edit Callsign", tint = TextSecondary, modifier = Modifier.size(12.dp))
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isTpp = settings.cameraPerspective == CameraPerspective.THIRD_PERSON
                    Surface(
                        modifier = Modifier
                            .clickable { onTogglePerspective() }
                            .testTag("lobby_perspective_button"),
                        color = if (isTpp) MythicGold.copy(alpha = 0.18f) else VanguardBlue.copy(alpha = 0.18f),
                        border = BorderStroke(1.2.dp, if (isTpp) MythicGold else VanguardBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = if (isTpp) MythicGold else VanguardBlue, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (isTpp) "3RD PERSON" else "1ST PERSON",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTpp) MythicGold else VanguardBlue
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xC0121720))
                            .border(1.dp, ArmorBorder, RoundedCornerShape(10.dp))
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextPrimary
                        )
                    }
                }
            }

            // === MAIN CLEAN 2-COLUMN LOBBY BODY ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT / CENTER: Operator Hero Stage + Compact Weapon Loadout Dock
                Column(
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Operator Centerpiece Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xB80E131B))
                            .border(1.6.dp, activeOperator.uiAccent.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    ) {
                        val (opDrawable, opTint) = operatorDrawableAndTint(activeOperator)
                        Image(
                            painter = painterResource(opDrawable),
                            contentDescription = "${activeOperator.opName} ${activeOperator.title}",
                            contentScale = ContentScale.Crop,
                            colorFilter = opTint,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xAA070A0F),
                                            Color(0x18000000),
                                            Color(0xEE070A0F)
                                        )
                                    )
                                )
                        )

                        // Top-left Operator Nameplate
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = activeOperator.uiAccent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = activeOperator.opName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    letterSpacing = 1.6.sp
                                )
                            }
                            Text(
                                text = activeOperator.title.uppercase(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = activeOperator.uiAccent
                            )
                        }

                        // Top-right Active Squad Badge
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            color = VoidObsidian.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, selectedTeam.accent),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = selectedTeam.accent, modifier = Modifier.size(13.dp))
                                Text(
                                    text = selectedTeam.label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = selectedTeam.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Bottom Operator Selection Carousel (7 Operators)
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(10.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OperatorSkin.entries.forEach { op ->
                                val selected = op == activeOperator
                                val (thumbRes, thumbTint) = operatorDrawableAndTint(op)
                                Surface(
                                    modifier = Modifier
                                        .clickable { onSelectOperator(op) }
                                        .testTag("operator_${op.name.lowercase()}"),
                                    color = if (selected) op.uiAccent.copy(alpha = 0.28f) else VoidObsidian.copy(alpha = 0.82f),
                                    border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) op.uiAccent else ArmorBorder),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(thumbRes),
                                            contentDescription = op.opName,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = thumbTint,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .border(1.dp, op.uiAccent.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                                        )
                                        Column {
                                            Text(
                                                text = op.opName,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) TextPrimary else TextSecondary
                                            )
                                            Text(
                                                text = op.title,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 8.sp,
                                                color = if (selected) op.uiAccent else TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact Sleek Weapon & Skin Bar (Zero Clutter)
                    Surface(
                        color = Color(0xCC111620),
                        border = BorderStroke(1.2.dp, activeSkin.uiAccent.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(activeWeaponImg),
                                contentDescription = selectedWeapon.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, activeSkin.uiAccent, RoundedCornerShape(8.dp))
                            )

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WeaponType.entries.forEach { weapon ->
                                        val active = weapon == selectedWeapon
                                        Surface(
                                            modifier = Modifier
                                                .clickable { onSelectWeapon(weapon) }
                                                .testTag("weapon_card_${weapon.name.lowercase()}"),
                                            color = if (active) activeSkin.uiAccent.copy(alpha = 0.25f) else VoidObsidian,
                                            border = BorderStroke(1.dp, if (active) activeSkin.uiAccent else ArmorBorder),
                                            shape = RoundedCornerShape(7.dp)
                                        ) {
                                            Text(
                                                text = if (weapon == WeaponType.SNIPER) "DL-Q33 SNIPER" else "KRM-262 SHOTGUN",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) TextPrimary else TextSecondary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    weaponSkins.forEach { skin ->
                                        val sel = skin == activeSkin
                                        Surface(
                                            modifier = Modifier
                                                .clickable { onSelectSkin(skin) }
                                                .testTag("skin_${skin.name.lowercase()}"),
                                            color = if (sel) skin.uiAccent.copy(alpha = 0.24f) else VoidObsidian,
                                            border = BorderStroke(1.dp, if (sel) skin.uiAccent else ArmorBorder),
                                            shape = RoundedCornerShape(7.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(skin.uiAccent)
                                                )
                                                Text(
                                                    text = skin.skinName.uppercase(),
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sel) TextPrimary else TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // RIGHT PANEL: 5 Realistic Maps + Team/Bot Controls + Deploy
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Map Header + Target Kills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = activeMap.accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "SELECT MAP (5 ARENAS)",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clickable {
                                    val next = when (selectedScoreLimit) {
                                        30 -> 40
                                        40 -> 50
                                        else -> 30
                                    }
                                    onSelectScoreLimit(next)
                                }
                                .testTag("score_limit_button"),
                            color = ArmorSurface,
                            border = BorderStroke(1.dp, MythicGold.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "GOAL: $selectedScoreLimit KILLS",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MythicGold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // 5 Playable Realistic Map Cards Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameMapId.entries.forEach { map ->
                            val selected = map == activeMap
                            Surface(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clickable { onSelectMap(map) }
                                    .testTag("map_card_${map.name.lowercase()}"),
                                color = if (selected) map.accent.copy(alpha = 0.20f) else TacticalSlate.copy(alpha = 0.90f),
                                border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) map.accent else ArmorBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = map.modeTag,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = map.accent
                                    )
                                    Text(
                                        text = map.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = map.subtitle,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        color = TextMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Team Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Team.entries.forEach { team ->
                            val active = team == selectedTeam
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectTeam(team) }
                                    .testTag("team_${team.name.lowercase()}"),
                                color = if (active) team.accent.copy(alpha = 0.22f) else TacticalSlate.copy(alpha = 0.88f),
                                border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) team.accent else ArmorBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = team.label, tint = team.accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(team.label, style = MaterialTheme.typography.labelLarge, color = if (active) team.accent else TextSecondary)
                                }
                            }
                        }
                    }

                    // Bot Difficulty Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BotDifficulty.entries.forEach { diff ->
                            val active = diff == selectedDifficulty
                            Surface(
                                modifier = Modifier
                                    .clickable { onSelectDifficulty(diff) }
                                    .testTag("difficulty_${diff.name.lowercase()}"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) diff.accent.copy(alpha = 0.22f) else TacticalSlate.copy(alpha = 0.88f),
                                border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) diff.accent else ArmorBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = diff.label.uppercase(),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) diff.accent else TextPrimary
                                    )
                                    Text(
                                        text = "${(diff.reactionDelaySec * 1000).toInt()}ms",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f, fill = false))

                    // Primary Deploy 5v5 CTA
                    Button(
                        onClick = onDeployOffline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("deploy_offline_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("DEPLOY 5V5 • ${activeMap.displayName}", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onOpenHotspot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hotspot_mp_button"),
                        border = BorderStroke(1.5.dp, VanguardBlue),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = VanguardBlue.copy(alpha = 0.14f),
                            contentColor = VanguardBlue
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("HOTSPOT 5V5 LAN", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (showNameDialog) {
            AlertDialog(
                onDismissRequest = { showNameDialog = false },
                containerColor = TacticalSlate,
                title = {
                    Text("OPERATOR CALLSIGN", style = MaterialTheme.typography.titleLarge, color = MythicGold)
                },
                text = {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= 16) draftName = it },
                        singleLine = true,
                        label = { Text("Custom Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MythicGold,
                            unfocusedBorderColor = ArmorBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_name_input")
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onUpdatePlayerName(draftName.trim())
                            showNameDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire),
                        modifier = Modifier.testTag("lobby_name_save")
                    ) {
                        Text("SAVE", style = MaterialTheme.typography.labelLarge)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNameDialog = false }) {
                        Text("CANCEL", color = TextSecondary)
                    }
                }
            )
        }
    }
}

private fun operatorDrawableAndTint(op: OperatorSkin): Pair<Int, ColorFilter?> = when (op) {
    OperatorSkin.GHOST_ETERNAL -> R.drawable.img_op_ghost to null
    OperatorSkin.SIREN_VALKYRIE -> R.drawable.img_op_siren to null
    OperatorSkin.LAZARUS_INFERNO -> R.drawable.img_op_lazarus to null
    OperatorSkin.SPECTRE_CYBER -> R.drawable.img_op_spectre to null
    OperatorSkin.TEMPLAR_KNIGHT -> R.drawable.img_op_lazarus to ColorFilter.tint(MythicGold.copy(alpha = 0.35f), BlendMode.SrcAtop)
    OperatorSkin.RONIN_JADE -> R.drawable.img_op_lazarus to ColorFilter.tint(TacticalGreen.copy(alpha = 0.38f), BlendMode.SrcAtop)
    OperatorSkin.SPEC_OPS_VANGUARD -> R.drawable.img_op_ghost to ColorFilter.tint(Color(0x55475569), BlendMode.SrcAtop)
}
