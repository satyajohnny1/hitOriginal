package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

enum class FilmState { DEVELOPING, READY, SHOOTING, POST, LOCKED, PROMO, SCHEDULED, RUNNING, OUT }
enum class Payout { WEEKLY, AT_END }
enum class Role(val maxPick: Int, val slots: List<String>) {
    DIRECTOR(3, listOf("director:did", "director:d2", "director:d3")), ACTOR(3, listOf("actor:aid", "actor:a2", "actor:a3")),
    ACTRESS(3, listOf("actress:acid", "actress:ac2", "actress:ac3")), WRITER(3, listOf("writer:wid", "writer:w2", "writer:w3")),
    MUSIC(3, listOf("music:mid", "music:m2", "music:m3")), CINE(1, listOf("cine:cid")), EDITOR(1, listOf("editor:eid"))
}

data class StudioProfile(var name: String = "Producer", var banner: String = "My Studio", var avatarBody: Int = 0, var outfit: Int = 0, var bannerColor: Int = 0)

class RuleViolation(msg: String) : IllegalStateException(msg)

data class CastCredit(val role: Role, val crewId: String, val primary: Boolean = false)
data class AssignedCredit(val role: Role, val crewId: String, val slotKey: String, val ratePaid: Long)
class CrewRuntime(var rate: Double, var rating: Double, var films: Int = 0, var plTotal: Long = 0, var bookedUntilDay: Int = 0)
data class Campaign(val channel: Channel, val startDay: Int, val durationDays: Int, val plannedBuzz: Double, val cost: Long) {
    fun buzzAt(day: Int): Double = if (day < startDay) 0.0 else plannedBuzz * min(1.0, (day - startDay + 1).toDouble() / durationDays)
    fun activeAt(day: Int) = day in startDay until startDay + durationDays
}
data class GameEvent(val day: Int, val type: String, val filmId: String?, val text: String)

class Film(val id: String, val title: String, val genre: String, val budget: Long, val seed: Long, val createdDay: Int) {
    var state = FilmState.DEVELOPING
    var castCost = 0L
    var credits: List<AssignedCredit> = emptyList()
    var sceneCosts: List<SceneCost> = emptyList()
    val takes = LinkedHashMap<String, Double>()            // "stage:attempt" -> rating
    val printed = LinkedHashSet<Int>()
    val stageCards = LinkedHashMap<Int, String>()             // storyboard: stage 1..5 -> scene card id
    val stageEnv = LinkedHashMap<Int, String>()               // location scout: stage -> environment id
    val takeBreakdown = LinkedHashMap<String, Map<String, Double>>()   // "stage:attempt" -> score components (for the dailies screen)
    var spend = 0L                                         // cast + shooting (drives opening centres)
    var cut = 0.0; var sound = 0.0; var vfx = 0.0; var soundPaid = false; var vfxPaid = false
    var baseRate = 0.0; var polish = 0.0; var efficientBonus = 0.0
    var finalRate = 0.0; var verdict: String? = null; var relCentres = 0; var crewPoint = 0.0
    val campaigns = ArrayList<Campaign>()
    var addCentres = 0; var releaseDay = 0
    var releasedDay = 0; var buzzAtRelease = 0.0; var centresFinal = 0
    var model: BoxOfficeModel? = null
    var settledWeeks = 0; var theatricalCredited = 0L
    var musicPaid = false; var jubileesPaid = HashSet<Int>()
    var forcedOut = false; var outDay = 0; var profit = 0L
    fun best(stage: Int): Double = listOf('a', 'b', 'c').mapNotNull { takes["$stage:$it"] }.maxOrNull() ?: 0.0
    fun cost(stage: Int, attempt: Char): Long = sceneCosts[stage - 1].let { when (attempt) { 'a' -> it.a; 'b' -> it.b; else -> it.c } }
}

/**
 * The single writer of game state (design §5.3). Every use-case takes `day` (from the trusted clock) and is idempotent where the
 * design requires: signing, takes, locking, release, settlement and force-out can all be repeated safely.
 */
