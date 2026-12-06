package io.github.yakov008.apexi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject

internal fun dayLevel(sleep: Int, energy: Int, illness: Int): Int {
    val score = sleep + energy + illness
    return when {
        illness == 2 -> 3
        score >= 3 -> 2
        illness == 1 || score == 2 -> 1
        else -> 0
    }
}

private val questions = listOf(
    "Как спалось?" to listOf("Хорошо", "Средне", "Плохо"),
    "Сколько энергии?" to listOf("Много", "Как обычно", "Сил мало"),
    "Болят мышцы?" to listOf("Нет", "Немного", "Сильно"),
    "Есть признаки болезни?" to listOf("Нет", "Лёгкий насморк или першение без температуры",
        "Температура, ломота, кашель или сильная слабость")
)

@Composable
internal fun Readiness(catalog: io.github.yakov008.apexi.domain.exercise.ExerciseCatalog, snapshot: String, modifier: Modifier, back: () -> Unit, start: (String) -> Unit) {
    BackHandler(onBack = back)
    val plan = remember(snapshot) { JSONObject(snapshot) }
    val rows = plan.getJSONArray("items")
    var detailed by rememberSaveable { mutableStateOf(false) }
    var answers by rememberSaveable { mutableStateOf(IntArray(4) { -1 }) }
    var affected by rememberSaveable { mutableStateOf(BooleanArray(rows.length())) }
    var jointHelp by rememberSaveable { mutableStateOf(false) }
    var joint by rememberSaveable { mutableStateOf("") }
    var choices by rememberSaveable { mutableStateOf(Array(rows.length()) { "" }) }
    fun launchDay(level: Int, adjust: Boolean) {
        val copy = JSONObject(snapshot).put("dayLevel", level)
        val items = copy.getJSONArray("items")
        for (i in 0 until items.length()) {
            val local = detailed && answers[2] == 2 && affected[i]
            val extra = if (adjust) level + (if (local) 1 else 0) else 0
            copy.put("reserve$i", extra)
            val row = items.getJSONArray(i)
            val target = row.getString(1)
            val count = target.substringBefore('×').toIntOrNull() ?: continue
            val reduction = (if (level == 2) 1 else 0) + (if (local) 1 else 0)
            if (adjust && reduction > 0) {
                val minimum = if (count >= 3) 2 else 1
                row.put(1, (count - reduction).coerceAtLeast(minimum).toString() + "×" + target.substringAfter('×'))
            }
        }
        if (joint.isNotEmpty()) {
            for (i in items.length() - 1 downTo 0) {
                val row = items.getJSONArray(i)
                val exercise = catalog.find(row.getString(0)) ?: continue
                if (exercise.joints.none { it.name == joint }) continue
                if (choices[i].isEmpty()) {
                    items.remove(i)
                    for (next in i until items.length()) {
                        copy.put("reserve$next", copy.optInt("reserve${next + 1}"))
                    }
                } else row.put(0, choices[i])
            }
            copy.remove("template")
            copy.put("excludedJoint", joint)
        }
        start(copy.toString())
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = back) { Text("К программе") }
        Text("Как самочувствие?", style = MaterialTheme.typography.headlineMedium)
        if (!detailed) {
            Button(onClick = { launchDay(0, false) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (joint.isEmpty()) "Всё хорошо — начать" else "Начать с учётом пропусков и замен")
            }
            OutlinedButton(onClick = { detailed = true }) { Text("Отметить самочувствие") }
        } else {
            questions.forEachIndexed { index, (title, choices) ->
                Text(title)
                choices.forEachIndexed { value, label ->
                    FilterChip(selected = answers[index] == value,
                        onClick = { answers = answers.copyOf().also { it[index] = value } },
                        label = { Text(label) })
                }
            }
            if (answers[3] == 2) {
                Text("Отложи тренировку и отдохни. Запуск по плану недоступен. В дневнике доступна свободная запись.")
            } else if (answers.all { it >= 0 }) {
                val level = dayLevel(answers[0], answers[1], answers[3])
                Text(listOf("Зелёный день · обычный план", "Жёлтый день · оставь ещё один повтор в запасе",
                    "Красный день · меньше подходов, ещё два повтора в запасе, без прибавки веса")[level])
                if (answers[3] == 1) Text("Если на разминке станет хуже, заверши тренировку.")
                if (answers[2] == 2) {
                    Text("Отметь упражнения на болезненные мышцы по номеру в плане. Для них увеличим запас ещё на один повтор и по возможности уберём подход.")
                    for (i in affected.indices) {
                        FilterChip(selected = affected[i], onClick = {
                            affected = affected.copyOf().also { it[i] = !it[i] }
                        }, label = { Text("Упражнение ${i + 1} · ${catalog.find(rows.getJSONArray(i).getString(0))?.name.orEmpty()}") })
                    }
                }
                Button(onClick = { launchDay(level, true) }) { Text("Начать с учётом самочувствия") }
                if (level > 0 || answers[2] == 2) {
                    TextButton(onClick = { launchDay(level, false) }) { Text("Оставить исходный план") }
                }
            }
        }
        TextButton(onClick = { jointHelp = !jointHelp }) { Text("Болит сустав или есть травма") }
        if (jointHelp) {
            val labels = mapOf("" to "Снять выбор", "SHOULDER" to "Плечо", "ELBOW" to "Локоть",
                "WRIST" to "Запястье", "LOWER_BACK" to "Поясница", "HIP" to "Тазобедренный сустав",
                "KNEE" to "Колено", "ANKLE" to "Голеностоп")
            labels.forEach { (key, label) ->
                FilterChip(selected = joint == key, onClick = {
                    joint = key
                    choices = Array(rows.length()) { "" }
                }, label = { Text(label) })
            }
        }
        if (joint.isNotEmpty()) {
            Text("По умолчанию отмеченные упражнения будут пропущены сегодня. Замены подобраны по каталогу. Они тоже могут нагружать болезненную область.")
            for (i in choices.indices) {
                val exercise = catalog.find(rows.getJSONArray(i).getString(0)) ?: continue
                if (exercise.joints.none { it.name == joint }) continue
                Text(exercise.name)
                FilterChip(selected = choices[i].isEmpty(), onClick = {
                    choices = choices.copyOf().also { it[i] = "" }
                }, label = { Text("Пропустить") })
                for (id in exercise.substitutes) {
                    val alternative = catalog.find(id) ?: continue
                    if (alternative.joints.any { it.name == joint }) continue
                    FilterChip(selected = choices[i] == id, onClick = {
                        choices = choices.copyOf().also { it[i] = id }
                    }, label = { Text(alternative.name) })
                }
            }
        }
        if (jointHelp) Text("Пропусти болезненные движения. При острой боли, отёке, нестабильности или ограничении движения обратись к врачу.")
    }
}
