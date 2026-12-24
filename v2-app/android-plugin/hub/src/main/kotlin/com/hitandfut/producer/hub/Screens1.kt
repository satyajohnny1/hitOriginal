package com.hitandfut.producer.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitandfut.producer.game.Role
import com.hitandfut.producer.hubmodel.*

@Composable fun SearchBox(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) =
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(HC.Panel2).padding(horizontal = 9.dp, vertical = 6.dp)) {
        if (value.isEmpty()) T("🔍 $hint", 10, HC.Mut)
        BasicTextField(value, onChange, textStyle = TextStyle(color = HC.Txt, fontSize = 11.sp), cursorBrush = SolidColor(HC.Gold), singleLine = true, modifier = Modifier.fillMaxWidth())
    }

fun verdictColor(v: String?): Color = when (v) { null -> HC.Mut; "DISASTER", "UTTER FLOP", "FLOP" -> HC.Red; "BELOW AVERAGE", "AVERAGE", "ABOVE AVERAGE" -> HC.Gold; else -> HC.Green }

// ================================================================================================ N02 home
@Composable fun HomeScreen(ctl: HubController, nav: Nav) {
    val h = remember(ctl.version) { ctl.read { m, d -> m.home(d, ctl.awaySince) } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Kpi("Wallet", Fmt.money(h.wallet), HC.Gold, Modifier.weight(1f).fillMaxHeight(), "Net worth ${Fmt.money(h.netWorth)}")
            Panel(Modifier.weight(1f).fillMaxHeight(), "Studio level") { T("Lv ${h.level}", 20, bold = true); val span = ((h.xpNext ?: h.xp + 1) - h.xpFloor).coerceAtLeast(1); Meter((h.xp - h.xpFloor).toFloat() / span, Modifier.fillMaxWidth(), HC.Gold); T(if (h.xpNext != null) "${h.xp} / ${h.xpNext} XP" else "${h.xp} XP (max)", 9, HC.Mut) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Hit ratio") { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Donut(listOf((h.hitRatio ?: 0.0).toFloat() to HC.Green, (1 - (h.hitRatio ?: 0.0)).toFloat() to Color(0xFF374151)), h.hitRatio?.let { "${Math.round(it * 100)}%" } ?: "–", 60.dp)
                Column { T("last 5", 9, HC.Mut); h.last5.forEach { Stars(it, 9) } } } }
            Kpi("Game clock", "Day ${h.day}", HC.Txt, Modifier.weight(1f).fillMaxHeight(), "${h.date} · 1 min = 1 day")
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1.3f).fillMaxHeight(), "Pipeline · ${h.slotsUsed}/${h.slots} production slots") {
                TableHeader(listOf("Film" to 1.2f, "Stage" to 1.6f, "Next" to 1.8f))
                LazyColumn { items(h.pipeline) { r -> TableRow(listOf(r.title, r.stage, r.next), listOf(1.2f, 1.6f, 1.8f), onClick = { if (r.room.isEmpty()) nav.go(Dest.REPORT, r.filmId) else ctl.onOpenRoom(r.room, r.filmId) }) } }
                if (h.pipeline.isEmpty()) T("No films yet — start one in the Producer's Office.", 10, HC.Mut)
            }
            Panel(Modifier.weight(1f).fillMaxHeight(), "While you were away") {
                if (h.away.isEmpty()) T("Nothing new.", 10, HC.Mut) else LazyColumn { items(h.away) { T("• $it", 10); Spacer(Modifier.height(2.dp)) } }
            }
        }
    }
}