class Studio(val content: GameContent, val parity: ParityConfig = ParityConfig.LEGACY, var payout: Payout = Payout.WEEKLY) {
    val f = Formulas(content.economy)
    val economy = Economy(content, parity)
    val boxOffice = BoxOffice(content, parity)
    val ledger = Ledger()
    val films = LinkedHashMap<String, Film>()
    val crew = HashMap<String, CrewRuntime>()
    val upgrades = Upgrade.values().associateWith { 0 }.toMutableMap()
    val events = ArrayList<GameEvent>()
    var xp = 0
    var profile = StudioProfile()
    var lastDailyIndex = -1; var streak = 0; var tickets = 0; var lastShareDay = -999     // rewards (N14)
    private val crewById = content.crew.associateBy { it.id }
    private val festivals by lazy { f.festivals() }
    private val calendar = GameClock(0)

    fun balance() = ledger.balance
    fun level() = f.level(xp)
    fun productionSlots() = f.productionSlots(level())
    private fun rngFor(film: Film, tag: String) = SeededRng(film.seed * 31 + tag.hashCode())
    private fun runtime(id: String) = crew.getOrPut(id) { crewById.getValue(id).let { CrewRuntime(it.baseRate.toDouble(), it.baseRating) } }
    fun currentRate(crewId: String) = runtime(crewId).rate
    private fun film(id: String) = films[id] ?: throw RuleViolation("unknown film $id")
    private fun need(cond: Boolean, msg: () -> String) { if (!cond) throw RuleViolation(msg()) }
    private fun log(day: Int, type: String, filmId: String?, text: String) { events += GameEvent(day, type, filmId, text) }

    fun start(day: Int) { ledger.post(LedgerEntry("START", day, TxType.STARTING_FUND, f.startingBalance)) }

    // =============================================================== develop
    fun createFilm(id: String, title: String, genre: String, budget: Long, seed: Long, day: Int): Film {
        films[id]?.let { return it }                                          // idempotent
        need(title.isNotBlank()) { "title required" }
        need(budget > 0 && budget <= balance()) { "budget must be > 0 and within the wallet" }
        val inProduction = films.values.count { it.state != FilmState.RUNNING && it.state != FilmState.OUT }
        need(inProduction < productionSlots()) { "no free production slot (level ${level()} allows ${productionSlots()})" }
        return Film(id, title, genre, budget, seed, day).also { films[id] = it; log(day, "FILM_CREATED", id, title) }
    }

    /** Pays the cast, validates limits/availability, and fixes the scene-cost schedule. */
    fun signContract(filmId: String, picks: List<CastCredit>, day: Int): Film {
        val film = film(filmId)
        if (film.state != FilmState.DEVELOPING) return film                    // idempotent: already signed
        val assigned = ArrayList<AssignedCredit>()
        for (role in Role.values()) {
            val ofRole = picks.filter { it.role == role }
            need(ofRole.isNotEmpty()) { "${role.name} required" }
            need(ofRole.size <= role.maxPick) { "max ${role.maxPick} ${role.name}" }
            need(ofRole.map { it.crewId }.toSet().size == ofRole.size) { "duplicate ${role.name}" }
            val ordered = ofRole.sortedByDescending { it.primary }              // explicit primary first (fixes the legacy last-checked quirk)
            ordered.forEachIndexed { i, p ->
                val m = crewById[p.crewId] ?: throw RuleViolation("unknown crew ${p.crewId}")
                need(m.role == role.name) { "${p.crewId} is not a ${role.name}" }
                need(runtime(p.crewId).bookedUntilDay <= day) { "${m.name} is booked until day ${runtime(p.crewId).bookedUntilDay}" }
                assigned += AssignedCredit(role, p.crewId, role.slots[i], phpRound(runtime(p.crewId).rate).toLong())
            }
        }
        val cast = assigned.sumOf { it.ratePaid }
        need(cast <= film.budget) { "cast cost $cast exceeds budget ${film.budget}" }
        need(cast <= balance()) { "wallet too low for cast cost" }
        ledger.post(LedgerEntry("CAST:$filmId", day, TxType.CAST, -cast, filmId))
        film.credits = assigned; film.castCost = cast; film.spend = cast
        film.sceneCosts = economy.sceneCosts(film.budget, cast, rngFor(film, "costs"))
        film.state = FilmState.READY
        log(day, "CONTRACT_SIGNED", filmId, "cast ₹$cast")
        return film
    }

