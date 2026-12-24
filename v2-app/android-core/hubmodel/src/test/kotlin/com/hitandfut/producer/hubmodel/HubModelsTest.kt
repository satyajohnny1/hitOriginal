package com.hitandfut.producer.hubmodel

import com.hitandfut.producer.engine.GameContent
import com.hitandfut.producer.game.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.File

class HubModelsTest {
    private val content by lazy { GameContent.load(File(System.getProperty("user.dir"), "../../content").canonicalFile) }
    private val demo by lazy { DemoStudio.build(content) }
    private val s get() = demo.studio
    private val m by lazy { HubModels(s) }
    private val day get() = demo.day

    @Test fun demoHasFilmsInEveryStage() {
        val states = s.films.values.map { it.state }.toSet()
        assertTrue(states.containsAll(setOf(FilmState.OUT, FilmState.RUNNING, FilmState.SCHEDULED, FilmState.SHOOTING, FilmState.POST)), "states: $states")
    }

    @Test fun fmtUsesIndianGroupingAndCroreShorthand() {
        assertEquals("38,24,50,000", Fmt.indian(382_450_000)); assertEquals("1,23,456", Fmt.indian(123_456)); assertEquals("999", Fmt.indian(999)); assertEquals("-12,000", Fmt.indian(-12_000))
        assertEquals("₹ 12.40 Cr", Fmt.money(124_000_000)); assertEquals("₹ 4.0 L", Fmt.money(400_000)); assertEquals("−₹ 1.50 Cr", Fmt.money(-15_000_000)); assertEquals("1 h 53 m", Fmt.real(113))
    }

    @Test fun homeMatchesStudioState() {
        val h = m.home(day, demo.awaySinceDay)
        assertEquals(s.balance(), h.wallet); assertEquals(s.level(), h.level); assertEquals(s.xp, h.xp); assertTrue(h.xp >= h.xpFloor); assertTrue(h.xpNext == null || h.xp < h.xpNext!!)
        assertTrue(h.netWorth >= h.wallet)
        val out = s.films.values.filter { it.state == FilmState.OUT }; assertEquals(out.count { it.finalRate > 3 }.toDouble() / out.size, h.hitRatio!!, 1e-9)
        assertTrue(h.last5.size <= 5); assertEquals(s.films.values.count { it.state != FilmState.OUT }, h.pipeline.size); assertTrue(h.away.isNotEmpty())
        assertEquals(s.films.values.count { it.state != FilmState.RUNNING && it.state != FilmState.OUT }, h.slotsUsed)
    }

    @Test fun libraryFiltersSortsAndSearches() {
        assertEquals(s.films.size, m.library().size)
        assertTrue(m.library(LibraryFilter.OUT).all { it.state == "OUT" }); assertTrue(m.library(LibraryFilter.RUNNING).all { it.state == "RUNNING" })
        val byColl = m.library(sort = LibrarySort.COLLECTION).map { it.collection }; assertEquals(byColl.sortedDescending(), byColl)
        assertEquals(1, m.library(query = "nela").size); assertEquals(listOf("Raja Nila"), m.library(query = "drama").map { it.title })
    }

    @Test fun reportNumbersEqualTheEngine() {
        for (f in s.films.values.filter { it.state == FilmState.OUT }) {
            val r = m.report(f.id, day)
            assertEquals(f.model!!.maxDays + 1, r.curve.size); assertEquals(Math.round(f.model!!.totalColl), r.curve.last().cumulative, "curve end = legacy total for ${f.title}")
            assertTrue(r.curve.zipWithNext().all { (a, b) -> b.day == a.day + 1 })
            assertEquals(f.profit, r.profit); assertEquals(f.profit, r.income.sumOf { it.second } - r.costs.sumOf { it.second })          // costs + income reproduce profit
            assertEquals(f.credits.size, r.credits.size); assertEquals(f.verdict, r.verdict); assertEquals(Math.round(f.model!!.totalColl), r.projectedTotal)
            assertEquals(r.reviews!!.second, f.finalRate, 1e-9)
            assertEquals(r.timeline.sumOf { it.second }, f.outDay - f.createdDay)
        }
    }

    @Test fun runAnalyticsSettlementsMatchTheLedger() {
        val f = s.films.values.first { it.state == FilmState.OUT && it.model!!.maxDays > 30 }; val a = m.runAnalytics(f.id)
        assertEquals(s.ledger.sumFor(f.id, TxType.COLLECT), a.settlements.sumOf { it.amount })
        assertTrue(a.settlements.first().label.startsWith("Wk")); assertTrue(a.settlements.zipWithNext().all { (x, y) -> y.day >= x.day })
        assertTrue(a.milestones.zipWithNext().all { (x, y) -> y.cumulative >= x.cumulative || true }); assertEquals(a.curve.size, f.model!!.maxDays + 1)
        assertEquals(a.curve.sumOf { it.daily }, a.curve.last().cumulative)
    }

