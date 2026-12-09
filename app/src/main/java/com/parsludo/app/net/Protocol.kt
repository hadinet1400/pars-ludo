package com.parsludo.app.net

import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Wire format for a LAN game. Deliberately tiny and dependency free: an int
 * message type followed by its fields, written with Data streams (so strings
 * are length prefixed and safe for Persian names).
 */
object Proto {
    const val PORT = 41234
    const val DISCOVERY_PORT = 41235
    const val MAGIC = "PARSLUDO"
    const val VERSION = 1

    const val HELLO = 1
    const val WELCOME = 2
    const val REJECT = 3
    const val LOBBY = 4
    const val STATE = 5
    const val ROLL = 6
    const val MOVE = 7
    const val PING = 8
    const val PONG = 9
    const val BYE = 10

    const val REJECT_FULL = 1
    const val REJECT_PIN = 2
    const val REJECT_VERSION = 3
    const val REJECT_STARTED = 4
    const val REJECT_BAD_NAME = 5

    const val MAX_NAME = 24

    fun write(out: DataOutputStream, type: Int, block: (DataOutputStream) -> Unit = {}) {
        out.writeInt(type)
        block(out)
        out.flush()
    }
}

/** A seat in the lobby. [index] matches the order inside the game state. */
data class LanPlayer(
    val index: Int,
    val name: String,
    val colorIndex: Int,
    val isBot: Boolean,
    val isHost: Boolean
)

data class LanRoom(
    val name: String,
    val hostAddress: String,
    val port: Int,
    val players: Int,
    val maxPlayers: Int,
    val pinRequired: Boolean,
    val lastSeen: Long
)

enum class LanError {
    NONE,
    ROOM_FULL,
    WRONG_PIN,
    VERSION,
    ALREADY_STARTED,
    BAD_NAME,
    CANNOT_CONNECT,
    CONNECTION_LOST,
    SERVER_STOPPED
}

fun sanitizeName(raw: String): String {
    val cleaned = raw
        .replace('|', ' ')
        .replace(';', ' ')
        .replace('~', ' ')
        .replace('\n', ' ')
        .trim()
    return if (cleaned.isEmpty()) "بازیکن" else cleaned.take(Proto.MAX_NAME)
}