    // =============================================================== shoot
    /** Records and charges one take (idempotent per stage/attempt). Rating comes from Classic roll or the Kotlin scoring of a Direct take. */
    fun recordTake(filmId: String, stage: Int, attempt: Char, rating: Double, day: Int): Double {
        val film = film(filmId)
        need(film.state == FilmState.READY || film.state == FilmState.SHOOTING) { "film not in shooting (${film.state})" }
        need(stage in 1..5 && attempt in "abc") { "bad stage/attempt" }
        need(stage !in film.printed) { "stage $stage already printed" }
        val key = "$stage:$attempt"
        film.takes[key]?.let { return it }                                      // duplicate callback: same result, no second charge
        need(attempt == 'a' || film.takes.containsKey("$stage:${attempt - 1}")) { "take ${attempt - 1} must come first" }
        need(rating in 1.0..10.0) { "rating out of range" }
        val cost = film.cost(stage, attempt)
        ledger.post(LedgerEntry("SHOOT:$filmId:$stage:$attempt", day, TxType.SHOOT, -cost, filmId))
        film.spend += cost; film.takes[key] = rating; film.state = FilmState.SHOOTING
        return rating
    }


    /** Storyboard (5 scene cards, one per stage) and optional locations; allowed until the first take is recorded. Idempotent. */
    fun setStoryboard(filmId: String, cards: List<String>, environments: Map<Int, String> = emptyMap(), day: Int): Film {
        val film = film(filmId)
        need(film.state == FilmState.READY) { "storyboard can only be set after signing and before the first take (${film.state})" }
        need(cards.size == 5) { "five cards required (one per stage)" }
        val catalog = content.cards ?: throw RuleViolation("scene cards not loaded")
        cards.forEach { c -> need(catalog.cards.any { it.id == c }) { "unknown scene card $c" } }
        environments.forEach { (st, id) -> need(st in 1..5) { "bad stage $st" }; val e = content.environments.firstOrNull { it.id == id } ?: throw RuleViolation("unknown environment $id")
            need(level() >= e.unlockLevel) { "${e.name} unlocks at level ${e.unlockLevel}" } }
        film.stageCards.clear(); cards.forEachIndexed { i, c -> film.stageCards[i + 1] = c }
        film.stageEnv.clear(); film.stageEnv.putAll(environments)
        return film
    }

    /** Records a Direct/Auto take with its score components (same charging/idempotency rules as [recordTake]). */
    fun recordScoredTake(filmId: String, stage: Int, attempt: Char, rating: Double, breakdown: Map<String, Double>, day: Int): Double {
        val r = recordTake(filmId, stage, attempt, rating, day)
        film(filmId).takeBreakdown.putIfAbsent("$stage:$attempt", breakdown)
        return r
    }

    fun printStage(filmId: String, stage: Int): Film {
        val film = film(filmId)
        need(film.state == FilmState.SHOOTING || film.state == FilmState.POST) { "film not shooting" }
        need(film.takes.containsKey("$stage:a")) { "no take for stage $stage" }
        film.printed += stage
        if (film.printed.size == 5) film.state = FilmState.POST
        return film
    }

    // =============================================================== post-production
    /** Scores 0..1 from the editing stations; sound/VFX purchases are debited once each. */
    fun submitPost(filmId: String, cut: Double, sound: Double, vfx: Double, soundCost: Long, vfxCost: Long, day: Int): Film {
        val film = film(filmId)
        need(film.state == FilmState.POST) { "film not in post-production" }
        need(listOf(cut, sound, vfx).all { it in 0.0..1.0 }) { "scores must be 0..1" }
        if (!film.soundPaid && soundCost > 0) { ledger.post(LedgerEntry("POST:$filmId:sound", day, TxType.POST, -soundCost, filmId)); film.soundPaid = true }
        if (!film.vfxPaid && vfxCost > 0) { ledger.post(LedgerEntry("POST:$filmId:vfx", day, TxType.POST, -vfxCost, filmId)); film.vfxPaid = true }
        film.cut = cut; film.sound = sound; film.vfx = vfx
        return film
    }