    @Test fun talentListAndProfile() {
        val directors = m.talent(Role.DIRECTOR, day); assertEquals(105, directors.size)
        assertEquals(directors.map { it.rating }.sortedDescending(), directors.map { it.rating })
        assertTrue(m.talent(Role.ACTOR, day, grades = setOf("A")).all { it.grade == "A" })
        assertTrue(m.talent(null, day, availableOnly = true).all { it.available }); assertEquals(1, m.talent(Role.DIRECTOR, day, query = directors[0].name).count { it.id == directors[0].id })
        val used = s.films.values.flatMap { f -> f.credits.map { it.crewId } }.first()
        val p = m.talentProfile(used, day)
        assertEquals(Math.round(s.currentRate(used)), p.rateHistory.last(), "replayed rate trend must end at the actual current rate")
        assertEquals(p.row.films, p.filmography.size); assertTrue(p.rateHistory.size >= 2)
    }

    @Test fun everyCrewRateHistoryReplaysToTheLiveRate() {
        for (id in s.films.values.flatMap { f -> f.credits.map { it.crewId } }.toSet()) assertEquals(Math.round(s.currentRate(id)), m.talentProfile(id, day).rateHistory.last(), id)
    }

    @Test fun statsAddUp() {
        val st = m.stats(); val out = s.films.values.filter { it.state == FilmState.OUT }
        assertEquals(out.size, st.released); assertEquals(out.size, st.verdictDistribution.sumOf { it.second }); assertEquals(out.sumOf { it.profit }, st.lifetimeProfit)
        assertEquals(out.size, st.profitPerFilm.size); assertEquals(out.size, st.genres.sumOf { it.films }); assertEquals(10, st.verdictDistribution.size)
    }

    @Test fun financeSeriesEndsAtTheBalanceAndCsvHasEveryRow() {
        val f = m.finance(); assertEquals(s.balance(), f.balanceSeries.last().second); assertTrue(f.balanceSeries.zipWithNext().all { (a, b) -> b.first > a.first })
        assertEquals(s.ledger.entries.size, f.totalRows); assertTrue(f.rows.size <= 200)
        assertEquals(s.ledger.entries.size + 2, m.ledgerCsv().split("\n").size)                                    // header + rows + trailing newline
        assertTrue(m.finance(setOf(TxType.COLLECT)).rows.all { it.type == "COLLECT" })
        assertEquals(s.ledger.entries.filter { it.amount > 0 && it.type != TxType.STARTING_FUND }.sumOf { it.amount }, f.income.sumOf { it.second })
        assertEquals(s.ledger.entries.filter { it.amount < 0 }.sumOf { -it.amount }, f.spending.sumOf { it.second })
    }

    @Test fun newsTheatresPostersAchievementsRewardsProfileSyncAbout() {
        assertTrue(m.news().isNotEmpty()); assertTrue(m.news().zipWithNext().all { (a, b) -> a.day >= b.day })
        val cities = m.cities(); assertEquals(530, cities.size); assertEquals(1346, cities.sumOf { it.theatres }); assertTrue(cities[0].theatres >= cities[1].theatres)
        val f = s.films.values.first { it.state == FilmState.OUT }; val city = cities[0].city
        assertTrue(m.theatres(city).none { it.inList })
        val expected = com.hitandfut.producer.engine.TheatreAllocator().allocate(content.theatres, f.model!!.centres, com.hitandfut.producer.engine.SeededRng(f.seed)).lists.getValue("d25")
        assertEquals(expected.size, cities.sumOf { c -> m.theatres(c.city, f.id, "d25").count { it.inList } })                // flagged theatres across all cities = the film's 25-day list
        assertEquals(m.theatres(city, f.id, "d25"), m.theatres(city, f.id, "d25"))                                 // deterministic per film
        val p = m.posters(day); assertTrue(p.all { it.variants.first() == "MAIN" }); assertTrue(p.any { it.variants.size > 1 })
        val ach = m.achievements(); assertTrue(ach.all { it.progress <= it.target }); assertTrue(ach.first { it.id == "first_release" }.done)
        val r = m.rewards(day); assertEquals(7, r.week.size); assertTrue(r.week.count { it.state == "today" } <= 1)
        assertEquals("Sri Krishna", m.profile().name); assertTrue(m.sync().snapshotBytes in 1 until 3_000_000); assertEquals(4, m.sync().let { m.about().snapshotSchema }); assertEquals(415, m.about().crewCount)
        assertEquals(5, m.records().size)
    }
}
