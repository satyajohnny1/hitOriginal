package com.hitandfut.producer.bridge

import com.hitandfut.producer.engine.*
import com.hitandfut.producer.game.*

object Protocol { const val VERSION = 2 }

class BridgeError(val code: String, message: String) : Exception(message)

/**
 * Kotlin side of the Unity <-> Kotlin protocol (design §17). One JSON request in, one JSON response out.
 *  - every request carries `protocolVersion`, `type`, `requestId`; unknown fields are ignored; unknown versions fail safely
 *  - a repeated `requestId` returns the cached response and changes nothing (duplicate callbacks never double-charge)
 *  - money is always `Long` rupees; Unity never computes money, scores or state transitions
 */
class GameCoreBridge(
    private val content: GameContent,
    private val nowDay: () -> Int,
    private val persist: (String) -> Unit = {},
    snapshot: String? = null,
    private val parity: ParityConfig = ParityConfig.LEGACY,
) {
    var studio: Studio = snapshot?.let { Snapshot.import(content, it, parity) } ?: Studio(content, parity).also { it.start(nowDay()) }
        private set
    private var rev = 1
    private val cache = object : LinkedHashMap<String, String>() { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, String>?) = size > 512 }
    private val crewById = content.crew.associateBy { it.id }

    private val rooms = setOf("LOT", "OFFICE", "CASTING", "STORYBOARD", "SET", "EDITING", "MARKETING", "PREMIERE", "BOXOFFICE", "VAULT", "UPGRADES")
    private val roomStates = mapOf(
        "CASTING" to setOf(FilmState.DEVELOPING), "STORYBOARD" to setOf(FilmState.READY, FilmState.SHOOTING), "SET" to setOf(FilmState.READY, FilmState.SHOOTING),
        "EDITING" to setOf(FilmState.POST), "MARKETING" to setOf(FilmState.LOCKED, FilmState.PROMO),
        "PREMIERE" to setOf(FilmState.LOCKED, FilmState.PROMO, FilmState.SCHEDULED), "BOXOFFICE" to setOf(FilmState.RUNNING, FilmState.OUT))
    private val mutating = setOf("CREATE_FILM", "SIGN_CONTRACT", "RECORD_CLASSIC_TAKE", "PRINT_STAGE", "SUBMIT_POST", "LOCK_FINAL_CUT", "BOOK_PROMO", "SCHEDULE_RELEASE", "TICK", "FORCE_OUT", "BUY_UPGRADE", "CLAIM_DAILY", "CLAIM_SHARE", "SET_PROFILE", "SET_PAYOUT")

    /** Entry point used by JNI/Unity. Never throws. */
    @Synchronized fun send(json: String): String {
        var requestId = ""; var type = "?"
        try {
            val req = try { Json.parse(json).obj() } catch (e: Exception) { throw BridgeError("BAD_JSON", "request is not valid JSON") }
            requestId = (req["requestId"] as? String)?.takeIf { it.isNotBlank() } ?: throw BridgeError("BAD_REQUEST", "requestId required")
            cache[requestId]?.let { return it }                                                   // idempotent replay
            val v = (req["protocolVersion"] as? Number)?.toInt() ?: throw BridgeError("BAD_REQUEST", "protocolVersion required")
            if (v != Protocol.VERSION) throw BridgeError("UNSUPPORTED_VERSION", "bridge speaks protocol ${Protocol.VERSION}, got $v")
            type = req["type"] as? String ?: throw BridgeError("BAD_REQUEST", "type required")
            val body = handle(type, req)
            val response = JsonOut.write(linkedMapOf<String, Any?>("protocolVersion" to Protocol.VERSION, "type" to "${type}_OK", "requestId" to requestId, "ok" to true) + body)
            cache[requestId] = response
            if (type in mutating) persist(Snapshot.export(studio, ++rev))
            return response
        } catch (e: BridgeError) { return err(requestId, type, e.code, e.message ?: "") }
        catch (e: InsufficientFunds) { return err(requestId, type, "INSUFFICIENT_FUNDS", "need ${e.needed}, have ${e.available}") }
        catch (e: RuleViolation) { return err(requestId, type, "RULE_VIOLATION", e.message ?: "") }
        catch (e: Exception) { return err(requestId, type, "INTERNAL", e.javaClass.simpleName + ": " + (e.message ?: "")) }
    }

    private fun err(requestId: String, type: String, code: String, msg: String): String =
        JsonOut.write(linkedMapOf("protocolVersion" to Protocol.VERSION, "type" to "ERROR", "requestId" to requestId, "ok" to false, "failedType" to type, "code" to code, "message" to msg))

    // ------------------------------------------------------------------ request field helpers
    private fun Map<String, Any?>.s(k: String) = this[k] as? String ?: throw BridgeError("BAD_REQUEST", "$k (string) required")
    private fun Map<String, Any?>.i(k: String) = (this[k] as? Number)?.toInt() ?: throw BridgeError("BAD_REQUEST", "$k (int) required")
    private fun Map<String, Any?>.l(k: String) = (this[k] as? Number)?.toLong() ?: throw BridgeError("BAD_REQUEST", "$k (long) required")
    private fun Map<String, Any?>.d(k: String) = (this[k] as? Number)?.toDouble() ?: throw BridgeError("BAD_REQUEST", "$k (number) required")
    private fun Map<String, Any?>.film() = studio.films[s("filmId")] ?: throw BridgeError("UNKNOWN_FILM", "no film ${this["filmId"]}")
    private inline fun <reified E : Enum<E>> Map<String, Any?>.e(k: String): E = runCatching { enumValueOf<E>(s(k)) }.getOrElse { throw BridgeError("BAD_REQUEST", "$k must be one of ${enumValues<E>().joinToString()}") }

    // ------------------------------------------------------------------ views
    private fun filmView(f: Film) = linkedMapOf<String, Any?>(
        "id" to f.id, "title" to f.title, "genre" to f.genre, "state" to f.state, "budget" to f.budget, "castCost" to f.castCost, "spend" to f.spend,
        "stagesPrinted" to f.printed.toList(), "takes" to f.takes.toMap(), "sceneCosts" to f.sceneCosts.map { listOf(it.a, it.b, it.c) },
        "verdict" to f.verdict, "finalRate" to f.finalRate, "relCentres" to f.relCentres, "releaseDay" to f.releaseDay, "releasedDay" to f.releasedDay,
        "centresFinal" to f.centresFinal, "buzz" to studio.buzz(f, nowDay()), "profit" to f.profit)

    private fun handle(type: String, r: Map<String, Any?>): Map<String, Any?> {
        val day = nowDay()
        return when (type) {
            "HELLO" -> mapOf("engineVersion" to EngineInfo.VERSION, "snapshotSchema" to Snapshot.SCHEMA, "day" to day, "contentFilms" to content.crew.size)
            "GET_SNAPSHOT" -> mapOf("day" to day, "date" to GameClock(0).date(day).let { mapOf("year" to it.year, "month" to it.month, "day" to it.dayOfMonth) },
                "wallet" to studio.balance(), "level" to studio.level(), "xp" to studio.xp, "productionSlots" to studio.productionSlots(),
                "films" to studio.films.values.map(::filmView), "events" to studio.events.takeLast(20).map { mapOf("day" to it.day, "type" to it.type, "film" to it.filmId, "text" to it.text) })
            "ENTER_ROOM" -> {
                val room = r.s("roomId"); if (room !in rooms) throw BridgeError("BAD_REQUEST", "unknown room $room")
                val needs = roomStates[room]
                val film = if (needs != null || r["filmId"] != null) r.film() else null
                if (needs != null && film!!.state !in needs) throw BridgeError("ROOM_NOT_AVAILABLE", "$room is not available while the film is ${film.state}")
                mapOf("roomId" to room, "film" to film?.let(::filmView))
            }
            "EXIT_ROOM" -> mapOf("roomId" to r.s("roomId"))
            "CREATE_FILM" -> mapOf("film" to filmView(studio.createFilm(r.s("filmId"), r.s("title"), r.s("genre"), r.l("budget"), r.l("seed"), day)))
            "CAST_QUERY" -> castQuery(r, day)
            "SIGN_CONTRACT" -> {
                val picks = (r["credits"] as? List<*> ?: throw BridgeError("BAD_REQUEST", "credits required")).map { c ->
                    val m = c as? Map<*, *> ?: throw BridgeError("BAD_REQUEST", "credit must be an object")
                    @Suppress("UNCHECKED_CAST") val mm = m as Map<String, Any?>
                    CastCredit(mm.e<Role>("role"), mm.s("crewId"), mm["primary"] == true)
                }
                mapOf("film" to filmView(studio.signContract(r.s("filmId"), picks, day)))
            }
            "RECORD_CLASSIC_TAKE" -> {
                val f = r.film(); val stage = r.i("stage"); val attempt = r.s("attempt").firstOrNull() ?: throw BridgeError("BAD_REQUEST", "attempt")
                val rating = f.takes["$stage:$attempt"] ?: studio.economy.rollClassic(attempt, SeededRng(f.seed * 131 + stage * 7 + attempt.code))
                studio.recordTake(f.id, stage, attempt, rating, day)
                mapOf("rating" to rating, "cost" to f.cost(stage, attempt), "best" to f.best(stage), "wallet" to studio.balance(), "film" to filmView(f))
            }
            "PRINT_STAGE" -> mapOf("film" to filmView(studio.printStage(r.s("filmId"), r.i("stage"))))
            "SUBMIT_POST" -> mapOf("film" to filmView(studio.submitPost(r.s("filmId"), r.d("cut"), r.d("sound"), r.d("vfx"), r.l("soundCost"), r.l("vfxCost"), day)))
            "LOCK_FINAL_CUT" -> mapOf("film" to filmView(studio.lockFinalCut(r.s("filmId"), day)).also { })
            "BOOK_PROMO" -> { val c = studio.bookPromo(r.s("filmId"), r.e<Channel>("channel"), r.l("spend"), r.i("durationDays"), r.d("quality"), day)
                mapOf("plannedBuzz" to c.plannedBuzz, "film" to filmView(r.film())) }
            "SCHEDULE_RELEASE" -> mapOf("film" to filmView(studio.scheduleRelease(r.s("filmId"), r.i("releaseDay"), r.i("addCentres"), day)))
            "TICK" -> { val ev = studio.tick(day); mapOf("day" to day, "wallet" to studio.balance(), "events" to ev.map { mapOf("day" to it.day, "type" to it.type, "film" to it.filmId, "text" to it.text) }) }
            "GET_RUN_STATE" -> {
                val f = r.film(); val m = f.model ?: throw BridgeError("RULE_VIOLATION", "film has no release model yet")
                if (f.state != FilmState.RUNNING && f.state != FilmState.OUT) throw BridgeError("RULE_VIOLATION", "film is ${f.state}")
                val run = day - f.releasedDay; val st = studio.boxOffice.runState(m, if (f.state == FilmState.OUT) m.maxDays else run)
                mapOf("runDay" to run, "maxDays" to m.maxDays, "collection" to st.collection, "centres" to st.centres, "ended" to st.ended,
                    "nextSettlementInDays" to if (f.state == FilmState.RUNNING) 7 - (run % 7) else 0, "credited" to f.theatricalCredited, "film" to filmView(f))
            }
            "FORCE_OUT" -> mapOf("film" to filmView(studio.forceOut(r.s("filmId"), day)), "wallet" to studio.balance())
            "BUY_UPGRADE" -> mapOf("level" to studio.buyUpgrade(r.e<Upgrade>("upgrade"), day), "wallet" to studio.balance())
            "CLAIM_DAILY" -> { val amt = studio.claimDaily(day); mapOf("amount" to amt, "streak" to studio.streak, "tickets" to studio.tickets, "wallet" to studio.balance()) }
            "CLAIM_SHARE" -> mapOf("amount" to studio.claimShare(day), "wallet" to studio.balance())
            "SET_PROFILE" -> { studio.profile = StudioProfile(r.s("name").take(40), r.s("banner").take(60), r.i("avatarBody"), r.i("outfit"), r.i("bannerColor")); mapOf("name" to studio.profile.name, "banner" to studio.profile.banner) }
            "SET_PAYOUT" -> { studio.payout = r.e<Payout>("mode"); mapOf("mode" to studio.payout) }
            "START_SHOOTING", "TAKE_COMPLETED" -> throw BridgeError("NOT_IMPLEMENTED", "Direct-mode shooting arrives with Phase 6; use RECORD_CLASSIC_TAKE")
            else -> throw BridgeError("UNKNOWN_TYPE", "unknown message type $type")
        }
    }

    private fun castQuery(r: Map<String, Any?>, day: Int): Map<String, Any?> {
        val role = r.e<Role>("role"); val limit = ((r["limit"] as? Number)?.toInt() ?: 20).coerceIn(1, 100)
        val onlyAvail = r["availableOnly"] != false
        val sort = r["sort"] as? String ?: "rating"
        val rows = content.crew.filter { it.role == role.name }.map { m ->
            val rt = studio.crewRuntime(m.id)
            linkedMapOf<String, Any?>("id" to m.id, "name" to m.name, "grade" to m.grade, "rate" to Math.round(rt.rate), "rating" to rt.rating, "films" to rt.films,
                "pl" to rt.plTotal, "available" to (rt.bookedUntilDay <= day), "bookedUntilDay" to rt.bookedUntilDay)
        }.filter { !onlyAvail || it["available"] == true }
        val sorted = when (sort) { "rate" -> rows.sortedBy { it["rate"] as Long }; "name" -> rows.sortedBy { it["name"] as String }; else -> rows.sortedByDescending { it["rating"] as Double } }
        return mapOf("role" to role, "total" to rows.size, "candidates" to sorted.take(limit))
    }

    fun snapshotJson(): String = Snapshot.export(studio, rev)

    /** Read access for in-process native screens (the Data Hub); serialised with `send`. */
    @Synchronized fun <T> read(block: (Studio, Int) -> T): T = block(studio, nowDay())
}

/** Process-wide holder used by the Android plugin / JNI (`GameCoreBridgeHost.send(json)`). */
object GameCoreBridgeHost {
    @Volatile private var bridge: GameCoreBridge? = null
    @JvmStatic fun install(b: GameCoreBridge) { bridge = b }
    @JvmStatic fun isInstalled(): Boolean = bridge != null
    @Volatile private var pendingRoom: String? = null
    /** The Data Hub asks Unity to walk to a room (e.g. from a pipeline row); Unity reads it when it resumes. */
    @JvmStatic fun setPendingRoom(room: String, filmId: String?) { pendingRoom = JsonOut.write(mapOf("roomId" to room, "filmId" to filmId)) }
    @JvmStatic fun consumePendingRoom(): String { val p = pendingRoom ?: "{}"; pendingRoom = null; return p }
    fun <T> read(block: (Studio, Int) -> T): T? = bridge?.read(block)
    @JvmStatic fun send(json: String): String = bridge?.send(json)
        ?: JsonOut.write(mapOf("protocolVersion" to Protocol.VERSION, "type" to "ERROR", "ok" to false, "code" to "NOT_INITIALISED", "message" to "GameCoreBridgeHost.install() has not run"))
}
