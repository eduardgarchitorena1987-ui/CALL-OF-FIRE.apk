package com.example.ui

import android.opengl.GLSurfaceView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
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
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.renderer.LobbyPreviewRenderer
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.ResolvedWeaponAppearance
import com.example.model.WeaponCategory
import com.example.model.WeaponFinishTier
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

@Composable
fun GunsmithModal(
    settings: GameSettings,
    onSelectPrimary: (WeaponType) -> Unit,
    onSelectSecondary: (WeaponType) -> Unit,
    onSelectFinishTier: (WeaponFinishTier) -> Unit,
    onSelectCustomSkin: (WeaponSkin) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<WeaponCategory?>(null) }
    var inspectedWeapon by remember { mutableStateOf(settings.primaryWeapon) }
    val weapons = remember(selectedCategory) {
        if (selectedCategory == null) WeaponType.entries
        else WeaponType.byCategory(selectedCategory!!)
    }
    val appearance = settings.resolveWeaponAppearance(inspectedWeapon)
    val customSkins = remember(inspectedWeapon) { WeaponSkin.forWeapon(inspectedWeapon) }
    var equipFeedbackMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(equipFeedbackMessage) {
        if (equipFeedbackMessage != null) {
            delay(1800L)
            equipFeedbackMessage = null
        }
    }

    var inspectYawDeg by remember { mutableFloatStateOf(0f) }
    var inspectPitchDeg by remember { mutableFloatStateOf(0f) }
    val weaponRenderer = remember {
        LobbyPreviewRenderer(LobbyPreviewRenderer.PreviewMode.WEAPON_ONLY)
    }
    val weaponGlView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(weaponRenderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }
    DisposableEffect(Unit) {
        weaponGlView.onResume()
        onDispose {
            weaponGlView.onPause()
        }
    }

    fun triggerEquipPrimary(w: WeaponType) {
        onSelectPrimary(w)
        equipFeedbackMessage = "EQUIPPED ${w.shortName.uppercase()} TO PRIMARY"
    }

    fun triggerEquipSecondary(w: WeaponType) {
        onSelectSecondary(w)
        equipFeedbackMessage = "EQUIPPED ${w.shortName.uppercase()} TO SECONDARY"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE606080D))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(8.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxSize(),
                colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                border = BorderStroke(1.5.dp, appearance.uiAccent.copy(alpha = 0.78f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Header + Finish Tier Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "GUNSMITH ARSENAL • ${WeaponType.entries.size} MYTHIC WEAPONS",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MythicGold,
                                    letterSpacing = 1.2.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (equipFeedbackMessage != null) {
                                    Surface(
                                        color = TacticalGreen.copy(alpha = 0.24f),
                                        border = BorderStroke(1.dp, TacticalGreen),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = equipFeedbackMessage!!,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TacticalGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "PRIMARY: ${settings.primaryWeapon.shortName.uppercase()}  |  SECONDARY: ${settings.secondaryWeapon.shortName.uppercase()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WeaponFinishTier.entries.forEach { tier ->
                                val sel = tier == settings.weaponFinishTier
                                Surface(
                                    modifier = Modifier.clickable { onSelectFinishTier(tier) },
                                    color = if (sel) MythicGold.copy(alpha = 0.24f) else VoidObsidian,
                                    border = BorderStroke(1.dp, if (sel) MythicGold else ArmorBorder),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = tier.label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) MythicGold else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidObsidian)
                                    .border(1.dp, ArmorBorder, RoundedCornerShape(10.dp))
                                    .testTag("gunsmith_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Gunsmith", tint = TextPrimary)
                            }
                        }
                    }

                    // Category Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryChip(
                            label = "ALL (${WeaponType.entries.size})",
                            accent = MythicGold,
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null }
                        )
                        WeaponCategory.entries.forEach { cat ->
                            val count = remember(cat) { WeaponType.byCategory(cat).size }
                            CategoryChip(
                                label = "${cat.label.uppercase()} ($count)",
                                accent = cat.accent,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat }
                            )
                        }
                    }

                    // Body: Weapon List (Left) + Live Blueprint & Stats Inspector (Right)
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(1.1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            items(weapons, key = { it.name }) { weapon ->
                                val wApp = settings.resolveWeaponAppearance(weapon)
                                val isInspect = weapon == inspectedWeapon
                                val isPrim = weapon == settings.primaryWeapon
                                val isSec = weapon == settings.secondaryWeapon
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { inspectedWeapon = weapon }
                                        .testTag("gunsmith_item_${weapon.name.lowercase()}"),
                                    color = if (isInspect) wApp.uiAccent.copy(alpha = 0.22f) else VoidObsidian.copy(alpha = 0.88f),
                                    border = BorderStroke(if (isInspect) 1.6.dp else 1.dp, if (isInspect) wApp.uiAccent else ArmorBorder),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WeaponSilhouetteCanvas(
                                            appearance = wApp,
                                            modifier = Modifier
                                                .width(74.dp)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF0A0D14))
                                                .padding(4.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = weapon.shortName.uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = weapon.code,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.sp,
                                                    color = weapon.category.accent
                                                )
                                            }
                                            Text(
                                                text = wApp.skinName,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.sp,
                                                color = wApp.uiAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Surface(
                                                modifier = Modifier
                                                    .clickable {
                                                        inspectedWeapon = weapon
                                                        triggerEquipPrimary(weapon)
                                                    }
                                                    .testTag("quick_primary_${weapon.name.lowercase()}"),
                                                color = if (isPrim) MythicGold.copy(alpha = 0.28f) else TacticalSlate,
                                                border = BorderStroke(1.dp, if (isPrim) MythicGold else ArmorBorder),
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = if (isPrim) "1ST ✓" else "1ST",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPrim) MythicGold else TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .clickable {
                                                        inspectedWeapon = weapon
                                                        triggerEquipSecondary(weapon)
                                                    }
                                                    .testTag("quick_secondary_${weapon.name.lowercase()}"),
                                                color = if (isSec) VanguardBlue.copy(alpha = 0.28f) else TacticalSlate,
                                                border = BorderStroke(1.dp, if (isSec) VanguardBlue else ArmorBorder),
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = if (isSec) "2ND ✓" else "2ND",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSec) VanguardBlue else TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Right 3D Blueprint & Loadout Inspector (compact flex layout so equip buttons never clip!)
                        Surface(
                            modifier = Modifier.weight(1.05f).fillMaxHeight(),
                            color = VoidObsidian.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, appearance.uiAccent.copy(alpha = 0.68f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // Slot Quick-Inspect Switcher + Active Weapon Title
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { inspectedWeapon = settings.primaryWeapon },
                                        color = if (inspectedWeapon == settings.primaryWeapon) MythicGold.copy(alpha = 0.22f) else TacticalSlate,
                                        border = BorderStroke(1.dp, if (inspectedWeapon == settings.primaryWeapon) MythicGold else ArmorBorder),
                                        shape = RoundedCornerShape(7.dp)
                                    ) {
                                        Text(
                                            text = "1ST: ${settings.primaryWeapon.shortName.uppercase()}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (inspectedWeapon == settings.primaryWeapon) MythicGold else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { inspectedWeapon = settings.secondaryWeapon },
                                        color = if (inspectedWeapon == settings.secondaryWeapon) VanguardBlue.copy(alpha = 0.22f) else TacticalSlate,
                                        border = BorderStroke(1.dp, if (inspectedWeapon == settings.secondaryWeapon) VanguardBlue else ArmorBorder),
                                        shape = RoundedCornerShape(7.dp)
                                    ) {
                                        Text(
                                            text = "2ND: ${settings.secondaryWeapon.shortName.uppercase()}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (inspectedWeapon == settings.secondaryWeapon) VanguardBlue else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${inspectedWeapon.shortName.uppercase()} • ${inspectedWeapon.category.label.uppercase()}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 9.sp,
                                            color = inspectedWeapon.category.accent
                                        )
                                        Text(
                                            text = appearance.skinName.uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = appearance.uiAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val dmgLabel = if (inspectedWeapon.pellets > 1) "${inspectedWeapon.baseDamage}x${inspectedWeapon.pellets}" else "${inspectedWeapon.baseDamage}"
                                    val ammoSpec = if (inspectedWeapon.isMelee) "INF AMMO • MELEE" else "MAG ${inspectedWeapon.magSize} • ${(60f / inspectedWeapon.fireIntervalSec).toInt()} RPM"
                                    Text(
                                        text = "DMG $dmgLabel • $ammoSpec",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary
                                    )
                                }

                                // Live Interactive 3D Weapon Showcase (flex weight so bottom buttons always remain visible)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .heightIn(min = 68.dp, max = 116.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, appearance.uiAccent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                inspectYawDeg = (inspectYawDeg + dragAmount.x * 0.55f) % 360f
                                                inspectPitchDeg = (inspectPitchDeg + dragAmount.y * 0.35f).coerceIn(-45f, 45f)
                                            }
                                        }
                                ) {
                                    AndroidView(
                                        factory = { weaponGlView },
                                        update = {
                                            weaponRenderer.appearance = appearance
                                            weaponRenderer.sniperSkin = settings.sniperSkin
                                            weaponRenderer.shotgunSkin = settings.shotgunSkin
                                            weaponRenderer.karambitSkin = settings.karambitSkin
                                            weaponRenderer.saberSkin = settings.saberSkin
                                            weaponRenderer.userYawDeg = inspectYawDeg
                                            weaponRenderer.userPitchDeg = inspectPitchDeg
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Text(
                                        text = "3D VIEW • DRAG TO ROTATE",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 7.sp,
                                        color = TextSecondary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                if (customSkins.isNotEmpty() && settings.weaponFinishTier == WeaponFinishTier.MYTHIC) {
                                    val activeSub = settings.skinFor(inspectedWeapon)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        customSkins.forEach { sk ->
                                            val sel = sk == activeSub
                                            Surface(
                                                modifier = Modifier.clickable { onSelectCustomSkin(sk) },
                                                color = if (sel) sk.uiAccent.copy(alpha = 0.24f) else TacticalSlate,
                                                border = BorderStroke(1.dp, if (sel) sk.uiAccent else ArmorBorder),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = sk.skinName.uppercase(),
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.sp,
                                                    color = if (sel) sk.uiAccent else TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Compact 2-Column Stat Grid so Equip buttons always stay pinned in view
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            StatBarRow("DMG", inspectedWeapon.statDamage, CrimsonFire)
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            StatBarRow("RNG", inspectedWeapon.statRange, VanguardBlue)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            StatBarRow("RATE", inspectedWeapon.statFireRate, MythicGold)
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            StatBarRow("MOB", inspectedWeapon.statMobility, TacticalGreen)
                                        }
                                    }
                                    StatBarRow("CONTROL", inspectedWeapon.statControl, appearance.uiAccent)
                                }

                                // Always-Visible Bottom Equip Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { triggerEquipPrimary(inspectedWeapon) },
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("equip_primary_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (settings.primaryWeapon == inspectedWeapon) MythicGold else CrimsonFire,
                                            contentColor = if (settings.primaryWeapon == inspectedWeapon) VoidObsidian else TextPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            if (settings.primaryWeapon == inspectedWeapon) "PRIMARY ✓" else "EQUIP PRIMARY",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { triggerEquipSecondary(inspectedWeapon) },
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("equip_secondary_button"),
                                        border = BorderStroke(
                                            1.4.dp,
                                            if (settings.secondaryWeapon == inspectedWeapon) MythicGold else VanguardBlue
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            if (settings.secondaryWeapon == inspectedWeapon) "SECONDARY ✓" else "EQUIP SECONDARY",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (settings.secondaryWeapon == inspectedWeapon) MythicGold else VanguardBlue,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OperatorsModal(
    settings: GameSettings,
    onSelectOperator: (OperatorSkin) -> Unit,
    onSelectOperatorTier: (OperatorTier) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE606080D))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxSize(),
                colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                border = BorderStroke(1.5.dp, settings.operatorSkin.uiAccent.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "MYTHIC OPERATOR VAULT (${OperatorSkin.entries.size} OPERATORS)",
                                style = MaterialTheme.typography.titleLarge,
                                color = MythicGold
                            )
                            Text(
                                text = "ACTIVE: ${settings.operatorSkin.opName} — ${settings.operatorSkin.title}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = settings.operatorSkin.uiAccent
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OperatorTier.entries.forEach { tier ->
                                val sel = tier == settings.operatorTier
                                Surface(
                                    modifier = Modifier.clickable { onSelectOperatorTier(tier) },
                                    color = if (sel) MythicGold.copy(alpha = 0.24f) else VoidObsidian,
                                    border = BorderStroke(1.dp, if (sel) MythicGold else ArmorBorder),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = tier.label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) MythicGold else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidObsidian)
                                    .border(1.dp, ArmorBorder, RoundedCornerShape(10.dp))
                                    .testTag("operators_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Operators", tint = TextPrimary)
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 175.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(OperatorSkin.entries, key = { it.name }) { op ->
                            val selected = op == settings.operatorSkin
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectOperator(op) }
                                    .testTag("operator_${op.name.lowercase()}"),
                                color = if (selected) op.uiAccent.copy(alpha = 0.22f) else VoidObsidian.copy(alpha = 0.90f),
                                border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) op.uiAccent else ArmorBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val (opRes, opTint) = operatorDrawableAndTint(op)
                                    Image(
                                        painter = painterResource(opRes),
                                        contentDescription = op.opName,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = opTint,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.2.dp, op.uiAccent, RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = op.opName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (settings.operatorTier == OperatorTier.MYTHIC) op.title else op.roleTag,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 8.sp,
                                            color = op.uiAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = op.roleTag,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 8.sp,
                                            color = TextMuted,
                                            maxLines = 1
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = op.uiAccent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapsModal(
    selectedMap: GameMapId,
    onSelectMap: (GameMapId) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            colors = CardDefaults.cardColors(containerColor = TacticalSlate),
            border = BorderStroke(1.5.dp, selectedMap.accent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MythicGold)
                        Text("SELECT COMBAT ARENA (5 MAPS)", style = MaterialTheme.typography.titleLarge, color = MythicGold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close Maps", tint = TextPrimary)
                    }
                }

                GameMapId.entries.forEach { map ->
                    val sel = map == selectedMap
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectMap(map)
                                onDismiss()
                            }
                            .testTag("map_card_${map.name.lowercase()}"),
                        color = if (sel) map.accent.copy(alpha = 0.22f) else VoidObsidian,
                        border = BorderStroke(if (sel) 1.6.dp else 1.dp, if (sel) map.accent else ArmorBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(map.modeTag, fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = map.accent, fontWeight = FontWeight.Bold)
                                Text(map.displayName, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text(map.subtitle, fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextSecondary)
                            }
                            if (sel) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Selected Map", tint = map.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        color = if (selected) accent.copy(alpha = 0.24f) else VoidObsidian,
        border = BorderStroke(1.2.dp, if (selected) accent else ArmorBorder),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) accent else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun StatBarRow(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.sp,
            color = TextSecondary,
            modifier = Modifier.width(42.dp)
        )
        LinearProgressIndicator(
            progress = { value.coerceIn(0.05f, 1f) },
            modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = ArmorSurface
        )
        Text(
            text = "${(value * 100).toInt()}",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.width(22.dp)
        )
    }
}

@Composable
fun WeaponSilhouetteCanvas(
    appearance: ResolvedWeaponAppearance,
    modifier: Modifier = Modifier
) {
    val base = Color(appearance.baseRgb.first, appearance.baseRgb.second, appearance.baseRgb.third)
    val accent = Color(appearance.accentRgb.first, appearance.accentRgb.second, appearance.accentRgb.third)
    val trim = Color(appearance.trimRgb.first, appearance.trimRgb.second, appearance.trimRgb.third)
    val glow = Color(appearance.glowRgb.first, appearance.glowRgb.second, appearance.glowRgb.third)
    val cat = appearance.weapon.category

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.50f
        val darkSteel = Color(0xFF1A2029)
        val gunMetal = Color(0xFF2B3442)
        val edgeHighlight = Color.White.copy(alpha = 0.22f)

        fun drawTriggerAndGuard(tx: Float, ty: Float) {
            val guard = Path().apply {
                moveTo(tx - w * 0.03f, ty)
                lineTo(tx - w * 0.025f, ty + h * 0.11f)
                lineTo(tx + w * 0.03f, ty + h * 0.11f)
                lineTo(tx + w * 0.035f, ty)
            }
            drawPath(guard, darkSteel, style = Stroke(width = 2.4f))
            drawLine(
                color = trim,
                start = Offset(tx + w * 0.006f, ty + h * 0.01f),
                end = Offset(tx - w * 0.005f, ty + h * 0.08f),
                strokeWidth = 2.2f
            )
        }

        when (cat) {
            WeaponCategory.SNIPER -> {
                // Precision chassis stock + cheek riser + angled pistol grip
                val stock = Path().apply {
                    moveTo(w * 0.03f, cy - h * 0.06f)
                    lineTo(w * 0.03f, cy + h * 0.20f)
                    lineTo(w * 0.06f, cy + h * 0.20f)
                    lineTo(w * 0.11f, cy + h * 0.10f)
                    lineTo(w * 0.24f, cy + h * 0.08f)
                    lineTo(w * 0.24f, cy - h * 0.07f)
                    lineTo(w * 0.15f, cy - h * 0.13f)
                    lineTo(w * 0.07f, cy - h * 0.13f)
                    close()
                }
                drawPath(stock, base)
                drawPath(stock, edgeHighlight, style = Stroke(width = 1.2f))

                // Ergonomic sniper grip
                val grip = Path().apply {
                    moveTo(w * 0.22f, cy + h * 0.06f)
                    lineTo(w * 0.18f, cy + h * 0.30f)
                    lineTo(w * 0.23f, cy + h * 0.30f)
                    lineTo(w * 0.27f, cy + h * 0.06f)
                    close()
                }
                drawPath(grip, darkSteel)
                drawTriggerAndGuard(w * 0.295f, cy + h * 0.06f)

                // Match box magazine
                val mag = Path().apply {
                    moveTo(w * 0.36f, cy + h * 0.07f)
                    lineTo(w * 0.35f, cy + h * 0.27f)
                    lineTo(w * 0.44f, cy + h * 0.26f)
                    lineTo(w * 0.45f, cy + h * 0.07f)
                    close()
                }
                drawPath(mag, gunMetal)

                // Forged receiver + ventilated M-LOK forend
                drawRoundRect(accent, Offset(w * 0.24f, cy - h * 0.09f), Size(w * 0.34f, h * 0.17f), CornerRadius(3f, 3f))
                drawRoundRect(base, Offset(w * 0.24f, cy - h * 0.08f), Size(w * 0.22f, h * 0.14f), CornerRadius(2f, 2f))
                // Bolt handle
                drawLine(trim, Offset(w * 0.30f, cy - h * 0.02f), Offset(w * 0.27f, cy + h * 0.04f), strokeWidth = 3f)

                // Long free-float fluted barrel + tactical muzzle brake
                drawRect(gunMetal, Offset(w * 0.58f, cy - h * 0.04f), Size(w * 0.32f, h * 0.055f))
                drawRoundRect(trim, Offset(w * 0.90f, cy - h * 0.055f), Size(w * 0.07f, h * 0.085f), CornerRadius(2f, 2f))
                // Folded bipod legs under forend
                drawLine(darkSteel, Offset(w * 0.54f, cy + h * 0.08f), Offset(w * 0.68f, cy + h * 0.16f), strokeWidth = 3f)

                // 8x Variable Sniper Scope (rings + main tube + flared bells)
                drawRect(darkSteel, Offset(w * 0.31f, cy - h * 0.14f), Size(w * 0.03f, h * 0.06f))
                drawRect(darkSteel, Offset(w * 0.45f, cy - h * 0.14f), Size(w * 0.03f, h * 0.06f))
                drawRoundRect(darkSteel, Offset(w * 0.27f, cy - h * 0.22f), Size(w * 0.25f, h * 0.09f), CornerRadius(3f, 3f))
                drawRoundRect(gunMetal, Offset(w * 0.23f, cy - h * 0.24f), Size(w * 0.05f, h * 0.12f), CornerRadius(2f, 2f))
                drawRoundRect(gunMetal, Offset(w * 0.51f, cy - h * 0.25f), Size(w * 0.07f, h * 0.14f), CornerRadius(3f, 3f))
                drawRect(trim, Offset(w * 0.38f, cy - h * 0.25f), Size(w * 0.03f, h * 0.03f))

                if (appearance.hasMythicCore) {
                    drawLine(glow, Offset(w * 0.26f, cy), Offset(w * 0.56f, cy), strokeWidth = 2.6f)
                    drawLine(glow.copy(alpha = 0.7f), Offset(w * 0.58f, cy - h * 0.015f), Offset(w * 0.88f, cy - h * 0.015f), strokeWidth = 1.6f)
                }
            }

            WeaponCategory.SHOTGUN -> {
                // Tactical combat buttstock + semi-grip neck
                val stock = Path().apply {
                    moveTo(w * 0.05f, cy - h * 0.02f)
                    lineTo(w * 0.05f, cy + h * 0.24f)
                    lineTo(w * 0.09f, cy + h * 0.24f)
                    lineTo(w * 0.28f, cy + h * 0.08f)
                    lineTo(w * 0.28f, cy - h * 0.07f)
                    close()
                }
                drawPath(stock, darkSteel)
                drawTriggerAndGuard(w * 0.31f, cy + h * 0.06f)

                // Heavy combat shotgun receiver
                drawRoundRect(base, Offset(w * 0.27f, cy - h * 0.10f), Size(w * 0.27f, h * 0.19f), CornerRadius(4f, 4f))
                drawRoundRect(accent, Offset(w * 0.32f, cy - h * 0.05f), Size(w * 0.12f, h * 0.06f), CornerRadius(2f, 2f))

                // Upper barrel + full-length underbarrel magazine tube + ribbed pump forend
                drawRect(gunMetal, Offset(w * 0.54f, cy - h * 0.08f), Size(w * 0.38f, h * 0.07f))
                drawRect(darkSteel, Offset(w * 0.54f, cy + h * 0.01f), Size(w * 0.34f, h * 0.065f))
                drawRoundRect(trim, Offset(w * 0.57f, cy - h * 0.01f), Size(w * 0.21f, h * 0.11f), CornerRadius(4f, 4f))
                // Breacher choke
                drawRoundRect(trim, Offset(w * 0.90f, cy - h * 0.09f), Size(w * 0.05f, h * 0.09f), CornerRadius(2f, 2f))

                // Compact reflex sight
                drawRoundRect(darkSteel, Offset(w * 0.36f, cy - h * 0.18f), Size(w * 0.10f, h * 0.08f), CornerRadius(2f, 2f))

                if (appearance.hasMythicCore) {
                    drawLine(glow, Offset(w * 0.29f, cy - h * 0.02f), Offset(w * 0.53f, cy - h * 0.02f), strokeWidth = 2.8f)
                    drawLine(glow.copy(alpha = 0.75f), Offset(w * 0.58f, cy + h * 0.045f), Offset(w * 0.77f, cy + h * 0.045f), strokeWidth = 2.0f)
                }
            }

            WeaponCategory.LMG -> {
                // Heavy squad automatic stock
                val stock = Path().apply {
                    moveTo(w * 0.04f, cy - h * 0.07f)
                    lineTo(w * 0.04f, cy + h * 0.20f)
                    lineTo(w * 0.09f, cy + h * 0.20f)
                    lineTo(w * 0.23f, cy + h * 0.08f)
                    lineTo(w * 0.23f, cy - h * 0.07f)
                    close()
                }
                drawPath(stock, darkSteel)

                // Grip + trigger
                val grip = Path().apply {
                    moveTo(w * 0.22f, cy + h * 0.06f)
                    lineTo(w * 0.18f, cy + h * 0.30f)
                    lineTo(w * 0.23f, cy + h * 0.30f)
                    lineTo(w * 0.27f, cy + h * 0.06f)
                    close()
                }
                drawPath(grip, darkSteel)
                drawTriggerAndGuard(w * 0.29f, cy + h * 0.06f)

                // Heavy feed-tray receiver + perforated barrel shroud
                drawRoundRect(base, Offset(w * 0.22f, cy - h * 0.12f), Size(w * 0.34f, h * 0.21f), CornerRadius(3f, 3f))
                drawRoundRect(accent, Offset(w * 0.54f, cy - h * 0.09f), Size(w * 0.20f, h * 0.14f), CornerRadius(3f, 3f))
                // Cooling vent slots along shroud
                for (i in 0 until 4) {
                    drawRoundRect(darkSteel, Offset(w * 0.565f + i * w * 0.042f, cy - h * 0.05f), Size(w * 0.025f, h * 0.06f), CornerRadius(2f, 2f))
                }

                // Twin drum / ammo box magazine
                drawRoundRect(gunMetal, Offset(w * 0.36f, cy + h * 0.08f), Size(w * 0.16f, h * 0.24f), CornerRadius(6f, 6f))
                drawCircle(darkSteel, radius = h * 0.10f, center = Offset(w * 0.44f, cy + h * 0.21f))

                // Quick-change heavy barrel + slotted flash suppressor + bipod
                drawRect(gunMetal, Offset(w * 0.74f, cy - h * 0.055f), Size(w * 0.16f, h * 0.065f))
                drawRoundRect(trim, Offset(w * 0.89f, cy - h * 0.065f), Size(w * 0.06f, h * 0.085f), CornerRadius(2f, 2f))
                drawLine(darkSteel, Offset(w * 0.66f, cy + h * 0.05f), Offset(w * 0.78f, cy + h * 0.14f), strokeWidth = 3f)

                // Reflex optic hood
                drawRoundRect(darkSteel, Offset(w * 0.32f, cy - h * 0.21f), Size(w * 0.11f, h * 0.09f), CornerRadius(3f, 3f))

                if (appearance.hasMythicCore) {
                    drawLine(glow, Offset(w * 0.25f, cy - h * 0.03f), Offset(w * 0.53f, cy - h * 0.03f), strokeWidth = 2.6f)
                    drawLine(glow.copy(alpha = 0.8f), Offset(w * 0.56f, cy - h * 0.02f), Offset(w * 0.73f, cy - h * 0.02f), strokeWidth = 2.0f)
                }
            }

            WeaponCategory.MARKSMAN -> {
                // Contoured DMR stock with adjustable cheek pad
                val stock = Path().apply {
                    moveTo(w * 0.04f, cy - h * 0.05f)
                    lineTo(w * 0.04f, cy + h * 0.20f)
                    lineTo(w * 0.08f, cy + h * 0.20f)
                    lineTo(w * 0.14f, cy + h * 0.08f)
                    lineTo(w * 0.25f, cy + h * 0.07f)
                    lineTo(w * 0.25f, cy - h * 0.07f)
                    close()
                }
                drawPath(stock, base)
                val grip = Path().apply {
                    moveTo(w * 0.23f, cy + h * 0.06f)
                    lineTo(w * 0.19f, cy + h * 0.29f)
                    lineTo(w * 0.24f, cy + h * 0.29f)
                    lineTo(w * 0.28f, cy + h * 0.06f)
                    close()
                }
                drawPath(grip, darkSteel)
                drawTriggerAndGuard(w * 0.30f, cy + h * 0.05f)

                // 20-round DMR magazine
                val mag = Path().apply {
                    moveTo(w * 0.39f, cy + h * 0.06f)
                    lineTo(w * 0.41f, cy + h * 0.25f)
                    lineTo(w * 0.49f, cy + h * 0.24f)
                    lineTo(w * 0.47f, cy + h * 0.06f)
                    close()
                }
                drawPath(mag, gunMetal)

                // Sleek upper/lower DMR receiver & rail
                drawRoundRect(accent, Offset(w * 0.25f, cy - h * 0.085f), Size(w * 0.36f, h * 0.155f), CornerRadius(3f, 3f))
                drawRect(gunMetal, Offset(w * 0.61f, cy - h * 0.04f), Size(w * 0.28f, h * 0.05f))
                drawRoundRect(trim, Offset(w * 0.88f, cy - h * 0.052f), Size(w * 0.065f, h * 0.075f), CornerRadius(2f, 2f))

                // 3x ACOG Scout Scope
                drawRect(darkSteel, Offset(w * 0.33f, cy - h * 0.13f), Size(w * 0.11f, h * 0.05f))
                drawRoundRect(darkSteel, Offset(w * 0.29f, cy - h * 0.21f), Size(w * 0.17f, h * 0.085f), CornerRadius(3f, 3f))
                drawRoundRect(gunMetal, Offset(w * 0.44f, cy - h * 0.23f), Size(w * 0.05f, h * 0.11f), CornerRadius(2f, 2f))

                if (appearance.hasMythicCore) {
                    drawLine(glow, Offset(w * 0.27f, cy - h * 0.01f), Offset(w * 0.59f, cy - h * 0.01f), strokeWidth = 2.4f)
                }
            }

            WeaponCategory.AR -> {
                // Collapsible M4/tactical carbine stock
                val stock = Path().apply {
                    moveTo(w * 0.05f, cy - h * 0.06f)
                    lineTo(w * 0.05f, cy + h * 0.18f)
                    lineTo(w * 0.10f, cy + h * 0.18f)
                    lineTo(w * 0.16f, cy + h * 0.07f)
                    lineTo(w * 0.25f, cy + h * 0.06f)
                    lineTo(w * 0.25f, cy - h * 0.06f)
                    close()
                }
                drawPath(stock, darkSteel)

                // Angled pistol grip
                val grip = Path().apply {
                    moveTo(w * 0.24f, cy + h * 0.05f)
                    lineTo(w * 0.20f, cy + h * 0.28f)
                    lineTo(w * 0.25f, cy + h * 0.28f)
                    lineTo(w * 0.29f, cy + h * 0.05f)
                    close()
                }
                drawPath(grip, darkSteel)
                drawTriggerAndGuard(w * 0.31f, cy + h * 0.05f)

                // Curved 30-round tactical rifle magazine
                val mag = Path().apply {
                    moveTo(w * 0.40f, cy + h * 0.05f)
                    quadraticTo(w * 0.42f, cy + h * 0.20f, w * 0.47f, cy + h * 0.30f)
                    lineTo(w * 0.54f, cy + h * 0.27f)
                    quadraticTo(w * 0.49f, cy + h * 0.18f, w * 0.47f, cy + h * 0.05f)
                    close()
                }
                drawPath(mag, gunMetal)

                // Upper/lower receiver + free-float M-LOK handguard + angled foregrip
                drawRoundRect(base, Offset(w * 0.25f, cy - h * 0.09f), Size(w * 0.23f, h * 0.155f), CornerRadius(3f, 3f))
                drawRoundRect(accent, Offset(w * 0.47f, cy - h * 0.08f), Size(w * 0.21f, h * 0.125f), CornerRadius(3f, 3f))
                drawPath(
                    Path().apply {
                        moveTo(w * 0.56f, cy + h * 0.04f)
                        lineTo(w * 0.54f, cy + h * 0.13f)
                        lineTo(w * 0.61f, cy + h * 0.13f)
                        lineTo(w * 0.62f, cy + h * 0.04f)
                        close()
                    },
                    darkSteel
                )

                // Cylindrical barrel + tactical suppressor
                drawRect(gunMetal, Offset(w * 0.68f, cy - h * 0.04f), Size(w * 0.10f, h * 0.05f))
                drawRoundRect(darkSteel, Offset(w * 0.77f, cy - h * 0.058f), Size(w * 0.17f, h * 0.085f), CornerRadius(3f, 3f))

                // Holographic EOTech reflex sight + front iron post
                drawRoundRect(darkSteel, Offset(w * 0.34f, cy - h * 0.19f), Size(w * 0.10f, h * 0.095f), CornerRadius(2f, 2f))
                drawRect(trim, Offset(w * 0.64f, cy - h * 0.13f), Size(w * 0.02f, h * 0.05f))

                if (appearance.hasMythicCore) {
                    drawLine(glow, Offset(w * 0.27f, cy - h * 0.015f), Offset(w * 0.66f, cy - h * 0.015f), strokeWidth = 2.4f)
                    drawLine(glow.copy(alpha = 0.85f), Offset(w * 0.77f, cy - h * 0.055f), Offset(w * 0.77f, cy + h * 0.025f), strokeWidth = 2.2f)
                }
            }

            WeaponCategory.MELEE -> {
                if (appearance.weapon == WeaponType.KARAMBIT) {
                    // Retention ring + ergonomic grip + curved Karambit claw blade
                    drawCircle(color = trim, radius = h * 0.16f, center = Offset(w * 0.17f, cy + h * 0.14f), style = Stroke(width = 3.2f))
                    val handle = Path().apply {
                        moveTo(w * 0.22f, cy + h * 0.05f)
                        quadraticTo(w * 0.36f, cy - h * 0.12f, w * 0.50f, cy - h * 0.06f)
                        lineTo(w * 0.48f, cy + h * 0.08f)
                        quadraticTo(w * 0.36f, cy + h * 0.05f, w * 0.25f, cy + h * 0.16f)
                        close()
                    }
                    drawPath(handle, base)
                    drawRoundRect(trim, Offset(w * 0.48f, cy - h * 0.11f), Size(w * 0.05f, h * 0.22f), CornerRadius(2f, 2f))
                    val blade = Path().apply {
                        moveTo(w * 0.52f, cy - h * 0.09f)
                        quadraticTo(w * 0.76f, cy - h * 0.16f, w * 0.90f, cy + h * 0.18f)
                        quadraticTo(w * 0.72f, cy + h * 0.02f, w * 0.52f, cy + h * 0.06f)
                        close()
                    }
                    drawPath(blade, accent)
                    drawPath(blade, glow.copy(alpha = 0.85f), style = Stroke(width = 2.0f))
                } else {
                    // Star Wars Lightsaber Sword: machined hilt + emitter shroud + white-hot core plasma blade
                    drawRoundRect(gunMetal, Offset(w * 0.06f, cy - h * 0.10f), Size(w * 0.26f, h * 0.20f), CornerRadius(3f, 3f))
                    drawRect(darkSteel, Offset(w * 0.11f, cy - h * 0.11f), Size(w * 0.08f, h * 0.22f))
                    drawRoundRect(trim, Offset(w * 0.28f, cy - h * 0.13f), Size(w * 0.06f, h * 0.26f), CornerRadius(2f, 2f))
                    // Outer plasma glow
                    drawRoundRect(glow.copy(alpha = 0.42f), Offset(w * 0.33f, cy - h * 0.11f), Size(w * 0.62f, h * 0.22f), CornerRadius(8f, 8f))
                    drawRoundRect(glow.copy(alpha = 0.88f), Offset(w * 0.33f, cy - h * 0.07f), Size(w * 0.61f, h * 0.14f), CornerRadius(6f, 6f))
                    // White-hot plasma core
                    drawRoundRect(Color.White, Offset(w * 0.33f, cy - h * 0.035f), Size(w * 0.60f, h * 0.07f), CornerRadius(4f, 4f))
                }
            }
        }
    }
}

@Composable
private fun OperatorCrestCanvas(
    op: OperatorSkin,
    isMythic: Boolean,
    modifier: Modifier = Modifier
) {
    val armor = Color(op.armorRgb.first, op.armorRgb.second, op.armorRgb.third)
    val accent = Color(op.accentRgb.first, op.accentRgb.second, op.accentRgb.third)
    val glow = Color(op.glowRgb.first, op.glowRgb.second, op.glowRgb.third)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(if (isMythic) glow.copy(alpha = 0.38f) else armor, Color(0xFF0A0D14)),
                center = Offset(cx, cy),
                radius = w * 0.5f
            ),
            radius = w * 0.48f
        )
        drawCircle(color = accent, radius = w * 0.46f, style = Stroke(width = 2.4f))

        // Helmet silhouette per helmetStyle (0..4)
        val helm = Path().apply {
            moveTo(cx - w * 0.22f, cy + h * 0.18f)
            lineTo(cx - w * 0.24f, cy - h * 0.06f)
            lineTo(cx, cy - h * 0.26f)
            lineTo(cx + w * 0.24f, cy - h * 0.06f)
            lineTo(cx + w * 0.22f, cy + h * 0.18f)
            close()
        }
        drawPath(helm, color = armor)
        drawPath(helm, color = accent, style = Stroke(width = 2f))

        // Visor slit
        drawRoundRect(
            color = if (isMythic) glow else accent,
            topLeft = Offset(cx - w * 0.16f, cy - h * 0.06f),
            size = Size(w * 0.32f, h * 0.08f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        if (isMythic && op.helmetStyle >= 1) {
            // Horns / Valkyrie / Cyber crest
            drawLine(glow, Offset(cx - w * 0.20f, cy - h * 0.14f), Offset(cx - w * 0.30f, cy - h * 0.34f), strokeWidth = 2.6f)
            drawLine(glow, Offset(cx + w * 0.20f, cy - h * 0.14f), Offset(cx + w * 0.30f, cy - h * 0.34f), strokeWidth = 2.6f)
        }
    }
}
