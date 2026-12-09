package com.parsludo.app.game

import android.app.Application
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import com.parsludo.app.net.ArpWatcher
import com.parsludo.app.net.LanBeacon
import com.parsludo.app.net.LanClient
import com.parsludo.app.net.LanError
import com.parsludo.app.net.LanPlayer
import com.parsludo.app.net.LanRoom
import com.parsludo.app.net.LanScanner
import com.parsludo.app.net.LanServer
import com.parsludo.app.net.Proto
import com.parsludo.core.BotLevel
import com.parsludo.core.GameState
import com.parsludo.core.PlayerColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale
import kotlin.random.Random

enum class LanRole { NONE, HOST, GUEST }

data class LanUiState(
    val role: LanRole = LanRole.NONE,
    val myName: String = "",
    val roomName: String = "",
    val pin: String = "",
    val pinEnabled: Boolean = true,
    val seatCount: Int = 4,
    val fillBots: Boolean = true,
    val hosting: Boolean = false,
    val players: List<LanPlayer> = emptyList(),
    val rooms: List<LanRoom> = emptyList(),
    val scanning: Boolean = false,
    val error: LanError? = null,
    val invite: String? = null,
    val devices: List<String> = emptyList(),
    val myColor: PlayerColor? = null,
    val localAddress: String? = null,
    val manualIp: String = "",
    val pendingRoom: LanRoom? = null,
    val connecting: Boolean = false,
    val joining: Boolean = false
) {
    val guestCount: Int get() = players.count { !it.isHost && !it.isBot }
}

/**
 * Owns everything that is not the board itself: the hotspot lobby, the TCP
 * server on the hosting phone, the TCP client on a guest phone and the UDP
 * discovery that makes the room appear on other phones automatically.
 */
class LanViewModel(app: Application) : AndroidViewModel(app) {

    private val _ui = MutableStateFlow(LanUiState(myName = "بازیکن"))
    val ui: StateFlow<LanUiState> = _ui.asStateFlow()

    private var server: LanServer? = null
    private var client: LanClient? = null
    private var beacon: LanBeacon? = null
    private var scanner: LanScanner? = null
    private val main = Handler(Looper.getMainLooper())

    /** Bridge to the game screen; set by the root composable. */
    var onGameStarted: ((GameState, PlayerColor) -> Unit)? = null
    var onState: ((GameState, PlayerColor) -> Unit)? = null
    var onLeft: (() -> Unit)? = null

    var difficulty: BotLevel = BotLevel.MEDIUM

    val activeServer: LanServer? get() = server
    val activeClient: LanClient? get() = client

    override fun onCleared() {
        stopEverything()
        super.onCleared()
    }

    // ------------------------------------------------------------------ setup

    fun setMyName(value: String) = _ui.update { it.copy(myName = value.take(Proto.MAX_NAME)) }

    fun setRoomName(value: String) = _ui.update { it.copy(roomName = value.take(24)) }

    fun setPin(value: String) {
        val digits = value.filter { it.isDigit() }.take(4)
        _ui.update { it.copy(pin = digits) }
    }

    fun setPinEnabled(enabled: Boolean) {
        _ui.update { it.copy(pinEnabled = enabled, pin = if (enabled) it.pin else "") }
    }

    fun setSeatCount(count: Int) = _ui.update { it.copy(seatCount = count.coerceIn(2, 4)) }

    fun setFillBots(enabled: Boolean) = _ui.update { it.copy(fillBots = enabled) }

    fun setManualIp(value: String) = _ui.update { it.copy(manualIp = value.trim()) }

    fun dismissError() = _ui.update { it.copy(error = null) }

    fun dismissInvite() = _ui.update { it.copy(invite = null) }

    // ------------------------------------------------------------------- host

