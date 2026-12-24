package com.hitandfut.producer.hubmodel

import com.hitandfut.producer.engine.*
import com.hitandfut.producer.game.*
import kotlin.math.abs
import kotlin.math.max

/** Formatting shared by every screen (Indian digit grouping, crore/lakh shorthand). */
object Fmt {
    fun indian(v: Long): String {
        val neg = v < 0; val s = abs(v).toString()
        val out = if (s.length <= 3) s else s.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + s.takeLast(3)
        return (if (neg) "-" else "") + out
    }
    fun money(v: Long): String { val a = abs(v); val sign = if (v < 0) "−" else ""
        return sign + when { a >= 10_000_000 -> "₹ %.2f Cr".format(a / 1e7); a >= 100_000 -> "₹ %.1f L".format(a / 1e5); else -> "₹ " + indian(a) } }
    fun date(clock: GameClock, day: Int): String { val d = clock.date(day); val m = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[d.month - 1]; return "$m ${d.dayOfMonth} · Y${d.year}" }
    fun real(days: Int): String { val m = days; return if (m >= 60) "${m / 60} h ${m % 60} m" else "$m min" }          // 1 game day = 1 real minute
}

val HIT_SET = setOf("HIT", "SUPER HIT", "BLOCKBUSTER", "INDUSTRY HIT")

data class PipelineRow(val filmId: String, val title: String, val stage: String, val next: String, val room: String)
data class HomeModel(val day: Int, val date: String, val wallet: Long, val netWorth: Long, val level: Int, val xp: Int, val xpFloor: Int, val xpNext: Int?, val hitRatio: Double?,
                     val last5: List<Double>, val slotsUsed: Int, val slots: Int, val pipeline: List<PipelineRow>, val away: List<String>)

enum class LibraryFilter { ALL, IN_PRODUCTION, SCHEDULED, RUNNING, OUT }
enum class LibrarySort { NEWEST, COLLECTION, PROFIT, TITLE }
data class LibraryRow(val id: String, val title: String, val genre: String, val state: String, val stateLabel: String, val verdict: String?, val budget: Long, val collection: Long, val profit: Long, val rating: Double)

data class CurvePoint(val day: Int, val cumulative: Long, val daily: Long, val centres: Int)
data class CreditRow(val role: String, val name: String, val slot: String, val ratePaid: Long, val primary: Boolean)
data class FilmReport(val id: String, val title: String, val genre: String, val state: String, val verdict: String?, val rating: Double, val reviews: Triple<Double, Double, Double>?,
                      val budget: Long, val spend: Long, val profit: Long, val curve: List<CurvePoint>, val projectedTotal: Long, val costs: List<Pair<String, Long>>, val income: List<Pair<String, Long>>,
                      val credits: List<CreditRow>, val timeline: List<Pair<String, Int>>, val openingCentres: Int, val maxDays: Int?, val buzz: Double)

data class Settlement(val label: String, val day: Int, val amount: Long)
data class Milestone(val day: Int, val cumulative: Long, val centres: Int)
data class RunAnalytics(val filmId: String, val title: String, val curve: List<CurvePoint>, val settlements: List<Settlement>, val buzz: List<Pair<Int, Double>>, val milestones: List<Milestone>)

enum class TalentSort { RATING, RATE, PL, FILMS, NAME }
data class TalentRow(val id: String, val name: String, val role: String, val grade: String, val rating: Double, val rate: Long, val baseRate: Long, val pl: Long, val films: Int, val hits: Int, val available: Boolean, val trend: Int)
data class FilmographyRow(val filmId: String, val title: String, val role: String, val verdict: String?, val collection: Long, val ratingDelta: Double)
data class TalentProfile(val row: TalentRow, val rateHistory: List<Long>, val results: Map<String, Int>, val hitPct: Double, val filmography: List<FilmographyRow>)

data class StudioStats(val released: Int, val hitRatio: Double?, val lifetimeProfit: Long, val lifetimeCollection: Long, val bestVerdict: String?, val verdictDistribution: List<Pair<String, Int>>,
                       val profitPerFilm: List<Pair<String, Long>>, val genres: List<GenreRow>)
data class GenreRow(val genre: String, val films: Int, val hits: Int, val avgProfit: Long)

