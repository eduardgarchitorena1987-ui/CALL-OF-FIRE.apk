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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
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
import com.example.model.OperatorTier
import com.example.model.Team
import com.example.model.WeaponFinishTier
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import com.example.ui.theme.ArmorBorder
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MythicGold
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
    onSelectSecondaryWeapon: (WeaponType) -> Unit,
    onSelectFinishTier: (WeaponFinishTier) -> Unit,
    onSelectOperatorTier: (OperatorTier) -> Unit,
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
    val primaryAppearance = settings.resolveWeaponAppearance(settings.primaryWeapon)
    val secondaryAppearance = settings.resolveWeaponAppearance(settings.secondaryWeapon)
    val (heroDrawable, heroTint) = operatorDrawableAndTint(activeOperator)

    var showNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(settings.playerName) { mutableStateOf(settings.playerName) }
    var showGunsmithModal by remember { mutableStateOf(false) }
    var showOperatorsModal by remember { mutableStateOf(false) }
    var showMapsModal by remember { mutableStateOf(false) }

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
        List(16) { idx ->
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
        // 1. CODM-style Atmospheric Warzone Backdrop
        Image(
            painter = painterResource(R.drawable.img_lobby_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f)
        )

        // 2. Center Full-Height Hero Operator Stage (only 1 portrait loaded to stay lightweight & crash-free)
        Image(
            painter = painterResource(heroDrawable),
            contentDescription = "${activeOperator.opName} ${activeOperator.title}",
            contentScale = ContentScale.Crop,
            colorFilter = heroTint,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.56f)
                .align(Alignment.Center)
                .alpha(0.92f)
        )

        // Side & vertical edge blending scrims for sharp text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xE007090F),
                        0.28f to Color(0x5207090F),
                        0.50f to activeOperator.uiAccent.copy(alpha = 0.10f),
                        0.74f to Color(0x5A07090F),
                        1.0f to Color(0xEA07090F)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xCC06080E),
                        0.22f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to Color(0xF005070B)
                    )
                )
        )

        // Subtle animated embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            embers.forEach { e ->
                val yProg = (e.phase + animProgress * e.speed) % 1f
                val y = h * (1f - yProg)
                val drift = sin((yProg * 6.283f + e.phase * 10f).toDouble()).toFloat() * 14f
                val x = w * e.xFrac + drift
                val alpha = (sin(yProg * Math.PI).toFloat()).coerceIn(0f, 1f) * 0.42f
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
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // === TOP BAR (CODM Style: Profile + LV 61 + C/CP on Left | 1P/3P + Settings on Right) ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Profile + Editable Callsign Pill
                    Surface(
                        modifier = Modifier
                            .clickable {
                                draftName = settings.playerName
                                showNameDialog = true
                            }
                            .testTag("lobby_name_button"),
                        color = Color(0xBF0E131D),
                        border = BorderStroke(1.2.dp, MythicGold.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(heroDrawable),
                                contentDescription = settings.playerName,
                                contentScale = ContentScale.Crop,
                                colorFilter = heroTint,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .border(1.dp, activeOperator.uiAccent, RoundedCornerShape(5.dp))
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = settings.playerName,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Name", tint = MythicGold, modifier = Modifier.size(11.dp))
                                }
                                Text(
                                    text = "CALL OF FIRE • ${settings.targetFps} FPS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    // Gold Diamond Level Badge (LV 61)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .rotate(45f)
                            .background(Color(0xD91A160B), RoundedCornerShape(5.dp))
                            .border(1.5.dp, MythicGold, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.rotate(-45f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("LV", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = MythicGold)
                            Text("61", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }

                    // CODM Currency Pills (C & CP)
                    Surface(
                        color = Color(0xB30D121B),
                        border = BorderStroke(1.dp, ArmorBorder),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("C 74,015", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("CP 2,400", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MythicGold)
                        }
                    }
                }

                // Right Controls: 1P/3P Toggle + Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isTpp = settings.cameraPerspective == CameraPerspective.THIRD_PERSON
                    Surface(
                        modifier = Modifier
                            .clickable { onTogglePerspective() }
                            .testTag("lobby_perspective_button"),
                        color = if (isTpp) MythicGold.copy(alpha = 0.22f) else VanguardBlue.copy(alpha = 0.20f),
                        border = BorderStroke(1.2.dp, if (isTpp) MythicGold else VanguardBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xC810151F))
                            .border(1.dp, ArmorBorder, RoundedCornerShape(8.dp))
                            .testTag("settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextPrimary)
                    }
                }
            }

            // === 3-ZONE CODM LOBBY BODY (Left Rail | Center Hero Stage | Right Mode Column) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT VERTICAL CODM RAIL
                Column(
                    modifier = Modifier
                        .width(196.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CodmLeftRailCard(
                        tag = "ARSENAL • 30 GUNS",
                        title = "GUNSMITH",
                        subtitle = "${settings.primaryWeapon.shortName} • ${primaryAppearance.skinName}",
                        accent = primaryAppearance.uiAccent,
                        onClick = { showGunsmithModal = true },
                        modifier = Modifier.testTag("gunsmith_button")
                    )

                    CodmLeftRailCard(
                        tag = "VAULT • ${OperatorSkin.entries.size} MYTHICS",
                        title = "OPERATORS",
                        subtitle = "${activeOperator.opName} • ${activeOperator.title.removePrefix("Mythic: ")}",
                        accent = activeOperator.uiAccent,
                        onClick = { showOperatorsModal = true },
                        modifier = Modifier.testTag("operators_button")
                    )

                    // Squad Side Selector
                    Surface(
                        color = Color(0xBF0D121B),
                        border = BorderStroke(1.dp, selectedTeam.accent.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("SQUAD FACTION", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = TextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Team.entries.forEach { team ->
                                    val active = team == selectedTeam
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSelectTeam(team) }
                                            .testTag("team_${team.name.lowercase()}"),
                                        color = if (active) team.accent.copy(alpha = 0.24f) else VoidObsidian,
                                        border = BorderStroke(1.dp, if (active) team.accent else ArmorBorder),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Shield, contentDescription = null, tint = team.accent, modifier = Modifier.size(11.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = team.label.take(4),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) team.accent else TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bot Difficulty Cycler
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val list = BotDifficulty.entries
                                val next = list[(list.indexOf(selectedDifficulty) + 1) % list.size]
                                onSelectDifficulty(next)
                            }
                            .testTag("difficulty_cycle_button"),
                        color = Color(0xBF0D121B),
                        border = BorderStroke(1.dp, selectedDifficulty.accent.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("BOT AI DIFFICULTY", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = TextMuted)
                                Text(selectedDifficulty.label.uppercase(), style = MaterialTheme.typography.labelLarge, color = selectedDifficulty.accent)
                            }
                            Text(
                                text = "${(selectedDifficulty.reactionDelaySec * 1000).toInt()}ms",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // CENTER HERO STAGE (Mythic Operator Title + Equipped Dual Gun Preview Dock)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp)
                ) {
                    // Bottom-Center Operator Nameplate + Dual Weapon Glass Dock
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = Color(0xB8090D14),
                            border = BorderStroke(1.2.dp, activeOperator.uiAccent.copy(alpha = 0.80f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = activeOperator.uiAccent, modifier = Modifier.size(14.dp))
                                Column {
                                    Text(
                                        text = "${activeOperator.opName} • ${activeOperator.title.uppercase()}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${activeOperator.roleTag} • ${settings.operatorTier.label}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        color = activeOperator.uiAccent
                                    )
                                }
                            }
                        }

                        // Dual Equipped Gun Preview Card (taps straight into 30-gun Gunsmith)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .clickable { showGunsmithModal = true }
                                .testTag("hero_loadout_preview"),
                            color = Color(0xCC0C1119),
                            border = BorderStroke(1.2.dp, primaryAppearance.uiAccent.copy(alpha = 0.72f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WeaponSilhouetteCanvas(
                                    appearance = primaryAppearance,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFF070A10))
                                        .padding(3.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${settings.primaryWeapon.shortName.uppercase()} — ${primaryAppearance.skinName.uppercase()}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryAppearance.uiAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "2ND: ${settings.secondaryWeapon.shortName.uppercase()} (${secondaryAppearance.skinName})",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "EDIT",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MythicGold
                                )
                            }
                        }
                    }
                }

                // RIGHT CODM MODE COLUMN (Matching CODM screenshot right stack)
                Column(
                    modifier = Modifier
                        .width(218.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // Gold/Amber Highlighted MULTIPLAYER PLAY 5V5 Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDeployOffline() }
                            .testTag("deploy_offline_button"),
                        color = Color(0xE01A1509),
                        border = BorderStroke(2.dp, MythicGold),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CrimsonFire.copy(alpha = 0.42f), MythicGold.copy(alpha = 0.22f))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("MULTIPLAYER", style = MaterialTheme.typography.titleMedium, color = MythicGold, letterSpacing = 1.4.sp)
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play 5v5", tint = MythicGold, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = "TAP TO DEPLOY 5V5 • ${activeMap.displayName}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // HOTSPOT 5V5 LAN Mode Card
                    CodmRightModeCard(
                        title = "HOTSPOT LAN 5V5",
                        subtitle = "HOST OR JOIN LOCAL SQUAD",
                        accent = VanguardBlue,
                        icon = Icons.Default.WifiTethering,
                        onClick = onOpenHotspot,
                        modifier = Modifier.testTag("hotspot_mp_button")
                    )

                    // MAP ARENA Selector Card (opens 5-map chooser)
                    CodmRightModeCard(
                        title = activeMap.displayName,
                        subtitle = "${activeMap.modeTag} • 5 MAPS",
                        accent = activeMap.accent,
                        icon = Icons.Default.LocationOn,
                        onClick = { showMapsModal = true },
                        modifier = Modifier.testTag("maps_button")
                    )

                    // MATCH GOAL Selector Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = when (selectedScoreLimit) {
                                    30 -> 40
                                    40 -> 50
                                    else -> 30
                                }
                                onSelectScoreLimit(next)
                            }
                            .testTag("score_limit_button"),
                        color = Color(0xBF0E131D),
                        border = BorderStroke(1.2.dp, ArmorBorder),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("TEAM DEATHMATCH", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = TextMuted)
                                Text("GOAL: $selectedScoreLimit KILLS", style = MaterialTheme.typography.labelLarge, color = MythicGold)
                            }
                            Icon(Icons.Default.Tune, contentDescription = null, tint = MythicGold, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // === BOTTOM CODM QUICK NAV BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC090C12))
                    .border(1.dp, ArmorBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOADOUT: ${selectedWeapon.shortName.uppercase()} + ${settings.secondaryWeapon.shortName.uppercase()}  •  ${activeOperator.opName}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BottomNavLabel("GUNSMITH", MythicGold) { showGunsmithModal = true }
                    BottomNavLabel("OPERATORS", activeOperator.uiAccent) { showOperatorsModal = true }
                    BottomNavLabel("MAPS", activeMap.accent) { showMapsModal = true }
                    BottomNavLabel("SETTINGS", TextPrimary) { onOpenSettings() }
                }
            }
        }

        if (showGunsmithModal) {
            GunsmithModal(
                settings = settings,
                onSelectPrimary = onSelectWeapon,
                onSelectSecondary = onSelectSecondaryWeapon,
                onSelectFinishTier = onSelectFinishTier,
                onSelectCustomSkin = onSelectSkin,
                onDismiss = { showGunsmithModal = false }
            )
        }

        if (showOperatorsModal) {
            OperatorsModal(
                settings = settings,
                onSelectOperator = onSelectOperator,
                onSelectOperatorTier = onSelectOperatorTier,
                onDismiss = { showOperatorsModal = false }
            )
        }

        if (showMapsModal) {
            MapsModal(
                selectedMap = activeMap,
                onSelectMap = onSelectMap,
                onDismiss = { showMapsModal = false }
            )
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

@Composable
private fun CodmLeftRailCard(
    tag: String,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = Color(0xBF0D121B),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(9.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tag, fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, letterSpacing = 1.1.sp)
            Text(subtitle, fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CodmRightModeCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = Color(0xBF0E131D),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(9.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun BottomNavLabel(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

private fun operatorDrawableAndTint(op: OperatorSkin): Pair<Int, ColorFilter?> {
    val baseRes = when (op.portraitKind) {
        1 -> R.drawable.img_op_siren
        2 -> R.drawable.img_op_lazarus
        3 -> R.drawable.img_op_spectre
        else -> R.drawable.img_op_ghost
    }
    val tint = when (op) {
        OperatorSkin.GHOST_ETERNAL,
        OperatorSkin.SIREN_VALKYRIE,
        OperatorSkin.LAZARUS_INFERNO,
        OperatorSkin.SPECTRE_CYBER -> null
        else -> ColorFilter.tint(op.uiAccent.copy(alpha = 0.28f), BlendMode.SrcAtop)
    }
    return baseRes to tint
}
