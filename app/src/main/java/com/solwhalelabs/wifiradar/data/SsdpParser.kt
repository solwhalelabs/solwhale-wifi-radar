package com.solwhalelabs.wifiradar.data

data class SsdpDeviceInfo(
    val server: String?,
    val st: String?,
    val usn: String?,
    val summaryBanner: String?,
    val categoryHint: DeviceCategory?,
)

object SsdpParser {

    const val MULTICAST_GROUP = "239.255.255.250"
    const val MULTICAST_PORT = 1900

    val M_SEARCH_PAYLOAD: String = listOf(
        "M-SEARCH * HTTP/1.1",
        "HOST: 239.255.255.250:1900",
        "MAN: \"ssdp:discover\"",
        "MX: 2",
        "ST: ssdp:all",
        "",
        "",
    ).joinToString("\r\n")

    fun parseResponse(rawResponse: String): SsdpDeviceInfo? {
        if (rawResponse.isBlank()) return null
        val headers = HashMap<String, String>()
        for (line in rawResponse.lineSequence()) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim().uppercase()
            val value = line.substring(idx + 1).trim()
            if (value.isNotEmpty() && !headers.containsKey(key)) {
                headers[key] = value
            }
        }
        val server = headers["SERVER"]
        val st = headers["ST"]
        val usn = headers["USN"]
        if (server == null && st == null && usn == null) return null

        val combined = listOfNotNull(server, st, usn).joinToString(" ").lowercase()
        val category = when {
            combined.contains("camera") || combined.contains("ipcam") ||
                combined.contains("rtsp") || combined.contains("hikvision") ||
                combined.contains("dahua") || combined.contains("onvif") -> DeviceCategory.IP_CAMERA

            combined.contains("internetgatewaydevice") || combined.contains("wanipconnection") ||
                combined.contains("router") || combined.contains("openwrt") -> DeviceCategory.ROUTER

            combined.contains("synology") || combined.contains("qnap") ||
                combined.contains("nas") -> DeviceCategory.SERVER_NAS

            combined.contains("roku") || combined.contains("sonos") ||
                combined.contains("chromecast") || combined.contains("mediarenderer") ||
                combined.contains("dial-multiscreen") || combined.contains("samsung") ||
                combined.contains("tv") || combined.contains("hue") -> DeviceCategory.SMART_TV_IOT

            else -> null
        }

        val banner = server?.take(72) ?: st?.take(72) ?: usn?.take(72)
        return SsdpDeviceInfo(
            server = server,
            st = st,
            usn = usn,
            summaryBanner = banner,
            categoryHint = category,
        )
    }
}
