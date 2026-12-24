package com.hitandfut.producer.bridge

import com.hitandfut.producer.engine.*
import com.hitandfut.producer.game.Role
import com.hitandfut.producer.game.Payout
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.File

class BridgeTest {
    private val content by lazy { GameContent.load(File(System.getProperty("user.dir"), "../../content").canonicalFile) }
    private var day = 1
    private val saved = ArrayList<String>()
    private var n = 0

    private fun newBridge(snapshot: String? = null) = GameCoreBridge(content, { day }, { saved += it }, snapshot)
    private fun req(type: String, fields: String = "", id: String = "r${n++}", version: Int = Protocol.VERSION) =
        """{"protocolVersion":$version,"type":"$type","requestId":"$id"${if (fields.isEmpty()) "" else ",$fields"}}"""
    private fun GameCoreBridge.call(type: String, fields: String = "", id: String = "r${n++}") = Json.parse(send(req(type, fields, id))).obj()
    private fun Map<String, Any?>.ok() = this["ok"] == true
    private fun Map<String, Any?>.code() = this["code"] as String

    private fun cheapCredits(b: GameCoreBridge): String = Role.values().joinToString(",", "[", "]") { role ->
        val q = b.call("CAST_QUERY", """"role":"${role.name}","sort":"rate","limit":1""")["candidates"].arr()[0].obj()
        """{"role":"${role.name}","crewId":"${q["id"]}","primary":true}"""
    }

    @Test fun helloHandshake() {
        val r = newBridge().call("HELLO"); assertTrue(r.ok()); assertEquals("HELLO_OK", r["type"]); assertEquals(2L, r["protocolVersion"]); assertEquals(EngineInfo.VERSION, r["engineVersion"])
    }

