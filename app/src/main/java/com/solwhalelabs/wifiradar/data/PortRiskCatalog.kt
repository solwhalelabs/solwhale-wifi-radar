package com.solwhalelabs.wifiradar.data

object PortRiskCatalog {

    val QUICK_DISCOVERY_PORTS: List<Int> = listOf(80, 443, 22, 554, 8080, 53, 445, 62078)

    val RISKY_PORTS: List<PortRiskSpec> = listOf(
        PortRiskSpec(
            port = 23,
            serviceName = "Telnet",
            severity = RiskSeverity.CRITICAL,
            warningTitle = "Telnet open on port 23",
            plainWarning = "Unencrypted remote command access is open. Attackers hijack routers and IoT devices using default Telnet logins.",
            fixStep = "Disable Telnet in the device or router admin settings immediately and rotate the admin password.",
        ),
        PortRiskSpec(
            port = 554,
            serviceName = "RTSP Camera Stream",
            severity = RiskSeverity.CRITICAL,
            warningTitle = "Exposed camera stream on port 554",
            plainWarning = "RTSP video streaming is reachable on the local network. Unauthenticated or default-password cameras can be viewed silently.",
            fixStep = "Set a unique camera password, disable RTSP if unused, and isolate cameras on a separate guest VLAN.",
        ),
        PortRiskSpec(
            port = 8554,
            serviceName = "RTSP Alt Stream",
            severity = RiskSeverity.CRITICAL,
            warningTitle = "Exposed camera stream on port 8554",
            plainWarning = "An alternate RTSP video stream port is open. Rogue devices on the same Wi-Fi can attempt to view live feeds.",
            fixStep = "Disable alternate RTSP streaming in camera settings or require strong authentication.",
        ),
        PortRiskSpec(
            port = 445,
            serviceName = "SMB File Sharing",
            severity = RiskSeverity.HIGH,
            warningTitle = "SMB file sharing open on port 445",
            plainWarning = "Local Windows or NAS file sharing is exposed. Ransomware and lateral-movement tools target open SMB shares.",
            fixStep = "Turn off guest SMB shares, disable SMBv1, and restrict folder access to authorised accounts only.",
        ),
        PortRiskSpec(
            port = 3389,
            serviceName = "RDP Remote Desktop",
            severity = RiskSeverity.HIGH,
            warningTitle = "Remote Desktop open on port 3389",
            plainWarning = "Windows Remote Desktop is listening on the LAN. Compromised Wi-Fi devices can brute-force desktop logins.",
            fixStep = "Disable Remote Desktop if unused, or enable Network Level Authentication with a strong unique password.",
        ),
        PortRiskSpec(
            port = 21,
            serviceName = "FTP",
            severity = RiskSeverity.HIGH,
            warningTitle = "Unencrypted FTP open on port 21",
            plainWarning = "FTP sends usernames, passwords, and files in plaintext over Wi-Fi.",
            fixStep = "Disable FTP on the router, printer, or NAS and switch to SFTP if file transfer is required.",
        ),
        PortRiskSpec(
            port = 1900,
            serviceName = "UPnP",
            severity = RiskSeverity.HIGH,
            warningTitle = "UPnP service open on port 1900",
            plainWarning = "UPnP lets devices on Wi-Fi automatically punch holes in your router firewall without asking.",
            fixStep = "Turn off UPnP in your router admin panel unless a specific console or app requires it.",
        ),
        PortRiskSpec(
            port = 80,
            serviceName = "HTTP Web Admin",
            severity = RiskSeverity.MEDIUM,
            warningTitle = "Unencrypted HTTP admin on port 80",
            plainWarning = "A web control panel is reachable over plain HTTP. Passwords entered over unencrypted Wi-Fi can be intercepted.",
            fixStep = "Switch the router or device admin panel to HTTPS-only and turn off remote WAN administration.",
        ),
        PortRiskSpec(
            port = 8080,
            serviceName = "HTTP Alt Admin",
            severity = RiskSeverity.MEDIUM,
            warningTitle = "Alternate HTTP web panel on port 8080",
            plainWarning = "An alternate web interface or camera dashboard is listening without encryption.",
            fixStep = "Confirm this service is intentional, disable remote access, and change any default credentials.",
        ),
        PortRiskSpec(
            port = 22,
            serviceName = "SSH",
            severity = RiskSeverity.MEDIUM,
            warningTitle = "SSH remote shell open on port 22",
            plainWarning = "Remote command-line access is enabled on this host. Weak passwords can allow full device takeover.",
            fixStep = "Disable SSH if not needed, or enforce SSH key authentication and disable password login.",
        ),
    )

    private val byPort: Map<Int, PortRiskSpec> = RISKY_PORTS.associateBy { it.port }

    fun classifyPort(port: Int): PortRiskSpec? = byPort[port]

    fun allCheckedPortNumbers(): List<Int> = RISKY_PORTS.map { it.port }

    fun classifyDeviceCategory(
        isGateway: Boolean,
        openPorts: List<Int>,
        ouiHint: DeviceCategory?,
        hostname: String?,
        ssdpHint: DeviceCategory?,
    ): DeviceCategory {
        if (isGateway) return DeviceCategory.ROUTER
        if (554 in openPorts || 8554 in openPorts) return DeviceCategory.IP_CAMERA
        if (ssdpHint != null) return ssdpHint
        if (ouiHint != null) return ouiHint

        val host = hostname?.lowercase().orEmpty()
        return when {
            host.contains("cam") || host.contains("nvr") || host.contains("dvr") -> DeviceCategory.IP_CAMERA
            host.contains("router") || host.contains("gateway") || host.contains("ap-") -> DeviceCategory.ROUTER
            host.contains("iphone") || host.contains("ipad") || host.contains("macbook") ||
                host.contains("android") || host.contains("pixel") || host.contains("galaxy") ||
                host.contains("laptop") || host.contains("desktop") || 62078 in openPorts -> DeviceCategory.PHONE_LAPTOP
            host.contains("tv") || host.contains("roku") || host.contains("sonos") ||
                host.contains("chromecast") || host.contains("echo") -> DeviceCategory.SMART_TV_IOT
            host.contains("nas") || host.contains("synology") || host.contains("server") ||
                (22 in openPorts && 445 in openPorts) -> DeviceCategory.SERVER_NAS
            else -> DeviceCategory.UNKNOWN
        }
    }
}
