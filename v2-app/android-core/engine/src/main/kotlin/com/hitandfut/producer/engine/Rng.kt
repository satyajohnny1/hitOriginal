package com.hitandfut.producer.engine

import java.util.SplittableRandom

/** All randomness goes through this interface so every result is reproducible from a seed. */
interface GameRng {
    /** Uniform integer in [lo, hi], both inclusive (lo <= hi). */
    fun nextInt(lo: Int, hi: Int): Int
    fun nextDouble(): Double
    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.size - 1 downTo 1) { val j = nextInt(0, i); val t = list[i]; list[i] = list[j]; list[j] = t }
    }
}

class SeededRng(seed: Long) : GameRng {
    private val r = SplittableRandom(seed)
    override fun nextInt(lo: Int, hi: Int): Int { require(lo <= hi); return lo + r.nextInt(hi - lo + 1) }
    override fun nextDouble(): Double = r.nextDouble()
}

/** Deterministic stub for golden tests: always returns the integer midpoint of the range. */
class MidRng : GameRng {
    override fun nextInt(lo: Int, hi: Int): Int = (lo + hi) / 2
    override fun nextDouble(): Double = 0.5
}

/** PHP `rand(a, b)`: uniform in [min(a,b), max(a,b)] (legacy code relies on min > max being tolerated). */
fun GameRng.phpRand(a: Int, b: Int): Int = if (a <= b) nextInt(a, b) else nextInt(b, a)
/** PHP casts float arguments to int by truncation. */
fun GameRng.phpRand(a: Double, b: Double): Int = phpRand(a.toInt(), b.toInt())

/** PHP `round()`: half away from zero. */
fun phpRound(x: Double): Double = if (x >= 0) Math.floor(x + 0.5) else -Math.floor(-x + 0.5)