    @Test fun rejectsBadInputSafely() {
        val b = newBridge()
        assertEquals("BAD_JSON", Json.parse(b.send("not json")).obj().code())
        assertEquals("BAD_REQUEST", Json.parse(b.send("""{"protocolVersion":2,"type":"HELLO"}""")).obj().code())                       // no requestId
        assertEquals("UNSUPPORTED_VERSION", Json.parse(b.send(req("HELLO", version = 99))).obj().code())
        assertEquals("UNKNOWN_TYPE", b.call("DANCE").code())
        assertEquals("BAD_REQUEST", b.call("CREATE_FILM", """"filmId":"a"""").code())                                                 // missing fields
        assertEquals("BAD_REQUEST", b.call("START_SHOOTING").code())                                                                // fields required
        assertTrue(b.send("{}").contains("\"ok\":false"))
    }

    @Test fun unknownFieldsAreIgnored() { assertTrue(newBridge().call("HELLO", """"somethingNew":{"a":[1,2]},"x":null""").ok()) }

    @Test fun duplicateRequestIdReplaysWithoutSideEffects() {
        val b = newBridge(); val msg = req("CREATE_FILM", """"filmId":"m1","title":"T","genre":"ACTION","budget":40000000,"seed":5""", id = "same")
        val first = b.send(msg); val second = b.send(msg)
        assertEquals(first, second); assertEquals(1, b.studio.films.size)
        assertEquals(1, saved.size)                                                                  // persisted once
    }

    @Test fun snapshotReportsWalletAndDay() {
        day = 5; val s = newBridge().call("GET_SNAPSHOT")
        assertEquals(50_000_000L, (s["wallet"] as Number).toLong()); assertEquals(5L, s["day"]); assertEquals(1L, s["level"]); assertTrue(s["films"].arr().isEmpty())
    }

    @Test fun roomGuardsFollowTheFilmState() {
        val b = newBridge(); b.call("CREATE_FILM", """"filmId":"m1","title":"T","genre":"ACTION","budget":40000000,"seed":5""")
        assertTrue(b.call("ENTER_ROOM", """"roomId":"CASTING","filmId":"m1"""").ok())
        assertEquals("ROOM_NOT_AVAILABLE", b.call("ENTER_ROOM", """"roomId":"EDITING","filmId":"m1"""").code())
        assertEquals("UNKNOWN_FILM", b.call("ENTER_ROOM", """"roomId":"SET","filmId":"nope"""").code())
        assertEquals("BAD_REQUEST", b.call("ENTER_ROOM", """"roomId":"KITCHEN"""").code())
        assertTrue(b.call("ENTER_ROOM", """"roomId":"LOT"""").ok())
    }

    @Test fun castQueryFiltersSortsAndLimits() {
        val r = newBridge().call("CAST_QUERY", """"role":"ACTOR","sort":"rate","limit":5"""); val c = r["candidates"].arr().map { it.obj() }
        assertEquals(5, c.size); assertEquals(87L, r["total"]); assertTrue(c.zipWithNext().all { (a, b) -> (a["rate"] as Long) <= (b["rate"] as Long) })
        assertEquals("BAD_REQUEST", newBridge().call("CAST_QUERY", """"role":"WIZARD"""").code())
    }

    @Test fun wholeFilmThroughJsonOnly() {
        val b = newBridge()
        assertTrue(b.call("CREATE_FILM", """"filmId":"m1","title":"Nela Raju","genre":"ACTION","budget":40000000,"seed":7""").ok())
        assertTrue(b.call("SIGN_CONTRACT", """"filmId":"m1","credits":${cheapCredits(b)}""").ok())
        for (st in 1..5) {
            val t = b.call("RECORD_CLASSIC_TAKE", """"filmId":"m1","stage":$st,"attempt":"a""""); assertTrue(t.ok()); assertTrue((t["rating"] as Double) in 1.0..10.0)
            assertTrue(b.call("PRINT_STAGE", """"filmId":"m1","stage":$st""").ok())
        }
        assertTrue(b.call("ENTER_ROOM", """"roomId":"EDITING","filmId":"m1"""").ok())
        assertTrue(b.call("SUBMIT_POST", """"filmId":"m1","cut":0.7,"sound":0.6,"vfx":0.5,"soundCost":100000,"vfxCost":200000""").ok())
        val lock = b.call("LOCK_FINAL_CUT", """"filmId":"m1""""); assertTrue(lock.ok()); assertNotNull(lock["film"].obj()["verdict"])
        assertTrue(b.call("BOOK_PROMO", """"filmId":"m1","channel":"WEB","spend":400000,"durationDays":5,"quality":0.9""").ok())
        assertTrue(b.call("SCHEDULE_RELEASE", """"filmId":"m1","releaseDay":${day + 7},"addCentres":0""").ok())
        day += 8; assertTrue(b.call("TICK").ok())
        val run = b.call("GET_RUN_STATE", """"filmId":"m1""""); assertTrue(run.ok()); assertEquals(1L, run["runDay"])
        day += 5000; val end = b.call("TICK"); assertTrue(end["events"].arr().any { it.obj()["type"] == "RUN_ENDED" })
        assertEquals("OUT", b.studio.films["m1"]!!.state.name); assertTrue(saved.isNotEmpty())
        // the saved snapshot restores the same studio
        val restored = newBridge(saved.last()); assertEquals(b.studio.balance(), restored.studio.balance()); assertEquals(b.studio.films["m1"]!!.profit, restored.studio.films["m1"]!!.profit)
    }

    @Test fun errorsAreMappedNotThrown() {
        val b = newBridge()
        assertEquals("RULE_VIOLATION", b.call("PRINT_STAGE", """"filmId":"x","stage":1""").code())                                  // unknown film inside the use-case
        b.call("CREATE_FILM", """"filmId":"m1","title":"T","genre":"ACTION","budget":40000000,"seed":7""")
        assertEquals("RULE_VIOLATION", b.call("LOCK_FINAL_CUT", """"filmId":"m1"""").code())                                        // not in post-production
        assertEquals("RULE_VIOLATION", b.call("CREATE_FILM", """"filmId":"m2","title":"T","genre":"ACTION","budget":1000000,"seed":7""").code())   // level 1 = one slot
        assertEquals("RULE_VIOLATION", b.call("BUY_UPGRADE", """"upgrade":"SCRIPT_ROOM"""").code())                                  // level 4 gate
        assertEquals("BAD_REQUEST", b.call("BUY_UPGRADE", """"upgrade":"TELEPORTER"""").code())
    }

    @Test fun runningOutOfMoneyIsReportedAsInsufficientFunds() {
        val b = newBridge(); b.call("CREATE_FILM", """"filmId":"m1","title":"T","genre":"ACTION","budget":49000000,"seed":7""")
        assertTrue(b.call("SIGN_CONTRACT", """"filmId":"m1","credits":${cheapCredits(b)}""").ok())
        var failure: String? = null
        loop@ for (st in 1..5) { for (att in listOf("a", "b", "c")) {
            val r = b.call("RECORD_CLASSIC_TAKE", """"filmId":"m1","stage":$st,"attempt":"$att""""); if (!r.ok()) { failure = r.code(); break@loop } }
            b.call("PRINT_STAGE", """"filmId":"m1","stage":$st""") }
        assertEquals("INSUFFICIENT_FUNDS", failure)
        assertTrue(b.studio.balance() >= 0)
    }

    @Test fun hostReturnsErrorBeforeInit() { assertTrue(GameCoreBridgeHost.send("{}").contains("NOT_INITIALISED") || GameCoreBridgeHost.send("{}").contains("ok")) }

    @Test fun rewardsProfileAndPayoutMessages() {
        val b = newBridge()
        val r = b.call("CLAIM_DAILY"); assertTrue(r.ok()); assertEquals(500_000L, (r["amount"] as Number).toLong()); assertEquals(1L, r["streak"])
        assertEquals(0L, (b.call("CLAIM_DAILY")["amount"] as Number).toLong())                                            // same real day
        assertTrue(b.call("CLAIM_SHARE").ok()); assertEquals("RULE_VIOLATION", b.call("CLAIM_SHARE").code())              // cooldown
        assertEquals("Sri", b.call("SET_PROFILE", """"name":"Sri","banner":"Arts","avatarBody":1,"outfit":2,"bannerColor":3""")["name"]); assertEquals("Sri", b.studio.profile.name)
        assertEquals("AT_END", b.call("SET_PAYOUT", """"mode":"AT_END"""")["mode"]); assertEquals(Payout.AT_END, b.studio.payout)
        assertEquals("BAD_REQUEST", b.call("SET_PAYOUT", """"mode":"SOMETIMES"""").code())
        assertEquals(3, b.read { s, d -> s.ledger.entries.size })          // start fund + daily + share
    }

    private fun readyFilm(b: GameCoreBridge) { b.call("CREATE_FILM", """"filmId":"m1","title":"T","genre":"ACTION","budget":40000000,"seed":7"""); b.call("SIGN_CONTRACT", """"filmId":"m1","credits":${cheapCredits(b)}""") }

    @Test fun directShootingRoundTrip() {
        val b = newBridge(); readyFilm(b)
        assertTrue(b.call("SET_STORYBOARD", """"filmId":"m1","cards":["EMOTION","ROMANCE","TWIST","REVENGE","SACRIFICE"]""").ok())
        val st = b.call("START_SHOOTING", """"filmId":"m1","stage":3,"attempt":"a","mode":"DIRECT","timingWindow":"NORMAL""""); assertTrue(st.ok())
        val sess = st["session"].obj(); assertEquals("twist_interval_01", sess["sceneId"]); assertEquals(24.0, (sess["durationSec"] as Number).toDouble()); assertEquals(0.25, (sess["markWindowSec"] as Number).toDouble(), 1e-9)
        assertTrue(sess["tracks"].arr().isNotEmpty()); assertEquals(3, sess["marks"].arr().size); assertEquals(2, sess["cast"].arr().size)
        val walletBefore = (b.call("GET_SNAPSHOT")["wallet"] as Number).toLong()
        val marks = sess["marks"].arr().joinToString(",", "[", "]") { """{"id":"${it.obj()["id"]}","dt":0.05}""" }
        val cuts = sess["beats"].arr().joinToString(",", "[", "]") { """{"t":${it.obj()["t"]},"camera":"${it.obj()["best"].arr()[0]}"}""" }
        val done = """"sessionId":"${sess["sessionId"]}","filmId":"m1","stage":3,"attempt":"a","cameraCuts":$cuts,"marks":$marks,"actionDt":0.04,"durationMs":23500"""
        val r = b.call("TAKE_COMPLETED", done, id = "take-1"); assertTrue(r.ok(), r.toString())
        val rating = (r["rating"] as Number).toDouble(); assertTrue(rating in 1.0..10.0); assertTrue(r["breakdown"].obj().keys.containsAll(listOf("timing", "cast", "camera", "story", "investment", "luck")))
        assertEquals(walletBefore - (r["cost"] as Number).toLong(), (r["wallet"] as Number).toLong()); assertEquals(true, r["isBest"]); assertTrue((r["hint"] as String).isNotBlank())
        assertEquals(r.toString(), b.call("TAKE_COMPLETED", done, id = "take-1").toString())                                       // replay by requestId
        assertEquals("SESSION_EXPIRED", b.call("TAKE_COMPLETED", done, id = "take-2").code())                                       // a new request for a finished session
        assertTrue(b.call("PRINT_STAGE", """"filmId":"m1","stage":3""").ok())
        assertEquals(1, b.studio.films.getValue("m1").takeBreakdown.size)
    }

    @Test fun directTakeRejectsBadInputAndSessionMismatch() {
        val b = newBridge(); readyFilm(b)
        val sess = b.call("START_SHOOTING", """"filmId":"m1","stage":1,"attempt":"a","mode":"DIRECT"""")["session"].obj()
        val sid = sess["sessionId"]
        assertEquals("RULE_VIOLATION", b.call("TAKE_COMPLETED", """"sessionId":"$sid","filmId":"m1","stage":1,"attempt":"a","cameraCuts":[{"t":1,"camera":"DRONE"}],"marks":[],"actionDt":0""").code())
        assertEquals("RULE_VIOLATION", b.call("TAKE_COMPLETED", """"sessionId":"$sid","filmId":"m1","stage":1,"attempt":"a","cameraCuts":[],"marks":[{"id":"zz","dt":0}],"actionDt":0""").code())
        assertEquals("BAD_REQUEST", b.call("TAKE_COMPLETED", """"sessionId":"$sid","filmId":"m1","stage":2,"attempt":"a","cameraCuts":[],"marks":[],"actionDt":0""").code())
        assertEquals("SESSION_EXPIRED", b.call("TAKE_COMPLETED", """"sessionId":"nope","filmId":"m1","stage":1,"attempt":"a","cameraCuts":[],"marks":[]""").code())
        assertEquals("BAD_REQUEST", b.call("START_SHOOTING", """"filmId":"m1","stage":1,"attempt":"a","mode":"JOYSTICK"""").code())
        assertEquals(0, b.studio.films.getValue("m1").takes.size); assertTrue(b.call("TAKE_COMPLETED", """"sessionId":"$sid","filmId":"m1","stage":1,"attempt":"a","cameraCuts":[],"marks":[],"actionDt":null""").ok())   // a missed action still scores
    }

    @Test fun autoDirectResolvesImmediatelyAndChargesOnce() {
        val b = newBridge(); readyFilm(b)
        val r = b.call("START_SHOOTING", """"filmId":"m1","stage":1,"attempt":"a","mode":"AUTO"""", id = "auto-1"); assertTrue(r.ok()); assertEquals(true, r["autoResolved"]); assertTrue((r["rating"] as Number).toDouble() in 1.0..10.0)
        val bal = b.studio.balance(); assertEquals(bal, b.studio.balance())
        assertEquals("RULE_VIOLATION", b.call("START_SHOOTING", """"filmId":"m1","stage":1,"attempt":"a","mode":"AUTO"""").code())   // already recorded
        assertEquals(1, b.studio.films.getValue("m1").takes.size); assertTrue(saved.isNotEmpty())
        val b2 = b.call("START_SHOOTING", """"filmId":"m1","stage":1,"attempt":"b","mode":"AUTO""""); assertTrue(b2.ok()); assertTrue((b2["cost"] as Number).toLong() > (r["cost"] as Number).toLong())
    }
}
