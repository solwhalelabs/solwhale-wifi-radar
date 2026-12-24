package com.solwhalelabs.wifiradar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solwhalelabs.wifiradar.data.DiscoveredDevice
import com.solwhalelabs.wifiradar.data.LanScanProgress
import com.solwhalelabs.wifiradar.data.LanScannerEngine
import com.solwhalelabs.wifiradar.data.LanValidator
import com.solwhalelabs.wifiradar.data.NetworkSnapshot
import com.solwhalelabs.wifiradar.data.PortCheckResult
import com.solwhalelabs.wifiradar.data.PortRiskCatalog
import com.solwhalelabs.wifiradar.data.RadarTab
import com.solwhalelabs.wifiradar.data.RiskSeverity
import com.solwhalelabs.wifiradar.data.WifiDefenceEvaluator
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun WifiRadarApp(
    scannerEngine: LanScannerEngine,
    onOpenUrl: (String) -> Unit,
    onOpenEmail: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(RadarTab.RADAR) }
    var networkSnapshot by remember { mutableStateOf(scannerEngine.inspectCurrentNetwork()) }
    var scanProgress by remember { mutableStateOf(LanScanProgress()) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    var portTargetIp by remember { mutableStateOf(networkSnapshot.gatewayIp ?: "") }
    var portError by remember { mutableStateOf<String?>(null) }
    var isScanningPorts by remember { mutableStateOf(false) }
    var portResult by remember { mutableStateOf<PortCheckResult?>(null) }

    var completedHardeningIds by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(Unit) {
        networkSnapshot = scannerEngine.inspectCurrentNetwork()
        if (portTargetIp.isBlank() && networkSnapshot.gatewayIp != null) {
            portTargetIp = networkSnapshot.gatewayIp.orEmpty()
        }
    }

    fun refreshNetwork() {
        val fresh = scannerEngine.inspectCurrentNetwork()
        networkSnapshot = fresh
        if (portTargetIp.isBlank() && fresh.gatewayIp != null) {
            portTargetIp = fresh.gatewayIp
        }
    }

    fun startLanScan() {
        val fresh = scannerEngine.inspectCurrentNetwork()
        networkSnapshot = fresh
        if (!fresh.isWifiConnected || fresh.localIp == null || !LanValidator.isRfc1918LanIp(fresh.localIp)) {
            scanProgress = LanScanProgress(
                isScanning = false,
                scannedHosts = 0,
                totalHosts = 254,
                devices = emptyList(),
                statusText = "Connect to a local Wi-Fi network (192.168.x.x, 10.x.x.x, or 172.16-31.x.x) to scan.",
            )
            return
        }

        scanJob?.cancel()
        scanProgress = LanScanProgress(
            isScanning = true,
            scannedHosts = 0,
            totalHosts = 254,
            devices = emptyList(),
            statusText = "Scanning ${fresh.subnetCidr ?: fresh.localIp} on-device...",
        )

        scanJob = scope.launch {
            try {
                val finalDevices = scannerEngine.scanLocalSubnet(fresh) { scanned, total, partial ->
                    scanProgress = scanProgress.copy(
                        isScanning = true,
                        scannedHosts = scanned,
                        totalHosts = total,
                        devices = partial,
                        statusText = "Scanned $scanned / $total hosts — ${partial.size} detected",
                    )
                }
                scanProgress = scanProgress.copy(
                    isScanning = false,
                    scannedHosts = 254,
                    totalHosts = 254,
                    devices = finalDevices,
                    statusText = "Scan complete — ${finalDevices.size} device(s) detected on ${fresh.subnetCidr}.",
                )
            } catch (_: Exception) {
                scanProgress = scanProgress.copy(
                    isScanning = false,
                    statusText = "Scan stopped.",
                )
            }
        }
    }

    fun stopLanScan() {
        scanJob?.cancel()
        scanJob = null
        scanProgress = scanProgress.copy(
            isScanning = false,
            statusText = "Scan stopped — ${scanProgress.devices.size} device(s) detected.",
        )
    }

    fun runPortCheck(ipInput: String) {
        val cleaned = ipInput.trim()
        if (!LanValidator.isRfc1918LanIp(cleaned)) {
            portError = "Enter a local LAN IPv4 address (192.168.x.x, 10.x.x.x, or 172.16-31.x.x)."
            return
        }
        portError = null
        isScanningPorts = true
        portResult = null
        scope.launch {
            try {
                portResult = scannerEngine.scanHostPorts(cleaned)
            } catch (e: Exception) {
                portError = e.message ?: "Unable to check ports on $cleaned."
            } finally {
                isScanningPorts = false
            }
        }
    }

    Scaffold(
        containerColor = RadarColors.Canvas,
        topBar = {
            TopHeaderBar(
                subnetCidr = networkSnapshot.subnetCidr,
                onRefresh = ::refreshNetwork,
            )
        },
        bottomBar = {
            BottomTabBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RadarColors.Canvas)
                .padding(innerPadding),
        ) {
            when (activeTab) {
                RadarTab.RADAR -> RadarTabContent(
                    snapshot = networkSnapshot,
                    progress = scanProgress,
                    onStartScan = ::startLanScan,
                    onStopScan = ::stopLanScan,
                    onInspectDevicePorts = { ip ->
                        portTargetIp = ip
                        portError = null
                        portResult = null
                        activeTab = RadarTab.PORTS
                    },
                )
                RadarTab.PORTS -> PortsTabContent(
                    snapshot = networkSnapshot,
                    discoveredDevices = scanProgress.devices,
                    targetIp = portTargetIp,
                    onTargetIpChange = {
                        portTargetIp = it
                        portError = null
                    },
                    errorMessage = portError,
                    isScanning = isScanningPorts,
                    result = portResult,
                    onRunPortCheck = { runPortCheck(portTargetIp) },
                )
                RadarTab.WIFI -> WifiTabContent(
                    snapshot = networkSnapshot,
                    completedIds = completedHardeningIds,
                    onToggleItem = { id ->
                        completedHardeningIds = if (id in completedHardeningIds) {
                            completedHardeningIds - id
                        } else {
                            completedHardeningIds + id
                        }
                    },
                    onRefresh = ::refreshNetwork,
                    onOpenPrivacy = { onOpenUrl("https://solwhalelabs.com/privacy/") },
                    onOpenSupport = { onOpenEmail("hello@solwhalelabs.com") },
                )
            }
        }
    }
}

