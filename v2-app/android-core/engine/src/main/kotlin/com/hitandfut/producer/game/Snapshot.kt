package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*

/** Save snapshot (schema 4): the whole studio as one JSON document (design §16.1). Money is `Long`; ledger entries merge by id. */
object Snapshot {
    const val SCHEMA = 4

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
    private fun obj(vararg p: Pair<String, String>) = p.joinToString(",", "{", "}") { q(it.first) + ":" + it.second }
    private fun <T> arr(l: Iterable<T>, f: (T) -> String) = l.joinToString(",", "[", "]") { f(it) }
    private fun d(x: Double) = x.toString()

    fun export(s: Studio, rev: Int = 1, deviceId: String = "dev", anchor: ClockAnchor? = null): String = obj(
        "schema" to SCHEMA.toString(), "saveRev" to rev.toString(), "deviceId" to q(deviceId), "payout" to q(s.payout.name), "xp" to s.xp.toString(),
        "clock" to (anchor?.let { obj("wall" to it.lastWallMs.toString(), "elapsed" to it.lastElapsedMs.toString(), "trusted" to it.lastTrustedMs.toString()) } ?: "null"),
        "ledger" to arr(s.ledger.entries) { obj("id" to q(it.id), "d" to it.day.toString(), "t" to q(it.type.name), "a" to it.amount.toString(), "m" to (it.movieId?.let(::q) ?: "null")) },
        "crew" to arr(s.crew.entries.sortedBy { it.key }) { obj("id" to q(it.key), "rate" to d(it.value.rate), "rating" to d(it.value.rating), "films" to it.value.films.toString(), "pl" to it.value.plTotal.toString(), "booked" to it.value.bookedUntilDay.toString()) },
        "rewards" to obj("lastDaily" to s.lastDailyIndex.toString(), "streak" to s.streak.toString(), "tickets" to s.tickets.toString(), "lastShare" to s.lastShareDay.toString()),
        "profile" to obj("name" to q(s.profile.name), "banner" to q(s.profile.banner), "body" to s.profile.avatarBody.toString(), "outfit" to s.profile.outfit.toString(), "color" to s.profile.bannerColor.toString()),
        "upgrades" to obj(*s.upgrades.map { it.key.name to it.value.toString() }.toTypedArray()),
        "events" to arr(s.events) { obj("d" to it.day.toString(), "t" to q(it.type), "f" to (it.filmId?.let(::q) ?: "null"), "x" to q(it.text)) },
        "films" to arr(s.films.values) { film(it) },
    )

    fun filmJson(f: Film): String = film(f)

    private fun film(f: Film): String = obj(
        "id" to q(f.id), "title" to q(f.title), "genre" to q(f.genre), "budget" to f.budget.toString(), "seed" to f.seed.toString(), "created" to f.createdDay.toString(), "state" to q(f.state.name),
        "castCost" to f.castCost.toString(), "credits" to arr(f.credits) { "[" + q(it.role.name) + "," + q(it.crewId) + "," + q(it.slotKey) + "," + it.ratePaid + "]" },
        "scenes" to arr(f.sceneCosts) { "[${it.a},${it.b},${it.c}]" }, "takes" to obj(*f.takes.map { it.key to d(it.value) }.toTypedArray()), "printed" to arr(f.printed) { it.toString() },
        "cards" to obj(*f.stageCards.map { it.key.toString() to q(it.value) }.toTypedArray()), "envs" to obj(*f.stageEnv.map { it.key.toString() to q(it.value) }.toTypedArray()),
        "breakdowns" to obj(*f.takeBreakdown.map { e -> e.key to obj(*e.value.map { it.key to d(it.value) }.toTypedArray()) }.toTypedArray()),
        "spend" to f.spend.toString(), "cut" to d(f.cut), "sound" to d(f.sound), "vfx" to d(f.vfx), "soundPaid" to f.soundPaid.toString(), "vfxPaid" to f.vfxPaid.toString(),
        "baseRate" to d(f.baseRate), "polish" to d(f.polish), "eff" to d(f.efficientBonus), "finalRate" to d(f.finalRate), "verdict" to (f.verdict?.let(::q) ?: "null"),
        "relCentres" to f.relCentres.toString(), "crewPoint" to d(f.crewPoint),
        "campaigns" to arr(f.campaigns) { "[" + q(it.channel.name) + "," + it.startDay + "," + it.durationDays + "," + d(it.plannedBuzz) + "," + it.cost + "]" },
        "addCentres" to f.addCentres.toString(), "releaseDay" to f.releaseDay.toString(), "releasedDay" to f.releasedDay.toString(), "buzz" to d(f.buzzAtRelease), "centresFinal" to f.centresFinal.toString(),
        "model" to (f.model?.let { m -> obj("tier" to q(m.tier), "rateAvg" to d(m.rateAvg), "rel" to m.relCentres.toString(), "centres" to obj(*m.centres.map { it.key to it.value.toString() }.toTypedArray()),
            "coll" to obj(*m.collections.map { it.key to d(it.value) }.toTypedArray()), "maxDays" to m.maxDays.toString(), "total" to d(m.totalColl)) } ?: "null"),
        "settledWeeks" to f.settledWeeks.toString(), "credited" to f.theatricalCredited.toString(), "musicPaid" to f.musicPaid.toString(), "jubilees" to arr(f.jubileesPaid) { it.toString() },
        "forced" to f.forcedOut.toString(), "outDay" to f.outDay.toString(), "profit" to f.profit.toString(),
    )