    fun host() {
        stopEverything()
        val state = _ui.value
        val name = state.myName.ifBlank { "میزبان" }
        val room = state.roomName.ifBlank { "میز " + name }
        val pin = if (state.pinEnabled) state.pin.takeIf { it.length == 4 } ?: randomPin() else null

        val newServer = LanServer(
            roomName = room,
            pin = pin,
            hostName = name,
            seatCount = state.seatCount,
            fillWithBots = state.fillBots,
            difficulty = difficulty
        )
        newServer.listener = object : LanServer.Listener {
            override fun onPlayers(players: List<LanPlayer>) {
                main.post { _ui.update { it.copy(players = players) } }
            }

            override fun onState(state: GameState, myColor: PlayerColor) {
                main.post {
                    _ui.update { it.copy(myColor = myColor) }
                    onState?.invoke(state, myColor)
                }
            }

            override fun onDeviceJoined(name: String) {
                main.post { _ui.update { it.copy(invite = name) } }
            }

            override fun onStopped() {
                main.post { _ui.update { it.copy(hosting = false) } }
            }
        }

        server = newServer

        Thread({
            if (!newServer.start()) {
                server = null
                main.post { _ui.update { it.copy(error = LanError.CANNOT_CONNECT) } }
                return@Thread
            }
            val address = localAddress()
            main.post {
                _ui.update {
                    it.copy(
                        role = LanRole.HOST,
                        hosting = true,
                        roomName = room,
                        pin = pin ?: "",
                        pinEnabled = pin != null,
                        localAddress = address,
                        error = null,
                        rooms = emptyList(),
                        scanning = false
                    )
                }
                beacon = LanBeacon(
                    roomName = room,
                    port = newServer.port,
                    players = { _ui.value.players.size },
                    maxPlayers = state.seatCount,
                    pinRequired = pin != null
                ).also { it.start() }
                startDeviceWatcher()
            }
        }, "lan-host").apply { isDaemon = true }.start()
    }

    fun startGame() {
        val active = server ?: return
        if (active.startGame()) {
            _ui.update { it.copy(joining = true) }
        }
    }

    fun stopHost() {
        beacon?.stop()
        beacon = null
        server?.stop()
        server = null
        stopDeviceWatcher()
        _ui.update {
            it.copy(role = LanRole.NONE, hosting = false, players = emptyList(), myColor = null)
        }
    }

    /** Notices a phone that just joined the hotspot, before it even opens the room. */
    @Volatile
    private var watchingDevices = false

    private fun startDeviceWatcher() {
        if (watchingDevices) return
        watchingDevices = true
        val watcher = ArpWatcher(_ui.value.localAddress)
        Thread({
            while (watchingDevices) {
                val devices = watcher.snapshot().toList()
                if (devices != _ui.value.devices) {
                    main.post { _ui.update { it.copy(devices = devices) } }
                }
                try {
                    Thread.sleep(3000)
                } catch (interrupted: InterruptedException) {
                    break
                }
            }
        }, "lan-arp").apply { isDaemon = true }.start()
    }

    private fun stopDeviceWatcher() {
        watchingDevices = false
        _ui.update { it.copy(devices = emptyList()) }
    }

    // ------------------------------------------------------------------- join

    fun startScan() {
        if (scanner != null) return
        _ui.update { it.copy(scanning = true, role = LanRole.GUEST, rooms = emptyList()) }
        val scan = LanScanner(getApplication())
        scan.start { rooms ->
            main.post { _ui.update { it.copy(rooms = rooms) } }
        }
        scanner = scan
    }

    fun stopScan() {
        scanner?.stop()
        scanner = null
        _ui.update { it.copy(scanning = false) }
    }

    fun chooseRoom(room: LanRoom) {
        if (room.pinRequired) {
            _ui.update { it.copy(pendingRoom = room, pin = "") }
        } else {
            connect(room.hostAddress, room.port, null)
        }
    }

    fun cancelPendingRoom() = _ui.update { it.copy(pendingRoom = null) }

    fun confirmPin() {
        val room = _ui.value.pendingRoom ?: return
        val pin = _ui.value.pin
        _ui.update { it.copy(pendingRoom = null) }
        connect(room.hostAddress, room.port, pin)
    }