// ================================================================================================ N03 library
@Composable fun LibraryScreen(ctl: HubController, nav: Nav) {
    var filter by remember { mutableIntStateOf(0) }; var sort by remember { mutableIntStateOf(0) }; var q by remember { mutableStateOf("") }
    val rows = remember(ctl.version, filter, sort, q) { ctl.read { m, _ -> m.library(LibraryFilter.values()[filter], LibrarySort.values()[sort], q) } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Seg(listOf("All", "In production", "Scheduled", "Running", "Out"), filter) { filter = it }
            SearchBox(q, { q = it }, "Search title or genre", Modifier.width(170.dp)); Seg(listOf("Newest", "Collection", "Profit", "Title"), sort) { sort = it }
        }
        Panel(Modifier.fillMaxWidth().weight(1f)) {
            TableHeader(listOf("" to 0.5f, "Film" to 1.6f, "Genre" to 1f, "State" to 1.4f, "Verdict" to 1.2f, "Budget" to 1f, "Collection" to 1.1f, "Profit" to 1.1f))
            LazyColumn { items(rows) { r ->
                Row(Modifier.fillMaxWidth().clickable { nav.go(Dest.REPORT, r.id) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(0.5f)) { PosterThumb(r.title, r.genre, null, 24.dp, 36.dp) }
                    listOf(r.title to 1.6f, r.genre to 1f, r.stateLabel to 1.4f, (r.verdict ?: "—") to 1.2f, Fmt.money(r.budget) to 1f, Fmt.money(r.collection) to 1.1f, Fmt.money(r.profit) to 1.1f).forEachIndexed { i, (t, w) ->
                        T(t, 10, when (i) { 3 -> verdictColor(r.verdict); 6 -> if (r.profit < 0) HC.Red else HC.Green; else -> HC.Txt }, false, Modifier.weight(w), maxLines = 1) } }
            } }
        }
    }
}

// ================================================================================================ N04 report
@Composable fun ReportScreen(ctl: HubController, nav: Nav) {
    val id = nav.film ?: return T("Select a film in the library.", 11, HC.Mut)
    val r = remember(ctl.version, id) { ctl.read { m, d -> m.report(id, d) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight()) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PosterThumb(r.title, r.genre, r.verdict, 64.dp, 96.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { T(r.title, 14, bold = true); T(r.genre + " · " + r.state, 10, HC.Mut); T(r.verdict ?: "No verdict yet", 12, verdictColor(r.verdict), true)
                    if (r.rating > 0) { Stars(r.rating); T("%.2f / 5".format(r.rating), 10, HC.Mut) }; r.reviews?.let { T("Reviews %.2f · %.2f · %.2f".format(it.first, it.second, it.third), 9, HC.Mut) } } } }
            Panel(Modifier.weight(2f).fillMaxHeight(), "Collection curve (cumulative)") {
                if (r.curve.size > 1) { LineChart(r.curve.map { it.cumulative.toFloat() }, color = HC.Gold); T("Day 0 → ${r.maxDays} · total ${Fmt.money(r.projectedTotal)}", 9, HC.Mut) } else T("Not released yet.", 10, HC.Mut) }
            Panel(Modifier.weight(1.4f).fillMaxHeight(), "Cost breakdown") { BarChart(r.costs.map { it.second.toFloat() }, r.costs.map { it.first }, HC.series); T("Spent ${Fmt.money(r.costs.sumOf { it.second })} · Profit ${Fmt.money(r.profit)}", 9, if (r.profit < 0) HC.Red else HC.Green) }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight(), "Cast & crew credits") { r.credits.forEach { T("${it.role.lowercase().replaceFirstChar(Char::uppercase)}${if (it.primary) " ★" else ""}: ${it.name} · ${Fmt.money(it.ratePaid)}", 10) } }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Production timeline (game days)") { BarChart(r.timeline.map { it.second.toFloat() }, r.timeline.map { "${it.first} ${it.second}" }, HC.series, height = 50.dp) }
            Panel(Modifier.weight(0.7f).fillMaxHeight(), "Income") { r.income.forEach { T("${it.first}: ${Fmt.money(it.second)}", 10) }; T("Opening centres: ${r.openingCentres}", 9, HC.Mut); T("Buzz at release: ${"%.0f".format(r.buzz)}", 9, HC.Mut) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { if (r.curve.size > 1) Btn("📊 Run analytics") { nav.go(Dest.ANALYTICS, id) }; Btn("🖼 Posters", false) { nav.go(Dest.POSTERS, id) }; Btn("‹ Library", false) { nav.go(Dest.LIBRARY) } }
    }
}

