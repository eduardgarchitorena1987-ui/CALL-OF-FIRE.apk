package com.example.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.GameEngine
import com.example.map.TacticalMaps
import com.example.model.CameraPerspective
import com.example.model.CombatantSnapshot
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.HudButtonConfig
import com.example.model.HudButtonId
import com.example.model.HudState
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.Stance
import com.example.model.Team
import com.example.model.WeaponCategory
import com.example.model.WeaponFinishTier
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import com.example.renderer.SanitariumRenderer
import com.example.ui.theme.ArmorBorder
import com.example.ui.theme.ArmorSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MythicGold
import com.example.ui.theme.PhantomRed
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VanguardBlue
import com.example.ui.theme.VoidObsidian
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameScreenWrapper(
    viewModel: GameViewModel,
    settings: GameSettings,
    hudState: HudState,
    fps: Int,
    frameMs: Float,
    isPaused: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showFullScoreboard by remember { mutableStateOf(false) }

    BackHandler {
        if (showFullScoreboard) {
            showFullScoreboard = false
        } else {
            viewModel.togglePause()
        }
    }

    val glRenderer = remember(viewModel) {
        SanitariumRenderer(
            context = context,
            gameEngine = viewModel.gameEngine,
            onFpsMeasured = { f, ms -> viewModel.updateFps(f, ms) }
        )
    }

    LaunchedEffect(isPaused, hudState.matchEnded) {
        glRenderer.isPaused = isPaused || hudState.matchEnded
    }

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            preserveEGLContextOnPause = true
            setRenderer(glRenderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    runCatching { glSurfaceView.onResume() }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    runCatching { glSurfaceView.onPause() }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { glSurfaceView.onPause() }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )

        // Fullscreen Aim Drag Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        var prev = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            val d = ch.position - prev
                            prev = ch.position
                            if (d.x != 0f || d.y != 0f) {
                                viewModel.gameEngine.addLookDelta(-d.x * 0.21f, -d.y * 0.16f)
                                ch.consume()
                            }
                        }
                    }
                }
        )

        val activeAppearance = settings.resolveWeaponAppearance(hudState.weapon)
        if (hudState.weapon.category == WeaponCategory.SNIPER && hudState.adsBlend > 0.72f && hudState.isAlive) {
            SniperScopeOverlay(
                alpha = ((hudState.adsBlend - 0.72f) / 0.28f).coerceIn(0f, 1f),
                flameColor = activeAppearance.uiAccent,
                skinLabel = "${hudState.weapon.shortName.uppercase()} ${activeAppearance.skinName.uppercase()}"
            )
        } else if (
            hudState.isAlive &&
            hudState.adsBlend > 0.65f &&
            (hudState.weapon.category == WeaponCategory.AR ||
                hudState.weapon.category == WeaponCategory.LMG ||
                hudState.weapon.category == WeaponCategory.MARKSMAN)
        ) {
            TacticalOpticOverlay(
                alpha = ((hudState.adsBlend - 0.65f) / 0.35f).coerceIn(0f, 1f),
                opticAccent = activeAppearance.uiAccent,
                isMarksman = hudState.weapon.category == WeaponCategory.MARKSMAN
            )
        }

        if (hudState.isSliding && hudState.isAlive) {
            SlideSpeedLinesOverlay()
        }

        if (hudState.damageFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, CrimsonFire.copy(alpha = hudState.damageFlashAlpha * 0.55f)),
                            radius = 900f
                        )
                    )
            )
        }

        if (hudState.isAlive && !(hudState.weapon.category == WeaponCategory.SNIPER && hudState.adsBlend > 0.72f)) {
            DynamicCrosshair(
                weapon = hudState.weapon,
                spread = hudState.crosshairSpread,
                enemyUnder = hudState.enemyUnderCrosshair,
                hitmarkerAlpha = hudState.hitmarkerAlpha,
                hitmarkerHeadshot = hudState.hitmarkerIsHeadshot,
                lastHitDamage = hudState.lastHitDamage,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (hudState.hitmarkerAlpha > 0.01f) {
            HitmarkerOnly(
                alpha = hudState.hitmarkerAlpha,
                isHeadshot = hudState.hitmarkerIsHeadshot,
                lastHitDamage = hudState.lastHitDamage,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (hudState.killBannerAlpha > 0.02f && !hudState.killBannerText.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 68.dp)
                    .alpha(hudState.killBannerAlpha),
                color = VoidObsidian.copy(alpha = 0.86f),
                border = BorderStroke(1.5.dp, MythicGold),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MythicGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = hudState.killBannerText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MythicGold,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }

        // Top HUD Strip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SanitariumMiniRadar(hudState = hudState)
                if (settings.showFps) {
                    Surface(
                        color = VoidObsidian.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, ArmorBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$fps FPS",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TacticalGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${"%.1f".format(frameMs)}ms",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                            if (hudState.isMultiplayer) {
                                Text(
                                    text = "${hudState.pingMs}ms",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = MythicGold
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clickable { showFullScoreboard = !showFullScoreboard }
                    .testTag("scoreboard_pill"),
                color = VoidObsidian.copy(alpha = 0.80f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ArmorBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${hudState.blueScore}", style = MaterialTheme.typography.titleLarge, color = VanguardBlue)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val mins = hudState.timeRemainingSec / 60
                        val secs = hudState.timeRemainingSec % 60
                        Text(
                            text = "%d:%02d".format(mins, secs),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "5v5 • ${hudState.scoreLimit}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = MythicGold
                        )
                    }
                    Text("${hudState.redScore}", style = MaterialTheme.typography.titleLarge, color = PhantomRed)
                }
            }

            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { viewModel.openSettings(AppScreen.IN_GAME) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(VoidObsidian.copy(alpha = 0.72f))
                            .border(1.dp, ArmorBorder, RoundedCornerShape(8.dp))
                            .testTag("ingame_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { viewModel.togglePause() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(VoidObsidian.copy(alpha = 0.72f))
                            .border(1.dp, ArmorBorder, RoundedCornerShape(8.dp))
                            .testTag("pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause", tint = TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }

                hudState.killFeed.take(3).forEach { kf ->
                    Surface(color = VoidObsidian.copy(alpha = 0.68f), shape = RoundedCornerShape(4.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(kf.killerName, fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = kf.killerTeam.accent)
                            Text(
                                if (kf.isHeadshot) "[HS]" else "[${kf.weapon.code.take(3)}]",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                color = if (kf.isHeadshot) MythicGold else TextSecondary
                            )
                            Text(kf.victimName, fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = kf.victimTeam.accent)
                        }
                    }
                }
            }
        }

        if (!isPaused && !hudState.matchEnded && hudState.isAlive) {
            CustomizableCombatHud(
                settings = settings,
                hudState = hudState,
                gameEngine = viewModel.gameEngine,
                onTogglePerspective = { viewModel.togglePerspective() }
            )
        }

        if (!hudState.isAlive && !hudState.matchEnded) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                color = VoidObsidian.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, CrimsonFire),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ELIMINATED", style = MaterialTheme.typography.headlineMedium, color = CrimsonFire)
                    Text(
                        "REDEPLOYING IN ${"%.1f".format(hudState.respawnSeconds)}s",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }
            }
        }

        if (hudState.isAlive && !hudState.matchEnded) {
            val activeSkin = settings.resolveWeaponAppearance(hudState.weapon)
            val primaryApp = settings.resolveWeaponAppearance(hudState.primaryWeapon)
            val secondaryApp = settings.resolveWeaponAppearance(hudState.secondaryWeapon)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hudState.isReloading) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RELOADING...", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = MythicGold)
                        LinearProgressIndicator(
                            progress = { hudState.reloadProgress },
                            modifier = Modifier.width(126.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = MythicGold,
                            trackColor = ArmorSurface
                        )
                    }
                }

                if (hudState.weaponSwapProgress > 0.04f) {
                    Surface(
                        modifier = Modifier.alpha((hudState.weaponSwapProgress * 1.6f).coerceIn(0f, 1f)),
                        color = VoidObsidian.copy(alpha = 0.86f),
                        border = BorderStroke(1.2.dp, activeSkin.uiAccent),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hudState.weapon == WeaponType.STAR_SABER) "IGNITED • ${hudState.weapon.shortName.uppercase()}"
                            else "SWITCHED • ${hudState.weapon.shortName.uppercase()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeSkin.uiAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                // Compact CODM-style HP Strip
                Row(
                    modifier = Modifier
                        .width(248.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(VoidObsidian.copy(alpha = 0.70f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("HP", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { (hudState.hp / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (hudState.hp <= 30) CrimsonFire else Color(0xFFE8EDF5),
                        trackColor = ArmorSurface
                    )
                    Text(
                        "${hudState.hp}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = if (hudState.hp <= 30) CrimsonFire else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Dual Weapon Dock (Primary + Secondary) + Inspect Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeaponSlotCard(
                        code = hudState.primaryWeapon.shortName.uppercase(),
                        sub = primaryApp.skinName.uppercase(),
                        isActive = hudState.weapon == hudState.primaryWeapon,
                        isMelee = hudState.primaryWeapon.isMelee,
                        swapGlow = if (hudState.weapon == hudState.primaryWeapon) hudState.weaponSwapProgress else 0f,
                        ammoInMag = if (hudState.weapon == hudState.primaryWeapon) hudState.ammoInMag else null,
                        reserveAmmo = if (hudState.weapon == hudState.primaryWeapon) hudState.reserveAmmo else null,
                        accent = primaryApp.uiAccent,
                        onClick = {
                            if (hudState.weapon != hudState.primaryWeapon) {
                                viewModel.gameEngine.requestSwapWeapon()
                            }
                        },
                        modifier = Modifier.testTag("hud_slot_sniper")
                    )

                    WeaponSlotCard(
                        code = hudState.secondaryWeapon.shortName.uppercase(),
                        sub = secondaryApp.skinName.uppercase(),
                        isActive = hudState.weapon == hudState.secondaryWeapon,
                        isMelee = hudState.secondaryWeapon.isMelee,
                        swapGlow = if (hudState.weapon == hudState.secondaryWeapon) hudState.weaponSwapProgress else 0f,
                        ammoInMag = if (hudState.weapon == hudState.secondaryWeapon) hudState.ammoInMag else null,
                        reserveAmmo = if (hudState.weapon == hudState.secondaryWeapon) hudState.reserveAmmo else null,
                        accent = secondaryApp.uiAccent,
                        onClick = {
                            if (hudState.weapon != hudState.secondaryWeapon) {
                                viewModel.gameEngine.requestSwapWeapon()
                            }
                        },
                        modifier = Modifier.testTag("hud_slot_shotgun")
                    )

                    // Weapon Inspect Button (48.dp touch target)
                    IconButton(
                        onClick = { viewModel.gameEngine.requestInspectWeapon() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (hudState.isInspecting) activeSkin.uiAccent.copy(alpha = 0.38f)
                                else Color(0x9910141C)
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (hudState.isInspecting) MythicGold else activeSkin.uiAccent.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .testTag("hud_inspect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Inspect Weapon",
                            tint = if (hudState.isInspecting) MythicGold else activeSkin.uiAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (showFullScoreboard && !hudState.matchEnded) {
            ScoreboardModal(hudState = hudState, onDismiss = { showFullScoreboard = false })
        }

        if (isPaused && !hudState.matchEnded) {
            PauseOverlay(
                mapName = hudState.mapId.displayName,
                difficultyLabel = hudState.activeBotDifficulty.label,
                activeWeapon = hudState.weapon,
                settings = settings,
                activeSkin = settings.skinFor(hudState.weapon),
                activeOperator = settings.operatorSkin,
                cameraPerspective = settings.cameraPerspective,
                shoulderOffset = settings.tppShoulderOffset,
                onTogglePerspective = { viewModel.togglePerspective() },
                onSwapShoulder = { viewModel.swapTppShoulder() },
                onSelectFinishTier = viewModel::selectWeaponFinishTier,
                onSelectOperatorTier = viewModel::selectOperatorTier,
                onSelectSkin = viewModel::selectWeaponSkin,
                onSelectOperator = viewModel::selectOperator,
                onResume = { viewModel.setPaused(false) },
                onSettings = { viewModel.openSettings(AppScreen.IN_GAME) },
                onQuit = { viewModel.exitToHome() }
            )
        }

        if (hudState.matchEnded) {
            MatchResultOverlay(
                hudState = hudState,
                onPlayAgain = { viewModel.deployOffline5v5() },
                onReturnLobby = { viewModel.exitToHome() }
            )
        }
    }
}

@Composable
private fun WeaponSlotCard(
    code: String,
    sub: String,
    isActive: Boolean,
    isMelee: Boolean,
    swapGlow: Float,
    ammoInMag: Int?,
    reserveAmmo: Int?,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swapHighlight = swapGlow > 0.05f
    Surface(
        modifier = modifier
            .width(108.dp)
            .height(48.dp)
            .clickable { onClick() },
        color = when {
            swapHighlight -> accent.copy(alpha = 0.28f)
            isActive -> Color(0xBD151A24)
            else -> Color(0x880D1118)
        },
        border = BorderStroke(
            width = if (swapHighlight) 2.2.dp else if (isActive) 1.6.dp else 1.dp,
            color = when {
                swapHighlight -> accent
                isActive -> MythicGold
                else -> ArmorBorder.copy(alpha = 0.75f)
            }
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = code,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) TextPrimary else TextSecondary,
                    maxLines = 1
                )
                Text(
                    text = sub,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    color = if (isActive) accent else TextMuted,
                    maxLines = 1
                )
            }
            if (isActive && ammoInMag != null && reserveAmmo != null) {
                Text(
                    text = if (isMelee) "∞" else "$ammoInMag/$reserveAmmo",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = if (isMelee) 15.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isMelee) accent else if (ammoInMag <= 1) CrimsonFire else MythicGold
                )
            }
        }
    }
}

@Composable
private fun CustomizableCombatHud(
    settings: GameSettings,
    hudState: HudState,
    gameEngine: GameEngine,
    onTogglePerspective: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        fun cfg(id: HudButtonId): HudButtonConfig =
            settings.hudLayout[id] ?: HudButtonConfig(id.defaultX, id.defaultY, id.defaultScale, id.defaultAlpha)

        // 1. Virtual Movement Joystick
        val joyCfg = cfg(HudButtonId.JOYSTICK)
        val joySizeDp = (122f * joyCfg.scale).dp
        val joySizePx = with(density) { joySizeDp.toPx() }
        VirtualJoystick(
            alpha = joyCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (joyCfg.xFraction * widthPx - joySizePx / 2f).roundToInt(),
                        (joyCfg.yFraction * heightPx - joySizePx / 2f).roundToInt()
                    )
                }
                .size(joySizeDp),
            onMove = { x, y -> gameEngine.setJoystick(x, y) }
        )

        val isMelee = hudState.weapon.isMelee
        val fireLabel = if (isMelee) "SLASH" else "FIRE"
        val fireAccent = if (isMelee) settings.resolveWeaponAppearance(hudState.weapon).uiAccent else CrimsonFire

        // Optional Left Fire Button (supports drag-aim while firing)
        if (settings.leftFireEnabled) {
            HoldActionButton(
                label = fireLabel,
                icon = Icons.Default.LocalFireDepartment,
                color = fireAccent,
                sizeDp = 64.dp,
                alpha = 0.88f,
                modifier = Modifier
                    .offset {
                        IntOffset((0.16f * widthPx - 80f).roundToInt(), (0.48f * heightPx - 80f).roundToInt())
                    },
                onPressChanged = { held -> gameEngine.setFireHeld(held) },
                onDragDelta = { dx, dy -> gameEngine.addLookDelta(-dx * 0.21f, -dy * 0.16f) }
            )
        }

        // 2. Primary FIRE / SLASH Button (CODM smoked-glass + drag-aim while holding)
        val fireCfg = cfg(HudButtonId.FIRE)
        val fireDp = (76f * fireCfg.scale).dp
        val firePx = with(density) { fireDp.toPx() }
        HoldActionButton(
            label = fireLabel,
            icon = Icons.Default.LocalFireDepartment,
            color = fireAccent,
            sizeDp = fireDp,
            alpha = fireCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((fireCfg.xFraction * widthPx - firePx / 2f).roundToInt(), (fireCfg.yFraction * heightPx - firePx / 2f).roundToInt())
                }
                .testTag("hud_fire_button"),
            onPressChanged = { held -> gameEngine.setFireHeld(held) },
            onDragDelta = { dx, dy -> gameEngine.addLookDelta(-dx * 0.21f, -dy * 0.16f) }
        )

        // 3. ADS / SCOPE Button (dimmed/disabled when wielding Melee)
        val adsCfg = cfg(HudButtonId.ADS)
        val adsDp = (58f * adsCfg.scale).dp
        val adsPx = with(density) { adsDp.toPx() }
        TapActionButton(
            label = if (hudState.weapon.category == WeaponCategory.SNIPER) "SCOPE" else "ADS",
            icon = Icons.Default.GpsFixed,
            color = if (hudState.isAds && !isMelee) MythicGold else Color(0xFFE6EDF6),
            active = hudState.isAds && !isMelee,
            sizeDp = adsDp,
            alpha = if (isMelee) adsCfg.alpha * 0.25f else adsCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((adsCfg.xFraction * widthPx - adsPx / 2f).roundToInt(), (adsCfg.yFraction * heightPx - adsPx / 2f).roundToInt())
                }
                .testTag("hud_ads_button"),
            onTap = { if (!isMelee) gameEngine.toggleAds() }
        )

        // 4. SLIDE Button
        val slideCfg = cfg(HudButtonId.SLIDE)
        val slideDp = (58f * slideCfg.scale).dp
        val slidePx = with(density) { slideDp.toPx() }
        TapActionButton(
            label = "SLIDE",
            icon = Icons.Default.DirectionsRun,
            color = if (hudState.isSliding) EmberOrange else Color(0xFFE6EDF6),
            active = hudState.isSliding,
            sizeDp = slideDp,
            alpha = slideCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((slideCfg.xFraction * widthPx - slidePx / 2f).roundToInt(), (slideCfg.yFraction * heightPx - slidePx / 2f).roundToInt())
                }
                .testTag("hud_slide_button"),
            onTap = { gameEngine.requestSlide() }
        )

        // 5. JUMP Button
        val jumpCfg = cfg(HudButtonId.JUMP)
        val jumpDp = (56f * jumpCfg.scale).dp
        val jumpPx = with(density) { jumpDp.toPx() }
        TapActionButton(
            label = "JUMP",
            icon = Icons.Default.ArrowUpward,
            color = if (hudState.stance == Stance.AIRBORNE) TacticalGreen else Color(0xFFE6EDF6),
            active = hudState.stance == Stance.AIRBORNE,
            sizeDp = jumpDp,
            alpha = jumpCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((jumpCfg.xFraction * widthPx - jumpPx / 2f).roundToInt(), (jumpCfg.yFraction * heightPx - jumpPx / 2f).roundToInt())
                }
                .testTag("hud_jump_button"),
            onTap = { gameEngine.requestJump() }
        )

        // 6. CROUCH Button
        val crouchCfg = cfg(HudButtonId.CROUCH)
        val crouchDp = (54f * crouchCfg.scale).dp
        val crouchPx = with(density) { crouchDp.toPx() }
        TapActionButton(
            label = "CROUCH",
            icon = Icons.Default.ArrowDownward,
            color = if (hudState.stance == Stance.CROUCHING) MythicGold else Color(0xFFE6EDF6),
            active = hudState.stance == Stance.CROUCHING,
            sizeDp = crouchDp,
            alpha = crouchCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((crouchCfg.xFraction * widthPx - crouchPx / 2f).roundToInt(), (crouchCfg.yFraction * heightPx - crouchPx / 2f).roundToInt())
                }
                .testTag("hud_crouch_button"),
            onTap = { gameEngine.requestCrouchToggle() }
        )

        // 7. RELOAD Button (dimmed/disabled when wielding Melee)
        val reloadCfg = cfg(HudButtonId.RELOAD)
        val reloadDp = (50f * reloadCfg.scale).dp
        val reloadPx = with(density) { reloadDp.toPx() }
        TapActionButton(
            label = "RELOAD",
            icon = Icons.Default.Refresh,
            color = if (hudState.isReloading) MythicGold else Color(0xFFE6EDF6),
            active = hudState.isReloading,
            sizeDp = reloadDp,
            alpha = if (isMelee) reloadCfg.alpha * 0.25f else reloadCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((reloadCfg.xFraction * widthPx - reloadPx / 2f).roundToInt(), (reloadCfg.yFraction * heightPx - reloadPx / 2f).roundToInt())
                }
                .testTag("hud_reload_button"),
            onTap = { if (!isMelee) gameEngine.requestReload() }
        )

        // 8. SWAP Weapon Button (Sniper <-> Shotgun)
        val swapCfg = cfg(HudButtonId.SWAP)
        val swapDp = (50f * swapCfg.scale).dp
        val swapPx = with(density) { swapDp.toPx() }
        TapActionButton(
            label = "SWAP",
            icon = Icons.Default.SwapHoriz,
            color = MythicGold,
            active = false,
            sizeDp = swapDp,
            alpha = swapCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((swapCfg.xFraction * widthPx - swapPx / 2f).roundToInt(), (swapCfg.yFraction * heightPx - swapPx / 2f).roundToInt())
                }
                .testTag("hud_swap_button"),
            onTap = { gameEngine.requestSwapWeapon() }
        )

        // 9. PERSPECTIVE Toggle Button (1P <-> 3P)
        val perspCfg = cfg(HudButtonId.PERSPECTIVE)
        val perspDp = (50f * perspCfg.scale).dp
        val perspPx = with(density) { perspDp.toPx() }
        val isTpp = settings.cameraPerspective == CameraPerspective.THIRD_PERSON
        TapActionButton(
            label = if (isTpp) "3P" else "1P",
            icon = Icons.Default.Visibility,
            color = if (isTpp) MythicGold else VanguardBlue,
            active = isTpp,
            sizeDp = perspDp,
            alpha = perspCfg.alpha,
            modifier = Modifier
                .offset {
                    IntOffset((perspCfg.xFraction * widthPx - perspPx / 2f).roundToInt(), (perspCfg.yFraction * heightPx - perspPx / 2f).roundToInt())
                }
                .testTag("hud_perspective_button"),
            onTap = onTogglePerspective
        )
    }
}

