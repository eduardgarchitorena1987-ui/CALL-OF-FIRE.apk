package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CameraPerspective
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.GyroMode
import com.example.model.HudButtonConfig
import com.example.model.HudButtonId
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
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: GameSettings,
    gyroAvailable: Boolean,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onUpdateHudButton: (HudButtonId, HudButtonConfig) -> Unit,
    onResetHud: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val tabs = listOf("SENS & GYRO", "GRAPHICS & FPS", "HUD BUTTONS", "AUDIO")
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("TACTICAL SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }

                val viewTag = if (settings.cameraPerspective == CameraPerspective.THIRD_PERSON) "3P" else "1P"
                Text(
                    text = "$viewTag • ${settings.graphicsQuality.label.uppercase()} • ${settings.targetFps} FPS",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MythicGold
                )
            }

            // Tab Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val active = idx == selectedTab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                            .testTag("settings_tab_$idx"),
                        color = if (active) CrimsonFire.copy(alpha = 0.22f) else TacticalSlate,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) CrimsonFire else ArmorBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = if (active) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            // Tab Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> SensitivityAndGyroTab(settings, gyroAvailable, onUpdateSettings)
                    1 -> GraphicsAndFpsTab(settings, onUpdateSettings)
                    2 -> HudLayoutEditorTab(settings, onUpdateSettings, onUpdateHudButton, onResetHud)
                    3 -> AudioTab(settings, onUpdateSettings)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SensitivityAndGyroTab(
    settings: GameSettings,
    gyroAvailable: Boolean,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit
) {
    SettingsSectionCard("OPERATOR PROFILE") {
        OutlinedTextField(
            value = settings.playerName,
            onValueChange = { name -> onUpdate { it.copy(playerName = name.take(14)) } },
            label = { Text("Callsign") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MythicGold,
                unfocusedBorderColor = ArmorBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    SettingsSectionCard("CAMERA PERSPECTIVE & 3RD PERSON") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CameraPerspective.entries.forEach { mode ->
                val active = mode == settings.cameraPerspective
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onUpdate { it.copy(cameraPerspective = mode) } }
                        .testTag("perspective_${mode.name.lowercase()}"),
                    color = if (active) MythicGold.copy(alpha = 0.22f) else VoidObsidian,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) MythicGold else ArmorBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = mode.label,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (active) MythicGold else TextSecondary
                        )
                    }
                }
            }
        }

        SettingSliderRow(
            label = "3P Camera Distance",
            value = settings.tppDistance,
            range = 1.80f..4.80f,
            valueLabel = "${"%.2f".format(settings.tppDistance)}m"
        ) { v -> onUpdate { it.copy(tppDistance = v) } }

        val shoulderDir = when {
            settings.tppShoulderOffset > 0.05f -> "RIGHT +${"%.2f".format(settings.tppShoulderOffset)}m"
            settings.tppShoulderOffset < -0.05f -> "LEFT ${"%.2f".format(settings.tppShoulderOffset)}m"
            else -> "CENTER 0.00m"
        }
        SettingSliderRow(
            label = "3P Shoulder Offset (L / R)",
            value = settings.tppShoulderOffset,
            range = -0.90f..0.90f,
            valueLabel = shoulderDir
        ) { v -> onUpdate { it.copy(tppShoulderOffset = v) } }

        SettingSliderRow(
            label = "3P Camera Height",
            value = settings.tppHeightOffset,
            range = 0.00f..0.80f,
            valueLabel = "+${"%.2f".format(settings.tppHeightOffset)}m"
        ) { v -> onUpdate { it.copy(tppHeightOffset = v) } }

        SettingSwitchRow(
            label = "Tactical Aim Assist",
            checked = settings.aimAssistEnabled
        ) { onUpdate { it.copy(aimAssistEnabled = !it.aimAssistEnabled) } }
    }

    SettingsSectionCard("AIM SENSITIVITY") {
        SettingSliderRow(
            label = "Camera Look Sensitivity",
            value = settings.lookSensitivity,
            range = 0.25f..2.50f,
            valueLabel = "${"%.2f".format(settings.lookSensitivity)}x"
        ) { v -> onUpdate { it.copy(lookSensitivity = v) } }

        SettingSliderRow(
            label = "ADS Sensitivity",
            value = settings.adsSensitivity,
            range = 0.20f..2.00f,
            valueLabel = "${"%.2f".format(settings.adsSensitivity)}x"
        ) { v -> onUpdate { it.copy(adsSensitivity = v) } }

        SettingSliderRow(
            label = "Sniper Scope Sensitivity",
            value = settings.sniperScopeSensitivity,
            range = 0.15f..1.80f,
            valueLabel = "${"%.2f".format(settings.sniperScopeSensitivity)}x"
        ) { v -> onUpdate { it.copy(sniperScopeSensitivity = v) } }
    }

    SettingsSectionCard("GYROSCOPE AIMING") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gyro Sensor Status", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            Text(
                text = if (gyroAvailable) "HARDWARE READY" else "NOT DETECTED",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = if (gyroAvailable) TacticalGreen else CrimsonFire
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GyroMode.entries.forEach { mode ->
                val active = mode == settings.gyroMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onUpdate { it.copy(gyroMode = mode) } }
                        .testTag("gyro_mode_${mode.name.lowercase()}"),
                    color = if (active) VanguardBlue.copy(alpha = 0.22f) else VoidObsidian,
                    border = BorderStroke(1.dp, if (active) VanguardBlue else ArmorBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = mode.label.uppercase(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (active) VanguardBlue else TextSecondary
                        )
                    }
                }
            }
        }

        SettingSliderRow(
            label = "Gyroscope Sensitivity",
            value = settings.gyroSensitivity,
            range = 0.20f..2.60f,
            valueLabel = "${"%.2f".format(settings.gyroSensitivity)}x"
        ) { v -> onUpdate { it.copy(gyroSensitivity = v) } }

        SettingSwitchRow(
            label = "Invert Gyro Y-Axis",
            checked = settings.invertGyroY
        ) { onUpdate { it.copy(invertGyroY = !it.invertGyroY) } }
    }
}

