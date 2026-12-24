package com.solwhalelabs.wifiradar

import com.solwhalelabs.wifiradar.data.DeviceCategory
import com.solwhalelabs.wifiradar.data.LanValidator
import com.solwhalelabs.wifiradar.data.OuiVendorDb
import com.solwhalelabs.wifiradar.data.PortRiskCatalog
import com.solwhalelabs.wifiradar.data.RiskSeverity
import com.solwhalelabs.wifiradar.data.SsdpParser
import com.solwhalelabs.wifiradar.data.WifiDefenceEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiRadarUnitTest {

    @Test
    fun rfc1918LanValidator_acceptsValidLocalIps() {
        assertTrue(LanValidator.isRfc1918LanIp("192.168.1.1"))
        assertTrue(LanValidator.isRfc1918LanIp("192.168.0.254"))
        assertTrue(LanValidator.isRfc1918LanIp("10.0.0.1"))
        assertTrue(LanValidator.isRfc1918LanIp("10.255.255.254"))
        assertTrue(LanValidator.isRfc1918LanIp("172.16.0.1"))
        assertTrue(LanValidator.isRfc1918LanIp("172.31.255.254"))
    }

    @Test
    fun rfc1918LanValidator_rejectsNonLanAndMalformedInputs() {
        val rejected = listOf(
            "8.8.8.8",
            "1.1.1.1",
            "127.0.0.1",
            "169.254.1.1",
            "172.15.255.1",
            "172.32.0.1",
            "192.167.1.1",
            "192.168.1.0",
            "192.168.1.255",
            "224.0.0.1",
            "255.255.255.255",
            "0.0.0.0",
            "192.168.01.1",
            "example.com",
            "fe80::1",
            "",
            "192.168.1.256",
        )
        for (input in rejected) {
            assertFalse("Expected rejection for $input", LanValidator.isRfc1918LanIp(input))
        }
    }

    @Test
    fun slash24SubnetGeneration_returns254Hosts() {
        assertEquals("192.168.1.0/24", LanValidator.subnetCidr24("192.168.1.42"))
        val hosts = LanValidator.generateSlash24Hosts("192.168.1.42")
        assertEquals(254, hosts.size)
        assertEquals("192.168.1.1", hosts.first())
        assertEquals("192.168.1.254", hosts.last())
        assertTrue(LanValidator.generateSlash24Hosts("8.8.8.8").isEmpty())
    }

    @Test
    fun ouiVendorLookup_resolvesConsumerRoutersCamerasAndIoT() {
        assertTrue(OuiVendorDb.entryCount() >= 50)
        assertEquals("Hikvision", OuiVendorDb.lookup("28:57:be:11:22:33")?.vendor)
        assertEquals(DeviceCategory.IP_CAMERA, OuiVendorDb.lookup("28-57-BE-11-22-33")?.categoryHint)
        assertEquals("TP-Link", OuiVendorDb.lookup("50c7bf998877")?.vendor)
        assertEquals("Apple", OuiVendorDb.lookup("A4:83:E7:00:11:22")?.vendor)
        assertEquals("Ubiquiti", OuiVendorDb.lookup("FC:EC:DA:AA:BB:CC")?.vendor)
        assertEquals("Raspberry Pi", OuiVendorDb.lookup("B8:27:EB:12:34:56")?.vendor)
        assertNull(OuiVendorDb.lookup("02:00:00:00:00:00"))
        assertNull(OuiVendorDb.lookup(null))
    }

    @Test
    fun arpTableParser_extractsValidLocalEntriesOnly() {
        val sampleArp = """
            IP address       HW type     Flags       HW address            Mask     Device
            192.168.1.1      0x1         0x2         50:c7:bf:12:34:56     *        wlan0
            192.168.1.20     0x1         0x0         00:00:00:00:00:00     *        wlan0
            192.168.1.44     0x1         0x2         28:57:be:aa:bb:cc     *        wlan0
            8.8.8.8          0x1         0x2         aa:bb:cc:dd:ee:ff     *        wlan0
        """.trimIndent()
        val parsed = OuiVendorDb.parseArpTable(sampleArp)
        assertEquals(2, parsed.size)
        assertEquals("50:C7:BF:12:34:56", parsed["192.168.1.1"])
        assertEquals("28:57:BE:AA:BB:CC", parsed["192.168.1.44"])
    }

    @Test
    fun ssdpParser_extractsBannersAndCategories() {
        val tvResp = """
            HTTP/1.1 200 OK
            CACHE-CONTROL: max-age=1800
            SERVER: Roku/12.5 UPnP/1.0
            ST: roku:ecp
            USN: uuid:roku-living-room
        """.trimIndent()
        val tv = SsdpParser.parseResponse(tvResp)
        assertNotNull(tv)
        assertEquals(DeviceCategory.SMART_TV_IOT, tv?.categoryHint)
        assertEquals("Roku/12.5 UPnP/1.0", tv?.server)

        val camResp = """
            HTTP/1.1 200 OK
            SERVER: Hikvision-IPCam/2.0 UPnP/1.0
            ST: urn:schemas-upnp-org:device:Basic:1
        """.trimIndent()
        val cam = SsdpParser.parseResponse(camResp)
        assertEquals(DeviceCategory.IP_CAMERA, cam?.categoryHint)

        val routerResp = """
            HTTP/1.1 200 OK
            SERVER: OpenWrt/23.05 UPnP/1.1
            ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1
        """.trimIndent()
        assertEquals(DeviceCategory.ROUTER, SsdpParser.parseResponse(routerResp)?.categoryHint)
    }

    @Test
    fun portRiskCatalog_classifiesAllTenRequiredPorts() {
        val requiredPorts = listOf(21, 22, 23, 80, 445, 554, 1900, 3389, 8080, 8554)
        for (port in requiredPorts) {
            val spec = PortRiskCatalog.classifyPort(port)
            assertNotNull("Missing risk spec for port $port", spec)
            assertTrue(spec!!.plainWarning.isNotBlank())
            assertTrue(spec.fixStep.isNotBlank())
        }
        assertEquals(RiskSeverity.CRITICAL, PortRiskCatalog.classifyPort(23)?.severity)
        assertEquals(RiskSeverity.CRITICAL, PortRiskCatalog.classifyPort(554)?.severity)
        assertEquals(RiskSeverity.CRITICAL, PortRiskCatalog.classifyPort(8554)?.severity)
        assertEquals(RiskSeverity.HIGH, PortRiskCatalog.classifyPort(445)?.severity)
        assertEquals(RiskSeverity.HIGH, PortRiskCatalog.classifyPort(3389)?.severity)
        assertEquals(RiskSeverity.HIGH, PortRiskCatalog.classifyPort(1900)?.severity)
        assertEquals(RiskSeverity.HIGH, PortRiskCatalog.classifyPort(21)?.severity)
        assertEquals(RiskSeverity.MEDIUM, PortRiskCatalog.classifyPort(80)?.severity)
        assertEquals(RiskSeverity.MEDIUM, PortRiskCatalog.classifyPort(8080)?.severity)
        assertEquals(RiskSeverity.MEDIUM, PortRiskCatalog.classifyPort(22)?.severity)
    }

    @Test
    fun wifiDefenceEvaluator_classifiesEncryptionAndDns() {
        val openEval = WifiDefenceEvaluator.evaluateSecurity(WifiDefenceEvaluator.SEC_OPEN, true)
        assertEquals(RiskSeverity.CRITICAL, openEval.severity)

        val wepEval = WifiDefenceEvaluator.evaluateSecurity(WifiDefenceEvaluator.SEC_WEP, true)
        assertEquals(RiskSeverity.CRITICAL, wepEval.severity)

        val wpa2Eval = WifiDefenceEvaluator.evaluateSecurity(WifiDefenceEvaluator.SEC_PSK, true)
        assertEquals(RiskSeverity.CLEAR, wpa2Eval.severity)

        val wpa3Eval = WifiDefenceEvaluator.evaluateSecurity(WifiDefenceEvaluator.SEC_SAE, true)
        assertEquals(RiskSeverity.CLEAR, wpa3Eval.severity)

        val captiveDns = WifiDefenceEvaluator.evaluateDnsAndPortal(
            dnsServers = listOf("192.168.1.1"),
            gatewayIp = "192.168.1.1",
            isCaptivePortal = true,
            isWifiConnected = true,
        )
        assertEquals(RiskSeverity.HIGH, captiveDns.severity)

        val gatewayDns = WifiDefenceEvaluator.evaluateDnsAndPortal(
            dnsServers = listOf("192.168.1.1"),
            gatewayIp = "192.168.1.1",
            isCaptivePortal = false,
            isWifiConnected = true,
        )
        assertTrue(gatewayDns.isGatewayOnly)
        assertEquals(RiskSeverity.MEDIUM, gatewayDns.severity)

        val cloudflareDns = WifiDefenceEvaluator.evaluateDnsAndPortal(
            dnsServers = listOf("1.1.1.1"),
            gatewayIp = "192.168.1.1",
            isCaptivePortal = false,
            isWifiConnected = true,
        )
        assertEquals(RiskSeverity.CLEAR, cloudflareDns.severity)
    }

    @Test
    fun userFacingCopy_containsZeroBannedWordsOrPii() {
        val corpus = buildString {
            PortRiskCatalog.RISKY_PORTS.forEach {
                appendLine(it.serviceName)
                appendLine(it.warningTitle)
                appendLine(it.plainWarning)
                appendLine(it.fixStep)
            }
            listOf(
                WifiDefenceEvaluator.SEC_OPEN,
                WifiDefenceEvaluator.SEC_WEP,
                WifiDefenceEvaluator.SEC_PSK,
                WifiDefenceEvaluator.SEC_SAE,
                WifiDefenceEvaluator.SEC_OWE,
                null,
            ).forEach { code ->
                val e = WifiDefenceEvaluator.evaluateSecurity(code, true)
                appendLine(e.securityLabel)
                appendLine(e.headline)
                appendLine(e.detail)
            }
            WifiDefenceEvaluator.HARDENING_CHECKLIST.forEach {
                appendLine(it.title)
                appendLine(it.detail)
            }
        }

        val bannedRegexes = listOf(
            "\\bvip\\b",
            "\\bfree\\b",
            "\\bsafe\\b",
            "\\bsafety\\b",
            "\\baudit(s)?\\b",
            "\\bfinding(s)?\\b",
            "\\bguarantee(d)?\\b",
            "\\brisk-free\\b",
            "\\bverified\\b",
            "\\bscore\\b",
            "\\breliab[a-z]*\\b",
            "\\bpublic(ly)?\\b",
            "\\bbeta\\b",
            "\\bv2\\b",
            "ai agents",
            "\\bexclusive\\b",
            "\\binternal\\b",
            "\\bexpert\\b",
            "\\bspecialist\\b",
            "coming soon",
            "\\bsignals\\b",
            "\\bprivate\\b",
            "\\busually\\b",
            "not financial advice",
            "security headers",
            "missing headers",
            "\\bjoseph\\b",
            "\\bward\\b",
            "wardjoe010",
            "sks1578",
            "grokbot",
        ).map { Regex(it, RegexOption.IGNORE_CASE) }

        for (rx in bannedRegexes) {
            val match = rx.find(corpus)
            assertNull("Banned term matched: ${match?.value} (pattern: ${rx.pattern})", match)
        }
    }
}
