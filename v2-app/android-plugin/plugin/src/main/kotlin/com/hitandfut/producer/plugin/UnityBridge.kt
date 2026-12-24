package com.hitandfut.producer.plugin

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.hitandfut.producer.bridge.GameCoreBridge
import com.hitandfut.producer.bridge.GameCoreBridgeHost
import com.hitandfut.producer.engine.GameContent
import com.hitandfut.producer.game.ClockAnchor
import com.hitandfut.producer.game.GameClock
import com.hitandfut.producer.game.TrustedClock
import java.io.File

/**
 * Entry points called from Unity (C# `AndroidJavaClass("com.hitandfut.producer.plugin.UnityBridge")`).
 * All state lives in the Kotlin core; Unity only exchanges JSON strings.
 */
object UnityBridge {
    private lateinit var appContext: Context
    private var clock: GameClock? = null
    private var trusted: TrustedClock? = null

    /** Call once at startup (idempotent). Restores the save, reconciles the world clock, installs the bridge host. */
    @JvmStatic @Synchronized fun init(context: Context): String {
        if (GameCoreBridgeHost.isInstalled()) return "already-initialised"
        appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences("hitandfut_clock", Context.MODE_PRIVATE)
        val wall = System.currentTimeMillis(); val elapsed = SystemClock.elapsedRealtime()
        val epoch = prefs.getLong("epoch", wall).also { if (!prefs.contains("epoch")) prefs.edit().putLong("epoch", wall).apply() }
        val tc = TrustedClock(ClockAnchor(prefs.getLong("wall", wall), prefs.getLong("elapsed", elapsed), prefs.getLong("trusted", epoch)))
        val gc = GameClock(epoch); clock = gc; trusted = tc
        val content = GameContent.load { name -> appContext.assets.open("content/$name").bufferedReader().use { it.readText() } }
        val saveFile = File(appContext.filesDir, "save.json")
        val snapshot = if (saveFile.exists()) saveFile.readText() else null
        val bridge = GameCoreBridge(content, nowDay = {
            val t = tc.now(System.currentTimeMillis(), SystemClock.elapsedRealtime())
            val a = tc.anchor; prefs.edit().putLong("wall", a.lastWallMs).putLong("elapsed", a.lastElapsedMs).putLong("trusted", a.lastTrustedMs).apply()
            gc.dayAt(t)
        }, persist = { json -> atomicWrite(saveFile, json) }, snapshot = snapshot)
        GameCoreBridgeHost.install(bridge)
        return "ok"
    }

    /** One JSON request in, one JSON response out. */
    @JvmStatic fun send(json: String): String = GameCoreBridgeHost.send(json)

    /** Opens a native screen on top of Unity (Unity is paused by the OS lifecycle). `screenId` e.g. DATA_HUB. */
    @JvmStatic fun openNative(activity: Activity, screenId: String, argsJson: String) {
        val hub = Intent().setClassName(activity, "com.hitandfut.producer.hub.HubActivity").putExtra("screenId", screenId).putExtra("args", argsJson)
        val intent = if (hub.resolveActivity(activity.packageManager) != null) hub else Intent(activity, DataHubActivity::class.java).putExtra("screenId", screenId).putExtra("args", argsJson)   // placeholder when the hub AAR is absent
        activity.startActivity(intent)
    }

    /** `{"roomId":"EDITING","filmId":"m1"}` if the Data Hub asked Unity to walk to a room, else `{}`. Call after Unity resumes. */
    @JvmStatic fun consumePendingRoom(): String = GameCoreBridgeHost.consumePendingRoom()

    private fun atomicWrite(target: File, text: String) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        if (target.exists()) target.copyTo(File(target.parentFile, "save.prev.json"), overwrite = true)   // keep the previous save as a fallback
        tmp.writeText(text); tmp.renameTo(target)
    }
}