@Composable
private fun GraphicsAndFpsTab(
    settings: GameSettings,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit
) {
    SettingsSectionCard("GRAPHICS QUALITY") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphicsQuality.entries.forEach { q ->
                val active = q == settings.graphicsQuality
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onUpdate { it.copy(graphicsQuality = q) } }
                        .testTag("graphics_${q.name.lowercase()}"),
                    color = if (active) MythicGold.copy(alpha = 0.2f) else VoidObsidian,
                    border = BorderStroke(1.dp, if (active) MythicGold else ArmorBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = q.label.uppercase(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (active) MythicGold else TextSecondary
                        )
                    }
                }
            }
        }
    }

    SettingsSectionCard("FRAME RATE & TELEMETRY") {
        Text("Target Frame Rate (FPS)", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(30, 60, 90, 120, 165).forEach { fps ->
                val active = fps == settings.targetFps
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onUpdate { it.copy(targetFps = fps) } }
                        .testTag("fps_cap_$fps"),
                    color = if (active) TacticalGreen.copy(alpha = 0.2f) else VoidObsidian,
                    border = BorderStroke(1.dp, if (active) TacticalGreen else ArmorBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "$fps FPS",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (active) TacticalGreen else TextSecondary
                        )
                    }
                }
            }
        }

        SettingSwitchRow(
            label = "Show Live FPS & Frame Time HUD",
            checked = settings.showFps
        ) { onUpdate { it.copy(showFps = !it.showFps) } }

        SettingSliderRow(
            label = "Camera Field of View (FOV)",
            value = settings.fovDegrees,
            range = 65f..110f,
            valueLabel = "${settings.fovDegrees.toInt()}°"
        ) { v -> onUpdate { it.copy(fovDegrees = v) } }

        SettingSliderRow(
            label = "First-Person Weapon FOV",
            value = settings.viewmodelFovDegrees,
            range = 45f..95f,
            valueLabel = "${settings.viewmodelFovDegrees.toInt()}°"
        ) { v -> onUpdate { it.copy(viewmodelFovDegrees = v) } }

        SettingSwitchRow(
            label = "Dynamic Muzzle Lighting",
            checked = settings.dynamicShadows
        ) { onUpdate { it.copy(dynamicShadows = !it.dynamicShadows) } }

        SettingSwitchRow(
            label = "Impact Sparks & Dust Particles",
            checked = settings.muzzleParticles
        ) { onUpdate { it.copy(muzzleParticles = !it.muzzleParticles) } }
    }
}

