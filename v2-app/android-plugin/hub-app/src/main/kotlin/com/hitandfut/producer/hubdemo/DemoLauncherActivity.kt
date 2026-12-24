package com.hitandfut.producer.hubdemo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import com.hitandfut.producer.bridge.GameCoreBridge
import com.hitandfut.producer.bridge.GameCoreBridgeHost
import com.hitandfut.producer.engine.GameContent
import com.hitandfut.producer.game.Snapshot
import com.hitandfut.producer.hubmodel.DemoStudio

/** Dev/demo entry: installs the game core with a realistic demo studio (no Unity needed) and opens the Data Hub. */
class DemoLauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!GameCoreBridgeHost.isInstalled()) {
            val content = GameContent.load { name -> assets.open("content/$name").bufferedReader().use { it.readText() } }
            val demo = DemoStudio.build(content); val t0 = SystemClock.elapsedRealtime()
            // game days keep advancing while the demo runs: 1 real minute = 1 game day
            GameCoreBridgeHost.install(GameCoreBridge(content, nowDay = { demo.day + ((SystemClock.elapsedRealtime() - t0) / 60_000).toInt() }, snapshot = Snapshot.export(demo.studio)))
            startActivity(Intent().setClassName(this, "com.hitandfut.producer.hub.HubActivity").putExtra("awaySince", demo.awaySinceDay).putExtra("standalone", true))
        } else startActivity(Intent().setClassName(this, "com.hitandfut.producer.hub.HubActivity").putExtra("standalone", true))
        finish()
    }
}
