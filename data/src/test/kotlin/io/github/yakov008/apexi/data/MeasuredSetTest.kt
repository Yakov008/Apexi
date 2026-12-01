package io.github.yakov008.apexi.data

import io.github.yakov008.apexi.data.workout.MeasuredSet
import org.junit.Assert.*
import org.junit.Test

class MeasuredSetTest {
    @Test fun unitsMatchExercise() {
        val plank = MeasuredSet(workoutId = 1, exerciseId = "plank", seconds = 30)
        assertTrue(plank.valid())
        assertFalse(plank.copy(seconds = 0).valid())
        val side = plank.copy(exerciseId = "side_plank")
        assertFalse(side.valid())
        assertTrue(side.copy(side = "left").valid())
        val carry = MeasuredSet(workoutId = 1, exerciseId = "farmer_walk", kgPerHand = 12.5, metres = 30.0)
        assertTrue(carry.valid())
        assertFalse(carry.copy(metres = Double.NaN).valid())
        assertFalse(carry.copy(seconds = 30).valid())
    }
}