// ================================================================================================ N05 analytics
@Composable fun AnalyticsScreen(ctl: HubController, nav: Nav) {
    val films = remember(ctl.version) { ctl.read { m, _ -> m.library().filter { it.state == "RUNNING" || it.state == "OUT" } } }
    val id = nav.film?.takeIf { f -> films.any { it.id == f } } ?: films.firstOrNull()?.id ?: return T("No film has been released yet.", 11, HC.Mut)
    val a = remember(ctl.version, id) { ctl.read { m, _ -> m.runAnalytics(id) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { films.forEach { Chip(it.title, it.id == id) { nav.go(Dest.ANALYTICS, it.id) } } }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1.4f).fillMaxHeight(), "Daily collection (₹)") { LineChart(a.curve.map { it.daily.toFloat() }, color = HC.Green) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Centres by day") { StepChart(a.curve.map { it.centres.toFloat() }) }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1.4f).fillMaxHeight(), "Weekly settlements (₹ Cr)") { BarChart(a.settlements.map { it.amount / 1e7f }, a.settlements.map { it.label.removePrefix("Wk ") }, listOf(HC.Gold)) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Buzz around release") { if (a.buzz.isEmpty()) T("–", 10, HC.Mut) else { LineChart(a.buzz.map { it.second.toFloat() }, color = HC.Violet); T("Peak ${"%.0f".format(a.buzz.maxOf { it.second })}", 9, HC.Mut) } }
        }
        Panel(Modifier.fillMaxWidth(), "Milestones") { TableHeader(listOf("Day" to 1f, "Cumulative" to 2f, "Centres" to 1f)); a.milestones.forEach { TableRow(listOf("${it.day}", Fmt.money(it.cumulative), "${it.centres}"), listOf(1f, 2f, 1f)) } }
    }
}

// ================================================================================================ N12 posters
@Composable fun PostersScreen(ctl: HubController, nav: Nav) {
    val rows = remember(ctl.version) { ctl.read { m, d -> m.posters(d) } }
    if (rows.isEmpty()) return T("Posters appear once a film has its verdict.", 11, HC.Mut)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { p -> Panel(Modifier.fillMaxWidth(), p.title + " · " + (p.verdict ?: "")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { p.variants.forEach { v -> Column(horizontalAlignment = Alignment.CenterHorizontally) { PosterThumb(p.title, p.genre, if (v == "MAIN") p.verdict else v, 56.dp, 84.dp); T(v, 9, HC.Mut) } } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Btn("Share", false) { ctl.message = "Sharing posters opens the Android share sheet in the final app." }; Btn("Report", false) { nav.go(Dest.REPORT, p.filmId) } } } }
    }
}