@Composable
private fun VirtualJoystick(
    alpha: Float,
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knobOffsetX by remember { mutableFloatStateOf(0f) }
    var knobOffsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .alpha(alpha)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.width / 2f) * 0.72f

                    fun update(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = sqrt(dx * dx + dy * dy)
                        val clamped = dist.coerceAtMost(maxRadius)
                        val angle = kotlin.math.atan2(dy, dx)
                        knobOffsetX = if (dist > 1f) cos(angle) * clamped else 0f
                        knobOffsetY = if (dist > 1f) sin(angle) * clamped else 0f
                        val normX = (knobOffsetX / maxRadius).coerceIn(-1f, 1f)
                        val normY = (-knobOffsetY / maxRadius).coerceIn(-1f, 1f)
                        onMove(normX, normY)
                    }

                    update(down.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        ch.consume()
                        update(ch.position)
                    }
                    knobOffsetX = 0f
                    knobOffsetY = 0f
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            // Smoked-glass outer housing
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4A1A2230), Color(0x88090C12)),
                    center = center,
                    radius = r
                ),
                radius = r * 0.92f
            )
            drawCircle(
                color = Color(0x99CBD5E1),
                radius = r * 0.92f,
                style = Stroke(width = 2.2f)
            )
            // Subtle cardinal ticks inside ring
            drawLine(Color(0x38FFFFFF), Offset(center.x - r * 0.65f, center.y), Offset(center.x + r * 0.65f, center.y), strokeWidth = 1.4f)
            drawLine(Color(0x38FFFFFF), Offset(center.x, center.y - r * 0.65f), Offset(center.x, center.y + r * 0.65f), strokeWidth = 1.4f)

            // Tactical auto-sprint chevron at top edge
            val chevronY = center.y - r * 0.98f
            val chevColor = if (-knobOffsetY > r * 0.42f) MythicGold else Color(0xCCFFFFFF)
            val p1 = Path().apply {
                moveTo(center.x - 10f, chevronY + 8f)
                lineTo(center.x, chevronY)
                lineTo(center.x + 10f, chevronY + 8f)
            }
            drawPath(p1, color = chevColor, style = Stroke(width = 2.4f))

            // Smoked translucent inner thumbstick cap
            val knobCenter = Offset(center.x + knobOffsetX, center.y + knobOffsetY)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xF0FFFFFF), Color(0xAABFC9D6)),
                    center = knobCenter,
                    radius = r * 0.34f
                ),
                radius = r * 0.32f,
                center = knobCenter
            )
            drawCircle(
                color = Color(0x55000000),
                radius = r * 0.32f,
                center = knobCenter,
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    sizeDp: androidx.compose.ui.unit.Dp,
    alpha: Float,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit,
    onDragDelta: ((Float, Float) -> Unit)? = null
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (pressed) {
                        listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.45f), Color(0xD810141C))
                    } else {
                        listOf(Color(0xA61D2430), Color(0xBD0D1118))
                    }
                )
            )
            .border(
                width = if (pressed) 2.2.dp else 1.6.dp,
                color = if (pressed) MythicGold else Color(0xD9E2E8F0),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var prev = down.position
                    pressed = true
                    onPressChanged(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val d = ch.position - prev
                        prev = ch.position
                        if (onDragDelta != null && (d.x != 0f || d.y != 0f)) {
                            onDragDelta(d.x, d.y)
                        }
                        ch.consume()
                    }
                    pressed = false
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            drawCircle(
                color = (if (pressed) MythicGold else color).copy(alpha = if (pressed) 0.72f else 0.32f),
                radius = size.minDimension / 2f,
                style = Stroke(width = 2.0f)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (pressed) Color.White else Color(0xFFF1F5F9),
                modifier = Modifier.size(sizeDp * 0.44f)
            )
            Text(
                label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 8.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TapActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    active: Boolean,
    sizeDp: androidx.compose.ui.unit.Dp,
    alpha: Float,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (active) {
                        listOf(color.copy(alpha = 0.56f), Color(0xC8111620))
                    } else {
                        listOf(Color(0x961C222E), Color(0xB40C1017))
                    }
                )
            )
            .border(
                width = if (active) 2.dp else 1.4.dp,
                color = if (active) color else Color(0xCCE2E8F0),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onTap()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) Color.White else color,
                modifier = Modifier.size(sizeDp * 0.40f)
            )
            Text(
                label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 7.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DynamicCrosshair(
    weapon: WeaponType,
    spread: Float,
    enemyUnder: Boolean,
    hitmarkerAlpha: Float,
    hitmarkerHeadshot: Boolean,
    lastHitDamage: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(110.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val color = if (enemyUnder) CrimsonFire else Color.White.copy(alpha = 0.92f)

            if (weapon.category == WeaponCategory.MELEE) {
                // Crisp melee slash diamond reticle + center dot
                val r = 10f
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(diamond, color = color.copy(alpha = 0.85f), style = Stroke(width = 2.2f))
                drawCircle(color, radius = 2.6f, center = Offset(cx, cy))
            } else if (weapon.category == WeaponCategory.SHOTGUN) {
                // CODM circular shotgun spread ring + cardinal ticks + center dot
                val ringRadius = (18f + spread * 12f).coerceIn(18f, 44f)
                drawCircle(
                    color = color.copy(alpha = 0.82f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.4f)
                )
                val tick = 7f
                drawLine(color, Offset(cx - ringRadius - tick, cy), Offset(cx - ringRadius + 2f, cy), strokeWidth = 2.2f)
                drawLine(color, Offset(cx + ringRadius - 2f, cy), Offset(cx + ringRadius + tick, cy), strokeWidth = 2.2f)
                drawLine(color, Offset(cx, cy - ringRadius - tick), Offset(cx, cy - ringRadius + 2f), strokeWidth = 2.2f)
                drawLine(color, Offset(cx, cy + ringRadius - 2f), Offset(cx, cy + ringRadius + tick), strokeWidth = 2.2f)
                drawCircle(color, radius = 2.4f, center = Offset(cx, cy))
            } else {
                val baseGap = when (weapon.category) {
                    WeaponCategory.SNIPER -> 9f
                    WeaponCategory.MARKSMAN -> 7f
                    WeaponCategory.LMG -> 8.5f
                    else -> 6.5f
                }
                val gap = (baseGap * spread).coerceIn(5f, 30f)
                val tick = if (weapon.category == WeaponCategory.SNIPER) 12f else 9.5f
                drawLine(color, Offset(cx - gap - tick, cy), Offset(cx - gap, cy), strokeWidth = 2.5f)
                drawLine(color, Offset(cx + gap, cy), Offset(cx + gap + tick, cy), strokeWidth = 2.5f)
                drawLine(color, Offset(cx, cy - gap - tick), Offset(cx, cy - gap), strokeWidth = 2.5f)
                drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + gap + tick), strokeWidth = 2.5f)
                drawCircle(color, radius = 2.2f, center = Offset(cx, cy))
            }

            if (hitmarkerAlpha > 0.01f) {
                val hc = (if (hitmarkerHeadshot) MythicGold else Color.White).copy(alpha = hitmarkerAlpha)
                val d1 = 7f
                val d2 = 18f
                drawLine(hc, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 3.6f)
                drawLine(hc, Offset(cx + d1, cy - d1), Offset(cx + d2, cy - d2), strokeWidth = 3.6f)
                drawLine(hc, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 3.6f)
                drawLine(hc, Offset(cx + d1, cy + d1), Offset(cx + d2, cy + d2), strokeWidth = 3.6f)
            }
        }

        if (hitmarkerAlpha > 0.05f && lastHitDamage > 0) {
            Text(
                text = "-$lastHitDamage",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = (if (hitmarkerHeadshot) MythicGold else CrimsonFire).copy(alpha = hitmarkerAlpha),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 26.dp, y = (-20).dp)
            )
        }
    }
}

