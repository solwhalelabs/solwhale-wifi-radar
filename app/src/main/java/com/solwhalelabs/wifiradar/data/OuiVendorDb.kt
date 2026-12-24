package com.solwhalelabs.wifiradar.data

data class OuiEntry(
    val vendor: String,
    val categoryHint: DeviceCategory,
)

object OuiVendorDb {

    // Offline consumer, router, camera, and IoT MAC OUI vendor lookup table (65+ prefixes)
    private val prefixMap: Map<String, OuiEntry> = mapOf(
        // Apple
        "00:1C:B3" to OuiEntry("Apple", DeviceCategory.PHONE_LAPTOP),
        "28:CF:E9" to OuiEntry("Apple", DeviceCategory.PHONE_LAPTOP),
        "3C:15:C2" to OuiEntry("Apple", DeviceCategory.PHONE_LAPTOP),
        "A4:83:E7" to OuiEntry("Apple", DeviceCategory.PHONE_LAPTOP),
        "F0:18:98" to OuiEntry("Apple", DeviceCategory.PHONE_LAPTOP),
        // Samsung
        "00:16:32" to OuiEntry("Samsung", DeviceCategory.PHONE_LAPTOP),
        "24:4B:81" to OuiEntry("Samsung", DeviceCategory.SMART_TV_IOT),
        "5C:3C:27" to OuiEntry("Samsung", DeviceCategory.PHONE_LAPTOP),
        "A0:CC:2B" to OuiEntry("Samsung", DeviceCategory.PHONE_LAPTOP),
        // Google / Nest
        "3C:5A:B4" to OuiEntry("Google", DeviceCategory.SMART_TV_IOT),
        "54:60:09" to OuiEntry("Google", DeviceCategory.SMART_TV_IOT),
        "18:B4:30" to OuiEntry("Nest / Google", DeviceCategory.IP_CAMERA),
        // Amazon / Ring
        "44:65:0D" to OuiEntry("Amazon", DeviceCategory.SMART_TV_IOT),
        "74:C2:46" to OuiEntry("Amazon", DeviceCategory.SMART_TV_IOT),
        "34:3E:A4" to OuiEntry("Ring", DeviceCategory.IP_CAMERA),
        "50:14:79" to OuiEntry("Ring", DeviceCategory.IP_CAMERA),
        // Hikvision IP Cameras
        "28:57:BE" to OuiEntry("Hikvision", DeviceCategory.IP_CAMERA),
        "44:19:B6" to OuiEntry("Hikvision", DeviceCategory.IP_CAMERA),
        "C0:56:E3" to OuiEntry("Hikvision", DeviceCategory.IP_CAMERA),
        // Dahua IP Cameras
        "3C:EF:8C" to OuiEntry("Dahua", DeviceCategory.IP_CAMERA),
        "A0:BD:1D" to OuiEntry("Dahua", DeviceCategory.IP_CAMERA),
        // Reolink / Wyze / Axis / Arlo / Amcrest / Eufy
        "EC:71:DB" to OuiEntry("Reolink", DeviceCategory.IP_CAMERA),
        "2C:AA:8E" to OuiEntry("Wyze", DeviceCategory.IP_CAMERA),
        "7C:78:B2" to OuiEntry("Wyze", DeviceCategory.IP_CAMERA),
        "00:40:8C" to OuiEntry("Axis Communications", DeviceCategory.IP_CAMERA),
        "AC:CC:8E" to OuiEntry("Axis Communications", DeviceCategory.IP_CAMERA),
        "A4:11:62" to OuiEntry("Arlo", DeviceCategory.IP_CAMERA),
        "9C:8E:CD" to OuiEntry("Amcrest", DeviceCategory.IP_CAMERA),
        "8C:85:80" to OuiEntry("Eufy / Anker", DeviceCategory.IP_CAMERA),
        // Routers & Networking
        "50:C7:BF" to OuiEntry("TP-Link", DeviceCategory.ROUTER),
        "C0:25:E9" to OuiEntry("TP-Link", DeviceCategory.ROUTER),
        "98:DA:C4" to OuiEntry("TP-Link", DeviceCategory.ROUTER),
        "20:4E:7F" to OuiEntry("Netgear", DeviceCategory.ROUTER),
        "A4:2B:8C" to OuiEntry("Netgear", DeviceCategory.ROUTER),
        "24:5A:4C" to OuiEntry("Ubiquiti", DeviceCategory.ROUTER),
        "78:8A:20" to OuiEntry("Ubiquiti", DeviceCategory.ROUTER),
        "FC:EC:DA" to OuiEntry("Ubiquiti", DeviceCategory.ROUTER),
        "04:D9:F5" to OuiEntry("ASUS", DeviceCategory.ROUTER),
        "2C:56:DC" to OuiEntry("ASUS", DeviceCategory.ROUTER),
        "C0:56:27" to OuiEntry("Linksys", DeviceCategory.ROUTER),
        "00:18:39" to OuiEntry("Cisco / Linksys", DeviceCategory.ROUTER),
        "4C:5E:0C" to OuiEntry("MikroTik", DeviceCategory.ROUTER),
        "1C:7E:E5" to OuiEntry("D-Link", DeviceCategory.ROUTER),
        "C8:3A:35" to OuiEntry("Tenda", DeviceCategory.ROUTER),
        "CC:5D:4E" to OuiEntry("Zyxel", DeviceCategory.ROUTER),
        // Smart TV, Audio, IoT
        "00:0E:58" to OuiEntry("Sonos", DeviceCategory.SMART_TV_IOT),
        "5C:AA:FD" to OuiEntry("Sonos", DeviceCategory.SMART_TV_IOT),
        "B8:3E:59" to OuiEntry("Roku", DeviceCategory.SMART_TV_IOT),
        "D8:31:34" to OuiEntry("Roku", DeviceCategory.SMART_TV_IOT),
        "24:0A:C4" to OuiEntry("Espressif IoT", DeviceCategory.SMART_TV_IOT),
        "30:AE:A4" to OuiEntry("Espressif IoT", DeviceCategory.SMART_TV_IOT),
        "00:17:88" to OuiEntry("Philips Hue", DeviceCategory.SMART_TV_IOT),
        "A8:23:FE" to OuiEntry("LG Electronics", DeviceCategory.SMART_TV_IOT),
        "FC:F1:52" to OuiEntry("Sony", DeviceCategory.SMART_TV_IOT),
        "64:90:C1" to OuiEntry("Xiaomi", DeviceCategory.SMART_TV_IOT),
        "78:11:DC" to OuiEntry("Xiaomi", DeviceCategory.SMART_TV_IOT),
        // Single-board computers, NAS, Servers
        "B8:27:EB" to OuiEntry("Raspberry Pi", DeviceCategory.SERVER_NAS),
        "DC:A6:32" to OuiEntry("Raspberry Pi", DeviceCategory.SERVER_NAS),
        "E4:5F:01" to OuiEntry("Raspberry Pi", DeviceCategory.SERVER_NAS),
        "00:11:32" to OuiEntry("Synology NAS", DeviceCategory.SERVER_NAS),
        "24:5E:BE" to OuiEntry("QNAP NAS", DeviceCategory.SERVER_NAS),
        // PCs, Laptops, Consoles, Printers
        "00:1B:21" to OuiEntry("Intel", DeviceCategory.PHONE_LAPTOP),
        "3C:A9:F4" to OuiEntry("Intel", DeviceCategory.PHONE_LAPTOP),
        "18:03:73" to OuiEntry("Dell", DeviceCategory.PHONE_LAPTOP),
        "3C:D9:2B" to OuiEntry("HP", DeviceCategory.PHONE_LAPTOP),
        "54:EE:75" to OuiEntry("Lenovo", DeviceCategory.PHONE_LAPTOP),
        "28:18:78" to OuiEntry("Microsoft", DeviceCategory.PHONE_LAPTOP),
        "98:B6:E9" to OuiEntry("Nintendo", DeviceCategory.SMART_TV_IOT),
        "00:80:77" to OuiEntry("Brother", DeviceCategory.SMART_TV_IOT),
    )

    fun normalizeMacPrefix(mac: String?): String? {
        if (mac.isNullOrBlank()) return null
        val hex = mac.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
        if (hex.length < 6) return null
        return "${hex.substring(0, 2)}:${hex.substring(2, 4)}:${hex.substring(4, 6)}"
    }

    fun lookup(mac: String?): OuiEntry? {
        val prefix = normalizeMacPrefix(mac) ?: return null
        return prefixMap[prefix]
    }

    fun entryCount(): Int = prefixMap.size

    /**
     * Parses lines from Linux /proc/net/arp format:
     * IP address       HW type     Flags       HW address            Mask     Device
     * 192.168.1.1      0x1         0x2         50:c7:bf:12:34:56     *        wlan0
     */
    fun parseArpTable(arpText: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        val lines = arpText.lineSequence().drop(1)
        for (rawLine in lines) {
            val cols = rawLine.trim().split(Regex("\\s+"))
            if (cols.size < 4) continue
            val ip = cols[0]
            val mac = cols[3].uppercase()
            if (!LanValidator.isRfc1918LanIp(ip)) continue
            if (mac == "00:00:00:00:00:00" || mac.length != 17) continue
            result[ip] = mac
        }
        return result
    }
}