// ================================================================================================ N06 / N07 talent
@Composable fun TalentScreen(ctl: HubController, nav: Nav) {
    var role by remember { mutableIntStateOf(1) }; var avail by remember { mutableStateOf(false) }; var grade by remember { mutableStateOf<String?>(null) }; var q by remember { mutableStateOf("") }; var sort by remember { mutableIntStateOf(0) }
    val roles = listOf<Role?>(null) + Role.values().toList()
    val rows = remember(ctl.version, role, avail, grade, q, sort) { ctl.read { m, d -> m.talent(roles[role], d, avail, grade?.let { setOf(it) } ?: emptySet(), q, TalentSort.values()[sort]) } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Seg(listOf("All") + Role.values().map { it.name.lowercase().replaceFirstChar(Char::uppercase) }, role) { role = it }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchBox(q, { q = it }, "Search name", Modifier.width(150.dp)); Chip("Available", avail) { avail = !avail }
            listOf("A", "B", "C").forEach { g -> Chip(g, grade == g) { grade = if (grade == g) null else g } }; Spacer(Modifier.width(6.dp)); Seg(listOf("Rating", "Rate", "P/L", "Films", "Name"), sort) { sort = it }
        }
        Panel(Modifier.fillMaxWidth().weight(1f)) {
            val w = listOf(1.8f, 0.5f, 0.9f, 1f, 1f, 0.6f, 0.6f, 0.6f)
            TableHeader(listOf("Name" to w[0], "Gr" to w[1], "Rating" to w[2], "Rate" to w[3], "P/L" to w[4], "Films" to w[5], "Hits" to w[6], "Trend" to w[7]))
            LazyColumn { items(rows) { r -> TableRow(listOf(r.name, r.grade, "%.1f".format(r.rating), Fmt.money(r.rate), Fmt.money(r.pl), "${r.films}", "${r.hits}", if (r.trend > 0) "▲" else if (r.trend < 0) "▼" else "▬"), w,
                listOf(null, null, null, null, if (r.pl < 0) HC.Red else if (r.pl > 0) HC.Green else null, null, null, if (r.trend > 0) HC.Green else if (r.trend < 0) HC.Red else HC.Mut), onClick = { nav.go(Dest.TALENT_PROFILE, crew = r.id) }) } }
        }
    }
}

@Composable fun TalentProfileScreen(ctl: HubController, nav: Nav) {
    val id = nav.crew ?: return T("Pick a person in the catalogue.", 11, HC.Mut)
    val p = remember(ctl.version, id) { ctl.read { m, d -> m.talentProfile(id, d) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Panel(Modifier.weight(1f).fillMaxHeight()) { Box(Modifier.size(54.dp).background(Color(0xFFE8C9A6), androidx.compose.foundation.shape.CircleShape)); T(p.row.name, 13, bold = true); T("${p.row.role.lowercase()} · grade ${p.row.grade}", 10, HC.Mut); T("Fictional character", 9, HC.Mut)
                T("Rate ${Fmt.money(p.row.rate)} (base ${Fmt.money(p.row.baseRate)})", 10); Stars(p.row.rating / 4); T(if (p.row.available) "Available" else "Booked", 10, if (p.row.available) HC.Green else HC.Red) }
            Panel(Modifier.weight(1.6f).fillMaxHeight(), "Rate trend (after each film)") { if (p.rateHistory.size > 1) LineChart(p.rateHistory.map { it.toFloat() }, color = HC.Blue) else T("No films yet.", 10, HC.Mut) }
            Panel(Modifier.weight(1f).fillMaxHeight(), "Results") { Donut(p.results.entries.map { it.value.toFloat() to verdictColor(it.key) }.ifEmpty { listOf(1f to Color(0xFF374151)) }, "${p.results.values.sum()}"); T("Hit ratio ${"%.0f".format(p.hitPct)}%", 10, HC.Mut) }
        }
        Panel(Modifier.fillMaxWidth(), "Filmography") { TableHeader(listOf("Film" to 2f, "Role" to 1f, "Verdict" to 1.3f, "Collection" to 1.2f, "Rating Δ" to 0.8f))
            p.filmography.forEach { f -> TableRow(listOf(f.title, f.role.lowercase(), f.verdict ?: "—", Fmt.money(f.collection), (if (f.ratingDelta > 0) "▲ +" else if (f.ratingDelta < 0) "▼ " else "") + f.ratingDelta), listOf(2f, 1f, 1.3f, 1.2f, 0.8f), listOf(null, null, verdictColor(f.verdict)), onClick = { nav.go(Dest.REPORT, f.filmId) }) } }
        Btn("‹ Catalogue", false) { nav.go(Dest.TALENT) }
    }
}
