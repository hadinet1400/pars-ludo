package com.parsludo.app.net

import com.parsludo.core.GameCodec
import com.parsludo.core.GameState
import com.parsludo.core.PlayerColor
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Guest side of a LAN game. It never decides anything: it forwards the player's
 * intent to the host and renders the state the host sends back.
 */
class LanClient(
    private val host: String,
    private val port: Int,
    private val playerName: String,
    private val pin: String?
) {
    interface Listener {
        fun onWelcome(myColor: PlayerColor, players: Int)
        fun onLobby(payload: String, seats: Int)
        fun onState(state: GameState, myColor: PlayerColor)
        fun onError(error: LanError)
        fun onClosed()
    }

    @Volatile
    var listener: Listener? = null

    @Volatile
    private var running = true

    private var socket: Socket? = null
    private var output: DataOutputStream? = null
    private val writeLock = Any()

    var myColor: PlayerColor = PlayerColor.RED
        private set

    fun connect(): Boolean {
        return try {
            val socket = Socket()
            socket.tcpNoDelay = true
            socket.connect(InetSocketAddress(host, port), 3500)
            this.socket = socket
            val out = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            output = out

            Proto.write(out, Proto.HELLO) { stream ->
                stream.writeInt(Proto.VERSION)
                stream.writeUTF(sanitizeName(playerName))
                stream.writeUTF(pin ?: "")
            }

            Thread({ readLoop(DataInputStream(BufferedInputStream(socket.getInputStream()))) }, "lan-read")
                .apply { isDaemon = true }
                .start()
            true
        } catch (error: Exception) {
            listener?.onError(LanError.CANNOT_CONNECT)
            false
        }
    }

    fun sendRoll() {
        send(Proto.ROLL) {}
    }

    fun sendMove(pieceId: Int) {
        send(Proto.MOVE) { out -> out.writeInt(pieceId) }
    }

    fun close() {
        running = false
        synchronized(writeLock) {
            runCatching { Proto.write(output ?: return, Proto.BYE) {} }
        }
        runCatching { socket?.close() }
        listener?.onClosed()
    }

    private fun send(type: Int, block: (DataOutputStream) -> Unit) {
        val out = output ?: return
        synchronized(writeLock) {
            runCatching { Proto.write(out, type, block) }
        }
    }

    private fun readLoop(input: DataInputStream) {
        try {
            while (running) {
                when (val type = input.readInt()) {
                    Proto.WELCOME -> {
                        input.readInt()
                        val colorIndex = input.readInt()
                        input.readInt()
                        runCatching { input.readUTF() }
                        myColor = PlayerColor.of(colorIndex)
                        listener?.onWelcome(myColor, 0)
                    }
                    Proto.LOBBY -> {
                        val seats = input.readInt()
                        val payload = input.readUTF()
                        listener?.onLobby(payload, seats)
                    }
                    Proto.STATE -> {
                        val encoded = input.readUTF()
                        val colorIndex = input.readInt()
                        myColor = PlayerColor.of(colorIndex)
                        val state = GameCodec.decode(encoded)
                        if (state != null) listener?.onState(state, myColor)
                    }
                    Proto.REJECT -> {
                        val code = input.readInt()
                        listener?.onError(rejectToError(code))
                        running = false
                    }
                    Proto.PING -> send(Proto.PONG) {}
                    Proto.PONG -> Unit
                    Proto.BYE -> break
                    else -> Unit
                }
            }
        } catch (error: Exception) {
            // Socket closed or host gone.
        }
        if (running) {
            running = false
            listener?.onClosed()
        }
    }

    private fun rejectToError(code: Int): LanError = when (code) {
        Proto.REJECT_FULL -> LanError.ROOM_FULL
        Proto.REJECT_PIN -> LanError.WRONG_PIN
        Proto.REJECT_VERSION -> LanError.VERSION
        Proto.REJECT_STARTED -> LanError.ALREADY_STARTED
        Proto.REJECT_BAD_NAME -> LanError.BAD_NAME
        else -> LanError.CANNOT_CONNECT
    }
}