@Composable
private fun HitmarkerOnly(
    alpha: Float,
    isHeadshot: Boolean,
    lastHitDamage: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val hc = (if (isHeadshot) MythicGold else Color.White).copy(alpha = alpha)
            val d1 = 7f
            val d2 = 19f
            drawLine(hc, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 3.8f)
            drawLine(hc, Offset(cx + d1, cy - d1), Offset(cx + d2, cy - d2), strokeWidth = 3.8f)
            drawLine(hc, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 3.8f)
            drawLine(hc, Offset(cx + d1, cy + d1), Offset(cx + d2, cy + d2), strokeWidth = 3.8f)
        }
        if (alpha > 0.05f && lastHitDamage > 0) {
            Text(
                text = "-$lastHitDamage",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = (if (isHeadshot) MythicGold else CrimsonFire).copy(alpha = alpha),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 26.dp, y = (-20).dp)
            )
        }
    }
}

@Composable
private fun SniperScopeOverlay(
    alpha: Float,
    flameColor: Color = CrimsonFire,
    skinLabel: String = "LOTUS FLAMES"
) {
    Box(modifier = Modifier.fillMaxSize().alpha(alpha)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val lensRadius = size.minDimension * 0.43f

            // Crystal-clear interior optic glass with dark matte outer frame
            drawCircle(
                color = Color.Black.copy(alpha = 0.94f),
                radius = lensRadius + size.maxDimension * 0.45f,
                center = Offset(cx, cy),
                style = Stroke(width = size.maxDimension * 0.90f)
            )

            // Outer fiery halo & sharp Lotus circular bezel ring
            drawCircle(
                color = flameColor.copy(alpha = 0.26f),
                radius = lensRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 14f)
            )
            drawCircle(
                color = flameColor.copy(alpha = 0.92f),
                radius = lensRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 4.2f)
            )

            // Symmetrical Left & Right Lotus Flame Wisps inside the bezel
            for (side in listOf(-1f, 1f)) {
                val flamePath = Path().apply {
                    val baseX = cx + side * lensRadius * 0.90f
                    moveTo(baseX, cy + lensRadius * 0.30f)
                    cubicTo(
                        cx + side * lensRadius * 0.74f, cy + lensRadius * 0.14f,
                        cx + side * lensRadius * 0.98f, cy - lensRadius * 0.04f,
                        cx + side * lensRadius * 0.76f, cy - lensRadius * 0.26f
                    )
                    cubicTo(
                        cx + side * lensRadius * 0.85f, cy - lensRadius * 0.12f,
                        cx + side * lensRadius * 0.66f, cy - lensRadius * 0.02f,
                        cx + side * lensRadius * 0.80f, cy + lensRadius * 0.18f
                    )
                    close()
                }
                drawPath(flamePath, color = flameColor.copy(alpha = 0.78f))
                drawPath(flamePath, color = MythicGold.copy(alpha = 0.45f), style = Stroke(width = 1.6f))
            }

            // Sharp crimson crosshair stadia lines (subtle gap around center spark)
            val centerGap = 10f
            val lineLen = lensRadius * 0.78f
            drawLine(flameColor.copy(alpha = 0.88f), Offset(cx - lineLen, cy), Offset(cx - centerGap, cy), strokeWidth = 2.0f)
            drawLine(flameColor.copy(alpha = 0.88f), Offset(cx + centerGap, cy), Offset(cx + lineLen, cy), strokeWidth = 2.0f)
            drawLine(flameColor.copy(alpha = 0.88f), Offset(cx, cy - lineLen), Offset(cx, cy - centerGap), strokeWidth = 2.0f)
            drawLine(flameColor.copy(alpha = 0.88f), Offset(cx, cy + centerGap), Offset(cx, cy + lineLen), strokeWidth = 2.0f)

            // Fine precision mil-tick notches
            for (i in 1..5) {
                val off = i * (lensRadius * 0.13f)
                val tickH = if (i % 2 == 0) 7f else 4f
                drawLine(Color.Black.copy(alpha = 0.85f), Offset(cx - off, cy - tickH), Offset(cx - off, cy + tickH), strokeWidth = 1.6f)
                drawLine(Color.Black.copy(alpha = 0.85f), Offset(cx + off, cy - tickH), Offset(cx + off, cy + tickH), strokeWidth = 1.6f)
                drawLine(Color.Black.copy(alpha = 0.85f), Offset(cx - tickH, cy + off), Offset(cx + tickH, cy + off), strokeWidth = 1.6f)
            }

            // Glowing fiery 4-point star flare at exact crosshair center
            drawCircle(flameColor.copy(alpha = 0.35f), 13f, Offset(cx, cy))
            drawLine(MythicGold.copy(alpha = 0.90f), Offset(cx - 12f, cy), Offset(cx + 12f, cy), strokeWidth = 2.2f)
            drawLine(MythicGold.copy(alpha = 0.90f), Offset(cx, cy - 12f), Offset(cx, cy + 12f), strokeWidth = 2.2f)
            drawCircle(Color.White, 3.0f, Offset(cx, cy))
        }
        Text(
            text = "$skinLabel • 4.0x OPTIC",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = MythicGold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
        )
    }
}

