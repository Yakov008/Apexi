package io.github.yakov008.apexi

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import io.github.yakov008.apexi.data.workout.MeasuredSet
import io.github.yakov008.apexi.domain.exercise.Exercise
import io.github.yakov008.apexi.domain.exercise.ExerciseCatalog

@Composable
internal fun MeasuredForm(workout: Long, exercise: Exercise, saving: Boolean, save: (MeasuredSet) -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var kg by rememberSaveable { mutableStateOf("") }
    var side by rememberSaveable { mutableStateOf<String?>(null) }
    val carry = exercise.id == "farmer_walk"
    val set = MeasuredSet(workoutId = workout, exerciseId = exercise.id,
        seconds = if (carry) null else amount.toIntOrNull(), side = side,
        kgPerHand = kg.replace(',', '.').toDoubleOrNull(),
        metres = if (carry) amount.replace(',', '.').toDoubleOrNull() else null)
    Column {
        Text(exercise.name, style = MaterialTheme.typography.titleLarge)
        if (exercise.id == "side_plank") Row {
            FilterChip(selected = side == "left", onClick = { side = "left" }, label = { Text("Левая сторона") })
            FilterChip(selected = side == "right", onClick = { side = "right" }, label = { Text("Правая сторона") })
        }
        if (carry) OutlinedTextField(kg, { kg = it }, label = { Text("Вес одной гантели, кг") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        OutlinedTextField(amount, { amount = it }, label = { Text(if (carry) "Дистанция, м" else "Время, с") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = if (carry) KeyboardType.Decimal else KeyboardType.Number))
        Button(enabled = !saving && set.valid(), onClick = { save(set) }) { Text("Записать подход") }
    }
}

@Composable
internal fun MeasuredRow(set: MeasuredSet, catalog: ExerciseCatalog) {
    Text(buildString {
        append(catalog.find(set.exerciseId)?.name ?: set.exerciseId)
        if (set.seconds != null) {
            if (set.side != null) append(if (set.side == "left") " · левая" else " · правая")
            append(" · ${set.seconds} с")
        } else append(" · ${set.kgPerHand} кг в каждой руке · ${set.metres} м")
    })
}