data class LedgerRow(val id: String, val day: Int, val type: String, val movie: String?, val amount: Long)
data class FinanceModel(val balanceSeries: List<Pair<Int, Long>>, val income: List<Pair<String, Long>>, val spending: List<Pair<String, Long>>, val rows: List<LedgerRow>, val totalRows: Int)

data class NewsItem(val day: Int, val icon: String, val headline: String, val filmId: String?)
data class CityRow(val city: String, val theatres: Int)
data class TheatreRow(val id: Int, val code: String, val name: String, val capacity: Int, val inList: Boolean)
data class PosterRow(val filmId: String, val title: String, val genre: String, val verdict: String?, val variants: List<String>)
data class AchievementRow(val id: String, val title: String, val progress: Long, val target: Long, val done: Boolean)
data class RecordRow(val label: String, val value: String, val film: String?)
data class DayCell(val index: Int, val amount: Long, val state: String)
data class RewardsModel(val canClaimDaily: Boolean, val dailyPreview: Long, val streak: Int, val tickets: Int, val shareCooldownDays: Int, val week: List<DayCell>)
data class ProfileModel(val name: String, val banner: String, val level: Int, val xp: Int, val films: Int, val hits: Int, val lifetimeCollection: Long, val avatarBody: Int, val outfit: Int, val bannerColor: Int)
data class SyncModel(val signedIn: Boolean, val lastSyncDay: Int?, val snapshotBytes: Int, val limitBytes: Int, val autoBackup: Boolean)
data class AboutModel(val engineVersion: String, val snapshotSchema: Int, val crewCount: Int, val theatreCount: Int, val tiers: Int)

/** Turns the live [Studio] into ready-to-draw data for every Data Hub screen (N02–N19). Pure Kotlin so every number is unit-testable. */
class HubModels(private val s: Studio) {
    private val c = s.content
    private val clock = GameClock(0)
    private val crewById = c.crew.associateBy { it.id }
    private val thresholds = s.content.economy.at("progression", "levelThresholds").arr().map { it.int() }

    private fun released() = s.films.values.filter { it.state == FilmState.OUT }
    private fun lockOrder(): List<String> = s.events.filter { it.type == "SHOOT_COMPLETED" }.mapNotNull { it.filmId }

    fun stage(f: Film, day: Int): String = when (f.state) {
        FilmState.DEVELOPING -> "Developing"; FilmState.READY -> "Ready to shoot (0/5)"; FilmState.SHOOTING -> "Shooting ${f.printed.size}/5"
        FilmState.POST -> "Editing"; FilmState.LOCKED -> "Verdict: ${f.verdict}"; FilmState.PROMO -> "Promotion (buzz ${"%.0f".format(s.buzz(f, day))})"
        FilmState.SCHEDULED -> "Releases day ${f.releaseDay} (in ${max(0, f.releaseDay - day)} d)"; FilmState.RUNNING -> "Run day ${day - f.releasedDay}/${f.model?.maxDays}"; FilmState.OUT -> "Finished: ${f.verdict}"
    }

    private fun nextRoom(f: Film, day: Int): Pair<String, String> = when (f.state) {
        FilmState.DEVELOPING -> "Casting & contract" to "CASTING"; FilmState.READY -> "Storyboard & shoot" to "SET"; FilmState.SHOOTING -> "Shoot stage ${f.printed.size + 1}" to "SET"
        FilmState.POST -> "Editing room" to "EDITING"; FilmState.LOCKED -> "Promote or release" to "MARKETING"; FilmState.PROMO -> "Premiere hall" to "PREMIERE"
        FilmState.SCHEDULED -> "Premiere" to "PREMIERE"
        FilmState.RUNNING -> { val run = day - f.releasedDay; "Box office · vault wk ${f.settledWeeks + 1} in ${7 - run % 7} d" to "BOXOFFICE" }
        FilmState.OUT -> "Open report" to ""
    }

    // ---------------------------------------------------------------- N02
    fun home(day: Int, awaySinceDay: Int? = null): HomeModel {
        val lvl = s.level(); val floor = thresholds[lvl - 1]; val next = thresholds.getOrNull(lvl)
        val pending = s.films.values.filter { it.state == FilmState.RUNNING }.sumOf { max(0L, Math.round(it.model!!.totalColl) - it.theatricalCredited) }
        val out = released()
        return HomeModel(day, Fmt.date(clock, day), s.balance(), s.balance() + pending, lvl, s.xp, floor, next, if (out.isEmpty()) null else out.count { it.finalRate > 3 }.toDouble() / out.size,
            out.sortedBy { it.outDay }.takeLast(5).map { it.finalRate }, s.films.values.count { it.state != FilmState.RUNNING && it.state != FilmState.OUT }, s.productionSlots(),
            s.films.values.filter { it.state != FilmState.OUT }.map { f -> val (n, room) = nextRoom(f, day); PipelineRow(f.id, f.title, stage(f, day), n, room) }, awaySinceDay?.let { away(it) } ?: emptyList())
    }