@Composable
private fun TacticalOpticOverlay(
    alpha: Float,
    opticAccent: Color,
    isMarksman: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize().alpha(alpha)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val lensR = size.minDimension * if (isMarksman) 0.34f else 0.42f

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                center = Offset(cx, cy),
                radius = lensR * 1.65f
            )
        )
        // Subtle open peripheral tick brackets so the centered 3D sight remains crisp and unobstructed
        val b = lensR * 0.56f
        val tick = if (isMarksman) 14f else 10f
        drawLine(opticAccent.copy(alpha = 0.55f), Offset(cx - b, cy - tick), Offset(cx - b, cy + tick), strokeWidth = 1.8f)
        drawLine(opticAccent.copy(alpha = 0.55f), Offset(cx + b, cy - tick), Offset(cx + b, cy + tick), strokeWidth = 1.8f)
    }
}

@Composable
private fun SanitariumMiniRadar(hudState: HudState) {
    val mapDef = remember(hudState.mapId) { TacticalMaps.get(hudState.mapId) }
    Surface(
        color = VoidObsidian.copy(alpha = 0.78f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, hudState.mapId.accent.copy(alpha = 0.7f))
    ) {
        Canvas(modifier = Modifier.size(86.dp).padding(4.dp)) {
            val scale = size.width / (mapDef.arenaHalf * 2f)
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Draw real map cover footprints cleanly for situational awareness
            for (b in mapDef.boxes) {
                if (!b.blocksMovement || b.maxY - b.minY < 0.8f || b.maxX - b.minX > mapDef.arenaHalf * 1.9f) continue
                val left = cx + b.minX * scale
                val top = cy + b.minZ * scale
                val w = ((b.maxX - b.minX) * scale).coerceAtLeast(2f)
                val h = ((b.maxZ - b.minZ) * scale).coerceAtLeast(2f)
                drawRect(
                    color = Color(0x4C94A3B8),
                    topLeft = Offset(left, top),
                    size = Size(w, h)
                )
            }

            // Draw combatants
            for (c in hudState.minimapEntities) {
                val px = cx + c.x * scale
                val py = cy + c.z * scale
                if (c.isLocalPlayer) {
                    drawCircle(MythicGold, radius = 4.2f, center = Offset(px, py))
                } else if (c.team == Team.BLUE) {
                    drawCircle(VanguardBlue, radius = 2.8f, center = Offset(px, py))
                } else {
                    drawCircle(PhantomRed, radius = 2.8f, center = Offset(px, py))
                }
            }
        }
    }
}

