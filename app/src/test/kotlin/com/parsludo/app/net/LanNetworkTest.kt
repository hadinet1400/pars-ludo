package com.parsludo.app.net

import com.parsludo.core.BotLevel
import com.parsludo.core.GameEngine
import com.parsludo.core.GameState
import com.parsludo.core.Phase
import com.parsludo.core.PlayerColor
import com.parsludo.core.RuleSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

/**
 * End to end check of the LAN transport: a real server socket, real guests and
 * real state broadcasts. The pure engine is tested in game-core; this covers
 * the parts that only break once two devices talk to each other.
 */
class LanNetworkTest {

    private fun waitFor(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return true
            Thread.sleep(20)
        }
        return condition()
    }

    @Test
    fun hostRefereesGuestsOverRealSockets() {
        val hostStates = Collections.synchronizedList(ArrayList<GameState>())
        val lobbySizes = Collections.synchronizedList(ArrayList<Int>())

        val server = LanServer(
            roomName = "میز تست",
            pin = "1234",
            hostName = "میزبان",
            seatCount = 3,
            fillWithBots = false,
            difficulty = BotLevel.EASY,
            requestedPort = 0
        )
        server.listener = object : LanServer.Listener {
            override fun onPlayers(players: List<LanPlayer>) {
                lobbySizes.add(players.size)
            }

            override fun onState(state: GameState, myColor: PlayerColor) {
                hostStates.add(state)
            }

            override fun onDeviceJoined(name: String) {}
            override fun onStopped() {}
        }

        assertTrue("server should start", server.start())
        val port = server.port
        assertTrue("server should expose a port", port > 0)

        try {
            var wrongPin: LanError? = null
            val intruder = LanClient("127.0.0.1", port, "نفوذی", "0000")
            intruder.listener = object : LanClient.Listener {
                override fun onWelcome(myColor: PlayerColor, players: Int) {}
                override fun onLobby(payload: String, seats: Int) {}
                override fun onState(state: GameState, myColor: PlayerColor) {}
                override fun onError(error: LanError) { wrongPin = error }
                override fun onClosed() {}
            }
            intruder.connect()
            waitFor(3000) { wrongPin != null }
            assertEquals("a wrong PIN must be refused", LanError.WRONG_PIN, wrongPin)

            val aStates = Collections.synchronizedList(ArrayList<GameState>())
            var aColor: PlayerColor? = null
            val a = LanClient("127.0.0.1", port, "سارا", "1234")
            a.listener = object : LanClient.Listener {
                override fun onWelcome(myColor: PlayerColor, players: Int) { aColor = myColor }
                override fun onLobby(payload: String, seats: Int) {}
                override fun onState(state: GameState, myColor: PlayerColor) {
                    aColor = myColor
                    aStates.add(state)
                }
                override fun onError(error: LanError) {}
                override fun onClosed() {}
            }
            assertTrue("first guest connects", a.connect())

            var bColor: PlayerColor? = null
            val b = LanClient("127.0.0.1", port, "رضا", "1234")
            b.listener = object : LanClient.Listener {
                override fun onWelcome(myColor: PlayerColor, players: Int) { bColor = myColor }
                override fun onLobby(payload: String, seats: Int) {}
                override fun onState(state: GameState, myColor: PlayerColor) { bColor = myColor }
                override fun onError(error: LanError) {}
                override fun onClosed() {}
            }
            assertTrue("second guest connects", b.connect())

            waitFor(4000) { lobbySizes.isNotEmpty() && lobbySizes.last() == 3 }
            assertEquals("host plus two guests", 3, lobbySizes.last())
            // The welcome packet travels on the guest socket, so give both
            // read loops a moment instead of assuming they finished first.
            waitFor(3000) { aColor != null && bColor != null }
            assertNotNull("guest A was not seated", aColor)
            assertNotNull("guest B was not seated", bColor)
            assertTrue("each guest gets its own colour", aColor != bColor)

            var fullError: LanError? = null
            val extra = LanClient("127.0.0.1", port, "اضافه", "1234")
            extra.listener = object : LanClient.Listener {
                override fun onWelcome(myColor: PlayerColor, players: Int) {}
                override fun onLobby(payload: String, seats: Int) {}
                override fun onState(state: GameState, myColor: PlayerColor) {}
                override fun onError(error: LanError) { fullError = error }
                override fun onClosed() {}
            }
            extra.connect()
            waitFor(3000) { fullError != null }
            assertEquals("a full table refuses more guests", LanError.ROOM_FULL, fullError)

            assertTrue("host starts the game", server.startGame())
            waitFor(4000) { hostStates.isNotEmpty() && aStates.isNotEmpty() }
            assertEquals("three seats", 3, hostStates.last().seats.size)
            assertEquals("host rolls first", PlayerColor.RED, hostStates.last().currentColor)

            val statesBefore = hostStates.size
            a.sendRoll()
            Thread.sleep(300)
            assertEquals("a guest cannot act out of turn", statesBefore, hostStates.size)

            // Roll until the host actually has a piece to move, then move it.
            var moved = false
            var attempts = 0
            while (!moved && attempts < 40) {
                attempts++
                server.hostRoll()
                waitFor(2000) { hostStates.last().dice != null }
                val snapshot = hostStates.last()
                if (snapshot.phase == Phase.AWAITING_MOVE) {
                    val pieceId = GameEngine(RuleSet.IRANIAN).legalMoves(snapshot).first().pieceId
                    server.hostMove(pieceId)
                    moved = waitFor(3000) { aStates.lastOrNull()?.pieces == hostStates.last().pieces }
                }
            }
            assertTrue("a host move reaches the guest", moved)
            assertEquals("both sides agree on the board", hostStates.last().pieces, aStates.last().pieces)

            var guard = 0
            while (hostStates.last().phase != Phase.GAME_OVER && guard < 4000) {
                guard++
                val snapshot = hostStates.last()
                if (snapshot.phase == Phase.AWAITING_ROLL) {
                    server.hostRoll()
                } else {
                    val moves = GameEngine(RuleSet.IRANIAN).legalMoves(snapshot)
                    if (moves.isEmpty()) break
                    server.hostMove(moves[(guard * 17) % moves.size].pieceId)
                }
                Thread.sleep(1)
            }
            assertEquals("the game finishes over the network", Phase.GAME_OVER, hostStates.last().phase)
            assertTrue("guests see the end", waitFor(3000) { aStates.last().phase == Phase.GAME_OVER })

            a.close()
            b.close()
        } finally {
            server.stop()
        }
    }
}
