package com.parsludo.app.net

import android.content.Context
import android.net.wifi.WifiManager
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketException

/**
 * Room advertisement over UDP broadcast. A phone that shares its hotspot is a
 * plain router, so a broadcast reaches every guest without any internet or
 * router configuration.
 */
class LanBeacon(
    private val roomName: String,
    private val port: Int,
    private val players: () -> Int,
    private val maxPlayers: Int,
    private val pinRequired: Boolean
) {
    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "lan-beacon").apply { isDaemon = true }
        thread?.start()
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
    }

    private fun loop() {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            socket.broadcast = true
            while (running) {
                val payload = listOf(
                    Proto.MAGIC,
                    Proto.VERSION.toString(),
                    roomName.replace('|', ' '),
                    port.toString(),
                    players().toString(),
                    maxPlayers.toString(),
                    if (pinRequired) "1" else "0"
                ).joinToString("|")

                val bytes = payload.toByteArray(Charsets.UTF_8)
                val address = InetAddress.getByName("255.255.255.255")
                socket.send(DatagramPacket(bytes, bytes.size, address, Proto.DISCOVERY_PORT))

                try {
                    Thread.sleep(1200)
                } catch (interrupted: InterruptedException) {
                    break
                }
            }
        } catch (error: Exception) {
            // Broadcasting can fail on some OEM stacks; joining by IP still works.
        } finally {
            runCatching { socket?.close() }
        }
    }
}

/** Listens for [LanBeacon] packets and keeps a fresh list of rooms. */
class LanScanner(context: Context) {
    private val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var lock: WifiManager.MulticastLock? = null
    private var socket: DatagramSocket? = null
    private var thread: Thread? = null

    @Volatile
    private var running = false

    private val rooms = LinkedHashMap<String, LanRoom>()

    fun start(onUpdate: (List<LanRoom>) -> Unit) {
        if (running) return
        running = true
        acquireLock()

        thread = Thread({
            try {
                val socket = DatagramSocket(null)
                socket.reuseAddress = true
                socket.broadcast = true
                socket.bind(InetSocketAddress(Proto.DISCOVERY_PORT))
                this.socket = socket
                val buffer = ByteArray(512)
                val lastSweep = System.currentTimeMillis()

                while (running) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val parts = text.split('|')
                    if (parts.size < 7 || parts[0] != Proto.MAGIC) continue

                    val address = packet.address.hostAddress ?: continue
                    val port = parts[3].toIntOrNull() ?: continue
                    val players = parts[4].toIntOrNull() ?: 0
                    val max = parts[5].toIntOrNull() ?: 4
                    val room = LanRoom(
                        name = parts[2],
                        hostAddress = address,
                        port = port,
                        players = players,
                        maxPlayers = max,
                        pinRequired = parts[6] == "1",
                        lastSeen = System.currentTimeMillis()
                    )
                    rooms[address + ":" + port] = room

                    val now = System.currentTimeMillis()
                    if (now - lastSweep > 4000) {
                        rooms.entries.removeAll { now - it.value.lastSeen > 6000 }
                    }
                    onUpdate(rooms.values.sortedBy { it.name })
                }
            } catch (error: Exception) {
                // Socket closed while scanning.
            } finally {
                releaseLock()
            }
        }, "lan-scan").apply { isDaemon = true }
        thread?.start()
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
        socket = null
        thread = null
        releaseLock()
    }

    private fun acquireLock() {
        try {
            val wifiManager = wifi ?: return
            val multicast = wifiManager.createMulticastLock("parsludo-lan")
            multicast.setReferenceCounted(false)
            multicast.acquire()
            lock = multicast
        } catch (error: Exception) {
            // Some devices refuse the lock; broadcasts may still arrive.
        }
    }

    private fun releaseLock() {
        runCatching { lock?.release() }
        lock = null
    }
}

/** Best effort: reads the ARP table to notice a phone that just joined the hotspot. */
class ArpWatcher(private val selfAddress: String?) {
    fun snapshot(): Set<String> {
        val result = LinkedHashSet<String>()
        try {
            val file = java.io.File("/proc/net/arp")
            if (!file.canRead()) return result
            file.forEachLine { line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size >= 4 && parts[0].count { it == '.' } == 3) {
                    val ip = parts[0]
                    val flags = parts[2]
                    if (ip != selfAddress && flags != "0x0") result += ip
                }
            }
        } catch (error: Exception) {
            // Not readable on this device: the feature is simply skipped.
        }
        return result
    }
}
