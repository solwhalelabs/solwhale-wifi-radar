# SolWhale Wi-Fi Radar

**SolWhale Wi-Fi Radar** (`com.solwhalelabs.wifiradar`) is an on-device Android Wi-Fi & local LAN scanner built in Kotlin and Jetpack Compose.

## Features
- **Radar (Live Network & Subnet Scanner):** Reads the active Wi-Fi IPv4 address, `/24` subnet CIDR, gateway, DNS servers, and link speed. Sweeps the local `/24` LAN asynchronously using fast TCP connect probes, SSDP `M-SEARCH` discovery, reverse hostnames, and a bundled offline MAC OUI vendor lookup table.
- **Ports (Opt-in Camera & Router Risk Check):** Strictly validates local RFC1918 IPv4 targets (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`) and checks common risky ports (`21`, `22`, `23`, `80`, `445`, `554`, `1900`, `3389`, `8080`, `8554`) with plain-English anti-hacking warnings and fix steps.
- **Wi-Fi (Hotspot & Wi-Fi Defence Check):** Inspects active Wi-Fi encryption (`OPEN`, `WEP`, `WPA2`, `WPA3`, `OWE`), captive portal interception, and gateway DNS configuration, paired with an interactive router hardening checklist.

## Minimal Permissions
- `android.permission.ACCESS_NETWORK_STATE`
- `android.permission.ACCESS_WIFI_STATE`
- `android.permission.INTERNET` (local LAN sockets only; zero telemetry)

## Build
```bash
./gradlew clean testReleaseUnitTest bundleRelease assembleRelease
```

Release signing reads `PLAY_KEYSTORE_FILE`, `PLAY_KEYSTORE_PASSWORD`, `PLAY_KEY_ALIAS`, and `PLAY_KEY_PASSWORD` from environment variables.

Privacy Policy: https://solwhalelabs.com/privacy/  
Support: hello@solwhalelabs.com

© 2026 SolWhale Labs.
