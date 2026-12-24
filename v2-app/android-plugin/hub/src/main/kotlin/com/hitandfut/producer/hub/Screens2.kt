package com.hitandfut.producer.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hitandfut.producer.engine.EngineInfo
import com.hitandfut.producer.game.TxType
import com.hitandfut.producer.hubmodel.*
import java.io.File

private fun f1(x: Long) = x / 1e7f
private fun shortType(t: String) = when (t) { "COLLECT" -> "Theatr."; "RIGHTS_MUSIC" -> "Music"; "RIGHTS_TV" -> "TV/OTT"; "REWARD" -> "Reward"; "CAST" -> "Cast"; "SHOOT" -> "Shoot"; "POST" -> "Post"; "PROMO" -> "Promo"; "CENTRES" -> "Centres"; "UPGRADE" -> "Upgr."; else -> t.take(6) }

// ================================================================================================ N08 stats
@Composable fun StatsScreen(ctl: HubController, nav: Nav) {
    val s = remember(ctl.version) { ctl.read { m, _ -> m.stats() } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Kpi("Released", "${s.released}", modifier = Modifier.weight(1f).fillMaxHeight()); Kpi("Hit ratio", s.hitRatio?.let { "${Math.round(it * 100)}%" } ?: "–", HC.Green, Modifier.weight(1f).fillMaxHeight())
            Kpi("Lifetime profit", Fmt.money(s.lifetimeProfit), if (s.lifetimeProfit < 0) HC.Red else HC.Green, Modifier.weight(1f).fillMaxHeight()); Kpi("Best verdict", s.bestVerdict ?: "–", verdictColor(s.bestVerdict), Modifier.weight(1.2f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight(), "Verdict distribution") { BarChart(s.verdictDistribution.map { it.second.toFloat() }, s.verdictDistribution.map { it.first.split(" ").joinToString("") { w -> w.take(2) } }, s.verdictDistribution.map { verdictColor(it.first) }) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Profit per film (₹ Cr)") { if (s.profitPerFilm.isEmpty()) T("–", 10, HC.Mut) else BarChart(s.profitPerFilm.map { maxOf(0f, f1(it.second)) }, s.profitPerFilm.indices.map { "${it + 1}" }, listOf(HC.Blue)) }
        }
        Panel(Modifier.fillMaxWidth(), "By genre") { TableHeader(listOf("Genre" to 2f, "Films" to 1f, "Hits" to 1f, "Avg profit" to 1.5f)); s.genres.forEach { TableRow(listOf(it.genre, "${it.films}", "${it.hits}", Fmt.money(it.avgProfit)), listOf(2f, 1f, 1f, 1.5f)) } }
    }
}

// ================================================================================================ N13 leaderboards & achievements
@Composable fun LeaderboardsScreen(ctl: HubController, nav: Nav) {
    val (rec, ach) = remember(ctl.version) { ctl.read { m, _ -> m.records() to m.achievements() } }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.fillMaxWidth(), "Play Games leaderboards") { T("Playing as guest — sign in to compare with other producers (weekly, all-time, best film).", 10, HC.Mut); Btn("Sign in (Phase 12)", enabled = false) {} }
            Panel(Modifier.fillMaxWidth(), "Industry records (this studio)") { rec.forEach { Row { T(it.label, 10, HC.Mut, modifier = Modifier.weight(1f)); T(it.value + (it.film?.let { f -> " · $f" } ?: ""), 10, bold = true, modifier = Modifier.weight(1.4f)) } } }
        }
        Panel(Modifier.weight(1f).fillMaxHeight(), "Achievements ${ach.count { it.done }}/${ach.size}") { LazyColumn { items(ach) { a ->
            Column(Modifier.padding(vertical = 3.dp)) { Row { T((if (a.done) "🏆 " else "◻ ") + a.title, 10, if (a.done) HC.Gold else HC.Txt, a.done, Modifier.weight(1f)); T("${a.progress}/${a.target}", 9, HC.Mut) }; Meter(a.progress.toFloat() / a.target, Modifier.fillMaxWidth(), if (a.done) HC.Gold else HC.Teal) } } } }
    }
}

