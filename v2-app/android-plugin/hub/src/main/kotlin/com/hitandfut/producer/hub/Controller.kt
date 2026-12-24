package com.hitandfut.producer.hub

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hitandfut.producer.bridge.GameCoreBridgeHost
import com.hitandfut.producer.engine.Json
import com.hitandfut.producer.engine.obj
import com.hitandfut.producer.hubmodel.HubModels

enum class Dest(val rail: Int, val title: String) {
    HOME(0, "Data Hub"), LIBRARY(1, "Film Library"), REPORT(1, "Film Report"), ANALYTICS(1, "Run Analytics"), POSTERS(1, "Poster Gallery"),
    TALENT(2, "Talent Catalogue"), TALENT_PROFILE(2, "Talent Profile"), STATS(3, "Studio Stats"), LEADERBOARDS(3, "Leaderboards & Achievements"), FINANCE(4, "Finance · Ledger & P/L"),
    MORE(5, "More"), NEWS(5, "News Feed"), THEATRES(5, "Theatre Explorer"), REWARDS(5, "Rewards"), PROFILE(5, "Producer Profile"), SETTINGS(5, "Settings"),
    SYNC(5, "Sync & Backup"), NOTIFICATIONS(5, "Notifications & Widget"), ABOUT(5, "About, Credits & Privacy")
}

class Nav { var dest by mutableStateOf(Dest.HOME); var film by mutableStateOf<String?>(null); var crew by mutableStateOf<String?>(null)
    fun go(d: Dest, film: String? = this.film, crew: String? = this.crew) { dest = d; this.film = film; this.crew = crew } }

/** Simple preference store for the settings the player can change (N16). Game rules never read these; Unity gets them via SETTINGS_CHANGED (Phase 6+). */
class SettingsStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("hitandfut_settings", Context.MODE_PRIVATE)
    fun int(k: String, d: Int) = p.getInt(k, d); fun bool(k: String, d: Boolean) = p.getBoolean(k, d)
    fun put(k: String, v: Int) = p.edit().putInt(k, v).apply(); fun put(k: String, v: Boolean) = p.edit().putBoolean(k, v).apply()
}

/** Glue between the screens and the in-process game core. Reads go straight to HubModels; every change goes through the bridge (idempotent, persisted). */
class HubController(val settings: SettingsStore, val filesDir: java.io.File, val onExit: () -> Unit, val onOpenRoom: (room: String, filmId: String?) -> Unit) {
    var version by mutableIntStateOf(0); private set
    var message by mutableStateOf<String?>(null)
    var awaySince: Int? = null
    private var n = 0
    fun refresh() { version++ }
    fun <T> read(block: (HubModels, Int) -> T): T = GameCoreBridgeHost.read { s, d -> block(HubModels(s), d) } ?: error("game core not initialised")
    /** @return the parsed response; sets [message] on errors */
    fun send(type: String, fields: String = ""): Map<String, Any?> {
        val json = """{"protocolVersion":2,"type":"$type","requestId":"hub-${System.nanoTime()}-${n++}"${if (fields.isEmpty()) "" else ",$fields"}}"""
        val r = Json.parse(GameCoreBridgeHost.send(json)).obj()
        if (r["ok"] != true) message = "${r["code"]}: ${r["message"]}"
        refresh(); return r
    }
}