@Composable
private fun ScoreboardModal(
    hudState: HudState,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 680.dp)
                .clickable(enabled = false) {},
            colors = CardDefaults.cardColors(containerColor = TacticalSlate),
            border = BorderStroke(1.5.dp, MythicGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${hudState.mapId.displayName} 5V5 SCOREBOARD", style = MaterialTheme.typography.titleLarge, color = MythicGold)
                    Text("TAP TO CLOSE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextMuted)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TeamScoreColumn(
                        title = "VANGUARD (${hudState.blueScore})",
                        color = VanguardBlue,
                        players = hudState.scoreboard.filter { it.team == Team.BLUE },
                        modifier = Modifier.weight(1f)
                    )
                    TeamScoreColumn(
                        title = "PHANTOM (${hudState.redScore})",
                        color = PhantomRed,
                        players = hudState.scoreboard.filter { it.team == Team.RED },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamScoreColumn(
    title: String,
    color: Color,
    players: List<CombatantSnapshot>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = color)
        players.forEach { p ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (p.isLocalPlayer) color.copy(alpha = 0.2f) else VoidObsidian)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (p.isLocalPlayer) "${p.name}*" else p.name,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${p.kills}/${p.deaths}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = MythicGold
                )
            }
        }
    }
}

@Composable
private fun SlideSpeedLinesOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val innerR = size.minDimension * 0.40f
        val outerR = size.maxDimension * 0.72f
        val lineCount = 24
        for (i in 0 until lineCount) {
            val angle = (i * (360f / lineCount)) * (Math.PI / 180.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val start = Offset(cx + cosA * innerR, cy + sinA * innerR)
            val end = Offset(cx + cosA * outerR, cy + sinA * outerR)
            drawLine(
                color = Color.White.copy(alpha = if (i % 2 == 0) 0.22f else 0.12f),
                start = start,
                end = end,
                strokeWidth = if (i % 3 == 0) 3.2f else 1.8f
            )
        }
    }
}