    /** "While you were away": settlements and run ends since a given day. */
    fun away(sinceDay: Int): List<String> {
        val ev = s.events.filter { it.day > sinceDay }
        val lines = ArrayList<String>()
        ev.filter { it.type == "SETTLED" }.groupBy { it.filmId }.forEach { (id, l) -> lines += "${s.films[id]?.title}: ${l.size} weekly settlement(s) credited" }
        ev.filter { it.type == "RELEASED" }.forEach { lines += it.text }
        ev.filter { it.type == "RUN_ENDED" }.forEach { lines += it.text }
        ev.filter { it.type == "LEVEL_UP" }.forEach { lines += "Level up! ${it.text}" }
        return lines
    }

    // ---------------------------------------------------------------- N03
    fun library(filter: LibraryFilter = LibraryFilter.ALL, sort: LibrarySort = LibrarySort.NEWEST, query: String = ""): List<LibraryRow> {
        val inProd = setOf(FilmState.DEVELOPING, FilmState.READY, FilmState.SHOOTING, FilmState.POST, FilmState.LOCKED, FilmState.PROMO)
        val rows = s.films.values.filter { f ->
            (when (filter) { LibraryFilter.ALL -> true; LibraryFilter.IN_PRODUCTION -> f.state in inProd; LibraryFilter.SCHEDULED -> f.state == FilmState.SCHEDULED
                LibraryFilter.RUNNING -> f.state == FilmState.RUNNING; LibraryFilter.OUT -> f.state == FilmState.OUT }) && (query.isBlank() || f.title.contains(query, true) || f.genre.contains(query, true))
        }.map { f -> LibraryRow(f.id, f.title, f.genre, f.state.name, stage(f, 0).substringBefore(" ("), f.verdict, f.budget, f.theatricalCredited, if (f.state == FilmState.OUT) f.profit else s.profitOf(f.id), f.finalRate) }
        return when (sort) { LibrarySort.NEWEST -> rows.reversed(); LibrarySort.COLLECTION -> rows.sortedByDescending { it.collection }; LibrarySort.PROFIT -> rows.sortedByDescending { it.profit }; LibrarySort.TITLE -> rows.sortedBy { it.title } }
    }

    // ---------------------------------------------------------------- N04 / N05
    private fun curve(f: Film): List<CurvePoint> {
        val m = f.model ?: return emptyList()
        val pts = ArrayList<CurvePoint>(); var prev = 0L
        for (d in 0..m.maxDays) { val st = s.boxOffice.runState(m, d); pts += CurvePoint(d, st.collection, st.collection - prev, st.centres); prev = st.collection }
        return pts
    }

    private fun phaseDays(f: Film): List<Pair<String, Int>> {
        fun ev(t: String) = s.events.firstOrNull { it.filmId == f.id && it.type == t }?.day
        val created = f.createdDay; val signed = ev("CONTRACT_SIGNED") ?: created; val locked = ev("SHOOT_COMPLETED") ?: signed
        val rel = if (f.releasedDay > 0) f.releasedDay else locked; val out = if (f.outDay > 0) f.outDay else rel
        return listOf("Develop" to (signed - created), "Shoot + post" to (locked - signed), "Promo + lead" to (rel - locked), "Run" to (out - rel))
    }

