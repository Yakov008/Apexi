package io.github.yakov008.apexi

import io.github.yakov008.apexi.data.workout.MeasuredSet
import io.github.yakov008.apexi.data.workout.SetEntry
import org.json.JSONArray

internal data class PlanCount(val target: Int, val optional: Boolean, var done: Int = 0)

internal fun countPlanSets(
    rows: JSONArray,
    entries: List<SetEntry>,
    measured: List<MeasuredSet>
): List<PlanCount> {
    val available = entries.groupingBy { it.exerciseId }.eachCount().toMutableMap()
    val sides = measured.filter { it.exerciseId == "side_plank" }
    available["side_plank"] = minOf(sides.count { it.side == "left" }, sides.count { it.side == "right" })
    for (entry in measured) {
        if (entry.exerciseId != "side_plank") {
            available[entry.exerciseId] = available.getOrDefault(entry.exerciseId, 0) + 1
        }
    }
    val rowsInOrder = List(rows.length()) { rows.getJSONArray(it) }
    val counts = rowsInOrder.map { row ->
        val label = row.getString(1)
        PlanCount(label.substringBefore('×').trim().toIntOrNull() ?: 0, label.contains("по желанию"))
    }
    fun credit(index: Int, exercise: String) {
        val count = counts[index]
        val remaining = available.getOrDefault(exercise, 0)
        val used = minOf(remaining, count.target - count.done)
        count.done += used
        available[exercise] = remaining - used
    }
    // Each recorded set can fill only one slot, even when an accent repeats an exercise.
    for (optional in listOf(false, true)) {
        val indices = counts.indices.filter { counts[it].optional == optional }
        for (index in indices) credit(index, rowsInOrder[index].getString(0))
        for (index in indices) {
            val previous = rowsInOrder[index].optJSONArray(3) ?: continue
            for (position in 0 until previous.length()) credit(index, previous.getString(position))
        }
    }
    return counts
}