@Composable
private fun HudLayoutEditorTab(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onUpdateHudButton: (HudButtonId, HudButtonConfig) -> Unit,
    onResetHud: () -> Unit
) {
    var selectedBtn by remember { mutableStateOf(HudButtonId.FIRE) }
    val selectedCfg = settings.hudLayout[selectedBtn]
        ?: HudButtonConfig(selectedBtn.defaultX, selectedBtn.defaultY, selectedBtn.defaultScale, selectedBtn.defaultAlpha)

    SettingsSectionCard("MOVEMENT & FIRING OPTIONS") {
        SettingSwitchRow(
            label = "Auto-Sprint on Joystick Push",
            checked = settings.autoSprint
        ) { onUpdateSettings { it.copy(autoSprint = !it.autoSprint) } }

        SettingSwitchRow(
            label = "Extra Left-Thumb Fire Button",
            checked = settings.leftFireEnabled
        ) { onUpdateSettings { it.copy(leftFireEnabled = !it.leftFireEnabled) } }
    }

    SettingsSectionCard("CUSTOMIZE BUTTON LAYOUT (DRAG TO MOVE)") {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1218))
                .border(1.dp, ArmorBorder, RoundedCornerShape(10.dp))
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            Text(
                text = "DRAG BUTTONS ANYWHERE",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextMuted,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            )

            HudButtonId.entries.forEach { id ->
                val cfg = settings.hudLayout[id] ?: HudButtonConfig(id.defaultX, id.defaultY, id.defaultScale, id.defaultAlpha)
                val isSelected = id == selectedBtn
                val btnSizeDp = (38f * cfg.scale).dp
                val btnSizePx = with(density) { btnSizeDp.toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (cfg.xFraction * widthPx - btnSizePx / 2f).roundToInt(),
                                y = (cfg.yFraction * heightPx - btnSizePx / 2f).roundToInt()
                            )
                        }
                        .size(btnSizeDp)
                        .alpha(cfg.alpha)
                        .clip(CircleShape)
                        .background(if (isSelected) CrimsonFire.copy(alpha = 0.7f) else ArmorSurface)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MythicGold else TextSecondary,
                            shape = CircleShape
                        )
                        .pointerInput(id, widthPx, heightPx) {
                            detectDragGestures(
                                onDragStart = { selectedBtn = id },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val latest = settings.hudLayout[id] ?: cfg
                                    val nx = (latest.xFraction + dragAmount.x / widthPx).coerceIn(0.06f, 0.94f)
                                    val ny = (latest.yFraction + dragAmount.y / heightPx).coerceIn(0.12f, 0.92f)
                                    onUpdateHudButton(id, latest.copy(xFraction = nx, yFraction = ny))
                                }
                            )
                        }
                        .clickable { selectedBtn = id },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = id.label.take(4).uppercase(),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 8.sp,
                        color = TextPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Selected: ${selectedBtn.label.uppercase()}",
            style = MaterialTheme.typography.titleMedium,
            color = MythicGold
        )

        SettingSliderRow(
            label = "Button Scale",
            value = selectedCfg.scale,
            range = 0.65f..1.50f,
            valueLabel = "${(selectedCfg.scale * 100).toInt()}%"
        ) { s -> onUpdateHudButton(selectedBtn, selectedCfg.copy(scale = s)) }

        SettingSliderRow(
            label = "Button Opacity",
            value = selectedCfg.alpha,
            range = 0.30f..1.00f,
            valueLabel = "${(selectedCfg.alpha * 100).toInt()}%"
        ) { a -> onUpdateHudButton(selectedBtn, selectedCfg.copy(alpha = a)) }

        OutlinedButton(
            onClick = onResetHud,
            border = BorderStroke(1.dp, ArmorBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TextSecondary)
            Spacer(Modifier.width(6.dp))
            Text("RESET DEFAULT HUD LAYOUT", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        }
    }
}

@Composable
private fun AudioTab(
    settings: GameSettings,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit
) {
    SettingsSectionCard("TACTICAL AUDIO MIX") {
        SettingSliderRow(
            label = "Master Volume",
            value = settings.masterVolume,
            range = 0f..1f,
            valueLabel = "${(settings.masterVolume * 100).toInt()}%"
        ) { v -> onUpdate { it.copy(masterVolume = v) } }

        SettingSliderRow(
            label = "Gunfire & Movement SFX",
            value = settings.sfxVolume,
            range = 0f..1f,
            valueLabel = "${(settings.sfxVolume * 100).toInt()}%"
        ) { v -> onUpdate { it.copy(sfxVolume = v) } }

        SettingSwitchRow(
            label = "Hitmarker & Headshot Audio",
            checked = settings.hitmarkerSound
        ) { onUpdate { it.copy(hitmarkerSound = !it.hitmarkerSound) } }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TacticalSlate),
        border = BorderStroke(1.dp, ArmorBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MythicGold)
            content()
        }
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(valueLabel, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = MythicGold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CrimsonFire,
                activeTrackColor = CrimsonFire,
                inactiveTrackColor = VoidObsidian
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = CrimsonFire,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = VoidObsidian
            )
        )
    }
}
