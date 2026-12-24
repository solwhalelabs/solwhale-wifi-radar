package com.solwhalelabs.wifiradar.data

enum class RadarTab(val label: String) {
    RADAR("Radar"),
    PORTS("Ports"),
    WIFI("Wi-Fi"),
}

enum class RiskSeverity(val label: String) {
    CRITICAL("Critical"),
    HIGH("High"),
    MEDIUM("Medium"),
    CLEAR("Clear"),
}

enum class DeviceCategory(val label: String) {
    ROUTER("Router"),
    IP_CAMERA("IP Camera"),
    PHONE_LAPTOP("Phone / Laptop"),
    SMART_TV_IOT("Smart TV / IoT"),
    SERVER_NAS("Server / NAS"),
    UNKNOWN("LAN Device"),
}

data class NetworkSnapshot(
    val isWifiConnected: Boolean,
    val localIp: String?,
    val subnetCidr: String?,
    val gatewayIp: String?,
    val dnsServers: List<String>,
    val linkSpeedMbps: Int?,
    val securityTypeCode: Int?,
    val isCaptivePortal: Boolean,
)

data class DiscoveredDevice(
    val ip: String,
    val hostname: String?,
    val macAddress: String?,
    val vendor: String?,
    val category: DeviceCategory,
    val openQuickPorts: List<Int>,
    val ssdpBanner: String?,
    val isGateway: Boolean,
    val isSelf: Boolean,
)

data class PortRiskSpec(
    val port: Int,
    val serviceName: String,
    val severity: RiskSeverity,
    val warningTitle: String,
    val plainWarning: String,
    val fixStep: String,
)

data class PortCheckResult(
    val targetIp: String,
    val checkedPorts: List<Int>,
    val openRisks: List<PortRiskSpec>,
    val durationMs: Long,
)

data class WifiSecurityAssessment(
    val securityLabel: String,
    val severity: RiskSeverity,
    val headline: String,
    val detail: String,
)

data class DnsAssessment(
    val servers: List<String>,
    val isGatewayOnly: Boolean,
    val severity: RiskSeverity,
    val headline: String,
    val detail: String,
)

data class HardeningChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
)

data class LanScanProgress(
    val isScanning: Boolean = false,
    val scannedHosts: Int = 0,
    val totalHosts: Int = 254,
    val devices: List<DiscoveredDevice> = emptyList(),
    val statusText: String = "Ready to scan local Wi-Fi subnet.",
)