    fun report(filmId: String, day: Int): FilmReport {
        val f = s.films.getValue(filmId); val en = s.economy
        val ledgerRows = s.ledger.entries.filter { it.movieId == filmId }
        fun sum(t: TxType) = ledgerRows.filter { it.type == t }.sumOf { it.amount }
        val costs = listOf("Cast" to -sum(TxType.CAST), "Shoot" to -sum(TxType.SHOOT), "Post" to -sum(TxType.POST), "Promo" to -sum(TxType.PROMO), "Centres" to -sum(TxType.CENTRES))
        val income = listOf("Theatrical" to sum(TxType.COLLECT), "Music rights" to sum(TxType.RIGHTS_MUSIC), "TV/OTT rights" to sum(TxType.RIGHTS_TV))
        val reviews = if (f.verdict != null) en.reviewRatings(f.finalRate).let { Triple(it.r1, it.r2, it.r3) } else null
        return FilmReport(f.id, f.title, f.genre, f.state.name, f.verdict, f.finalRate, reviews, f.budget, f.spend, ledgerRows.sumOf { it.amount }, curve(f), f.model?.totalColl?.let { Math.round(it) } ?: 0,
            costs, income, f.credits.map { CreditRow(it.role.name, crewById[it.crewId]?.name ?: it.crewId, it.slotKey, it.ratePaid, it.slotKey.endsWith(":${it.role.slots[0].substringAfter(':')}")) },
            phaseDays(f), f.centresFinal.takeIf { it > 0 } ?: f.relCentres, f.model?.maxDays, if (f.state == FilmState.RUNNING || f.state == FilmState.OUT) f.buzzAtRelease else s.buzz(f, day))
    }

    fun runAnalytics(filmId: String): RunAnalytics {
        val f = s.films.getValue(filmId); val cv = curve(f)
        val settlements = s.ledger.entries.filter { it.movieId == filmId && it.type == TxType.COLLECT }.sortedBy { it.day }
            .map { Settlement(it.id.substringAfterLast(':').let { k -> if (k == "END") "End" else if (k == "FORCE") "Force-out" else "Wk $k" }, it.day, it.amount) }
        val buzz = if (f.releasedDay > 0) (f.releasedDay - 30..f.releasedDay + 7).map { it to s.buzz(f, it) } else emptyList()
        val ms = listOf(7, 14, 25, 50, 75, 100, 125, 150, 175, 200, 250, 300, 365, 450, 500).filter { it < cv.size }.map { Milestone(it, cv[it].cumulative, cv[it].centres) }
        return RunAnalytics(filmId, f.title, cv, settlements, buzz, ms)
    }

    // ---------------------------------------------------------------- N06 / N07
    private fun hitsOf(crewId: String) = s.films.values.count { f -> f.state == FilmState.OUT && f.verdict in HIT_SET && f.credits.any { it.crewId == crewId } }
    private fun filmsOf(crewId: String) = s.films.values.count { f -> f.state.ordinal >= FilmState.LOCKED.ordinal && f.credits.any { it.crewId == crewId } }

    private fun talentRow(m: CrewMember, day: Int): TalentRow {
        val r = s.crewRuntime(m.id); val rate = Math.round(r.rate)
        return TalentRow(m.id, m.name, m.role, m.grade, r.rating, rate, m.baseRate, r.plTotal, filmsOf(m.id), hitsOf(m.id), r.bookedUntilDay <= day, rate.compareTo(m.baseRate))
    }

    fun talent(role: Role?, day: Int, availableOnly: Boolean = false, grades: Set<String> = emptySet(), query: String = "", sort: TalentSort = TalentSort.RATING): List<TalentRow> {
        val rows = c.crew.filter { (role == null || it.role == role.name) && (grades.isEmpty() || it.grade in grades) && (query.isBlank() || it.name.contains(query, true)) }.map { talentRow(it, day) }.filter { !availableOnly || it.available }
        return when (sort) { TalentSort.RATING -> rows.sortedByDescending { it.rating }; TalentSort.RATE -> rows.sortedByDescending { it.rate }; TalentSort.PL -> rows.sortedByDescending { it.pl }
            TalentSort.FILMS -> rows.sortedByDescending { it.films }; TalentSort.NAME -> rows.sortedBy { it.name } }
    }

    fun talentProfile(crewId: String, day: Int): TalentProfile {
        val m = crewById.getValue(crewId); val row = talentRow(m, day)
        // replay the legacy re-pricing film by film to give the rate trend
        var st = CrewState(m.baseRate.toDouble(), m.baseRating); val history = arrayListOf(m.baseRate)
        for (fid in lockOrder()) { val f = s.films[fid] ?: continue; val cr = f.credits.firstOrNull { it.crewId == crewId } ?: continue
            val r = s.economy.reprice(st, f.crewPoint, c.slot(cr.slotKey)); st = CrewState(r.rate, r.rating); history += Math.round(r.rate) }
        val mine = s.films.values.filter { f -> f.state.ordinal >= FilmState.LOCKED.ordinal && f.credits.any { it.crewId == crewId } }
        val results = mine.filter { it.state == FilmState.OUT }.groupingBy { it.verdict!! }.eachCount()
        val outCount = mine.count { it.state == FilmState.OUT }
        return TalentProfile(row, history, results, if (outCount == 0) 0.0 else mine.count { it.state == FilmState.OUT && it.verdict in HIT_SET } * 100.0 / outCount,
            mine.map { f -> FilmographyRow(f.id, f.title, f.credits.first { it.crewId == crewId }.role.name, f.verdict, f.theatricalCredited, f.crewPoint) })
    }