    fun import(content: GameContent, json: String, parity: ParityConfig = ParityConfig.LEGACY): Studio {
        val r = Json.parse(json).obj()
        require(r["schema"].int() <= SCHEMA) { "snapshot from a newer app version" }
        val s = Studio(content, parity, Payout.valueOf(r["payout"] as String))
        r["ledger"].arr().forEach { e -> e.obj().let { s.ledger.post(LedgerEntry(it["id"] as String, it["d"].int(), TxType.valueOf(it["t"] as String), it["a"].lng(), it["m"] as String?)) } }
        r["crew"].arr().forEach { e -> e.obj().let { s.crew[it["id"] as String] = CrewRuntime(it["rate"].dbl(), it["rating"].dbl(), it["films"].int(), it["pl"].lng(), it["booked"].int()) } }
        r["upgrades"].obj().forEach { (k, v) -> s.upgrades[Upgrade.valueOf(k)] = v.int() }
        s.xp = r["xp"].int()
        (r["rewards"] as Map<*, *>?)?.let { m -> val x = m.obj(); s.lastDailyIndex = x["lastDaily"].int(); s.streak = x["streak"].int(); s.tickets = x["tickets"].int(); s.lastShareDay = x["lastShare"].int() }
        (r["profile"] as Map<*, *>?)?.let { m -> val x = m.obj(); s.profile = StudioProfile(x["name"] as String, x["banner"] as String, x["body"].int(), x["outfit"].int(), x["color"].int()) }
        r["events"].arr().forEach { e -> e.obj().let { s.events += GameEvent(it["d"].int(), it["t"] as String, it["f"] as String?, it["x"] as String) } }
        r["films"].arr().forEach { fo -> val o = fo.obj()
            val f = Film(o["id"] as String, o["title"] as String, o["genre"] as String, o["budget"].lng(), o["seed"].lng(), o["created"].int())
            f.state = FilmState.valueOf(o["state"] as String); f.castCost = o["castCost"].lng()
            f.credits = o["credits"].arr().map { c -> c.arr().let { AssignedCredit(Role.valueOf(it[0] as String), it[1] as String, it[2] as String, it[3].lng()) } }
            f.sceneCosts = o["scenes"].arr().map { c -> c.arr().let { SceneCost(it[0].lng(), it[1].lng(), it[2].lng()) } }
            o["takes"].obj().forEach { (k, v) -> f.takes[k] = v.dbl() }; o["printed"].arr().forEach { f.printed += it.int() }
            (o["cards"] as Map<*, *>?)?.forEach { (k, v) -> f.stageCards[(k as String).toInt()] = v as String }; (o["envs"] as Map<*, *>?)?.forEach { (k, v) -> f.stageEnv[(k as String).toInt()] = v as String }
            (o["breakdowns"] as Map<*, *>?)?.forEach { (k, v) -> f.takeBreakdown[k as String] = v.obj().mapValues { it.value.dbl() } }
            f.spend = o["spend"].lng(); f.cut = o["cut"].dbl(); f.sound = o["sound"].dbl(); f.vfx = o["vfx"].dbl(); f.soundPaid = o["soundPaid"] as Boolean; f.vfxPaid = o["vfxPaid"] as Boolean
            f.baseRate = o["baseRate"].dbl(); f.polish = o["polish"].dbl(); f.efficientBonus = o["eff"].dbl(); f.finalRate = o["finalRate"].dbl(); f.verdict = o["verdict"] as String?
            f.relCentres = o["relCentres"].int(); f.crewPoint = o["crewPoint"].dbl()
            o["campaigns"].arr().forEach { c -> c.arr().let { f.campaigns += Campaign(Channel.valueOf(it[0] as String), it[1].int(), it[2].int(), it[3].dbl(), it[4].lng()) } }
            f.addCentres = o["addCentres"].int(); f.releaseDay = o["releaseDay"].int(); f.releasedDay = o["releasedDay"].int(); f.buzzAtRelease = o["buzz"].dbl(); f.centresFinal = o["centresFinal"].int()
            (o["model"] as Map<*, *>?)?.let { mm -> val m = mm.obj()
                f.model = BoxOfficeModel(m["tier"] as String, m["rateAvg"].dbl(), m["rel"].int(), m["centres"].obj().mapValues { it.value.int() }, m["coll"].obj().mapValues { it.value.dbl() }, m["maxDays"].int(), m["total"].dbl()) }
            f.settledWeeks = o["settledWeeks"].int(); f.theatricalCredited = o["credited"].lng(); f.musicPaid = o["musicPaid"] as Boolean; o["jubilees"].arr().forEach { f.jubileesPaid += it.int() }
            f.forcedOut = o["forced"] as Boolean; f.outDay = o["outDay"].int(); f.profit = o["profit"].lng()
            s.films[f.id] = f }
        return s
    }
}
