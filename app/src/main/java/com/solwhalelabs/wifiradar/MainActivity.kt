package com.solwhalelabs.wifiradar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import com.solwhalelabs.wifiradar.data.LanScannerEngine
import com.solwhalelabs.wifiradar.ui.RadarTheme
import com.solwhalelabs.wifiradar.ui.WifiRadarApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        val scannerEngine = LanScannerEngine(applicationContext)
        setContent {
            RadarTheme {
                WifiRadarApp(
                    scannerEngine = scannerEngine,
                    onOpenUrl = ::openInCustomTab,
                    onOpenEmail = ::openSupportEmail,
                )
            }
        }
    }

    private fun openInCustomTab(url: String) {
        val uri = Uri.parse(url)
        try {
            val colorParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(android.graphics.Color.BLACK)
                .setNavigationBarColor(android.graphics.Color.BLACK)
                .build()
            val tabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setShowTitle(true)
                .build()
            tabsIntent.launchUrl(this, uri)
        } catch (_: Exception) {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        }
    }

    private fun openSupportEmail(email: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
            startActivity(intent)
        }
    }
}