    // ---------------------------------------------------------------- N08
    fun stats(): StudioStats {
        val out = released(); val names = c.verdicts.map { it.name }
        val dist = names.map { n -> n to out.count { it.verdict == n } }
        return StudioStats(out.size, if (out.isEmpty()) null else out.count { it.finalRate > 3 }.toDouble() / out.size, out.sumOf { it.profit }, out.sumOf { it.theatricalCredited },
            out.maxByOrNull { names.indexOf(it.verdict) }?.verdict, dist, out.sortedBy { it.outDay }.map { it.title to it.profit },
            out.groupBy { it.genre }.map { (g, l) -> GenreRow(g, l.size, l.count { it.verdict in HIT_SET }, l.sumOf { it.profit } / l.size) }.sortedByDescending { it.films })
    }

    // ---------------------------------------------------------------- N09
    fun finance(types: Set<TxType>? = null, limit: Int = 200, offset: Int = 0): FinanceModel {
        val all = s.ledger.entries; var bal = 0L; val series = ArrayList<Pair<Int, Long>>()
        for (e in all.sortedBy { it.day }) { bal += e.amount; if (series.isNotEmpty() && series.last().first == e.day) series[series.size - 1] = e.day to bal else series += e.day to bal }
        val filtered = all.filter { types == null || it.type in types }.sortedWith(compareByDescending<LedgerEntry> { it.day }.thenBy { it.id })
        return FinanceModel(series, all.filter { it.amount > 0 && it.type != TxType.STARTING_FUND }.groupBy { it.type.name }.map { (k, l) -> k to l.sumOf { it.amount } },
            all.filter { it.amount < 0 }.groupBy { it.type.name }.map { (k, l) -> k to -l.sumOf { it.amount } },
            filtered.drop(offset).take(limit).map { LedgerRow(it.id, it.day, it.type.name, it.movieId?.let { id -> s.films[id]?.title }, it.amount) }, filtered.size)
    }

    fun ledgerCsv(): String = "day,type,film,amount,id\n" + s.ledger.entries.sortedBy { it.day }.joinToString("\n") { "${it.day},${it.type},${it.movieId?.let { id -> s.films[id]?.title?.replace(",", " ") } ?: ""},${it.amount},${it.id}" } + "\n"

    // ---------------------------------------------------------------- N10–N12
    fun news(limit: Int = 50): List<NewsItem> = s.events.sortedByDescending { it.day }.take(limit).map { e ->
        NewsItem(e.day, when (e.type) { "RELEASED" -> "🎬"; "RUN_ENDED" -> "🏁"; "JUBILEE" -> "🏆"; "SETTLED" -> "💰"; "LEVEL_UP" -> "⭐"; "REWARD" -> "🎁"; "SHOOT_COMPLETED" -> "✅"; else -> "📰" }, e.text.ifBlank { e.type }.let { t -> if (e.filmId != null && e.type != "SETTLED") t else "${s.films[e.filmId]?.title ?: ""} ${t}".trim() }, e.filmId)
    }

    fun cities(): List<CityRow> = c.theatres.groupBy { it.city }.map { (k, v) -> CityRow(k, v.size) }.sortedWith(compareByDescending<CityRow> { it.theatres }.thenBy { it.city })

    /** Theatres of a city; when a film and milestone (d25…d300) are given, flags which theatres carry the film at that milestone (nested random lists from the film's seed). */
    fun theatres(city: String, filmId: String? = null, milestone: String? = null): List<TheatreRow> {
        val inList: Set<Int> = filmId?.let { s.films[it] }?.model?.let { m -> milestone?.let { k -> TheatreAllocator().allocate(c.theatres, m.centres, SeededRng(s.films.getValue(filmId).seed)).lists[k]?.toSet() } } ?: emptySet()
        return c.theatres.filter { it.city == city }.sortedByDescending { it.capacity }.map { TheatreRow(it.id, it.code, it.name, it.capacity, it.id in inList) }
    }

