package com.example.ui

import android.opengl.GLSurfaceView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.renderer.LobbyPreviewRenderer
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeOperator = settings.operatorSkin
    val activeMap = settings.selectedMap
    val primaryAppearance = settings.resolveWeaponAppearance(settings.primaryWeapon)
    val (heroDrawable, heroTint) = operatorDrawableAndTint(activeOperator)

    var showNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(settings.playerName) { mutableStateOf(settings.playerName) }
    var showGunsmithModal by remember { mutableStateOf(false) }
    var showOperatorsModal by remember { mutableStateOf(false) }
    var showMapsModal by remember { mutableStateOf(false) }

    var lobbyYawDeg by remember { mutableFloatStateOf(0f) }
    var lobbyPitchDeg by remember { mutableFloatStateOf(0f) }

    val lobbyRenderer = remember {
        LobbyPreviewRenderer(LobbyPreviewRenderer.PreviewMode.OPERATOR_AND_WEAPON)
    }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(lobbyRenderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    val isModalOpen = showGunsmithModal || showOperatorsModal || showMapsModal || showNameDialog
    LaunchedEffect(isModalOpen) {
        if (isModalOpen) glView.onPause() else glView.onResume()
    }
    DisposableEffect(lifecycleOwner, isModalOpen) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                glView.onPause()
            } else if (event == Lifecycle.Event.ON_RESUME && !isModalOpen) {
                glView.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
    ) {
        // 1. Live Full-Screen 3D OpenGL Lobby Stage (3D Operator + Equipped 3D Firearm)
        AndroidView(
            factory = { glView },
            update = {
                lobbyRenderer.operatorSkin = activeOperator
                lobbyRenderer.operatorTier = settings.operatorTier
                lobbyRenderer.team = selectedTeam
                lobbyRenderer.appearance = primaryAppearance
                lobbyRenderer.sniperSkin = settings.sniperSkin
                lobbyRenderer.shotgunSkin = settings.shotgunSkin
                lobbyRenderer.karambitSkin = settings.karambitSkin
                lobbyRenderer.saberSkin = settings.saberSkin
                lobbyRenderer.userYawDeg = lobbyYawDeg
                lobbyRenderer.userPitchDeg = lobbyPitchDeg
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle edge scrims only at margins so the 3D center stage remains crystal clear
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0x9905070B),
                        0.22f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to Color(0xAA05070B)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x9905070B),
                        0.18f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to Color(0xB805070B)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // === CLEAN CODM TOP BAR ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clickable {
                                draftName = settings.playerName
                                showNameDialog = true
                            }
                            .testTag("lobby_name_button"),
                        color = Color(0xA60B0F17),
                        border = BorderStroke(1.dp, MythicGold.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp)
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
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, activeOperator.uiAccent, RoundedCornerShape(6.dp))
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
                                    text = "LV 61  •  ${settings.targetFps} FPS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.sp,
                                    color = MythicGold
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color(0x880B0F17),
                        border = BorderStroke(1.dp, ArmorBorder.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("C 74,015", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("CP 2,400", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MythicGold)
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
                        color = if (isTpp) MythicGold.copy(alpha = 0.22f) else VanguardBlue.copy(alpha = 0.20f),
                        border = BorderStroke(1.2.dp, if (isTpp) MythicGold else VanguardBlue),
                        shape = RoundedCornerShape(9.dp)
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xA60B0F17))
                            .border(1.dp, ArmorBorder, RoundedCornerShape(10.dp))
                            .testTag("settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextPrimary)
                    }
                }
            }

            // === CLEAN 3-ZONE LOBBY BODY: Slim Left Dock | Wide Open 3D Stage | Right Action Column ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // SLIM LEFT TRANSLUCENT DOCK (3 compact glass controls)
                Column(
                    modifier = Modifier.width(156.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlimLobbyNavCard(
                        eyebrow = "LOADOUT • ${WeaponType.entries.size} WEAPONS",
                        title = "GUNSMITH",
                        value = "${selectedWeapon.shortName} • ${settings.secondaryWeapon.shortName}",
                        accent = primaryAppearance.uiAccent,
                        onClick = { showGunsmithModal = true },
                        modifier = Modifier.testTag("gunsmith_button")
                    )

                    SlimLobbyNavCard(
                        eyebrow = "VAULT • ${OperatorSkin.entries.size} SKINS",
                        title = "OPERATORS",
                        value = activeOperator.opName,
                        accent = activeOperator.uiAccent,
                        onClick = { showOperatorsModal = true },
                        modifier = Modifier.testTag("operators_button")
                    )

                    // Compact Squad Team + Bot AI Card
                    Surface(
                        color = Color(0x990B0F17),
                        border = BorderStroke(1.dp, ArmorBorder.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Team.entries.forEach { team ->
                                    val active = team == selectedTeam
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSelectTeam(team) }
                                            .testTag("team_${team.name.lowercase()}"),
                                        color = if (active) team.accent.copy(alpha = 0.25f) else Color(0x8807090F),
                                        border = BorderStroke(1.dp, if (active) team.accent else ArmorBorder),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Shield, contentDescription = null, tint = team.accent, modifier = Modifier.size(10.dp))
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
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val list = BotDifficulty.entries
                                        val next = list[(list.indexOf(selectedDifficulty) + 1) % list.size]
                                        onSelectDifficulty(next)
                                    }
                                    .testTag("difficulty_cycle_button"),
                                color = Color(0x8807090F),
                                border = BorderStroke(1.dp, selectedDifficulty.accent.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "AI: ${selectedDifficulty.label.uppercase()}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = selectedDifficulty.accent
                                    )
                                    Text(
                                        text = "${(selectedDifficulty.reactionDelaySec * 1000).toInt()}ms",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // WIDE OPEN 3D CENTER STAGE (Touch-drag to spin 3D Operator & 3D Weapon)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 8.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                lobbyYawDeg = (lobbyYawDeg + dragAmount.x * 0.45f) % 360f
                                lobbyPitchDeg = (lobbyPitchDeg + dragAmount.y * 0.16f).coerceIn(-12f, 12f)
                            }
                        }
                ) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp),
                        color = Color(0x660B0F17),
                        border = BorderStroke(1.dp, ArmorBorder.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "3D STAGE • DRAG TO SPIN",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 8.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Single clean floating bottom-center loadout pill
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clickable { showGunsmithModal = true }
                            .testTag("hero_loadout_preview"),
                        color = Color(0xAD0A0E16),
                        border = BorderStroke(1.1.dp, activeOperator.uiAccent.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = activeOperator.uiAccent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${activeOperator.opName}  •  ${selectedWeapon.shortName.uppercase()} (${primaryAppearance.skinName})",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // CLEAN RIGHT ACTION COLUMN
                Column(
                    modifier = Modifier.width(180.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMapsModal = true }
                            .testTag("maps_button"),
                        color = Color(0x990B0F17),
                        border = BorderStroke(1.dp, activeMap.accent.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("MAP ARENA", fontFamily = JetBrainsMonoFamily, fontSize = 7.sp, color = TextMuted)
                                Text(activeMap.displayName, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = activeMap.accent, modifier = Modifier.size(16.dp))
                        }
                    }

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
                        color = Color(0x990B0F17),
                        border = BorderStroke(1.dp, ArmorBorder.copy(alpha = 0.75f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("TDM MATCH", fontFamily = JetBrainsMonoFamily, fontSize = 7.sp, color = TextMuted)
                                Text("GOAL: $selectedScoreLimit KILLS", style = MaterialTheme.typography.labelLarge, color = MythicGold)
                            }
                            Icon(Icons.Default.Tune, contentDescription = null, tint = MythicGold, modifier = Modifier.size(15.dp))
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenHotspot() }
                            .testTag("hotspot_mp_button"),
                        color = Color(0x990B0F17),
                        border = BorderStroke(1.dp, VanguardBlue.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("LOCAL LAN", fontFamily = JetBrainsMonoFamily, fontSize = 7.sp, color = VanguardBlue)
                                Text("HOTSPOT 5V5", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                            Icon(Icons.Default.WifiTethering, contentDescription = null, tint = VanguardBlue, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Primary PLAY CTA
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clickable { onDeployOffline() }
                            .testTag("deploy_offline_button"),
                        color = Color(0xE61C1508),
                        border = BorderStroke(1.8.dp, MythicGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CrimsonFire.copy(alpha = 0.45f), MythicGold.copy(alpha = 0.28f))
                                    )
                                )
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("PLAY 5V5", style = MaterialTheme.typography.titleMedium, color = MythicGold, letterSpacing = 1.2.sp)
                                Text("DEPLOY NOW", fontFamily = JetBrainsMonoFamily, fontSize = 7.sp, color = TextPrimary)
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play 5v5", tint = MythicGold, modifier = Modifier.size(22.dp))
                        }
                    }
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
private fun SlimLobbyNavCard(
    eyebrow: String,
    title: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = Color(0x990B0F17),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.68f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(eyebrow, fontFamily = JetBrainsMonoFamily, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp, color = TextPrimary)
            Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal fun operatorDrawableAndTint(op: OperatorSkin): Pair<Int, ColorFilter?> {
    val baseRes = when (op.portraitKind) {
        1 -> R.drawable.img_op_siren
        2 -> R.drawable.img_op_lazarus
        3 -> R.drawable.img_op_spectre
        4 -> R.drawable.img_op_aurelius
        5 -> R.drawable.img_op_kestrel
        else -> R.drawable.img_op_ghost
    }
    val tint = when (op) {
        OperatorSkin.GHOST_ETERNAL,
        OperatorSkin.SIREN_VALKYRIE,
        OperatorSkin.LAZARUS_INFERNO,
        OperatorSkin.SPECTRE_CYBER,
        OperatorSkin.AURELIUS_SOVEREIGN,
        OperatorSkin.KESTREL_OFFICER -> null
        else -> ColorFilter.tint(op.uiAccent.copy(alpha = 0.28f), BlendMode.SrcAtop)
    }
    return baseRes to tint
}
