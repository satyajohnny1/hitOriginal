package com.hitandfut.producer.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Reproduces the Monte-Carlo table in the base design (§2.8): verdict distribution of the legacy random shooting. */
class DistributionTest {
    private val c = TestSupport.content
    private val e = Economy(c)
    private val names = c.verdicts.map { it.name }

    private fun simulate(films: Int, rng: GameRng, reshoot: Set<Int>): DoubleArray {
        val counts = IntArray(10)
        repeat(films) {
            val best = List(5) { i -> val a = e.rollClassic('a', rng); if (i in reshoot) maxOf(a, e.rollClassic('b', rng)) else a }
            counts[e.verdictIndex(e.rateAvg(best))]++
        }
        return DoubleArray(10) { counts[it] * 100.0 / films }
    }

    private fun check(actual: DoubleArray, expected: List<Double>, tolPp: Double) {
        expected.forEachIndexed { i, x -> assertEquals(x, actual[i], tolPp, "${names[i]} actual=${"%.2f".format(actual[i])} documented=$x") }
    }

    @Test fun firstTakeOnlyMatchesDocumentedDistribution() =
        check(simulate(300_000, SeededRng(1), emptySet()), listOf(1.5, 2.9, 45.3, 16.1, 13.8, 14.0, 4.9, 1.0, 0.4, 0.1), 0.7)

    @Test fun reshootScenes1_3_5MatchesDocumentedDistribution() =
        check(simulate(300_000, SeededRng(2), setOf(0, 2, 4)), listOf(0.0, 0.1, 14.1, 13.6, 17.9, 29.4, 16.9, 4.8, 2.2, 1.0), 0.7)
}