    fun posters(day: Int): List<PosterRow> = s.films.values.filter { it.state.ordinal >= FilmState.LOCKED.ordinal }.map { f ->
        val run = when (f.state) { FilmState.RUNNING -> day - f.releasedDay; FilmState.OUT -> f.model!!.maxDays; else -> -1 }
        PosterRow(f.id, f.title, f.genre, f.verdict, listOf("MAIN") + listOf(25, 50, 75, 100, 150, 175).filter { run >= it }.map { "$it d" })
    }

    // ---------------------------------------------------------------- N13 / N14 / N15
    fun achievements(): List<AchievementRow> {
        val out = released(); val coll = out.sumOf { it.theatricalCredited }; val maxRun = s.films.values.maxOfOrNull { if (it.state == FilmState.OUT) it.model!!.maxDays else if (it.state == FilmState.RUNNING) 0 else 0 } ?: 0
        fun a(id: String, t: String, p: Long, target: Long) = AchievementRow(id, t, minOf(p, target), target, p >= target)
        return listOf(a("first_release", "First film finished", out.size.toLong(), 1), a("ten_films", "10 films finished", out.size.toLong(), 10), a("first_hit", "First HIT or better", out.count { it.verdict in HIT_SET }.toLong(), 1),
            a("five_hits", "5 hits", out.count { it.verdict in HIT_SET }.toLong(), 5), a("industry_hit", "First INDUSTRY HIT", out.count { it.verdict == "INDUSTRY HIT" }.toLong(), 1),
            a("crore_1000", "₹ 1,000 Cr lifetime collection", coll / 10_000_000, 1000), a("level_5", "Reach level 5", s.level().toLong(), 5), a("level_10", "Reach level 10", s.level().toLong(), 10),
            a("silver_jubilee", "A 25-day run", s.films.values.count { it.jubileesPaid.contains(25) || (it.state == FilmState.OUT && it.model!!.maxDays >= 25) }.toLong(), 1), a("century", "A 100-day run", maxRun.toLong(), 100))
    }

    fun records(): List<RecordRow> {
        val out = released(); fun best(label: String, sel: (Film) -> Long, fmt: (Long) -> String): RecordRow { val f = out.maxByOrNull(sel); return RecordRow(label, f?.let { fmt(sel(it)) } ?: "—", f?.title) }
        return listOf(RecordRow("Lifetime collection", Fmt.money(out.sumOf { it.theatricalCredited }), null), best("Best single film", { it.theatricalCredited }, Fmt::money), best("Biggest profit", { it.profit }, Fmt::money),
            best("Highest rating", { Math.round(it.finalRate * 100) }, { "%.2f ★".format(it / 100.0) }), best("Longest run", { it.model!!.maxDays.toLong() }, { "$it days" }))
    }

    fun rewards(day: Int): RewardsModel {
        val idx = s.dailyIndex(day); val claimedToday = s.lastDailyIndex == idx
        val live = if (s.lastDailyIndex >= idx - 1) s.streak else 0                    // a missed day ends the streak
        val week = (1..7).map { n -> DayCell(n, 500_000L * n, when { n <= live -> "claimed"; n == live + 1 && !claimedToday -> "today"; else -> "locked" }) }
        return RewardsModel(s.canClaimDaily(day), s.dailyRewardPreview(day), live, s.tickets, s.shareCooldownDays(day), week)
    }

    fun profile(): ProfileModel { val out = released(); return ProfileModel(s.profile.name, s.profile.banner, s.level(), s.xp, out.size, out.count { it.verdict in HIT_SET }, out.sumOf { it.theatricalCredited }, s.profile.avatarBody, s.profile.outfit, s.profile.bannerColor) }

    // ---------------------------------------------------------------- N17 / N19
    fun sync(signedIn: Boolean = false, lastSyncDay: Int? = null) = SyncModel(signedIn, lastSyncDay, Snapshot.export(s).toByteArray().size, 3_000_000, true)
    fun payoutWeekly(): Boolean = s.payout == Payout.WEEKLY
    fun snapshotJson(): String = Snapshot.export(s)
    fun about() = AboutModel(EngineInfo.VERSION, Snapshot.SCHEMA, c.crew.size, c.theatres.size, c.box.tiers.size)
}
