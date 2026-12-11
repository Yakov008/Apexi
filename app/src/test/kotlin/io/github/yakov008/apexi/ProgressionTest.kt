package io.github.yakov008.apexi

import io.github.yakov008.apexi.data.workout.PreviousWork
import io.github.yakov008.apexi.data.workout.SetEntry
import io.github.yakov008.apexi.domain.exercise.LoadType
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    @Test fun plateauNeedsThreeComparableSessionsWithoutImprovement() {
        val sessions = (1L..3L).map { SetEntry(workoutId = it, exerciseId = "bench", kg = 20.0, reps = 8) }
        assertTrue(possiblePlateau(sessions, 1))
        assertTrue(!possiblePlateau(sessions.take(2), 1))
        assertTrue(!possiblePlateau(sessions, 2))
        assertTrue(!possiblePlateau(sessions.take(2) + sessions.last().copy(reps = 9), 1))
        assertTrue(!possiblePlateau(sessions.take(2) + sessions.last().copy(kg = 22.5), 1))
    }
    private fun hint(reps: Int, reserve: Int?): String {
        val now = System.currentTimeMillis()
        val history = List(3) { index ->
            val entry = SetEntry(workoutId = 1, exerciseId = "db_bench", kg = 10.0,
                reps = reps, rir = if (index == 2) reserve else null)
            PreviousWork(entry, now, now)
        }
        return requireNotNull(progressionHint(history, "3×8–12", LoadType.DUMBBELLS))
    }

    @Test fun nextDumbbell() = assertTrue(hint(12, 3).contains("12 кг"))
    @Test fun calibration() = assertTrue(hint(12, 5).contains("14 кг"))
    @Test fun addReps() = assertTrue(hint(10, 3).contains("добавить по повтору"))
    @Test fun hold() = assertTrue(hint(12, 1).contains("10 кг"))
    @Test fun reduce() = assertTrue(hint(7, 0).contains("9 кг"))
    @Test fun missingReserve() = assertTrue(hint(12, null).contains("укажи запас"))
}

class ReadinessTest {
    @Test fun deloadRequiresRepeatedRedDaysAndStrictMajority() {
        org.junit.Assert.assertFalse(suggestDeload(listOf(2)))
        org.junit.Assert.assertFalse(suggestDeload(listOf(2, 0)))
        org.junit.Assert.assertTrue(suggestDeload(listOf(2, 1, 2)))
    }
    @Test fun thresholds() {
        org.junit.Assert.assertEquals(0, dayLevel(0, 1, 0))
        org.junit.Assert.assertEquals(1, dayLevel(1, 1, 0))
        org.junit.Assert.assertEquals(1, dayLevel(0, 0, 1))
        org.junit.Assert.assertEquals(2, dayLevel(1, 2, 0))
        org.junit.Assert.assertEquals(3, dayLevel(0, 0, 2))
    }
}
