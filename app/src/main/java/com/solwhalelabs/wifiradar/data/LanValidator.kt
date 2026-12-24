package com.solwhalelabs.wifiradar.data

object LanValidator {

    /**
     * Validates that an input string is a strict RFC1918 local LAN IPv4 address:
     * - 10.0.0.0/8
     * - 172.16.0.0/12 (172.16.x.x .. 172.31.x.x)
     * - 192.168.0.0/16
     * Rejects non-LAN IPs, loopback, link-local, multicast, broadcast, and hostnames.
     */
    fun isRfc1918LanIp(input: String): Boolean {
        val octets = parseIpv4Octets(input.trim()) ?: return false
        val a = octets[0]
        val b = octets[1]
        val d = octets[3]

        // Reject network-zero and broadcast endings in standard /24 host targeting
        if (d == 0 || d == 255) return false

        return when {
            a == 10 -> true
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            else -> false
        }
    }

    fun parseIpv4Octets(input: String): IntArray? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.length > 15) return null
        val parts = trimmed.split('.')
        if (parts.size != 4) return null
        val out = IntArray(4)
        for (i in 0 until 4) {
            val part = parts[i]
            if (part.isEmpty() || part.length > 3) return null
            if (part.length > 1 && part.startsWith('0')) return null
            if (!part.all { it in '0'..'9' }) return null
            val v = part.toIntOrNull() ?: return null
            if (v !in 0..255) return null
            out[i] = v
        }
        return out
    }

    fun subnetCidr24(localIp: String): String? {
        val octets = parseIpv4Octets(localIp) ?: return null
        if (!isRfc1918LanIp(localIp)) return null
        return "${octets[0]}.${octets[1]}.${octets[2]}.0/24"
    }

    fun generateSlash24Hosts(localIp: String): List<String> {
        val octets = parseIpv4Octets(localIp) ?: return emptyList()
        if (!isRfc1918LanIp(localIp)) return emptyList()
        val prefix = "${octets[0]}.${octets[1]}.${octets[2]}."
        return (1..254).map { host -> "$prefix$host" }
    }

    fun ipSortKey(ip: String): Long {
        val o = parseIpv4Octets(ip) ?: return Long.MAX_VALUE
        return (o[0].toLong() shl 24) or (o[1].toLong() shl 16) or (o[2].toLong() shl 8) or o[3].toLong()
    }

    fun intToIpv4LittleEndian(ipInt: Int): String {
        val b0 = ipInt and 0xFF
        val b1 = (ipInt shr 8) and 0xFF
        val b2 = (ipInt shr 16) and 0xFF
        val b3 = (ipInt shr 24) and 0xFF
        return "$b0.$b1.$b2.$b3"
    }
}
