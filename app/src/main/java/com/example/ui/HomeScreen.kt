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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.model.GameSettings
import com.example.model.Team
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import com.example.ui.theme.ArmorBorder
import com.example.ui.theme.ArmorSurface
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MythicGold
import com.example.ui.theme.PhantomRed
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
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onSelectTeam: (Team) -> Unit,
    onSelectScoreLimit: (Int) -> Unit,
    onDeployOffline: () -> Unit,
    onOpenHotspot: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeWeaponImg = if (selectedWeapon == WeaponType.SNIPER) {
        R.drawable.weapon_sniper_lotus
    } else {
        R.drawable.weapon_shotgun_devil
    }
    val activeSkin = settings.skinFor(selectedWeapon)
    val weaponSkins = remember(selectedWeapon) { WeaponSkin.forWeapon(selectedWeapon) }

    val infiniteTransition = rememberInfiniteTransition(label = "lobby_embers")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_cycle"
    )
    val embers = remember {
        List(22) { idx ->
            LobbyEmber(
                xFrac = ((idx * 37 + 13) % 100) / 100f,
                speed = 0.6f + (idx % 5) * 0.22f,
                phase = (idx * 0.19f) % 1f,
                radius = 1.8f + (idx % 4) * 0.9f
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        activeSkin.uiAccent.copy(alpha = 0.22f),
                        Color(0xFF0E1117),
                        Color(0xFF06080B)
                    ),
                    radius = 1400f
                )
            )
    ) {
        // Animated atmospheric ember field behind the lobby
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            embers.forEach { e ->
                val yProg = (e.phase + animProgress * e.speed) % 1f
                val y = h * (1f - yProg)
                val drift = sin((yProg * 6.283f + e.phase * 10f).toDouble()).toFloat() * 18f
                val x = w * e.xFrac + drift
                val alpha = (sin(yProg * Math.PI).toFloat()).coerceIn(0f, 1f) * 0.55f
                drawCircle(
                    color = activeSkin.uiAccent.copy(alpha = alpha),
                    radius = e.radius * 2.2f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = MythicGold.copy(alpha = alpha * 0.8f),
                    radius = e.radius * 0.9f,
                    center = Offset(x, y)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // LEFT / CENTER STAGE: Lobby Hero, Gun Skin Showcase & 5v5 Squad
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Lobby Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, MythicGold.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.call_of_fire_icon_1795866606194),
                                contentDescription = "Call of Fire Emblem",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "CALL OF FIRE",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                letterSpacing = 2.2.sp
                            )
                            val viewTag = if (settings.cameraPerspective == CameraPerspective.THIRD_PERSON) "3P" else "1P"
                            Text(
                                text = "LOBBY • ${settings.playerName} • $viewTag • ${settings.targetFps} FPS • FOV ${settings.fovDegrees.toInt()}°",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = MythicGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ArmorSurface)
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

                // Mythic Gun Skin Showcase Card in Lobby
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    colors = CardDefaults.cardColors(containerColor = TacticalSlate.copy(alpha = 0.92f)),
                    border = BorderStroke(1.8.dp, activeSkin.uiAccent.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(activeWeaponImg),
                            contentDescription = selectedWeapon.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Skin-reactive atmospheric tint + contrast vignette
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.56f),
                                            activeSkin.uiAccent.copy(alpha = 0.14f),
                                            Color.Black.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )

                        // Top-left Gun Selector Tabs inside Lobby Stage
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WeaponType.entries.forEach { weapon ->
                                val active = weapon == selectedWeapon
                                Surface(
                                    modifier = Modifier
                                        .clickable { onSelectWeapon(weapon) }
                                        .testTag("weapon_card_${weapon.name.lowercase()}"),
                                    color = if (active) activeSkin.uiAccent else VoidObsidian.copy(alpha = 0.78f),
                                    border = BorderStroke(1.2.dp, if (active) MythicGold else ArmorBorder),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (weapon == WeaponType.SNIPER) "SNIPER: DL-Q33" else "SHOTGUN: KRM-262",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Top-right 5v5 Squad Badge
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            color = VoidObsidian.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, selectedTeam.accent),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = selectedTeam.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${selectedTeam.label} • 5V5",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = selectedTeam.accent
                                )
                            }
                        }

                        // Bottom Gun Info, Skin Selector & Ballistic Bars
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = activeSkin.uiAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${selectedWeapon.code} • ${activeSkin.skinName.uppercase()}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary
                                        )
                                    }
                                    Text(
                                        text = "${activeSkin.subtitle} • MAG ${selectedWeapon.magSize}/${selectedWeapon.reserveAmmo}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = activeSkin.uiAccent
                                    )
                                }
                            }

                            // Mythic Skin Selector Strip (Visible 1P in-game!)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                weaponSkins.forEach { skin ->
                                    val skinActive = skin == activeSkin
                                    Surface(
                                        modifier = Modifier
                                            .clickable { onSelectSkin(skin) }
                                            .testTag("skin_${skin.name.lowercase()}"),
                                        color = if (skinActive) skin.uiAccent.copy(alpha = 0.28f) else VoidObsidian.copy(alpha = 0.80f),
                                        border = BorderStroke(
                                            width = if (skinActive) 1.6.dp else 1.dp,
                                            color = if (skinActive) skin.uiAccent else ArmorBorder
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(skin.uiAccent)
                                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                            )
                                            Column {
                                                Text(
                                                    text = skin.skinName.uppercase(),
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (skinActive) TextPrimary else TextSecondary
                                                )
                                                Text(
                                                    text = skin.subtitle,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.sp,
                                                    color = if (skinActive) skin.uiAccent else TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatMiniBar("DMG", selectedWeapon.statDamage, activeSkin.uiAccent, Modifier.weight(1f))
                                StatMiniBar("RNG", selectedWeapon.statRange, MythicGold, Modifier.weight(1f))
                                StatMiniBar("MOB", selectedWeapon.statMobility, VanguardBlue, Modifier.weight(1f))
                                StatMiniBar("CTRL", selectedWeapon.statControl, Color(0xFF2EE56D), Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Bottom Lobby Feature Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FeatureBadge(Icons.Default.GpsFixed, "1P/3P View • Mythic Guns")
                    FeatureBadge(Icons.Default.Bolt, "Fire • Slide • Jump • Crouch")
                    FeatureBadge(Icons.Default.Settings, "Gyro • 3P Camera • 165 FPS")
                }
            }

            // RIGHT PANEL: Map, Bot Difficulty, Team & Deploy Controls
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sanitarium Map Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                    border = BorderStroke(1.dp, ArmorBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(CrimsonDark.copy(alpha = 0.45f), TacticalSlate)))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = CrimsonFire, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("MAP: SANITARIUM", style = MaterialTheme.typography.labelLarge, color = MythicGold)
                            }
                            Text(
                                text = "2-Floor Asylum • Wards • Courtyard",
                                style = MaterialTheme.typography.bodyMedium,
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
                            border = BorderStroke(1.dp, MythicGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("TARGET", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = TextMuted)
                                Text("$selectedScoreLimit KILLS", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = MythicGold, fontWeight = FontWeight.Bold)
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
                            color = if (active) team.accent.copy(alpha = 0.2f) else TacticalSlate,
                            border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) team.accent else ArmorBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = team.label, tint = team.accent, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(team.label, style = MaterialTheme.typography.labelLarge, color = if (active) team.accent else TextSecondary)
                            }
                        }
                    }
                }

                // Bot Difficulty Selector (Easy..Impossible)
                Text("BOT DIFFICULTY (5V5 AI)", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextSecondary)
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
                            color = if (active) diff.accent.copy(alpha = 0.22f) else TacticalSlate,
                            border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) diff.accent else ArmorBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = diff.label.uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) diff.accent else TextPrimary
                                )
                                Text(
                                    text = "${(diff.reactionDelaySec * 1000).toInt()}ms",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // 5v5 Squad Preview Strip
                Card(
                    colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                    border = BorderStroke(1.dp, ArmorBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("SQUAD: 5 VANGUARD vs 5 PHANTOM", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextPrimary)
                            Text("${selectedDifficulty.label}: ${selectedDifficulty.subtitle}", style = MaterialTheme.typography.bodyMedium, color = selectedDifficulty.accent)
                        }
                    }
                }

                Spacer(Modifier.weight(1f, fill = false))

                // Deploy Buttons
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
                    Text("DEPLOY 5V5 • SANITARIUM", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onOpenHotspot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hotspot_mp_button"),
                    border = BorderStroke(1.5.dp, VanguardBlue),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = VanguardBlue.copy(alpha = 0.12f),
                        contentColor = VanguardBlue
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("HOTSPOT 5V5 MULTIPLAYER", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StatMiniBar(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { value },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = VoidObsidian
        )
    }
}

@Composable
private fun FeatureBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
}
