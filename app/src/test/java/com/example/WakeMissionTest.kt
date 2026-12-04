package com.example

import com.example.domain.mission.MathDifficulty
import com.example.domain.mission.MathProblemGenerator
import com.example.domain.mission.ShakeMissionDetector
import com.example.domain.mission.WakeMissionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WakeMissionTest {

    @Test
    fun easyMathProblem_matchesSingleAddOperationAndCorrectAnswer() {
        val problem = MathProblemGenerator.generate(MathDifficulty.EASY, Random(42))
        val parts = problem.expression.split(" + ").map { it.toInt() }
        assertEquals(2, parts.size)
        assertEquals(parts[0] + parts[1], problem.answer)
        assertTrue(parts[0] in 3..14 && parts[1] in 3..14)
    }

    @Test
    fun mediumMathProblem_computesCorrectSumOrDifference() {
        repeat(20) { seed ->
            val problem = MathProblemGenerator.generate(MathDifficulty.MEDIUM, Random(seed))
            when {
                problem.expression.contains(" + ") -> {
                    val parts = problem.expression.split(" + ").map { it.toInt() }
                    assertEquals(parts[0] + parts[1], problem.answer)
                }
                problem.expression.contains(" − ") -> {
                    val parts = problem.expression.split(" − ").map { it.toInt() }
                    assertEquals(parts[0] - parts[1], problem.answer)
                    assertTrue(problem.answer > 0)
                }
                else -> error("Unexpected expression format: ${problem.expression}")
            }
        }
    }

    @Test
    fun hardMathProblem_respectsMultiplicationBeforeAddition() {
        repeat(20) { seed ->
            val problem = MathProblemGenerator.generate(MathDifficulty.HARD, Random(seed))
            val regex = Regex("""(\d+) × (\d+) \+ (\d+)""")
            val match = regex.matchEntire(problem.expression)
            assertTrue("Expected a × b + c format, got ${problem.expression}", match != null)
            val (a, b, c) = match!!.destructured.let {
                Triple(it.component1().toInt(), it.component2().toInt(), it.component3().toInt())
            }
            assertEquals(a * b + c, problem.answer)
        }
    }

    @Test
    fun shakeDetector_ignoresRestingGravityAndDebouncesRapidSpikes() {
        val detector = ShakeMissionDetector(thresholdG = 1.80f, minIntervalMs = 280L)

        // At rest (~1.0g along Z axis)
        assertFalse(detector.processReading(0f, 0f, 9.81f, 1_000L))

        // Strong shake (~2.5g)
        assertTrue(detector.processReading(20f, 12f, 8f, 1_200L))

        // Immediate follow-up sample within 280ms cooldown should be debounced
        assertFalse(detector.processReading(22f, 10f, 8f, 1_320L))

        // Next shake after cooldown should be counted
        assertTrue(detector.processReading(22f, 10f, 8f, 1_520L))
    }

    @Test
    fun wakeMissionDefaultsToNone() {
        assertEquals(WakeMissionType.NONE, WakeMissionType.fromName(null))
        assertEquals(WakeMissionType.NONE, WakeMissionType.fromName("UNKNOWN"))
        assertEquals(MathDifficulty.MEDIUM, MathDifficulty.fromName(null))
    }
}