    /** Final Cut Lock = the legacy shoot-out, run exactly once (verdict, crew re-pricing, release plan). */
    fun lockFinalCut(filmId: String, day: Int): Film {
        val film = film(filmId)
        if (film.state.ordinal >= FilmState.LOCKED.ordinal) return film         // idempotent
        need(film.state == FilmState.POST && film.printed.size == 5) { "all five stages must be printed" }
        val bests = (1..5).map { film.best(it) }
        film.baseRate = economy.rateAvg(bests)
        film.polish = f.polishP(f.polishE(film.cut, film.sound, film.vfx))
        val allFirstTake = (1..5).all { s -> film.takes.keys.none { it.startsWith("$s:") && !it.endsWith(":a") } }
        film.efficientBonus = if (allFirstTake) f.efficientShootBonus else 0.0
        val rated = (phpRound((film.baseRate + film.polish + film.efficientBonus).coerceIn(0.0, 5.0) * 100) / 100)
        val credits = film.credits.map { Economy.Credit(it.slotKey, CrewState(runtime(it.crewId).rate, runtime(it.crewId).rating)) }
        val out = economy.finalizeRated(rated, film.spend, credits, rngFor(film, "shootout"))
        film.credits.forEach { c -> out.repriced[c.slotKey]!!.let { r -> runtime(c.crewId).also { s -> s.rate = r.rate; s.rating = r.rating; s.films++ } } }
        film.finalRate = rated; film.verdict = out.verdict.name; film.relCentres = out.relCentres; film.crewPoint = out.point; film.model = out.model
        film.state = FilmState.LOCKED
        log(day, "SHOOT_COMPLETED", filmId, "${film.verdict} (${film.finalRate})")
        return film
    }

    // =============================================================== promote + release
    fun activeCampaigns(day: Int) = films.values.flatMap { it.campaigns }.count { it.activeAt(day) }
    fun campaignSlots() = f.campaignSlotsBase + upgrades.getValue(Upgrade.MARKETING_DEPT)       // design §12: 2 + Marketing Dept level

    /** @param quality 0.5..1.0 (trailer quality / poster look / interview fit) */
    fun bookPromo(filmId: String, channel: Channel, spend: Long, durationDays: Int, quality: Double, day: Int): Campaign {
        val film = film(filmId)
        need(film.state in listOf(FilmState.LOCKED, FilmState.PROMO, FilmState.SCHEDULED)) { "promotion only after the verdict and before release" }
        need(level() >= f.channelUnlock(channel)) { "${channel.name} unlocks at level ${f.channelUnlock(channel)}" }
        need(activeCampaigns(day) < campaignSlots()) { "no free campaign slot" }
        val (lo, hi) = f.channelCostPct(channel); val pct = spend * 100.0 / film.budget
        need(pct >= lo - 1e-9 && pct <= hi + 1e-9) { "spend must be $lo–$hi % of budget (is ${"%.2f".format(pct)})" }
        val (dLo, dHi) = f.channelDays(channel)
        need(durationDays in dLo..dHi) { "duration must be $dLo–$dHi days" }
        need(quality in 0.5..1.0) { "quality 0.5..1.0" }
        val idx = film.campaigns.count { it.channel == channel }
        val eff = (0.3 + 0.7 * ((pct - lo) / max(1e-9, hi - lo)).coerceIn(0.0, 1.0)) * quality * (if (idx > 0) f.repeatDiminish else 1.0)
        val c = Campaign(channel, day, durationDays, f.channelCap(channel) * eff, spend)
        ledger.post(LedgerEntry("PROMO:$filmId:${channel.name}:$idx", day, TxType.PROMO, -spend, filmId))
        film.campaigns += c; film.state = FilmState.PROMO
        return c
    }

    fun buzz(film: Film, day: Int): Double {
        val perChannel = film.campaigns.groupBy { it.channel }.mapValues { (_, l) -> l.sumOf { it.buzzAt(day) } }
        val active = perChannel.count { it.value > 0.0 }
        return min(100.0, perChannel.values.sum() * f.synergy(active))
    }

    /** Sets the release day (0–28 days ahead) and the centre adjustment; add costs ₹4 L each, pull-out refunds ≤ 50 %. */
    fun scheduleRelease(filmId: String, releaseDay: Int, addCentres: Int, day: Int): Film {
        val film = film(filmId)
        if (film.state == FilmState.SCHEDULED || film.state.ordinal > FilmState.SCHEDULED.ordinal) return film   // idempotent
        need(film.state in listOf(FilmState.LOCKED, FilmState.PROMO)) { "film not ready to release" }
        need(releaseDay in day..day + 28) { "release must be within 28 days" }
        need(addCentres in -500..1500) { "centre adjustment −500…+1500" }
        need(film.relCentres + addCentres in 1..f.maxCentres) { "centres must be 1–${f.maxCentres}" }
        if (addCentres > 0) ledger.post(LedgerEntry("CENTRES:$filmId", day, TxType.CENTRES, -addCentres * f.centreCost, filmId))
        else if (addCentres < 0) ledger.post(LedgerEntry("CENTRES:$filmId", day, TxType.CENTRES, phpRound(-addCentres * f.centreCost * f.pullOutRefundMax).toLong(), filmId))
        film.addCentres = addCentres; film.releaseDay = releaseDay; film.state = FilmState.SCHEDULED
        return film
    }