@Composable
private fun TopHeaderBar(
    subnetCidr: String?,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RadarColors.Canvas)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SolWhale Wi-Fi Radar",
                    color = RadarColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                )
                Text(
                    text = subnetCidr?.let { "Local LAN • $it" } ?: "100% On-Device LAN Radar",
                    color = RadarColors.TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Surface(
                color = RadarColors.SurfaceCard,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, RadarColors.HairlineStrong),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onRefresh),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Refresh",
                        color = RadarColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        HorizontalDivider(color = RadarColors.Hairline, thickness = 1.dp)
    }
}

@Composable
private fun BottomTabBar(
    activeTab: RadarTab,
    onSelectTab: (RadarTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RadarColors.SurfaceLow)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        HorizontalDivider(color = RadarColors.Hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RadarTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) RadarColors.ButtonPrimaryBg else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) RadarColors.ButtonPrimaryBg else RadarColors.Hairline,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectTab(tab) },
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) RadarColors.ButtonPrimaryFg else RadarColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun RadarTabContent(
    snapshot: NetworkSnapshot,
    progress: LanScanProgress,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onInspectDevicePorts: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonochromeCard {
                Text(
                    text = "ACTIVE WI-FI NETWORK",
                    color = RadarColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(10.dp))
                KeyValueRow("Status", if (snapshot.isWifiConnected) "Connected (Wi-Fi)" else "Wi-Fi Disconnected")
                KeyValueRow("Local IP", snapshot.localIp ?: "Unavailable")
                KeyValueRow("Subnet", snapshot.subnetCidr ?: "Unavailable")
                KeyValueRow("Gateway", snapshot.gatewayIp ?: "Unavailable")
                KeyValueRow(
                    "DNS",
                    if (snapshot.dnsServers.isEmpty()) "Unavailable" else snapshot.dnsServers.joinToString(", "),
                )
                snapshot.linkSpeedMbps?.let { speed ->
                    KeyValueRow("Link Speed", "$speed Mbps")
                }
            }
        }

        item {
            Button(
                onClick = { if (progress.isScanning) onStopScan() else onStartScan() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RadarColors.ButtonPrimaryBg,
                    contentColor = RadarColors.ButtonPrimaryFg,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    text = if (progress.isScanning) "Stop Local Scan" else "Scan Local Network",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        item {
            MonochromeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = progress.statusText,
                        color = RadarColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${progress.devices.size} hosts",
                        color = RadarColors.TextPrimary,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (progress.isScanning || progress.scannedHosts > 0) {
                    Spacer(Modifier.height(10.dp))
                    val ratio = (progress.scannedHosts.toFloat() / progress.totalHosts.coerceAtLeast(1).toFloat())
                        .coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = RadarColors.TextPrimary,
                        trackColor = RadarColors.HairlineStrong,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }

        if (progress.devices.isEmpty() && !progress.isScanning) {
            item {
                MonochromeCard {
                    Text(
                        text = "Rogue Device Detection",
                        color = RadarColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap Scan Local Network to sweep the /24 subnet on-device using TCP probes, SSDP discovery, reverse hostnames, and an offline MAC vendor table. Zero packets leave your local LAN.",
                        color = RadarColors.TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
            }
        }

        items(progress.devices, key = { it.ip }) { device ->
            DeviceRowCard(
                device = device,
                onInspectPorts = { onInspectDevicePorts(device.ip) },
            )
        }

        item { FooterStamp() }
    }
}

@Composable
private fun DeviceRowCard(
    device: DiscoveredDevice,
    onInspectPorts: () -> Unit,
) {
    MonochromeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.ip,
                    color = RadarColors.TextPrimary,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                )
                val subtitle = listOfNotNull(
                    device.vendor,
                    device.hostname,
                    if (device.isGateway) "Gateway" else null,
                    if (device.isSelf) "This Phone" else null,
                ).distinct().joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        color = RadarColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            CategoryPill(device.category.label)
        }

        device.macAddress?.let { mac ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = "MAC $mac",
                color = RadarColors.TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        device.ssdpBanner?.let { banner ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = "SSDP: $banner",
                color = RadarColors.TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (device.openQuickPorts.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                device.openQuickPorts.forEach { port ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(RadarColors.SurfaceElevated)
                            .border(1.dp, RadarColors.HairlineStrong, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "TCP $port",
                            color = RadarColors.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onInspectPorts,
            border = BorderStroke(1.dp, RadarColors.HairlineStrong),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RadarColors.TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(
                text = "Check Open Ports & Camera Risks",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun PortsTabContent(
    snapshot: NetworkSnapshot,
    discoveredDevices: List<DiscoveredDevice>,
    targetIp: String,
    onTargetIpChange: (String) -> Unit,
    errorMessage: String?,
    isScanning: Boolean,
    result: PortCheckResult?,
    onRunPortCheck: () -> Unit,
) {
    val quickTargets = remember(snapshot.gatewayIp, discoveredDevices) {
        val list = LinkedHashMap<String, String>()
        snapshot.gatewayIp?.let { list[it] = "Gateway ($it)" }
        discoveredDevices.forEach { d ->
            if (!list.containsKey(d.ip)) {
                val label = d.vendor ?: d.category.label
                list[d.ip] = "$label (${d.ip})"
            }
        }
        list.entries.toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonochromeCard {
                Text(
                    text = "OPT-IN LAN PORT CHECK",
                    color = RadarColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Inspect a local router, IP camera, or LAN host for exposed Telnet (23), RTSP streams (554/8554), SMB (445), RDP (3389), FTP (21), UPnP (1900), SSH (22), and HTTP admin panels (80/8080).",
                    color = RadarColors.TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = targetIp,
                    onValueChange = onTargetIpChange,
                    label = { Text("Local LAN IPv4 (e.g. 192.168.1.1)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RadarColors.TextPrimary,
                        unfocusedBorderColor = RadarColors.HairlineStrong,
                        focusedTextColor = RadarColors.TextPrimary,
                        unfocusedTextColor = RadarColors.TextPrimary,
                        focusedLabelColor = RadarColors.TextSecondary,
                        unfocusedLabelColor = RadarColors.TextMuted,
                        cursorColor = RadarColors.TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (quickTargets.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickTargets.take(10).forEach { (ip, label) ->
                            val selected = ip == targetIp.trim()
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) RadarColors.ButtonPrimaryBg else RadarColors.SurfaceElevated)
                                    .border(1.dp, RadarColors.HairlineStrong, RoundedCornerShape(999.dp))
                                    .clickable { onTargetIpChange(ip) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) RadarColors.ButtonPrimaryFg else RadarColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }

                errorMessage?.let { err ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = err,
                        color = RadarColors.BadgeCriticalFg,
                        fontSize = 12.sp,
                    )
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onRunPortCheck,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadarColors.ButtonPrimaryBg,
                        contentColor = RadarColors.ButtonPrimaryFg,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Text(
                        text = if (isScanning) "Checking 10 Risky Ports..." else "Run Port Check",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (isScanning) {
            item {
                LinearProgressIndicator(
                    color = RadarColors.TextPrimary,
                    trackColor = RadarColors.HairlineStrong,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        }

        result?.let { res ->
            item {
                MonochromeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = res.targetIp,
                                color = RadarColors.TextPrimary,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Checked ${res.checkedPorts.size} ports in ${res.durationMs} ms",
                                color = RadarColors.TextMuted,
                                fontSize = 12.sp,
                            )
                        }
                        SeverityBadge(
                            res.openRisks.firstOrNull()?.severity ?: RiskSeverity.CLEAR,
                        )
                    }
                    if (res.openRisks.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "None of the 10 checked camera, router, or file-sharing ports responded on ${res.targetIp}.",
                            color = RadarColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }

            items(res.openRisks, key = { it.port }) { risk ->
                MonochromeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = risk.warningTitle,
                            color = RadarColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        SeverityBadge(risk.severity)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = risk.plainWarning,
                        color = RadarColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(RadarColors.SurfaceElevated)
                            .border(1.dp, RadarColors.HairlineStrong, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "Fix: ${risk.fixStep}",
                            color = RadarColors.TextPrimary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }

        if (result == null && !isScanning) {
            item {
                MonochromeCard {
                    Text(
                        text = "Checked Ports",
                        color = RadarColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = PortRiskCatalog.RISKY_PORTS.joinToString(" • ") { "${it.port} ${it.serviceName}" },
                        color = RadarColors.TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }

        item { FooterStamp() }
    }
}

@Composable
private fun WifiTabContent(
    snapshot: NetworkSnapshot,
    completedIds: Set<String>,
    onToggleItem: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSupport: () -> Unit,
) {
    val wifiEval = remember(snapshot) {
        WifiDefenceEvaluator.evaluateSecurity(snapshot.securityTypeCode, snapshot.isWifiConnected)
    }
    val dnsEval = remember(snapshot) {
        WifiDefenceEvaluator.evaluateDnsAndPortal(
            dnsServers = snapshot.dnsServers,
            gatewayIp = snapshot.gatewayIp,
            isCaptivePortal = snapshot.isCaptivePortal,
            isWifiConnected = snapshot.isWifiConnected,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonochromeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "WI-FI LINK ENCRYPTION",
                        color = RadarColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    SeverityBadge(wifiEval.severity)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = wifiEval.securityLabel,
                    color = RadarColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = wifiEval.headline,
                    color = RadarColors.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = wifiEval.detail,
                    color = RadarColors.TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }

        item {
            MonochromeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "DNS & CAPTIVE PORTAL DEFENCE",
                        color = RadarColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    SeverityBadge(dnsEval.severity)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = dnsEval.headline,
                    color = RadarColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = dnsEval.detail,
                    color = RadarColors.TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(10.dp))
                KeyValueRow("Captive Portal", if (snapshot.isCaptivePortal) "Detected" else "None detected")
                KeyValueRow(
                    "Active DNS",
                    if (dnsEval.servers.isEmpty()) "Unavailable" else dnsEval.servers.joinToString(", "),
                )
            }
        }

        item {
            Button(
                onClick = onRefresh,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RadarColors.ButtonPrimaryBg,
                    contentColor = RadarColors.ButtonPrimaryFg,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
            ) {
                Text(
                    text = "Re-check Wi-Fi Link & DNS",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        item {
            Text(
                text = "ROUTER & WI-FI HARDENING CHECKLIST",
                color = RadarColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(WifiDefenceEvaluator.HARDENING_CHECKLIST, key = { it.id }) { item ->
            val checked = item.id in completedIds
            Surface(
                color = RadarColors.SurfaceCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (checked) RadarColors.TextPrimary else RadarColors.Hairline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleItem(item.id) },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .width(22.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (checked) RadarColors.ButtonPrimaryBg else Color.Transparent)
                            .border(
                                1.5.dp,
                                if (checked) RadarColors.ButtonPrimaryBg else RadarColors.HairlineStrong,
                                RoundedCornerShape(6.dp),
                            ),
                    ) {
                        if (checked) {
                            Text(
                                text = "✓",
                                color = RadarColors.ButtonPrimaryFg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = RadarColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.detail,
                            color = RadarColors.TextMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }

        item {
            MonochromeCard {
                Text(
                    text = "ABOUT & PRIVACY",
                    color = RadarColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "SolWhale Wi-Fi Radar runs 100% on-device. Local LAN scans never send device lists, IP addresses, or network details to external servers.",
                    color = RadarColors.TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenPrivacy,
                        border = BorderStroke(1.dp, RadarColors.HairlineStrong),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RadarColors.TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Privacy Policy", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenSupport,
                        border = BorderStroke(1.dp, RadarColors.HairlineStrong),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RadarColors.TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Support", fontSize = 13.sp)
                    }
                }
            }
        }

        item { FooterStamp() }
    }
}

@Composable
private fun MonochromeCard(content: @Composable () -> Unit) {
    Surface(
        color = RadarColors.SurfaceCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RadarColors.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = RadarColors.TextMuted,
            fontSize = 13.sp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            color = RadarColors.TextPrimary,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(RadarColors.SurfaceElevated)
            .border(1.dp, RadarColors.HairlineStrong, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = RadarColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SeverityBadge(severity: RiskSeverity) {
    val (bg, fg) = when (severity) {
        RiskSeverity.CRITICAL -> RadarColors.BadgeCriticalBg to RadarColors.BadgeCriticalFg
        RiskSeverity.HIGH -> RadarColors.BadgeHighBg to RadarColors.BadgeHighFg
        RiskSeverity.MEDIUM -> RadarColors.BadgeMediumBg to RadarColors.BadgeMediumFg
        RiskSeverity.CLEAR -> RadarColors.BadgeClearBg to RadarColors.BadgeClearFg
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = severity.label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun FooterStamp() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "© 2026 SolWhale Labs.",
            color = RadarColors.TextMuted,
            fontSize = 12.sp,
        )
    }
}
