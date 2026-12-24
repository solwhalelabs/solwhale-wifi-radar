package com.solwhalelabs.wifiradar.data

object WifiDefenceEvaluator {

    // Mirrors android.net.wifi.WifiInfo.SECURITY_TYPE_* constants so logic runs in pure JUnit tests
    const val SEC_UNKNOWN = -1
    const val SEC_OPEN = 0
    const val SEC_WEP = 1
    const val SEC_PSK = 2 // WPA / WPA2 Personal
    const val SEC_EAP = 3 // WPA / WPA2 Enterprise
    const val SEC_SAE = 4 // WPA3 Personal
    const val SEC_OWE = 6 // Enhanced Open (Opportunistic Wireless Encryption)
    const val SEC_WAPI_PSK = 7
    const val SEC_WAPI_CERT = 8
    const val SEC_EAP_WPA3_ENTERPRISE = 9
    const val SEC_EAP_WPA3_ENTERPRISE_192_BIT = 5
    const val SEC_PASSPOINT_R1_R2 = 11
    const val SEC_PASSPOINT_R3 = 12

    private val KNOWN_HARDENED_DNS = setOf(
        "1.1.1.1", "1.0.0.1", // Cloudflare
        "9.9.9.9", "149.112.112.112", // Quad9
        "8.8.8.8", "8.8.4.4", // Google
        "94.140.14.14", "94.140.15.15", // AdGuard
        "208.67.222.222", "208.67.220.220", // OpenDNS
    )

    fun evaluateSecurity(securityTypeCode: Int?, isWifiConnected: Boolean): WifiSecurityAssessment {
        if (!isWifiConnected) {
            return WifiSecurityAssessment(
                securityLabel = "Not Connected",
                severity = RiskSeverity.MEDIUM,
                headline = "Connect to Wi-Fi to inspect link encryption",
                detail = "Wi-Fi Radar inspects the active wireless link on-device without requesting location permissions.",
            )
        }

        return when (securityTypeCode) {
            SEC_OPEN -> WifiSecurityAssessment(
                securityLabel = "OPEN (Unencrypted)",
                severity = RiskSeverity.CRITICAL,
                headline = "Unencrypted café or hotspot Wi-Fi detected",
                detail = "Traffic on an open network can be sniffed or intercepted by nearby attackers. Avoid banking or admin logins without a trusted VPN.",
            )
            SEC_WEP -> WifiSecurityAssessment(
                securityLabel = "WEP (Broken)",
                severity = RiskSeverity.CRITICAL,
                headline = "Broken WEP encryption detected",
                detail = "WEP keys can be cracked in minutes. Treat this wireless network as unencrypted and upgrade the router to WPA2-AES or WPA3.",
            )
            SEC_SAE, SEC_EAP_WPA3_ENTERPRISE, SEC_EAP_WPA3_ENTERPRISE_192_BIT -> WifiSecurityAssessment(
                securityLabel = "WPA3",
                severity = RiskSeverity.CLEAR,
                headline = "Modern WPA3 encryption active",
                detail = "This Wi-Fi link uses WPA3 protection against offline password cracking and passive eavesdropping.",
            )
            SEC_PSK, SEC_EAP, SEC_PASSPOINT_R1_R2, SEC_PASSPOINT_R3 -> WifiSecurityAssessment(
                securityLabel = "WPA2 / WPA",
                severity = RiskSeverity.CLEAR,
                headline = "Encrypted WPA2 wireless link active",
                detail = "Wireless frames are encrypted. Confirm your router uses WPA2-AES (CCMP) or WPA3 and a strong passphrase.",
            )
            SEC_OWE -> WifiSecurityAssessment(
                securityLabel = "OWE (Enhanced Open)",
                severity = RiskSeverity.CLEAR,
                headline = "Enhanced Open wireless encryption active",
                detail = "Individualised link encryption is active on this open hotspot, though rogue access points can still spoof the network name.",
            )
            SEC_WAPI_PSK, SEC_WAPI_CERT -> WifiSecurityAssessment(
                securityLabel = "WAPI",
                severity = RiskSeverity.CLEAR,
                headline = "Encrypted WAPI wireless link active",
                detail = "Link-layer encryption is enabled on the current Wi-Fi network.",
            )
            else -> WifiSecurityAssessment(
                securityLabel = "Check Android Wi-Fi Settings",
                severity = RiskSeverity.MEDIUM,
                headline = "Encryption type hidden by Android version",
                detail = "Android 12+ exposes link security directly without location permission. On older Android versions, confirm WPA2 or WPA3 in system Wi-Fi settings.",
            )
        }
    }

