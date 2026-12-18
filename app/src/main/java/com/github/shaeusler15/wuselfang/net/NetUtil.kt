package com.github.shaeusler15.wuselfang.net

import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Kleine Netz-Helfer (reines Java/Kotlin, unit-testbar).
 *
 * Raumcode-Idee: Der Code ist einfach das letzte IP-Oktett des Hosts
 * (z. B. 042 für 192.168.1.42). Wer nur den Code eintippt, landet im
 * eigenen Subnetz auf genau dieser Endnummer – das klappt im Heim-WLAN
 * und im Handy-Hotspot, ohne dass man die ganze IP abtippen muss.
 */
object NetUtil {

    /** Eigene LAN-IPv4 (WLAN/Hotspot), oder null wenn keine gefunden. */
    fun localIpv4(): String? {
        val candidates = mutableListOf<Pair<Int, String>>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (address in iface.inetAddresses) {
                    if (address !is Inet4Address || address.isLoopbackAddress) continue
                    val ip = address.hostAddress ?: continue
                    if (!address.isSiteLocalAddress) continue
                    var score = 0
                    if (ip.startsWith("192.168.")) score += 40
                    if (ip.startsWith("10.")) score += 20
                    val name = iface.name.lowercase()
                    if (name.startsWith("wlan")) score += 30
                    if (name.startsWith("ap") || name.contains("hotspot")) score += 25
                    if (name.startsWith("rmnet") || name.startsWith("ccmni")) score -= 50
                    candidates += score to ip
                }
            }
        } catch (e: Exception) {
            return null
        }
        return candidates.maxByOrNull { it.first }?.second
    }

    /** Raumcode aus der Host-IP, z. B. "042". */
    fun roomCodeForIp(ip: String?): String {
        val last = ip?.substringAfterLast('.')?.toIntOrNull() ?: return "???"
        return last.toString().padStart(3, '0')
    }

    /**
     * Eingabe des Clients auswerten: volle IP ("192.168.1.42"),
     * optional mit Port ("192.168.1.42:47821") oder nur Raumcode
     * ("42" / "042") – dann wird das eigene Subnetz genommen.
     * Rückgabe: (IP, Port) oder null bei Unsinn.
     */
    fun parseHostInput(input: String, ownIp: String?): Pair<String, Int>? {
        val text = input.trim()
        if (text.isEmpty()) return null

        var hostPart = text
        var port = Protocol.PORT
        if (text.contains(':')) {
            val pieces = text.split(':')
            if (pieces.size != 2) return null
            hostPart = pieces[0].trim()
            port = pieces[1].trim().toIntOrNull() ?: return null
            if (port !in 1..65535) return null
        }

        if (hostPart.contains('.')) {
            val octets = hostPart.split('.')
            if (octets.size != 4) return null
            val valid = octets.all { octet ->
                octet.isNotEmpty() && octet.all { it.isDigit() } &&
                    (octet.toIntOrNull() ?: -1) in 0..255
            }
            return if (valid) hostPart to port else null
        }

        // Nur Raumcode: letztes Oktett im eigenen Subnetz.
        val code = hostPart.toIntOrNull() ?: return null
        if (code !in 1..254) return null
        val own = ownIp ?: return null
        val prefix = own.substringBeforeLast('.', missingDelimiterValue = "")
        if (prefix.isEmpty()) return null
        return "$prefix.$code" to port
    }
}
