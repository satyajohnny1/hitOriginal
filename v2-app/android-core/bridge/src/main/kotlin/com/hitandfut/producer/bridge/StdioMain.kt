package com.hitandfut.producer.bridge

import com.hitandfut.producer.engine.GameContent
import com.hitandfut.producer.game.GameClock
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * Desktop host for the same bridge Unity talks to on Android. One JSON request per input line, one JSON response per output line.
 * Used by the Unity Editor (play mode on the Mac, no phone needed) and for manual smoke tests:
 *
 *   echo '{"protocolVersion":2,"type":"HELLO","requestId":"1"}' | java -cp "<every jar in bridge/lib>" com.hitandfut.producer.bridge.StdioMainKt <contentDir> <saveDir>
 *
 * Time: 1 real minute = 1 game day since the epoch stored in <saveDir>/clock.txt (created on first run), same rule as the phone.
 */
fun main(args: Array<String>) {
    val contentDir = File(args.getOrNull(0) ?: error("usage: StdioMain <contentDir> <saveDir>"))
    val saveDir = File(args.getOrNull(1) ?: error("usage: StdioMain <contentDir> <saveDir>")).also { it.mkdirs() }
    val clockFile = File(saveDir, "clock.txt")
    if (!clockFile.exists()) clockFile.writeText(System.currentTimeMillis().toString())
    val clock = GameClock(clockFile.readText().trim().toLong())
    val saveFile = File(saveDir, "save.json")
    val bridge = GameCoreBridge(GameContent.load(contentDir), { clock.dayAt(System.currentTimeMillis()) },
        { json -> File(saveDir, "save.json.tmp").also { it.writeText(json) }.renameTo(saveFile) }, if (saveFile.exists()) saveFile.readText() else null)
    val input = BufferedReader(InputStreamReader(System.`in`, Charsets.UTF_8))
    while (true) {
        val line = input.readLine() ?: break
        if (line.isBlank()) continue
        println(bridge.send(line)); System.out.flush()
    }
}
