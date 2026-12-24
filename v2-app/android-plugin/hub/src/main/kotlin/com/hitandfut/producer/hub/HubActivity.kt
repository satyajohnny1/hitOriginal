package com.hitandfut.producer.hub

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.hitandfut.producer.bridge.GameCoreBridgeHost

/** Native Data Hub (N01–N19). Launched from Unity (UnityBridge.openNative) or standalone by the demo app. */
class HubActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!GameCoreBridgeHost.isInstalled()) { Toast.makeText(this, "Game core is not initialised", Toast.LENGTH_LONG).show(); finish(); return }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply { hide(WindowInsetsCompat.Type.systemBars()); systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE }
        val settings = SettingsStore(this)
        val ctl = HubController(settings, filesDir, onExit = { finish() }, onOpenRoom = { room, film ->
            // standalone demo (no Unity to return to): explain instead of closing the Hub
            if (intent.getBooleanExtra("standalone", false)) Toast.makeText(this, "3D room \"$room\": Unity-only, not in this demo.", Toast.LENGTH_LONG).show()
            else { GameCoreBridgeHost.setPendingRoom(room, film); finish() } })
        ctl.awaySince = intent.getIntExtra("awaySince", -1).takeIf { it >= 0 }
        setContent { HubApp(ctl, startConsent = !settings.bool("consentDone", false)) { settings.put("consentDone", true) } }
    }
}
