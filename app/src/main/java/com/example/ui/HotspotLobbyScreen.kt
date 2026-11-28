package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BotDifficulty
import com.example.model.GameMapId
import com.example.model.LobbySlot
import com.example.model.Team
import com.example.model.WeaponType
import com.example.network.HotspotMultiplayerManager
import com.example.ui.theme.ArmorBorder
import com.example.ui.theme.ArmorSurface
import com.example.ui.theme.CrimsonFire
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

@Composable
fun HotspotLobbyScreen(
    hotspotManager: HotspotMultiplayerManager,
    playerName: String,
    selectedWeapon: WeaponType,
    selectedDifficulty: BotDifficulty,
    selectedMap: GameMapId = GameMapId.CROSSFIRE,
    scoreLimit: Int,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val localIp by hotspotManager.localIp.collectAsState()
    val discoveredRooms by hotspotManager.discoveredRooms.collectAsState()
    val lobbySlots by hotspotManager.lobbySlots.collectAsState()
    val isHosting by hotspotManager.isHosting.collectAsState()
    val isConnectedClient by hotspotManager.isConnectedClient.collectAsState()
    val localSlotIndex by hotspotManager.localSlotIndex.collectAsState()
    val connectionError by hotspotManager.connectionError.collectAsState()

    var manualIp by remember { mutableStateOf("192.168.43.1") }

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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("hotspot_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("HOTSPOT 5V5 MULTIPLAYER", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("LOCAL LAN ONLY • ZERO INTERNET REQUIRED", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = VanguardBlue)
                    }
                }

                IconButton(onClick = {
                    hotspotManager.refreshLocalIp()
                    if (!isHosting && !isConnectedClient) hotspotManager.startDiscoveryScan()
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Hotspot IP", tint = MythicGold)
                }
            }

            // Hotspot Guide + Device IP Card
            Card(
                colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                border = BorderStroke(1.dp, ArmorBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WifiTethering, contentDescription = null, tint = VanguardBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("DEVICE HOTSPOT IP: $localIp", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = MythicGold)
                    }
                    Text(
                        text = "1. Turn on Mobile Hotspot on the Host phone.\n2. Friends connect to that Wi-Fi Hotspot (no mobile data needed).\n3. Empty slots in 5v5 automatically fill with AI Bots.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (connectionError != null) {
                Surface(
                    color = CrimsonFire.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonFire),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = connectionError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonFire,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!isHosting && !isConnectedClient) {
                // Host or Join selection
                Button(
                    onClick = {
                        hotspotManager.startHosting(playerName, selectedWeapon, selectedDifficulty)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("host_hotspot_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.WifiTethering, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("CREATE HOTSPOT 5V5 ROOM (HOST)", style = MaterialTheme.typography.labelLarge)
                }

                Text("DISCOVERED HOTSPOT ROOMS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)

                if (discoveredRooms.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                        border = BorderStroke(1.dp, ArmorBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Scanning Hotspot subnet for Call of Fire rooms... Or enter the Host IP below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    discoveredRooms.forEach { room ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hotspotManager.joinRoom(room.hostIp, playerName, selectedWeapon)
                                },
                            colors = CardDefaults.cardColors(containerColor = ArmorSurface),
                            border = BorderStroke(1.dp, VanguardBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${room.roomName} (${room.hostName})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("IP: ${room.hostIp} • Bots: ${room.difficulty.label}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TextSecondary)
                                }
                                Text("JOIN (${room.playerCount}/10)", style = MaterialTheme.typography.labelLarge, color = TacticalGreen)
                            }
                        }
                    }
                }

                Text("DIRECT HOTSPOT IP JOIN", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        singleLine = true,
                        label = { Text("Host IP Address") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VanguardBlue,
                            unfocusedBorderColor = ArmorBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hotspot_ip_input")
                    )
                    OutlinedButton(
                        onClick = { hotspotManager.joinRoom(manualIp, playerName, selectedWeapon) },
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("join_ip_button"),
                        border = BorderStroke(1.5.dp, VanguardBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("JOIN", style = MaterialTheme.typography.labelLarge, color = VanguardBlue)
                    }
                }
            } else {
                // Active 5v5 Room Roster
                Surface(
                    color = if (isHosting) CrimsonFire.copy(alpha = 0.14f) else VanguardBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isHosting) CrimsonFire else VanguardBlue),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isHosting) "HOSTING ON $localIp" else "CONNECTED TO HOST",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text("Map: ${selectedMap.displayName} • 5v5 Team Deathmatch", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        OutlinedButton(
                            onClick = {
                                val currentTeam = lobbySlots.getOrNull(localSlotIndex)?.team ?: Team.BLUE
                                val nextTeam = if (currentTeam == Team.BLUE) Team.RED else Team.BLUE
                                hotspotManager.switchLocalTeam(nextTeam, selectedWeapon)
                            },
                            border = BorderStroke(1.dp, MythicGold)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MythicGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("TEAM", color = MythicGold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (isHosting) {
                    Text("BOT FILL DIFFICULTY", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BotDifficulty.entries.forEach { diff ->
                            val active = diff == selectedDifficulty
                            Surface(
                                modifier = Modifier.clickable { onSelectDifficulty(diff) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) diff.accent.copy(alpha = 0.22f) else TacticalSlate,
                                border = BorderStroke(1.dp, if (active) diff.accent else ArmorBorder)
                            ) {
                                Text(
                                    text = diff.label.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) diff.accent else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 5v5 Roster Split
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TeamRosterColumn(
                        title = "VANGUARD (5)",
                        color = VanguardBlue,
                        slots = lobbySlots.filter { it.team == Team.BLUE },
                        localSlotIndex = localSlotIndex,
                        modifier = Modifier.weight(1f)
                    )
                    TeamRosterColumn(
                        title = "PHANTOM (5)",
                        color = PhantomRed,
                        slots = lobbySlots.filter { it.team == Team.RED },
                        localSlotIndex = localSlotIndex,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { hotspotManager.stopAll() },
                        modifier = Modifier
                            .weight(0.7f)
                            .height(52.dp),
                        border = BorderStroke(1.dp, ArmorBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("LEAVE", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                    }

                    if (isHosting) {
                        Button(
                            onClick = { hotspotManager.hostStartMatch(scoreLimit) },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(52.dp)
                                .testTag("host_start_match_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("LAUNCH ${selectedMap.displayName} 5V5", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(52.dp),
                            color = ArmorSurface,
                            border = BorderStroke(1.dp, VanguardBlue),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("WAITING FOR HOST...", style = MaterialTheme.typography.labelLarge, color = VanguardBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamRosterColumn(
    title: String,
    color: Color,
    slots: List<LobbySlot>,
    localSlotIndex: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = TacticalSlate),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = color)
            slots.forEach { slot ->
                val isYou = slot.slotIndex == localSlotIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isYou) color.copy(alpha = 0.18f) else VoidObsidian)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isYou) "${slot.occupantName} (YOU)" else slot.occupantName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (slot.isHuman) TextPrimary else TextSecondary
                        )
                        Text(
                            text = slot.weapon.code,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = TextMuted
                        )
                    }
                    Text(
                        text = if (slot.isHuman) "HUMAN" else "BOT",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = if (slot.isHuman) MythicGold else TextMuted
                    )
                }
            }
        }
    }
}