// ================================================================================================ N09 finance
@Composable fun FinanceScreen(ctl: HubController, nav: Nav) {
    var type by remember { mutableStateOf<TxType?>(null) }
    val f = remember(ctl.version, type) { ctl.read { m, _ -> m.finance(type?.let { setOf(it) }, 150) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1.3f).fillMaxHeight(), "Balance over game days") { LineChart(f.balanceSeries.map { it.second.toFloat() }, color = HC.Gold); T("Now ${Fmt.money(f.balanceSeries.lastOrNull()?.second ?: 0)}", 9, HC.Mut) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Income by stream (₹ Cr)") { BarChart(f.income.map { f1(it.second) }, f.income.map { shortType(it.first) }, HC.series) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Spending (₹ Cr)") { BarChart(f.spending.map { f1(it.second) }, f.spending.map { shortType(it.first) }, HC.series.reversed()) }
        }
        Panel(Modifier.fillMaxWidth(), "Ledger · ${f.totalRows} entries (balance = sum)") {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Chip("All", type == null) { type = null }; listOf(TxType.CAST, TxType.SHOOT, TxType.POST, TxType.PROMO, TxType.CENTRES, TxType.COLLECT, TxType.REWARD).forEach { t -> Chip(t.name.lowercase().replaceFirstChar(Char::uppercase), type == t) { type = t } }
                Spacer(Modifier.weight(1f)); Btn("Export CSV", false) { val file = File(ctl.filesDir, "ledger.csv"); file.writeText(ctl.read { m, _ -> m.ledgerCsv() }); ctl.message = "Saved ${file.absolutePath}" } }
            TableHeader(listOf("Day" to 0.6f, "Type" to 1.2f, "Film" to 1.6f, "Amount" to 1.2f, "Key" to 2f))
            f.rows.take(40).forEach { TableRow(listOf("${it.day}", it.type, it.movie ?: "—", Fmt.money(it.amount), it.id), listOf(0.6f, 1.2f, 1.6f, 1.2f, 2f), listOf(null, null, null, if (it.amount < 0) HC.Red else HC.Green)) }
            if (f.totalRows > 40) T("… ${f.totalRows - 40} more (use the filter or export CSV)", 9, HC.Mut)
        }
    }
}

// ================================================================================================ N10 news / N11 theatres
@Composable fun NewsScreen(ctl: HubController, nav: Nav) {
    val items = remember(ctl.version) { ctl.read { m, _ -> m.news(60) } }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) { items(items) { n ->
        Panel(Modifier.fillMaxWidth().let { if (n.filmId != null) it.clickable { nav.go(Dest.REPORT, n.filmId) } else it }) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { T(n.icon, 18); Column(Modifier.weight(1f)) { T(n.headline, 11, bold = true); T("Day ${n.day}", 9, HC.Mut) } } } } }
}

@Composable fun TheatresScreen(ctl: HubController, nav: Nav) {
    val cities = remember { ctl.read { m, _ -> m.cities() } }
    val films = remember(ctl.version) { ctl.read { m, _ -> m.library().filter { it.state == "RUNNING" || it.state == "OUT" } } }
    var city by remember { mutableStateOf(cities.first().city) }; var film by remember { mutableStateOf<String?>(null) }; var ms by remember { mutableStateOf("d25") }; var q by remember { mutableStateOf("") }
    val shown = remember(q) { cities.filter { it.city.contains(q, true) }.take(80) }
    val rows = remember(city, film, ms) { ctl.read { m, _ -> m.theatres(city, film, ms) } }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Panel(Modifier.weight(0.8f).fillMaxHeight(), "Cities (${cities.size})") { SearchBox(q, { q = it }, "Search city"); LazyColumn { items(shown) { c -> TableRow(listOf(c.city, "${c.theatres}"), listOf(2f, 0.6f), selected = c.city == city, onClick = { city = c.city }) } } }
        Column(Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScrollCompat()) { Chip("No film", film == null) { film = null }; films.forEach { Chip(it.title, film == it.id) { film = it.id } } }
            if (film != null) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf("d25", "d50", "d75", "d100", "d150", "d175", "d200", "d250", "d300").forEach { Chip(it.removePrefix("d") + " d", ms == it) { ms = it } } }
            Panel(Modifier.fillMaxWidth().weight(1f), "$city · ${rows.size} theatres" + (if (film != null) " · ${rows.count { it.inList }} in the ${ms.removePrefix("d")}-day list" else "")) {
                TableHeader(listOf("Code" to 1.3f, "Theatre" to 2f, "Seats" to 0.7f, "In list" to 0.7f))
                LazyColumn { items(rows) { r -> TableRow(listOf(r.code, r.name, "${r.capacity}", if (film == null) "" else if (r.inList) "✔" else "—"), listOf(1.3f, 2f, 0.7f, 0.7f), listOf(null, null, null, HC.Green)) } }
            }
        }
    }
}
private fun Modifier.horizontalScrollCompat() = this

