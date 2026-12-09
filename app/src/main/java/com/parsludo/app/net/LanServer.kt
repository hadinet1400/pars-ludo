package com.parsludo.app.net

import com.parsludo.app.game.seatsForCount
import com.parsludo.core.Bot
import com.parsludo.core.BotLevel
import com.parsludo.core.GameCodec
import com.parsludo.core.GameEngine
import com.parsludo.core.GameState
import com.parsludo.core.Phase
import com.parsludo.core.PlayerColor
import com.parsludo.core.RuleSet
import com.parsludo.core.SeededDice
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * Authoritative LAN host. It owns the only GameEngine instance, so dice rolls
 * and rule checks cannot be tampered with by a guest. Every accepted socket
 * becomes a seat; empty seats can be filled with bots when the game starts.
 */
class LanServer(
    val roomName: String,
    val pin: String?,
    val hostName: String,
    private val seatCount: Int,
    private val fillWithBots: Boolean,
    private val difficulty: BotLevel,
    private val requestedPort: Int = Proto.PORT
) {
    interface Listener {
        fun onPlayers(players: List<LanPlayer>)
        fun onState(state: GameState, myColor: PlayerColor)
        fun onDeviceJoined(name: String)
        fun onStopped()
    }

    @Volatile
    var listener: Listener? = null

    private val lock = Any()
    private val engine = GameEngine(RuleSet.IRANIAN, SeededDice())
    private var state: GameState? = null
    private var started = false
    private var running = true

    private val connections = ArrayList<Conn>()
    private val bots = HashMap<PlayerColor, Bot>()

    private var serverSocket: ServerSocket? = null
    private var scheduler: ScheduledExecutorService? = null

    val port: Int get() = serverSocket?.localPort ?: requestedPort

    fun start(): Boolean {
        return try {
            val socket = ServerSocket(requestedPort)
            socket.reuseAddress = true
            serverSocket = socket
            scheduler = Executors.newSingleThreadScheduledExecutor { runnable ->
                Thread(runnable, "lan-bot").apply { isDaemon = true }
            }
            Thread({ acceptLoop(socket) }, "lan-accept").apply { isDaemon = true }.start()
            notifyPlayers()
            true
        } catch (error: Exception) {
            running = false
            false
        }
    }

    fun stop() {
        running = false
        synchronized(lock) {
            connections.forEach { it.close() }
            connections.clear()
        }
        runCatching { serverSocket?.close() }
        runCatching { scheduler?.shutdownNow() }
        listener?.onStopped()
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running) {
            val client = try {
                socket.accept()
            } catch (error: Exception) {
                break
            }
            Thread({ handle(client) }, "lan-client").apply { isDaemon = true }.start()
        }
    }

    private fun handle(socket: Socket) {
        val conn = try {
            Conn(socket)
        } catch (error: Exception) {
            runCatching { socket.close() }
            return
        }

        try {
            val type = conn.input.readInt()
            if (type != Proto.HELLO) {
                conn.close()
                return
            }
            val version = conn.input.readInt()
            val name = sanitizeName(conn.input.readUTF())
            val pin = conn.input.readUTF()

            if (version != Proto.VERSION) {
                reject(conn, Proto.REJECT_VERSION)
                return
            }
            if (this.pin != null && this.pin != pin) {
                reject(conn, Proto.REJECT_PIN)
                return
            }

            var color: PlayerColor? = null
            var joinIndex = -1
            synchronized(lock) {
                if (started) {
                    reject(conn, Proto.REJECT_STARTED)
                    return
                }
                if (connections.size + 1 >= seatCount) {
                    reject(conn, Proto.REJECT_FULL)
                    return
                }
                connections.add(conn)
                joinIndex = connections.size
                color = seatsForCount(seatCount)[joinIndex]
                conn.name = name
                conn.color = color!!
                conn.index = joinIndex
            }

            conn.send(Proto.WELCOME) { out ->
                out.writeInt(joinIndex)
                out.writeInt(color!!.index)
                out.writeInt(seatCount)
                out.writeUTF(roomName)
            }
            notifyPlayers()
            listener?.onDeviceJoined(name)
            broadcastLobby()
            broadcastState()

            while (running) {
                val message = conn.input.readInt()
                when (message) {
                    Proto.ROLL -> hostRoll(conn.color)
                    Proto.MOVE -> hostMove(conn.color, conn.input.readInt())
                    Proto.PING -> conn.send(Proto.PONG) {}
                    Proto.BYE -> break
                    else -> Unit
                }
            }
        } catch (error: Exception) {
            // A guest dropping off must never take the room down.
        } finally {
            synchronized(lock) {
                connections.remove(conn)
            }
            conn.close()
            if (running && !started) {
                notifyPlayers()
                broadcastLobby()
            } else if (running) {
                broadcastLobby()
            }
        }
    }

    private fun reject(conn: Conn, code: Int) {
        runCatching {
            conn.send(Proto.REJECT) { out -> out.writeInt(code) }
        }
        conn.close()
    }

    // ------------------------------------------------------------------- game

    fun hostRoll() = hostRoll(null)

    fun hostMove(pieceId: Int) = hostMove(null, pieceId)

    private fun hostRoll(color: PlayerColor?) {
        synchronized(lock) {
            val current = state ?: return
            if (current.phase != Phase.AWAITING_ROLL) return
            if (color != null && color != current.currentColor) return
            state = engine.roll(current)
        }
        broadcastState()
        scheduleBotIfNeeded()
    }

    private fun hostMove(color: PlayerColor?, pieceId: Int) {
        synchronized(lock) {
            val current = state ?: return
            if (current.phase != Phase.AWAITING_MOVE) return
            if (color != null && color != current.currentColor) return
            val legal = engine.legalMoves(current).any { it.pieceId == pieceId }
            if (!legal) return
            state = engine.apply(current, pieceId)
        }
        broadcastState()
        scheduleBotIfNeeded()
    }

    fun startGame(): Boolean {
        val colors: List<PlayerColor>
        synchronized(lock) {
            if (started) return false
            val humans = connections.size + 1
            if (humans < 2 && !fillWithBots) return false
            colors = seatsForCount(seatCount)
            started = true
            state = engine.newGame(colors)
            bots.clear()
            for (color in colors) {
                if (seatOf(color) == null && fillWithBots) {
                    bots[color] = Bot(difficulty, System.nanoTime())
                }
            }
        }
        val snapshot = synchronized(lock) { connections.toList() }
        snapshot.forEach { conn ->
            val index = seatsForCount(seatCount).indexOf(conn.color)
            conn.send(Proto.WELCOME) { out ->
                out.writeInt(index)
                out.writeInt(conn.color.index)
                out.writeInt(seatCount)
                out.writeUTF(roomName)
            }
        }
        notifyPlayers()
        broadcastState()
        scheduleBotIfNeeded()
        return true
    }

    private fun seatOf(color: PlayerColor): String? =
        if (color == hostColor()) hostName else connections.firstOrNull { it.color == color }?.name

    private fun hostColor(): PlayerColor = seatsForCount(seatCount)[0]

    private fun scheduleBotIfNeeded() {
        val executor = scheduler ?: return
        val current = state ?: return
        if (current.phase == Phase.GAME_OVER) return
        val bot = bots[current.currentColor] ?: return
        executor.schedule({
            try {
                val snapshot = synchronized(lock) { state } ?: return@schedule
                if (snapshot.phase == Phase.AWAITING_ROLL) {
                    hostRoll(snapshot.currentColor)
                } else if (snapshot.phase == Phase.AWAITING_MOVE) {
                    val moves = engine.legalMoves(snapshot)
                    val choice = bot.chooseMove(snapshot, moves) ?: return@schedule
                    hostMove(snapshot.currentColor, choice.pieceId)
                }
            } catch (error: Exception) {
                // Ignore: a bot failure must not kill the room.
            }
        }, 550, TimeUnit.MILLISECONDS)
    }

    // ------------------------------------------------------------------ lobby

    private fun players(): List<LanPlayer> {
        val colors = seatsForCount(seatCount)
        val result = ArrayList<LanPlayer>(seatCount)
        colors.forEachIndexed { index, color ->
            val guest = connections.firstOrNull { it.color == color }
            val bot = bots.containsKey(color)
            when {
                index == 0 -> result += LanPlayer(0, hostName, color.index, false, true)
                guest != null -> result += LanPlayer(index, guest.name, color.index, false, false)
                bot -> result += LanPlayer(index, "ربات", color.index, true, false)
                else -> Unit
            }
        }
        return result
    }

    private fun notifyPlayers() {
        listener?.onPlayers(players())
    }

    private fun lobbyPayload(): String =
        players().joinToString(";") { "${it.name}~${it.colorIndex}~${if (it.isBot) 1 else 0}~${if (it.isHost) 1 else 0}" }

    private fun broadcastLobby() {
        val payload = lobbyPayload()
        synchronized(lock) { connections.toList() }.forEach { conn ->
            conn.send(Proto.LOBBY) { out ->
                out.writeInt(seatCount)
                out.writeUTF(payload)
            }
        }
        notifyPlayers()
    }

    private fun broadcastState() {
        val snapshot = synchronized(lock) { state } ?: return
        val encoded = GameCodec.encode(snapshot)
        synchronized(lock) { connections.toList() }.forEach { conn ->
            conn.send(Proto.STATE) { out ->
                out.writeUTF(encoded)
                out.writeInt(conn.color.index)
            }
        }
        listener?.onState(snapshot, hostColor())
    }

    // ------------------------------------------------------------------- conn

    private inner class Conn(socket: Socket) {
        val socket: Socket = socket
        val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
        val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
        var name: String = ""
        var color: PlayerColor = PlayerColor.RED
        var index: Int = 0
        private val writeLock = Any()

        fun send(type: Int, block: (DataOutputStream) -> Unit) {
            synchronized(writeLock) {
                runCatching { Proto.write(output, type, block) }
            }
        }

        fun close() {
            runCatching { socket.close() }
        }
    }
}