    fun evaluateDnsAndPortal(
        dnsServers: List<String>,
        gatewayIp: String?,
        isCaptivePortal: Boolean,
        isWifiConnected: Boolean,
    ): DnsAssessment {
        if (!isWifiConnected) {
            return DnsAssessment(
                servers = emptyList(),
                isGatewayOnly = false,
                severity = RiskSeverity.MEDIUM,
                headline = "No active Wi-Fi DNS servers",
                detail = "Join a Wi-Fi network to inspect gateway DNS and captive portal status.",
            )
        }

        if (isCaptivePortal) {
            return DnsAssessment(
                servers = dnsServers,
                isGatewayOnly = dnsServers.isNotEmpty() && dnsServers.all { it == gatewayIp },
                severity = RiskSeverity.HIGH,
                headline = "Captive portal login interception active",
                detail = "This network redirects web traffic to a login page. Complete portal sign-in first, then enable encrypted DNS or a VPN before signing into sensitive accounts.",
            )
        }

        if (dnsServers.isEmpty()) {
            return DnsAssessment(
                servers = emptyList(),
                isGatewayOnly = false,
                severity = RiskSeverity.MEDIUM,
                headline = "DNS servers unavailable",
                detail = "Android did not report IPv4/IPv6 DNS resolvers for this interface.",
            )
        }

        val gatewayOnly = gatewayIp != null && dnsServers.all { it == gatewayIp }
        val usesKnownResolver = dnsServers.any { it in KNOWN_HARDENED_DNS }

        return when {
            usesKnownResolver -> DnsAssessment(
                servers = dnsServers,
                isGatewayOnly = false,
                severity = RiskSeverity.CLEAR,
                headline = "Known external DNS resolver active",
                detail = "DNS queries use a recognised resolver (${dnsServers.joinToString(", ")}). Enable DNS-over-TLS in Android Settings for full query encryption.",
            )
            gatewayOnly -> DnsAssessment(
                servers = dnsServers,
                isGatewayOnly = true,
                severity = RiskSeverity.MEDIUM,
                headline = "Router gateway handles all DNS queries",
                detail = "DNS points solely to the local gateway (${gatewayIp}). On café or hotel Wi-Fi, a compromised router can hijack DNS to fake login pages. Enable DNS-over-TLS in Android Settings.",
            )
            else -> DnsAssessment(
                servers = dnsServers,
                isGatewayOnly = false,
                severity = RiskSeverity.MEDIUM,
                headline = "Custom or ISP DNS resolver active",
                detail = "Active resolvers: ${dnsServers.joinToString(", ")}. Verify these match your router or ISP to defend against DNS hijacking.",
            )
        }
    }

    val HARDENING_CHECKLIST: List<HardeningChecklistItem> = listOf(
        HardeningChecklistItem(
            id = "router_pass",
            title = "Change default router admin password",
            detail = "Replace factory stickers and default logins (admin/admin) with a unique 16+ character passphrase.",
        ),
        HardeningChecklistItem(
            id = "disable_wan_upnp",
            title = "Disable remote WAN admin & UPnP",
            detail = "Block external web administration and turn off UPnP so rogue devices cannot open firewall ports.",
        ),
        HardeningChecklistItem(
            id = "wpa3_aes",
            title = "Enforce WPA3 or WPA2-AES encryption",
            detail = "Turn off legacy WEP, TKIP, and WPS push-button pairing in your wireless router settings.",
        ),
        HardeningChecklistItem(
            id = "isolate_cameras",
            title = "Isolate smart cameras & IoT on guest Wi-Fi",
            detail = "Keep IP cameras, smart TVs, and plugs on a separate guest network away from laptops and phones.",
        ),
        HardeningChecklistItem(
            id = "dns_tls",
            title = "Enable encrypted DNS (DoT) on Android",
            detail = "Set Android DNS to 1dot1dot1dot1.cloudflare-dns.com or dns.quad9.net to stop café Wi-Fi DNS spoofing.",
        ),
        HardeningChecklistItem(
            id = "firmware",
            title = "Update router & camera firmware",
            detail = "Apply vendor patches on gateways, mesh nodes, and IP cameras to close known takeover bugs.",
        ),
    )
}