// ================================================================================================ N14 rewards / N15 profile
@Composable fun RewardsScreen(ctl: HubController, nav: Nav) {
    val r = remember(ctl.version) { ctl.read { m, d -> m.rewards(d) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Panel(Modifier.fillMaxWidth(), "Daily bonus · streak ${r.streak}") {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { r.week.forEach { c -> Panel(Modifier.weight(1f)) { T("Day ${c.index}", 9, HC.Mut); T(Fmt.money(c.amount), 10, bold = true); T(when (c.state) { "claimed" -> "✔"; "today" -> "● today"; else -> "○" }, 10, if (c.state == "claimed") HC.Green else if (c.state == "today") HC.Gold else HC.Mut) } } }
            Btn(if (r.canClaimDaily) "Claim ${Fmt.money(r.dailyPreview)}" else "Come back next real day", enabled = r.canClaimDaily) { ctl.send("CLAIM_DAILY") }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight(), "Share-card bonus") { T("Share a poster card → ₹ 10 L, at most once per 3 game days (replaces the legacy unlimited earn).", 10, HC.Mut)
                Btn(if (r.shareCooldownDays == 0) "Claim ₹ 10 L" else "Available in ${r.shareCooldownDays} d", enabled = r.shareCooldownDays == 0) { ctl.send("CLAIM_SHARE") } }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Fast-forward tickets") { T("🎟 × ${r.tickets} (max 3)", 14, bold = true); T("1 free per daily bonus. A ticket skips up to 7 days of one film's run — activated in the studio (Phase 10).", 10, HC.Mut) }
        }
    }
}

@Composable fun ProfileScreen(ctl: HubController, nav: Nav) {
    val p = remember(ctl.version) { ctl.read { m, _ -> m.profile() } }
    var name by remember(p.name) { mutableStateOf(p.name) }; var banner by remember(p.banner) { mutableStateOf(p.banner) }; var body by remember(p.avatarBody) { mutableIntStateOf(p.avatarBody) }
    var outfit by remember(p.outfit) { mutableIntStateOf(p.outfit) }; var color by remember(p.bannerColor) { mutableIntStateOf(p.bannerColor) }
    val colors = listOf(HC.Gold, HC.Teal, HC.Red, HC.Violet)
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Panel(Modifier.weight(1f).fillMaxHeight(), "Avatar") { Box(Modifier.size(64.dp, 80.dp).clip(RoundedCornerShape(32.dp, 32.dp, 6.dp, 6.dp)).background(colors[color])); T("Body type", 9, HC.Mut); Seg(listOf("A", "B", "C", "D", "E", "F"), body) { body = it }
            T("Outfit", 9, HC.Mut); Seg(listOf("Classic", "Modern", "Royal"), outfit) { outfit = it }; T("Banner colour", 9, HC.Mut); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { colors.forEachIndexed { i, c -> Box(Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(c).clickable { color = i }) } } }
        Panel(Modifier.weight(1.4f).fillMaxHeight(), "Studio") { T("Producer name", 9, HC.Mut); SearchBox(name, { name = it }, "Your name"); T("Banner text", 9, HC.Mut); SearchBox(banner, { banner = it }, "Studio banner")
            T("Level ${p.level} · ${p.xp} XP · ${p.films} films finished · ${p.hits} hits · lifetime ${Fmt.money(p.lifetimeCollection)}", 10, HC.Mut)
            Btn("Save") { ctl.send("SET_PROFILE", """"name":${q(name)},"banner":${q(banner)},"avatarBody":$body,"outfit":$outfit,"bannerColor":$color"""); ctl.message = "Profile saved" } }
    }
}
private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// ================================================================================================ N16 settings
@Composable private fun SwitchRow(label: String, key: String, ctl: HubController, def: Boolean = true) {
    var v by remember { mutableStateOf(ctl.settings.bool(key, def)) }
    Row(verticalAlignment = Alignment.CenterVertically) { T(label, 10, modifier = Modifier.weight(1f)); Switch(v, { v = it; ctl.settings.put(key, it) }) }
}
@Composable private fun SegRow(label: String, key: String, options: List<String>, ctl: HubController, def: Int = 0) {
    var v by remember { mutableIntStateOf(ctl.settings.int(key, def)) }
    Row(verticalAlignment = Alignment.CenterVertically) { T(label, 10, modifier = Modifier.weight(1f)); Seg(options, v) { v = it; ctl.settings.put(key, it) } }
}

