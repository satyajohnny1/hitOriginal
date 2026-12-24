package com.hitandfut.producer.bridge

import com.hitandfut.producer.engine.*
import com.hitandfut.producer.game.Role
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Contract test: the JSON the bridge emits is written to docs/protocol/examples and committed. The C# tests in the Unity package parse the
 * same files, so a protocol change that is not reflected on both sides fails a test. Regenerate with UPDATE_PROTOCOL_EXAMPLES=1.
 */
class ProtocolExamplesTest {
    private val content by lazy { GameContent.load(File(System.getProperty("user.dir"), "../../content").canonicalFile) }
    private val dir = File(System.getProperty("user.dir"), "../../docs/protocol/examples").canonicalFile
    private val update = System.getenv("UPDATE_PROTOCOL_EXAMPLES") == "1"

    private fun check(name: String, request: String, response: String) {
        val text = "// request\n$request\n// response\n$response\n"
        val f = File(dir, "$name.txt")
        if (update) { dir.mkdirs(); f.writeText(text) } else { assertTrue(f.exists(), "missing example $name — run with UPDATE_PROTOCOL_EXAMPLES=1"); assertEquals(f.readText(), text, "protocol example $name changed; regenerate and update the C# DTOs") }
    }

    @Test fun examples() {
        val b = GameCoreBridge(content, { 12 }); fun q(t: String, id: String, f: String = "") = """{"protocolVersion":2,"type":"$t","requestId":"$id"${if (f.isEmpty()) "" else ",$f"}}"""
        fun ex(name: String, t: String, f: String = "") { val r = q(t, name, f); check(name, r, b.send(r)) }
        ex("hello", "HELLO")
        ex("snapshot-empty", "GET_SNAPSHOT")
        ex("create-film", "CREATE_FILM", """"filmId":"m1","title":"Nela Raju","genre":"ACTION","budget":40000000,"seed":7""")
        val cast = q("CAST_QUERY", "cast-query", """"role":"DIRECTOR","sort":"rate","limit":2"""); check("cast-query", cast, b.send(cast))
        val badVersion = """{"protocolVersion":99,"type":"HELLO","requestId":"bad-version"}"""; check("error-unsupported-version", badVersion, b.send(badVersion))
        val rule = q("LOCK_FINAL_CUT", "error-rule", """"filmId":"m1""""); check("error-rule-violation", rule, b.send(rule))
        val creds = Role.values().joinToString(",", "[", "]") { r -> val m = content.crew.filter { it.role == r.name }.minByOrNull { it.baseRate }!!; """{"role":"${r.name}","crewId":"${m.id}","primary":true}""" }
        val sign = q("SIGN_CONTRACT", "sign", """"filmId":"m1","credits":$creds"""); check("sign-contract", sign, b.send(sign))
        val board = q("SET_STORYBOARD", "storyboard", """"filmId":"m1","cards":["EMOTION","ROMANCE","TWIST","REVENGE","SACRIFICE"]"""); check("set-storyboard", board, b.send(board))
        val start = q("START_SHOOTING", "start-shooting", """"filmId":"m1","stage":3,"attempt":"a","mode":"DIRECT","timingWindow":"NORMAL""""); val startResp = b.send(start); check("start-shooting", start, startResp)
        val sess = Json.parse(startResp).obj()["session"].obj()
        val cuts = sess["beats"].arr().joinToString(",", "[", "]") { """{"t":${it.obj()["t"]},"camera":"${it.obj()["best"].arr()[0]}"}""" }; val marks = sess["marks"].arr().joinToString(",", "[", "]") { """{"id":"${it.obj()["id"]}","dt":0.05}""" }
        val done = q("TAKE_COMPLETED", "take-completed", """"sessionId":"${sess["sessionId"]}","filmId":"m1","stage":3,"attempt":"a","cameraCuts":$cuts,"marks":$marks,"actionDt":0.04,"durationMs":23500"""); check("take-completed", done, b.send(done))
        val auto = q("START_SHOOTING", "start-auto", """"filmId":"m1","stage":1,"attempt":"a","mode":"AUTO""""); check("start-shooting-auto", auto, b.send(auto))
        val take = q("RECORD_CLASSIC_TAKE", "take", """"filmId":"m1","stage":2,"attempt":"a""""); check("classic-take", take, b.send(take))
    }
}
