package com.hitandfut.producer.plugin

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.hitandfut.producer.bridge.GameCoreBridgeHost

/** Spike S1 placeholder: proves Unity -> native Activity -> back, and that native code sees the same game state. */
class DataHubActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val snapshot = GameCoreBridgeHost.send("""{"protocolVersion":2,"type":"GET_SNAPSHOT","requestId":"native-${System.nanoTime()}"}""")
        val screen = intent.getStringExtra("screenId") ?: "DATA_HUB"
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#10151b")); gravity = Gravity.CENTER; setPadding(48, 24, 48, 24) }
        root.addView(TextView(this).apply { text = "Native screen: $screen (placeholder)"; setTextColor(Color.WHITE); textSize = 20f })
        root.addView(TextView(this).apply { text = snapshot.take(600); setTextColor(Color.parseColor("#93a1b3")); textSize = 12f; setPadding(0, 24, 0, 24) })
        root.addView(Button(this).apply { text = "Back to Studio"; setOnClickListener { finish() } })
        setContentView(root)
    }
}