@Composable fun SettingsScreen(ctl: HubController, nav: Nav) {
    var weekly by remember { mutableStateOf(ctl.read { m, _ -> m.payoutWeekly() }) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight(), "Shooting") { SegRow("Mode", "shootMode", listOf("Classic", "Direct", "Auto"), ctl, 1); SegRow("Timing window", "timing", listOf("Easy", "Normal", "Pro"), ctl, 1); SwitchRow("Haptics", "haptics", ctl); SwitchRow("Reduce motion", "reduceMotion", ctl, false) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Time & money") { T("Clock: 1 minute = 1 game day (fixed)", 10, HC.Mut)
                Row(verticalAlignment = Alignment.CenterVertically) { T("Revenue payout", 10, modifier = Modifier.weight(1f)); Seg(listOf("Weekly", "At end"), if (weekly) 0 else 1) { weekly = it == 0; ctl.send("SET_PAYOUT", """"mode":"${if (it == 0) "WEEKLY" else "AT_END"}"""") } }
                SwitchRow("Notify: milestones", "nMilestones", ctl); SwitchRow("Notify: weekly settlements", "nSettle", ctl); SwitchRow("Notify: run end & releases", "nRelease", ctl) }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight(), "Graphics & audio") { SegRow("Quality", "quality", listOf("Low", "Medium", "High"), ctl, 1); SegRow("Frame rate", "fps", listOf("30", "60"), ctl); SegRow("Music", "volMusic", listOf("Off", "Low", "Mid", "High"), ctl, 2); SegRow("Effects", "volSfx", listOf("Off", "Low", "Mid", "High"), ctl, 2) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "General") { SwitchRow("Guided auto-walk", "guided", ctl); SwitchRow("Always skip door transitions", "skipDoors", ctl, false); SegRow("Language", "lang", listOf("English", "తెలుగు"), ctl); T("Poster language is chosen per poster.", 9, HC.Mut) }
        }
    }
}

// ================================================================================================ N17 sync & backup
@Composable fun SyncScreen(ctl: HubController, nav: Nav) {
    val s = remember(ctl.version) { ctl.read { m, _ -> m.sync() } }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Panel(Modifier.weight(1.3f).fillMaxHeight(), "Where your save lives") {
            T("● On this phone — always up to date (source of truth)", 10, HC.Green)
            T(if (s.signedIn) "● Google Play Games cloud save" else "○ Google Play Games cloud save — guest (sign in in Phase 12)", 10, if (s.signedIn) HC.Green else HC.Mut)
            T(if (s.autoBackup) "● Android Auto Backup — on (nightly, managed by Android)" else "○ Android Auto Backup — off", 10, HC.Green)
            Spacer(Modifier.height(4.dp)); T("Snapshot ${"%.1f".format(s.snapshotBytes / 1024.0)} KB of the 3 MB cloud-save limit", 10, HC.Mut); Meter(s.snapshotBytes.toFloat() / s.limitBytes, Modifier.fillMaxWidth(), HC.Teal)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Btn("Sync now", enabled = s.signedIn) {}
                Btn("Export save file", false) { val f = File(ctl.filesDir, "hitandfut-export.json"); f.writeText(ctl.read { m, _ -> m.snapshotJson() }); ctl.message = "Exported to ${f.absolutePath}" }; Btn("Import…", false, enabled = false) {} }
        }
        Panel(Modifier.weight(1f).fillMaxHeight(), "Conflicts") { T("When two devices disagree the app offers: Merge (ledger by id, films by revision), Use cloud, or Keep this device. The previous cloud slot is always kept.", 10, HC.Mut); T("Needs Play Games sign-in — Phase 12.", 9, HC.Mut) }
    }
}

