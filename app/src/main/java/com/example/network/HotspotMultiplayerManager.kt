package com.example.network

import com.example.engine.GameEngine
import com.example.model.BotDifficulty
import com.example.model.DiscoveredRoom
import com.example.model.GameMapId
import com.example.model.KillFeedEntry
import com.example.model.LobbySlot
import com.example.model.MatchMode
import com.example.model.Team
import com.example.model.Vec3
import com.example.model.WeaponType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

class HotspotMultiplayerManager(
    private val gameEngine: GameEngine
) {
    companion object {
        const val PORT_DISCOVERY = 45455
        const val PORT_TCP = 45456
        const val PORT_UDP_STATE = 45457
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _localIp = MutableStateFlow(resolveHotspotOrLanIp())
    val localIp: StateFlow<String> = _localIp.asStateFlow()

    private val _discoveredRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _discoveredRooms.asStateFlow()

    private val _lobbySlots = MutableStateFlow<List<LobbySlot>>(defaultSlots("HOST", BotDifficulty.NORMAL))
    val lobbySlots: StateFlow<List<LobbySlot>> = _lobbySlots.asStateFlow()

    private val _isHosting = MutableStateFlow(false)
    val isHosting: StateFlow<Boolean> = _isHosting.asStateFlow()

    private val _isConnectedClient = MutableStateFlow(false)
    val isConnectedClient: StateFlow<Boolean> = _isConnectedClient.asStateFlow()

    private val _localSlotIndex = MutableStateFlow(0)
    val localSlotIndex: StateFlow<Int> = _localSlotIndex.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private val _matchLaunched = MutableStateFlow(false)
    val matchLaunched: StateFlow<Boolean> = _matchLaunched.asStateFlow()

    private var activeDifficulty = BotDifficulty.NORMAL
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: PrintWriter? = null
    private var udpStateSocket: DatagramSocket? = null
    private val connectedClients = CopyOnWriteArrayList<ClientPeer>()
    private val jobs = mutableListOf<Job>()

    private class ClientPeer(
        val clientId: Int,
        var slotIndex: Int,
        var name: String,
        val socket: Socket,
        val writer: PrintWriter,
        var udpAddress: InetAddress? = null,
        var udpPort: Int = PORT_UDP_STATE
    )

    fun refreshLocalIp() {
        _localIp.value = resolveHotspotOrLanIp()
    }

    fun startDiscoveryScan() {
        refreshLocalIp()
        val job = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(PORT_DISCOVERY).apply {
                    broadcast = true
                    soTimeout = 1200
                }
                val buf = ByteArray(512)
                val map = LinkedHashMap<String, DiscoveredRoom>()
                while (isActive && !_isHosting.value) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        socket.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val parts = msg.split('|')
                        if (parts.size >= 5 && parts[0] == "COF_ROOM") {
                            val hostIp = pkt.address.hostAddress ?: continue
                            if (hostIp == _localIp.value) continue
                            val roomName = parts[1]
                            val hostName = parts[2]
                            val count = parts[3].toIntOrNull() ?: 1
                            val diff = BotDifficulty.entries.getOrNull(parts[4].toIntOrNull() ?: 1) ?: BotDifficulty.NORMAL
                            map[hostIp] = DiscoveredRoom(hostIp, roomName, hostName, count, diff, System.currentTimeMillis())
                            val now = System.currentTimeMillis()
                            map.entries.removeIf { now - it.value.lastSeenMs > 5000L }
                            _discoveredRooms.value = map.values.toList()
                        }
                    } catch (_: Exception) {
                        val now = System.currentTimeMillis()
                        map.entries.removeIf { now - it.value.lastSeenMs > 5000L }
                        _discoveredRooms.value = map.values.toList()
                    }
                }
            } catch (_: Exception) {
            } finally {
                socket?.close()
            }
        }
        jobs.add(job)
    }

    fun startHosting(hostName: String, weapon: WeaponType, difficulty: BotDifficulty) {
        stopAll()
        refreshLocalIp()
        activeDifficulty = difficulty
        _isHosting.value = true
        _isConnectedClient.value = false
        _matchLaunched.value = false
        _connectionError.value = null
        _localSlotIndex.value = 0

        val initial = defaultSlots(hostName, difficulty).toMutableList()
        initial[0] = initial[0].copy(occupantName = hostName, isHuman = true, isHost = true, weapon = weapon, clientId = 0)
        _lobbySlots.value = initial

        // UDP Discovery Beacons
        jobs.add(scope.launch {
            var ds: DatagramSocket? = null
            try {
                ds = DatagramSocket().apply { broadcast = true }
                while (isActive && _isHosting.value) {
                    val humanCount = _lobbySlots.value.count { it.isHuman }
                    val mapTitle = gameEngine.settings.selectedMap.displayName
                    val payload = "COF_ROOM|$mapTitle 5V5|$hostName|$humanCount|${activeDifficulty.ordinal}"
                        .toByteArray(Charsets.UTF_8)
                    val targets = buildBroadcastTargets(_localIp.value)
                    for (addr in targets) {
                        runCatching {
                            ds.send(DatagramPacket(payload, payload.size, addr, PORT_DISCOVERY))
                        }
                    }
                    delay(900L)
                }
            } catch (_: Exception) {
            } finally {
                ds?.close()
            }
        })

        // TCP Accept Loop
        jobs.add(scope.launch {
            var nextCid = 1
            try {
                serverSocket = ServerSocket(PORT_TCP)
                while (isActive && _isHosting.value) {
                    val sock = serverSocket?.accept() ?: break
                    val cid = nextCid++
                    val writer = PrintWriter(sock.getOutputStream(), true)
                    val slotIdx = assignFreeSlot(cid, "PLAYER-$cid")
                    val peer = ClientPeer(cid, slotIdx, "PLAYER-$cid", sock, writer, sock.inetAddress)
                    connectedClients.add(peer)
                    writer.println("WELCOME|$cid|$slotIdx|${activeDifficulty.ordinal}")
                    broadcastRoster()
                    launchClientReader(peer)
                }
            } catch (e: Exception) {
                if (_isHosting.value) _connectionError.value = e.message
            }
        })
    }

    private fun launchClientReader(peer: ClientPeer) {
        jobs.add(scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(peer.socket.getInputStream()))
                while (isActive && _isHosting.value) {
                    val line = reader.readLine() ?: break
                    val parts = line.split('|')
                    when (parts[0]) {
                        "HELLO" -> {
                            peer.name = parts.getOrNull(1)?.take(14)?.ifBlank { "SOLDIER" } ?: peer.name
                            val w = WeaponType.entries.getOrNull(parts.getOrNull(2)?.toIntOrNull() ?: 0) ?: WeaponType.SNIPER
                            updateSlot(peer.slotIndex) { it.copy(occupantName = peer.name, weapon = w) }
                            broadcastRoster()
                        }
                        "TEAM" -> {
                            val wantedTeam = Team.entries.getOrNull(parts.getOrNull(1)?.toIntOrNull() ?: 0) ?: Team.BLUE
                            movePeerToTeam(peer, wantedTeam)
                            broadcastRoster()
                        }
                        "WEAPON" -> {
                            val w = WeaponType.entries.getOrNull(parts.getOrNull(1)?.toIntOrNull() ?: 0) ?: WeaponType.SNIPER
                            updateSlot(peer.slotIndex) { it.copy(weapon = w) }
                            broadcastRoster()
                        }
                        "SHOT" -> {
                            if (parts.size >= 8) {
                                val w = WeaponType.entries.getOrNull(parts[1].toIntOrNull() ?: 0) ?: WeaponType.SNIPER
                                val origin = Vec3(parts[2].toFloat(), parts[3].toFloat(), parts[4].toFloat())
                                val dir = Vec3(parts[5].toFloat(), parts[6].toFloat(), parts[7].toFloat())
                                gameEngine.applyNetworkShot(peer.slotIndex, w, origin, dir)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                connectedClients.remove(peer)
                releaseSlot(peer.slotIndex)
                broadcastRoster()
                runCatching { peer.socket.close() }
            }
        })
    }

    fun updateDifficulty(diff: BotDifficulty) {
        activeDifficulty = diff
        broadcastRoster()
    }

    fun switchLocalTeam(team: Team, weapon: WeaponType) {
        if (_isHosting.value) {
            val currentIdx = _localSlotIndex.value
            val current = _lobbySlots.value.getOrNull(currentIdx) ?: return
            if (current.team == team) {
                updateSlot(currentIdx) { it.copy(weapon = weapon) }
                broadcastRoster()
                return
            }
            val targetIdx = _lobbySlots.value.indexOfFirst { it.team == team && !it.isHuman }
            if (targetIdx >= 0) {
                val list = _lobbySlots.value.toMutableList()
                val botPlaceholder = list[targetIdx]
                list[targetIdx] = current.copy(slotIndex = targetIdx, team = team, weapon = weapon)
                list[currentIdx] = botPlaceholder.copy(
                    slotIndex = currentIdx,
                    team = current.team,
                    occupantName = defaultBotName(currentIdx, current.team),
                    isHuman = false,
                    isHost = false,
                    clientId = -1
                )
                _lobbySlots.value = list
                _localSlotIndex.value = targetIdx
                broadcastRoster()
            }
        } else if (_isConnectedClient.value) {
            scope.launch {
                clientWriter?.println("TEAM|${team.ordinal}")
                clientWriter?.println("WEAPON|${weapon.ordinal}")
            }
        }
    }

    fun updateLocalWeapon(weapon: WeaponType) {
        if (_isHosting.value) {
            updateSlot(_localSlotIndex.value) { it.copy(weapon = weapon) }
            broadcastRoster()
        } else if (_isConnectedClient.value) {
            scope.launch { clientWriter?.println("WEAPON|${weapon.ordinal}") }
        }
    }

    fun hostStartMatch(scoreLimit: Int = 40) {
        if (!_isHosting.value) return
        val slots = _lobbySlots.value
        val activeMap = gameEngine.settings.selectedMap
        gameEngine.startHotspotMatch(
            mode = MatchMode.HOTSPOT_HOST,
            slots = slots,
            localSlotIndex = _localSlotIndex.value,
            difficulty = activeDifficulty,
            targetScore = scoreLimit,
            mapId = activeMap
        )
        gameEngine.onRemoteKillEvent = { entry ->
            val msg = "KILL|${entry.killerName}|${entry.killerTeam.ordinal}|${entry.victimName}|${entry.victimTeam.ordinal}|${entry.weapon.ordinal}|${if (entry.isHeadshot) 1 else 0}"
            scope.launch { connectedClients.forEach { it.writer.println(msg) } }
        }
        startHostStateSyncLoop()
        scope.launch {
            connectedClients.forEach { it.writer.println("START|${activeDifficulty.ordinal}|$scoreLimit|${activeMap.ordinal}") }
        }
        _matchLaunched.value = true
    }

    private fun startHostStateSyncLoop() {
        jobs.add(scope.launch {
            udpStateSocket?.close()
            val ds = DatagramSocket(PORT_UDP_STATE).apply { soTimeout = 10 }
            udpStateSocket = ds
            val recvBuf = ByteArray(1024)
            while (isActive && _isHosting.value) {
                // Drain incoming client pose packets
                while (true) {
                    try {
                        val pkt = DatagramPacket(recvBuf, recvBuf.size)
                        ds.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val parts = msg.split('|')
                        if (parts[0] == "P") {
                            val slotId = parts.getOrNull(1)?.toIntOrNull()
                            connectedClients.firstOrNull { it.slotIndex == slotId }?.let {
                                it.udpAddress = pkt.address
                                it.udpPort = pkt.port
                            }
                            gameEngine.applyRemoteClientPose(parts)
                        }
                    } catch (_: Exception) {
                        break
                    }
                }

                // Broadcast world snapshot at ~30Hz
                val snapshot = gameEngine.exportHostSnapshotBytes()
                for (peer in connectedClients) {
                    val addr = peer.udpAddress ?: continue
                    runCatching {
                        ds.send(DatagramPacket(snapshot, snapshot.size, addr, peer.udpPort))
                    }
                }
                delay(33L)
            }
            ds.close()
        })
    }

    fun joinRoom(hostIp: String, playerName: String, weapon: WeaponType) {
        stopAll()
        refreshLocalIp()
        _isHosting.value = false
        _connectionError.value = null
        _matchLaunched.value = false

        jobs.add(scope.launch {
            try {
                val sock = Socket(hostIp.trim(), PORT_TCP)
                clientSocket = sock
                val writer = PrintWriter(sock.getOutputStream(), true)
                clientWriter = writer
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                _isConnectedClient.value = true

                writer.println("HELLO|${playerName.ifBlank { "SOLDIER" }}|${weapon.ordinal}")

                while (isActive && _isConnectedClient.value) {
                    val line = reader.readLine() ?: break
                    val parts = line.split('|')
                    when (parts[0]) {
                        "WELCOME" -> {
                            _localSlotIndex.value = parts.getOrNull(2)?.toIntOrNull() ?: 1
                            activeDifficulty = BotDifficulty.entries.getOrNull(parts.getOrNull(3)?.toIntOrNull() ?: 1) ?: BotDifficulty.NORMAL
                        }
                        "ROSTER" -> {
                            val decoded = decodeRoster(parts.drop(1))
                            if (decoded.size == 10) {
                                _lobbySlots.value = decoded
                            }
                        }
                        "START" -> {
                            val diff = BotDifficulty.entries.getOrNull(parts.getOrNull(1)?.toIntOrNull() ?: 1) ?: activeDifficulty
                            val limit = parts.getOrNull(2)?.toIntOrNull() ?: 40
                            val mapId = GameMapId.entries.getOrNull(parts.getOrNull(3)?.toIntOrNull() ?: 4)
                                ?: gameEngine.settings.selectedMap
                            gameEngine.startHotspotMatch(
                                mode = MatchMode.HOTSPOT_CLIENT,
                                slots = _lobbySlots.value,
                                localSlotIndex = _localSlotIndex.value,
                                difficulty = diff,
                                targetScore = limit,
                                mapId = mapId
                            )
                            gameEngine.onLocalShotEvent = { w, origin, dir ->
                                scope.launch {
                                    clientWriter?.println(
                                        "SHOT|${w.ordinal}|${origin.x}|${origin.y}|${origin.z}|${dir.x}|${dir.y}|${dir.z}"
                                    )
                                }
                            }
                            startClientStateSyncLoop(sock.inetAddress)
                            _matchLaunched.value = true
                        }
                        "KILL" -> {
                            if (parts.size >= 7) {
                                gameEngine.pushNetworkKillFeed(
                                    KillFeedEntry(
                                        id = System.currentTimeMillis(),
                                        killerName = parts[1],
                                        killerTeam = Team.entries.getOrNull(parts[2].toIntOrNull() ?: 0) ?: Team.BLUE,
                                        victimName = parts[3],
                                        victimTeam = Team.entries.getOrNull(parts[4].toIntOrNull() ?: 1) ?: Team.RED,
                                        weapon = WeaponType.entries.getOrNull(parts[5].toIntOrNull() ?: 0) ?: WeaponType.SNIPER,
                                        isHeadshot = parts[6] == "1",
                                        timestampMs = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _connectionError.value = "Hotspot connection failed: ${e.message ?: "Check Hotspot IP"}"
                _isConnectedClient.value = false
            }
        })
    }

    private fun startClientStateSyncLoop(hostAddr: InetAddress) {
        jobs.add(scope.launch {
            udpStateSocket?.close()
            val ds = DatagramSocket().apply { soTimeout = 10 }
            udpStateSocket = ds
            val recvBuf = ByteArray(2048)
            var lastRecvMs = System.currentTimeMillis()
            while (isActive && _isConnectedClient.value) {
                val poseBytes = gameEngine.exportLocalClientPosePacket().toByteArray(Charsets.UTF_8)
                if (poseBytes.isNotEmpty()) {
                    runCatching {
                        ds.send(DatagramPacket(poseBytes, poseBytes.size, hostAddr, PORT_UDP_STATE))
                    }
                }
                while (true) {
                    try {
                        val pkt = DatagramPacket(recvBuf, recvBuf.size)
                        ds.receive(pkt)
                        val copy = pkt.data.copyOfRange(0, pkt.length)
                        gameEngine.importHostSnapshotBytes(copy)
                        val now = System.currentTimeMillis()
                        gameEngine.currentPingMs = ((now - lastRecvMs).coerceIn(4, 180)).toInt()
                        lastRecvMs = now
                    } catch (_: Exception) {
                        break
                    }
                }
                delay(33L)
            }
            ds.close()
        })
    }

    fun stopAll() {
        _isHosting.value = false
        _isConnectedClient.value = false
        _matchLaunched.value = false
        gameEngine.onLocalShotEvent = null
        gameEngine.onRemoteKillEvent = null
        jobs.forEach { it.cancel() }
        jobs.clear()
        connectedClients.forEach { runCatching { it.socket.close() } }
        connectedClients.clear()
        runCatching { serverSocket?.close() }
        runCatching { clientSocket?.close() }
        runCatching { udpStateSocket?.close() }
        serverSocket = null
        clientSocket = null
        clientWriter = null
        udpStateSocket = null
    }

    private fun assignFreeSlot(clientId: Int, name: String): Int {
        val list = _lobbySlots.value.toMutableList()
        // Balance teams: pick team with fewer humans first
        val blueHumans = list.count { it.team == Team.BLUE && it.isHuman }
        val redHumans = list.count { it.team == Team.RED && it.isHuman }
        val preferredTeam = if (redHumans <= blueHumans) Team.RED else Team.BLUE
        val idx = list.indexOfFirst { it.team == preferredTeam && !it.isHuman }
            .takeIf { it >= 0 } ?: list.indexOfFirst { !it.isHuman }
        if (idx >= 0) {
            list[idx] = list[idx].copy(occupantName = name, isHuman = true, isHost = false, clientId = clientId)
            _lobbySlots.value = list
            return idx
        }
        return 1
    }

    private fun movePeerToTeam(peer: ClientPeer, wantedTeam: Team) {
        val list = _lobbySlots.value.toMutableList()
        val current = list.getOrNull(peer.slotIndex) ?: return
        if (current.team == wantedTeam) return
        val freeIdx = list.indexOfFirst { it.team == wantedTeam && !it.isHuman }
        if (freeIdx >= 0) {
            val oldIdx = peer.slotIndex
            list[freeIdx] = current.copy(slotIndex = freeIdx, team = wantedTeam)
            list[oldIdx] = LobbySlot(
                slotIndex = oldIdx,
                team = current.team,
                occupantName = defaultBotName(oldIdx, current.team),
                isHuman = false,
                isHost = false,
                weapon = if (oldIdx % 2 == 0) WeaponType.SNIPER else WeaponType.SHOTGUN
            )
            peer.slotIndex = freeIdx
            _lobbySlots.value = list
            peer.writer.println("WELCOME|${peer.clientId}|$freeIdx|${activeDifficulty.ordinal}")
        }
    }

    private fun releaseSlot(slotIdx: Int) {
        val list = _lobbySlots.value.toMutableList()
        val cur = list.getOrNull(slotIdx) ?: return
        list[slotIdx] = cur.copy(
            occupantName = defaultBotName(slotIdx, cur.team),
            isHuman = false,
            isHost = false,
            clientId = -1
        )
        _lobbySlots.value = list
    }

    private fun updateSlot(index: Int, transform: (LobbySlot) -> LobbySlot) {
        val list = _lobbySlots.value.toMutableList()
        val item = list.getOrNull(index) ?: return
        list[index] = transform(item)
        _lobbySlots.value = list
    }

    private fun broadcastRoster() {
        val encoded = "ROSTER|" + _lobbySlots.value.joinToString("|") {
            "${it.slotIndex},${it.team.ordinal},${it.occupantName.replace(",", "")},${if (it.isHuman) 1 else 0},${if (it.isHost) 1 else 0},${it.weapon.ordinal},${it.clientId}"
        }
        scope.launch {
            connectedClients.forEach { it.writer.println(encoded) }
        }
    }

    private fun decodeRoster(items: List<String>): List<LobbySlot> = items.mapNotNull { row ->
        val p = row.split(',')
        if (p.size < 7) null
        else LobbySlot(
            slotIndex = p[0].toIntOrNull() ?: 0,
            team = Team.entries.getOrNull(p[1].toIntOrNull() ?: 0) ?: Team.BLUE,
            occupantName = p[2],
            isHuman = p[3] == "1",
            isHost = p[4] == "1",
            weapon = WeaponType.entries.getOrNull(p[5].toIntOrNull() ?: 0) ?: WeaponType.SNIPER,
            clientId = p[6].toIntOrNull() ?: -1
        )
    }

    private fun defaultSlots(hostName: String, diff: BotDifficulty): List<LobbySlot> {
        return List(10) { idx ->
            val team = if (idx < 5) Team.BLUE else Team.RED
            LobbySlot(
                slotIndex = idx,
                team = team,
                occupantName = if (idx == 0) hostName else defaultBotName(idx, team),
                isHuman = idx == 0,
                isHost = idx == 0,
                weapon = if (idx % 2 == 0) WeaponType.SNIPER else WeaponType.SHOTGUN
            )
        }
    }

    private fun defaultBotName(idx: Int, team: Team): String {
        val blue = listOf("VANGUARD-1", "SOAP-02", "VIPER-03", "VALKYRIE", "REAPER-04")
        val red = listOf("PHANTOM-1", "SPECTRE", "JACKAL", "RONIN", "WRAITH")
        return if (team == Team.BLUE) blue[idx % 5] else red[idx % 5]
    }

    private fun buildBroadcastTargets(localIp: String): List<InetAddress> {
        val out = mutableListOf<InetAddress>()
        runCatching { out.add(InetAddress.getByName("255.255.255.255")) }
        val segs = localIp.split('.')
        if (segs.size == 4) {
            runCatching { out.add(InetAddress.getByName("${segs[0]}.${segs[1]}.${segs[2]}.255")) }
        }
        runCatching { out.add(InetAddress.getByName("192.168.43.255")) }
        return out
    }

    private fun resolveHotspotOrLanIp(): String {
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            var fallback: String? = null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.43.") || ip.startsWith("192.168.49.") || iface.name.contains("ap") || iface.name.contains("wlan")) {
                            return ip
                        }
                        if (fallback == null) fallback = ip
                    }
                }
            }
            if (fallback != null) return fallback
        }
        return "192.168.43.1"
    }
}