    // =============================================================== world tick (also used for offline catch-up)
    /** Advances the world to `day`: releases, weekly settlements, rights, milestones, run end. Safe to call repeatedly or after long absence. */
    fun tick(day: Int): List<GameEvent> {
        val start = events.size
        for (film in films.values) {
            if (film.state == FilmState.SCHEDULED && film.releaseDay <= day) release(film, film.releaseDay)
            if (film.state == FilmState.RUNNING) settle(film, day)
        }
        return events.subList(start, events.size).toList()
    }

    private fun release(film: Film, day: Int) {
        val buzz = buzz(film, day)
        val centres = min(f.maxCentres, phpRound((film.relCentres + film.addCentres) * (1 + f.centresPerBuzz * buzz / 100)).toInt())
        val base = boxOffice.build(film.finalRate, centres, rngFor(film, "release"))
        val fest = if (festivals.let { calendar.festival(day, it) } != null) f.festivalFactor else 1.0
        val gap = max(0.0, buzz - f.hypeGapScale * film.finalRate)
        val coll = base.collections.toMutableMap(); val cents = base.centres.toMutableMap()
        coll["wk1"] = coll.getValue("wk1") * (1 + f.week1RatePerBuzz * buzz / 100) * fest
        val wk2Factor = 1 - f.hypeGapPenalty * gap / 100
        coll["wk2"] = coll.getValue("wk2") * wk2Factor; cents["wk2"] = phpRound(cents.getValue("wk2") * wk2Factor).toInt()
        film.model = BoxOfficeModel(base.tier, base.rateAvg, base.relCentres, cents, coll, base.maxDays, coll.values.sum())
        film.buzzAtRelease = buzz; film.centresFinal = centres; film.releasedDay = day; film.state = FilmState.RUNNING
        log(day, "RELEASED", film.id, "${film.title} in $centres centres, buzz ${"%.0f".format(buzz)}")
    }

    private fun credit(film: Film, id: String, day: Int, amount: Long, type: TxType) { if (amount != 0L && ledger.post(LedgerEntry(id, day, type, amount, film.id))) film.theatricalCredited += if (type == TxType.COLLECT) amount else 0 }

    private fun settle(film: Film, today: Int) {
        val m = film.model!!
        val runDay = today - film.releasedDay
        val total = phpRound(m.totalColl).toLong()
        // jubilee XP
        for (d in listOf(25, 50, 100)) if (runDay >= d && d < m.maxDays && film.jubileesPaid.add(d)) { addXp(f.jubileeXp(d) ?: 0, film.releasedDay + d); log(film.releasedDay + d, "JUBILEE", film.id, "$d days") }
        // music rights
        if (!film.musicPaid && runDay >= f.musicDelayDays) {
            film.musicPaid = true
            val capTotal = (f.nonTheatricalCap * total).toLong()
            ledger.post(LedgerEntry("MUSIC:${film.id}", film.releasedDay + f.musicDelayDays, TxType.RIGHTS_MUSIC, min(f.musicRights(film.budget, film.sound), capTotal), film.id))
        }
        if (payout == Payout.WEEKLY) {
            var k = film.settledWeeks + 1
            while (7 * k < m.maxDays && 7 * k <= runDay) {
                val cum = boxOffice.cumulative(m, 7 * k)
                val credit = max(0L, cum - film.theatricalCredited)
                credit(film, "COLLECT:${film.id}:$k", film.releasedDay + 7 * k, credit, TxType.COLLECT)
                film.settledWeeks = k; log(film.releasedDay + 7 * k, "SETTLED", film.id, "week $k +₹$credit"); k++
            }
        }
        if (runDay >= m.maxDays) finish(film, film.releasedDay + m.maxDays, total, forced = false)
    }

