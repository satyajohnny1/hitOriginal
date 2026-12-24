package com.hitandfut.producer.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hitandfut.producer.hubmodel.Fmt
import kotlinx.coroutines.delay

private val RAIL = listOf("🏠" to "Hub", "🎞" to "Library", "🎭" to "Talent", "📊" to "Stats", "💰" to "Finance", "⋯" to "More")
private val RAIL_ROOT = listOf(Dest.HOME, Dest.LIBRARY, Dest.TALENT, Dest.STATS, Dest.FINANCE, Dest.MORE)

@Composable fun HubApp(ctl: HubController, startConsent: Boolean, onConsentDone: () -> Unit) {
    var consent by remember { mutableStateOf(startConsent) }
    val nav = remember { Nav() }
    HubTheme {
        if (consent) { ConsentScreen { consent = false; onConsentDone() }; return@HubTheme }
        // the world keeps running while the hub is open: tick once per game day (60 s)
        LaunchedEffect(Unit) { while (true) { delay(60_000); ctl.send("TICK") } }
        BackHandler { if (nav.dest == Dest.HOME) ctl.onExit() else nav.go(when (nav.dest) { Dest.REPORT, Dest.ANALYTICS, Dest.POSTERS -> Dest.LIBRARY; Dest.TALENT_PROFILE -> Dest.TALENT; Dest.LEADERBOARDS -> Dest.STATS
            Dest.NEWS, Dest.THEATRES, Dest.REWARDS, Dest.PROFILE, Dest.SETTINGS, Dest.SYNC, Dest.NOTIFICATIONS, Dest.ABOUT -> Dest.MORE; else -> Dest.HOME }) }
        val top = remember(ctl.version) { ctl.read { m, d -> m.home(d) } }
        Row(Modifier.fillMaxSize().background(HC.Ink)) {
            Column(Modifier.width(66.dp).fillMaxHeight().background(Color(0xFF161D26)).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RAIL.forEachIndexed { i, (ic, label) -> val on = nav.dest.rail == i
                    Column(Modifier.width(54.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Color(0xFF27405A) else Color.Transparent).clickable { nav.go(RAIL_ROOT[i]) }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(ic, 16); T(label, 9, if (on) Color.White else HC.Mut) } }
                Spacer(Modifier.weight(1f))
                Column(Modifier.width(54.dp).clip(RoundedCornerShape(12.dp)).clickable { ctl.onExit() }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { T("🎮", 16); T("Studio", 9, HC.Orange) }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth().background(Color(0xFF161D26)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(nav.dest.title, 13, bold = true, modifier = Modifier.weight(1f)); Chip("📅 Day ${top.day}"); Spacer(Modifier.width(6.dp)); Chip("${Fmt.money(top.wallet)}", true)
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp)) {
                    when (nav.dest) {
                        Dest.HOME -> HomeScreen(ctl, nav); Dest.LIBRARY -> LibraryScreen(ctl, nav); Dest.REPORT -> ReportScreen(ctl, nav); Dest.ANALYTICS -> AnalyticsScreen(ctl, nav); Dest.POSTERS -> PostersScreen(ctl, nav)
                        Dest.TALENT -> TalentScreen(ctl, nav); Dest.TALENT_PROFILE -> TalentProfileScreen(ctl, nav); Dest.STATS -> StatsScreen(ctl, nav); Dest.LEADERBOARDS -> LeaderboardsScreen(ctl, nav)
                        Dest.FINANCE -> FinanceScreen(ctl, nav); Dest.NEWS -> NewsScreen(ctl, nav); Dest.THEATRES -> TheatresScreen(ctl, nav); Dest.REWARDS -> RewardsScreen(ctl, nav)
                        Dest.PROFILE -> ProfileScreen(ctl, nav); Dest.SETTINGS -> SettingsScreen(ctl, nav); Dest.SYNC -> SyncScreen(ctl, nav); Dest.NOTIFICATIONS -> NotificationsScreen(ctl, nav)
                        Dest.ABOUT -> AboutScreen(ctl, nav); Dest.MORE -> MoreScreen(nav)
                    }
                    ctl.message?.let { msg -> Box(Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(10.dp)).background(Color(0xEE1D2530)).clickable { ctl.message = null }.padding(horizontal = 12.dp, vertical = 6.dp)) { T(msg, 10) } }
                }
            }
        }
    }
}

@Composable private fun MoreScreen(nav: Nav) {
    val items = listOf(Triple("📰", "News", Dest.NEWS), Triple("🏟", "Theatres", Dest.THEATRES), Triple("🎁", "Rewards", Dest.REWARDS), Triple("👤", "Profile", Dest.PROFILE), Triple("⚙", "Settings", Dest.SETTINGS),
        Triple("☁", "Sync & backup", Dest.SYNC), Triple("🔔", "Notifications", Dest.NOTIFICATIONS), Triple("ℹ", "About", Dest.ABOUT), Triple("🖼", "Posters", Dest.POSTERS), Triple("🏆", "Leaderboards", Dest.LEADERBOARDS))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { items.chunked(5).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { (ic, label, d) ->
        Panel(Modifier.weight(1f).clickable { nav.go(d) }) { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { T(ic, 22); T(label, 10) } } } } } }
}