// ================================================================================================ N18 notifications & widget
@Composable fun NotificationsScreen(ctl: HubController, nav: Nav) {
    val home = remember(ctl.version) { ctl.read { m, d -> m.home(d) } }
    val upcoming = home.pipeline.filter { it.stage.startsWith("Run") || it.stage.startsWith("Releases") }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Panel(Modifier.weight(1.3f).fillMaxHeight(), "What the phone will tell you") {
            listOf("💰 Weekly settlement credited" to "every 7 game days (7 real minutes) of a run", "🎬 Film released" to "on the scheduled release day", "🏆 Jubilee reached" to "25 / 50 / 100 days", "🏁 Run ended" to "when a film's run finishes", "📅 Festival window opens" to "Sankranti, Ugadi, Summer, Dasara, Diwali, Christmas").forEach { (a, b) -> Row { T(a, 10, bold = true, modifier = Modifier.weight(1f)); T(b, 9, HC.Mut, modifier = Modifier.weight(1.3f)) } }
            Spacer(Modifier.height(4.dp)); T("Scheduling uses WorkManager (Phase 12); the app recomputes everything from timestamps whenever it opens.", 9, HC.Mut)
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.fillMaxWidth(), "Home-screen widget (preview)") { val r = upcoming.firstOrNull(); T(r?.title ?: "No film running", 12, bold = true); T(r?.stage ?: "—", 10, HC.Mut); T(r?.next ?: "", 9, HC.Mut) }
            Panel(Modifier.fillMaxWidth().weight(1f), "Upcoming") { if (upcoming.isEmpty()) T("Nothing scheduled.", 10, HC.Mut) else upcoming.forEach { T("${it.title}: ${it.next}", 10) } }
        }
    }
}

// ================================================================================================ N19 about
@Composable fun AboutScreen(ctl: HubController, nav: Nav) {
    val a = remember { ctl.read { m, _ -> m.about() } }; var confirm by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Panel(Modifier.weight(1f).fillMaxHeight(), "About") { T("HitandFut v2 · Data Hub", 12, bold = true); T("Game engine ${a.engineVersion} · save schema ${a.snapshotSchema}", 10, HC.Mut); T("${a.crewCount} fictional people · ${a.theatreCount} theatres · ${a.tiers} verdict tiers", 10, HC.Mut)
            T("Characters are fictional (names derived from the industry's feel, never real likenesses). All music, VFX and art are original or licensed; see Credits once final assets ship.", 9, HC.Mut) }
        Panel(Modifier.weight(1f).fillMaxHeight(), "Privacy & data") { T("Everything is stored on this phone. Nothing leaves it unless you sign in to Google Play Games for cloud save. No analytics, no ads in this version.", 10, HC.Mut)
            if (!confirm) Btn("Delete all local data…", false) { confirm = true } else { T("This erases every film, your wallet and progress on this phone. It cannot be undone.", 10, HC.Red)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Btn("Cancel", false) { confirm = false }; Btn("Delete everything") { File(ctl.filesDir, "save.json").delete(); File(ctl.filesDir, "save.prev.json").delete(); ctl.message = "Local save deleted — restart the app."; confirm = false } } } }
    }
}

// ================================================================================================ N01 consent
@Composable fun ConsentScreen(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val cards = listOf("Welcome to Hit & Fut" to "An offline-first game. No account needed. Your save lives on this phone.",
        "Sign in with Play Games?" to "Optional: cloud save, leaderboards and achievements. Guests can play everything; progress is not restored on a new phone unless signed in.",
        "Notifications" to "Weekly settlements, releases, jubilees and run ends. You can change this later in Settings.",
        "Privacy summary" to "Data collected: none beyond Play Games sign-in (if you use it). Analytics: off. Characters are fictional. Virtual money only — no real-money gambling.")
    Column(Modifier.fillMaxSize().background(HC.Ink).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Panel(Modifier.widthIn(max = 420.dp), "Step ${step + 1} of ${cards.size}") { T(cards[step].first, 16, bold = true); T(cards[step].second, 11, HC.Mut)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (step == 1) Btn("Play as guest", false) { step++ }; if (step == 2) Btn("Not now", false) { step++ }; Btn(if (step == cards.lastIndex) "Start playing" else "Continue") { if (step == cards.lastIndex) onDone() else step++ } } }
    }
}