@Composable
private fun PauseOverlay(
    mapName: String,
    difficultyLabel: String,
    activeWeapon: WeaponType,
    settings: GameSettings,
    activeSkin: WeaponSkin,
    activeOperator: OperatorSkin,
    cameraPerspective: CameraPerspective,
    shoulderOffset: Float,
    onTogglePerspective: () -> Unit,
    onSwapShoulder: () -> Unit,
    onSelectFinishTier: (WeaponFinishTier) -> Unit,
    onSelectOperatorTier: (OperatorTier) -> Unit,
    onSelectSkin: (WeaponSkin) -> Unit,
    onSelectOperator: (OperatorSkin) -> Unit,
    onResume: () -> Unit,
    onSettings: () -> Unit,
    onQuit: () -> Unit
) {
    val customSkins = remember(activeWeapon) { WeaponSkin.forWeapon(activeWeapon) }
    val activeAppearance = settings.resolveWeaponAppearance(activeWeapon)
    val isTpp = cameraPerspective == CameraPerspective.THIRD_PERSON
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 490.dp).fillMaxWidth(0.92f),
            colors = CardDefaults.cardColors(containerColor = TacticalSlate),
            border = BorderStroke(1.5.dp, ArmorBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MATCH PAUSED", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    "$mapName 5V5 • BOTS: ${difficultyLabel.uppercase()} • ${cameraPerspective.label}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MythicGold
                )

                // Quick 1P/3P & Shoulder toggle row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTogglePerspective,
                        modifier = Modifier.weight(1f).height(44.dp).testTag("pause_toggle_perspective"),
                        border = BorderStroke(1.2.dp, if (isTpp) MythicGold else VanguardBlue)
                    ) {
                        Text(
                            if (isTpp) "VIEW: 3RD PERSON" else "VIEW: 1ST PERSON",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = if (isTpp) MythicGold else VanguardBlue
                        )
                    }
                    if (isTpp) {
                        OutlinedButton(
                            onClick = onSwapShoulder,
                            modifier = Modifier.weight(1f).height(44.dp).testTag("pause_swap_shoulder"),
                            border = BorderStroke(1.2.dp, ArmorBorder)
                        ) {
                            Text(
                                if (shoulderOffset >= 0f) "SHOULDER: RIGHT" else "SHOULDER: LEFT",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // Weapon Finish Tier Selector (MYTHIC / OBSIDIAN GOLD / TACTICAL)
                Text(
                    text = "${activeWeapon.shortName.uppercase()} • ${activeAppearance.skinName.uppercase()}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = activeAppearance.uiAccent
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeaponFinishTier.entries.forEach { tier ->
                        val selected = tier == settings.weaponFinishTier
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectFinishTier(tier) },
                            color = if (selected) activeAppearance.uiAccent.copy(alpha = 0.26f) else VoidObsidian,
                            border = BorderStroke(1.2.dp, if (selected) activeAppearance.uiAccent else ArmorBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = tier.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) activeAppearance.uiAccent else TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (customSkins.isNotEmpty() && settings.weaponFinishTier == WeaponFinishTier.MYTHIC) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customSkins.forEach { skin ->
                            val selected = skin == activeSkin
                            Surface(
                                modifier = Modifier
                                    .clickable { onSelectSkin(skin) }
                                    .testTag("pause_skin_${skin.name.lowercase()}"),
                                color = if (selected) skin.uiAccent.copy(alpha = 0.26f) else VoidObsidian,
                                border = BorderStroke(1.2.dp, if (selected) skin.uiAccent else ArmorBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = skin.skinName.uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) skin.uiAccent else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Operator Tier + Horizontal Scrollable 24-Operator Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeOperator.opName} • ${activeOperator.title.uppercase()}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = activeOperator.uiAccent,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OperatorTier.entries.forEach { opTier ->
                            val sel = opTier == settings.operatorTier
                            Surface(
                                modifier = Modifier.clickable { onSelectOperatorTier(opTier) },
                                color = if (sel) MythicGold.copy(alpha = 0.24f) else VoidObsidian,
                                border = BorderStroke(1.dp, if (sel) MythicGold else ArmorBorder),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = opTier.label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) MythicGold else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OperatorSkin.entries.forEach { op ->
                        val sel = op == activeOperator
                        Surface(
                            modifier = Modifier.clickable { onSelectOperator(op) },
                            color = if (sel) op.uiAccent.copy(alpha = 0.28f) else VoidObsidian,
                            border = BorderStroke(1.dp, if (sel) op.uiAccent else ArmorBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = op.opName,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) op.uiAccent else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire)
                ) {
                    Text("RESUME BATTLE", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, MythicGold)
                ) {
                    Text("CAMERA / SENS / HUD / 165 FPS", style = MaterialTheme.typography.labelLarge, color = MythicGold)
                }
                OutlinedButton(
                    onClick = onQuit,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, ArmorBorder)
                ) {
                    Text("RETURN TO LOBBY", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun MatchResultOverlay(
    hudState: HudState,
    onPlayAgain: () -> Unit,
    onReturnLobby: () -> Unit
) {
    val local = hudState.scoreboard.firstOrNull { it.isLocalPlayer }
    val isVictory = local != null && hudState.winningTeam == local.team

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState()),
            colors = CardDefaults.cardColors(containerColor = TacticalSlate),
            border = BorderStroke(2.dp, if (isVictory) MythicGold else CrimsonFire),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isVictory) "VICTORY" else if (hudState.winningTeam == null) "DRAW" else "DEFEAT",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (isVictory) MythicGold else CrimsonFire
                )
                Text(
                    text = "VANGUARD ${hudState.blueScore}  -  ${hudState.redScore} PHANTOM",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TeamScoreColumn(
                        title = "VANGUARD",
                        color = VanguardBlue,
                        players = hudState.scoreboard.filter { it.team == Team.BLUE },
                        modifier = Modifier.weight(1f)
                    )
                    TeamScoreColumn(
                        title = "PHANTOM",
                        color = PhantomRed,
                        players = hudState.scoreboard.filter { it.team == Team.RED },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onReturnLobby,
                        modifier = Modifier.weight(1f).height(50.dp),
                        border = BorderStroke(1.dp, ArmorBorder)
                    ) {
                        Text("MAIN LOBBY", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                    if (!hudState.isMultiplayer) {
                        Button(
                            onClick = onPlayAgain,
                            modifier = Modifier.weight(1f).height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