    fun connectManual() {
        val ip = _ui.value.manualIp
        if (ip.count { it == '.' } != 3) {
            _ui.update { it.copy(error = LanError.CANNOT_CONNECT) }
            return
        }
        connect(ip, Proto.PORT, _ui.value.pin.takeIf { it.length == 4 })
    }

    private fun connect(host: String, port: Int, pin: String?) {
        stopScan()
        _ui.update { it.copy(connecting = true, error = null, role = LanRole.GUEST) }

        val newClient = LanClient(host, port, _ui.value.myName.ifBlank { "بازیکن" }, pin)
        newClient.listener = object : LanClient.Listener {
            override fun onWelcome(myColor: PlayerColor, players: Int) {
                main.post {
                    _ui.update { it.copy(myColor = myColor, connecting = false) }
                }
            }

            override fun onLobby(payload: String, seats: Int) {
                val players = payload.split(';').filter { it.isNotBlank() }.mapIndexedNotNull { index, token ->
                    val parts = token.split('~')
                    if (parts.size < 4) return@mapIndexedNotNull null
                    LanPlayer(
                        index = index,
                        name = parts[0],
                        colorIndex = parts[1].toIntOrNull() ?: index,
                        isBot = parts[2] == "1",
                        isHost = parts[3] == "1"
                    )
                }
                main.post { _ui.update { it.copy(players = players) } }
            }

            override fun onState(state: GameState, myColor: PlayerColor) {
                main.post {
                    _ui.update { it.copy(myColor = myColor, joining = false, connecting = false) }
                    onState?.invoke(state, myColor)
                }
            }

            override fun onError(error: LanError) {
                main.post {
                    _ui.update { it.copy(error = error, connecting = false) }
                }
            }

            override fun onClosed() {
                main.post {
                    _ui.update {
                        it.copy(connecting = false, error = LanError.CONNECTION_LOST)
                    }
                }
            }
        }

        client = newClient
        Thread({
            val connected = newClient.connect()
            if (!connected) {
                client = null
                main.post {
                    _ui.update { it.copy(connecting = false, error = LanError.CANNOT_CONNECT) }
                }
            }
        }, "lan-connect").apply { isDaemon = true }.start()
    }

    // ------------------------------------------------------------------ common

    fun leave() {
        stopEverything()
        _ui.update {
            it.copy(
                role = LanRole.NONE,
                hosting = false,
                scanning = false,
                players = emptyList(),
                rooms = emptyList(),
                myColor = null,
                connecting = false,
                joining = false,
                pendingRoom = null,
                error = null,
                invite = null,
                devices = emptyList()
            )
        }
        onLeft?.invoke()
    }

    private fun stopEverything() {
        beacon?.stop()
        beacon = null
        server?.stop()
        server = null
        client?.close()
        client = null
        scanner?.stop()
        scanner = null
        stopDeviceWatcher()
    }

    private fun randomPin(): String = (1000 + Random.nextInt(9000)).toString()

    fun localAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            var fallback: String? = null
            while (interfaces.hasMoreElements()) {
                val network = interfaces.nextElement()
                if (!network.isUp || network.isLoopback) continue
                for (address in network.inetAddresses) {
                    if (address !is Inet4Address || address.isLoopbackAddress) continue
                    val host = address.hostAddress ?: continue
                    if (host.startsWith("192.168.") || host.startsWith("10.")) return host
                    if (fallback == null) fallback = host
                }
            }
            if (fallback != null) return fallback
        } catch (error: Exception) {
            // Fall through to the wifi manager below.
        }
        return try {
            val wifi = getApplication<Application>().getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val ip = wifi?.connectionInfo?.ipAddress ?: 0
            if (ip == 0) null else String.format(
                Locale.US,
                "%d.%d.%d.%d",
                ip and 0xff,
                (ip shr 8) and 0xff,
                (ip shr 16) and 0xff,
                (ip shr 24) and 0xff
            )
        } catch (error: Exception) {
            null
        }
    }
}
