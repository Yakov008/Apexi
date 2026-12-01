package io.github.yakov008.apexi

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import io.github.yakov008.apexi.data.workout.CardioEntry
import io.github.yakov008.apexi.domain.exercise.Exercise
import io.github.yakov008.apexi.domain.exercise.ExerciseCatalog

@Composable
internal fun CardioForm(exercise: Exercise, saving: Boolean, save: (Int, Double?, Double?) -> Unit) {
    var duration by rememberSaveable { mutableStateOf("") }
    var speed by rememberSaveable { mutableStateOf("") }
    var incline by rememberSaveable { mutableStateOf("") }
    val minutes = duration.toIntOrNull()
    val kmh = speed.replace(',', '.').toDoubleOrNull()
    val grade = incline.replace(',', '.').toDoubleOrNull()
    Column {
        Text(exercise.name, style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(duration, { duration = it }, label = { Text("Минуты") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        if (exercise.id == "treadmill") {
            OutlinedTextField(speed, { speed = it }, label = { Text("Скорость, км/ч (по желанию)") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(incline, { incline = it }, label = { Text("Наклон, % (по желанию)") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        Button(enabled = !saving && minutes != null && minutes > 0 &&
            (speed.isBlank() || kmh != null && kmh.isFinite() && kmh > 0) &&
            (incline.isBlank() || grade != null && grade.isFinite()),
            onClick = { minutes?.let { save(it, kmh, grade) } }) { Text("Записать кардио") }
    }
}

@Composable
internal fun CardioRow(entry: CardioEntry, catalog: ExerciseCatalog) {
    Text(buildString {
        append(catalog.find(entry.exerciseId)?.name ?: entry.exerciseId)
        append(" · ${entry.minutes} мин")
        entry.speed?.let { append(" · $it км/ч") }
        entry.incline?.let { append(" · наклон $it%") }
    })
}
