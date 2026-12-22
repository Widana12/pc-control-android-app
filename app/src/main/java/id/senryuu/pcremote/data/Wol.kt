package id.senryuu.pcremote.data

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object Wol {
    fun normalizeMac(input: String): String {
        val hex = input.uppercase().replace(Regex("[^0-9A-F]"), "")
        if (hex.length != 12) return ""
        return hex.chunked(2).joinToString(":")
    }

    fun subnetBroadcast(host: String): String? {
        val parts = host.trim().split(".")
        if (parts.size != 4) return null
        val octets = parts.map { it.toIntOrNull() ?: return null }
        if (octets.any { it !in 0..255 } || octets[3] == 0 || octets[3] == 255) return null
        return "${octets[0]}.${octets[1]}.${octets[2]}.255"
    }

    fun send(mac: String, subnetBroadcast: String? = null): Boolean {
        val clean = mac.replace(Regex("[^0-9A-Fa-f]"), "")
        if (clean.length != 12) return false
        val macBytes = ByteArray(6) { index ->
            clean.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
        val packet = ByteArray(6 + 16 * 6)
        for (i in 0 until 6) packet[i] = 0xFF.toByte()
        for (i in 0 until 16) System.arraycopy(macBytes, 0, packet, 6 + i * 6, 6)

        val targets = listOfNotNull(subnetBroadcast?.takeIf { it.isNotBlank() }, "255.255.255.255").distinct()
        var sent = false
        for (target in targets) {
            try {
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    val address = InetAddress.getByName(target)
                    val datagram = DatagramPacket(packet, packet.size, address, 9)
                    socket.send(datagram)
                    socket.send(datagram)
                    sent = true
                }
            } catch (_: Exception) {
            }
        }
        return sent
    }
}
