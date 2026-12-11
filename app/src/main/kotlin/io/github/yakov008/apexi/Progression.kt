package io.github.yakov008.apexi

import io.github.yakov008.apexi.data.workout.PreviousWork
import io.github.yakov008.apexi.domain.exercise.LoadType
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor

private fun daysSince(time: Long): Long {
    val zone = ZoneId.systemDefault()
    return ChronoUnit.DAYS.between(Instant.ofEpochMilli(time).atZone(zone).toLocalDate(), java.time.LocalDate.now(zone))
}

private fun kg(value: Double) = value.toBigDecimal().stripTrailingZeros().toPlainString().replace('.', ',') + " кг"

internal fun possiblePlateau(entries: List<io.github.yakov008.apexi.data.workout.SetEntry>, expected: Int): Boolean {
    val sessions = entries.groupBy { it.workoutId }.values.toList()
    if (expected < 1 || sessions.size != 3 || sessions.any { it.size != expected }) return false
    return sessions.zipWithNext().all { (before, after) ->
        before.zip(after).all { (a, b) -> b.kg <= a.kg && b.reps <= a.reps }
    }
}

internal fun progressionHint(history: List<PreviousWork>, target: String, type: LoadType): String? {
    val match = Regex("""(\d+)×(\d+)–(\d+)""").find(target) ?: return null
    val (sets, low, high) = match.groupValues.drop(1).map(String::toInt)
    val last = history.lastOrNull() ?: return null
    val weight = last.entry.kg
    if (history.any { it.entry.kg != weight }) return "В прошлый раз веса различались. Подбери рабочий вес вручную."
    val gap = daysSince(last.previousStart)
    val calibration = daysSince(last.trainingStart) < 14
    val reserve = if (calibration || gap >= 28) 3 else 2
    val rir = last.entry.rir
    val dumbbells = type == LoadType.DUMBBELLS
    val rack = ((1..10) + (12..30 step 2) + listOf(34, 38, 40)).map { it.toDouble() }
    val unit = when (type) {
        LoadType.DUMBBELLS -> "на одну гантель"
        LoadType.BODYWEIGHT -> "дополнительного веса"
        else -> ""
    }
    fun suggest(value: Double, reason: String) =
        "$reason Попробуй ${kg(value)} $unit. Ориентир запаса — $reserve повт."
    if (gap >= 14) {
        val reduced = weight * (if (gap >= 28) 0.8 else 0.9)
        val rounded = if (dumbbells) rack.lastOrNull { it <= reduced } else floor(reduced / 2.5) * 2.5
        if (rounded == null || rounded <= 0) return "После перерыва подбери более лёгкую нагрузку вручную."
        return suggest(rounded, "Перерыв в упражнении — $gap дн.")
    }
    if (history.first().entry.reps < low || (rir == 0 && last.entry.reps < low)) {
        val lower = if (dumbbells) rack.lastOrNull { it < weight } else weight - 2.5
        if (lower == null || lower <= 0) return "Ниже диапазона. Подбери более лёгкий вариант."
        return suggest(lower, "В прошлый раз не достигнут минимум повторов.")
    }
    if (history.size < sets) return "В прошлый раз записано меньше подходов, чем в плане. Сначала выполни план."
    if (rir == null) return "Для рекомендации укажи запас повторов в последнем рабочем подходе этой тренировки."
    if (rir < reserve) return suggest(weight, "Запас был мал. Пока не добавляй нагрузку.")
    if (history.any { it.entry.reps < high }) {
        return suggest(weight, "Попробуй добавить по повтору там, где было меньше $high.")
    }
    val steps = if (calibration && rir >= 5) 2 else 1
    val higher = if (dumbbells) rack.filter { it > weight }.take(steps).lastOrNull()
        else weight + steps * 2.5
    if (higher == null) return "Достигнут максимум доступного ряда гантелей."
    return suggest(higher, "Верх диапазона достигнут с запасом. Начни с $low повторов.")
}