    private fun finish(film: Film, day: Int, theatricalTotal: Long, forced: Boolean) {
        credit(film, "COLLECT:${film.id}:END", day, max(0L, theatricalTotal - film.theatricalCredited), TxType.COLLECT)
        val capLeft = max(0L, (f.nonTheatricalCap * theatricalTotal).toLong() - ledger.sumFor(film.id, TxType.RIGHTS_MUSIC))
        if (level() >= 5) {
            val rights = phpRound(theatricalTotal * f.tvOttRate(film.verdict!!) * (if (forced) f.forceOutRightsFactor else 1.0)).toLong()
            ledger.post(LedgerEntry("TVOTT:${film.id}", day, TxType.RIGHTS_TV, min(rights, capLeft), film.id))
        }
        film.state = FilmState.OUT; film.outDay = day; film.forcedOut = forced
        film.profit = ledger.sumFor(film.id)
        val gain = f.verdictXp(film.verdict!!) + f.profitXp(film.profit)
        val before = level(); addXp(gain, day)
        film.credits.forEach { c -> runtime(c.crewId).also { s -> s.plTotal += (theatricalTotal - film.budget); if (film.verdict !in Formulas.FLOP_SET) s.bookedUntilDay = day + 30 } }
        log(day, "RUN_ENDED", film.id, "${film.title}: ${film.verdict}, profit ₹${film.profit}, +$gain XP")
        if (level() > before) log(day, "LEVEL_UP", null, "level ${level()}")
    }

    /** Ends the run now (guarded RUNNING → OUT, once). Settles theatrical through today only. */
    fun forceOut(filmId: String, day: Int): Film {
        val film = film(filmId)
        if (film.state == FilmState.OUT) return film
        need(film.state == FilmState.RUNNING) { "only a running film can be forced out" }
        val m = film.model!!
        val runDay = min(day - film.releasedDay, m.maxDays)
        val cum = boxOffice.cumulative(m, runDay)
        finish(film, day, max(film.theatricalCredited, cum), forced = true)
        return film
    }

    // =============================================================== progression
    fun addXp(amount: Int, day: Int) { xp += amount }

    fun buyUpgrade(u: Upgrade, day: Int): Int {
        val lvl = upgrades.getValue(u)
        need(level() >= 4) { "upgrades unlock at level 4" }
        need(lvl < f.upgradeMax(u)) { "${u.name} is at max level" }
        ledger.post(LedgerEntry("UPGRADE:${u.name}:${lvl + 1}", day, TxType.UPGRADE, -f.upgradeCost(lvl)))
        upgrades[u] = lvl + 1
        return lvl + 1
    }


    // =============================================================== rewards (replaces the legacy unlimited "earn")
    /** One real day = 1440 game days. */
    fun dailyIndex(day: Int) = (day - 1) / 1440
    fun canClaimDaily(day: Int) = dailyIndex(day) > lastDailyIndex
    fun dailyRewardPreview(day: Int): Long = 500_000L * (if (dailyIndex(day) == lastDailyIndex + 1) minOf(streak + 1, 7) else 1)

    /** Streak 1..7 pays ₹5 L × streak; also earns one fast-forward ticket (max 3). Idempotent per real day (returns 0 when already claimed). */
    fun claimDaily(day: Int): Long {
        val idx = dailyIndex(day); if (idx <= lastDailyIndex) return 0
        val amount = dailyRewardPreview(day)
        streak = if (idx == lastDailyIndex + 1) minOf(streak + 1, 7) else 1
        ledger.post(LedgerEntry("REWARD:daily:$idx", day, TxType.REWARD, amount))
        lastDailyIndex = idx; tickets = minOf(3, tickets + 1); log(day, "REWARD", null, "daily bonus ₹$amount (streak $streak)")
        return amount
    }

    fun shareCooldownDays(day: Int) = maxOf(0, 3 - (day - lastShareDay))
    /** ₹10 L, at most once per 3 game days. */
    fun claimShare(day: Int): Long {
        need(shareCooldownDays(day) == 0) { "share bonus available again in ${shareCooldownDays(day)} days" }
        ledger.post(LedgerEntry("REWARD:share:$day", day, TxType.REWARD, 1_000_000L)); lastShareDay = day; return 1_000_000L
    }

    fun profitOf(filmId: String) = ledger.sumFor(filmId)
    fun crewRuntime(id: String) = runtime(id)
}
