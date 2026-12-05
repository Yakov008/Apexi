package io.github.yakov008.apexi

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray

@Composable
internal fun PlanScreen(catalog: io.github.yakov008.apexi.domain.exercise.ExerciseCatalog, prefs: SharedPreferences, modifier: Modifier, cleared: Boolean, onStart: (String) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    pending?.let { snapshot ->
        Readiness(catalog, snapshot, modifier, { pending = null }) {
            pending = null
            onStart(it)
        }
        return
    }
    val replacements = context.getSharedPreferences("plan_replacements", 0)
    val plans = remember { context.assets.open("content/plans.json").bufferedReader().use { JSONArray(it.readText()) } }
    val layouts = listOf("2 дня · Всё тело", "3 дня · Всё тело", "3 дня · Сплит", "4 дня · Верх / низ")
    val goals = listOf("Мышечная масса", "Общая сила")
    val focuses = listOf("Равномерно", "Ягодицы и ноги", "Верх тела")
    var layout by rememberSaveable { mutableIntStateOf(prefs.getInt("layout", 2)) }
    var goal by rememberSaveable { mutableIntStateOf(prefs.getInt("goal", 0)) }
    var focus by rememberSaveable { mutableIntStateOf(prefs.getInt("focus", 0)) }
    var editing by rememberSaveable { mutableStateOf(!prefs.contains("layout")) }
    var day by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(onBack = back)
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = back) { Text("К результату анкеты") }
        Text("Моя программа", style = MaterialTheme.typography.headlineMedium)
        if (editing) {
            PlanChoice("Цель", goals, goal) { goal = it }
            PlanChoice("Расписание", layouts, layout) { layout = it }
            PlanChoice("Акцент", focuses, focus) { focus = it }
            Button(onClick = {
                prefs.edit().putInt("layout", layout).putInt("goal", goal).putInt("focus", focus).apply()
                day = 0
                editing = false
            }) { Text("Показать программу") }
        } else {
            Text("${layouts[layout]} · ${goals[goal]} · ${focuses[focus]}")
            Text("Первые две недели оставляйте около 3 повторов в запасе. Перед первым тяжёлым упражнением сделайте разминочные подходы.")
            if (cleared) Text("Оставляйте минимум 2 повтора в запасе во всех рабочих подходах.")
            val days = plans.getJSONArray(layout)
            PlanChoice("Тренировка", (0 until days.length()).map { days.getJSONObject(it).getString("title") }, day) { day = it }
            val items = days.getJSONObject(day).getJSONArray("items")
            val prescription = mutableListOf<Pair<String, String>>()
            var legDay = false
            var upperDay = false
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val name = item.getString("name")
                legDay = legDay || name.contains("присед", true) || name.contains("жим ногами", true)
                upperDay = upperDay || name.startsWith("Жим гантелей") || name.startsWith("Жим штанги")
                val alt = if (goal == 1) item.optString("strength") else ""
                val description = when {
                    alt.isEmpty() -> "$name · ${item.getString("sets")}"
                    alt.first().isDigit() -> "$name · $alt"
                    else -> alt.replaceFirstChar { it.uppercase() }
                }
                val exerciseId = if (alt.isEmpty()) item.getString("id") else item.getString("strengthId")
                val target = if (alt.isEmpty()) item.getString("sets") else alt.substringAfterLast(' ')
                prescription.add(exerciseId to target)
                Text("${i + 1}. $description")
                replacements.getString("$layout/$goal/$day/$i/$exerciseId/name", null)?.let {
                    Text("Выбранная замена · $it")
                }
            }
            if (focus == 1 && legDay) Text("Акцент по желанию · Хип-траст — 1 × 8–12")
            if (focus == 2 && upperDay) Text("Акцент по желанию · Махи в стороны — 1 × 12–20")
            TextButton(onClick = { editing = true }) { Text("Изменить программу") }
            Button(onClick = {
                val snapshot = JSONArray()
                for ((id, target) in prescription) snapshot.put(JSONArray().put(id).put(target))
                if (focus == 1 && legDay) snapshot.put(JSONArray().put("hip_thrust").put("1×8–12 по желанию"))
                if (focus == 2 && upperDay) snapshot.put(JSONArray().put("lateral_raise").put("1×12–20 по желанию"))
                val template = "$layout/$goal/$day"
                for (index in 0 until snapshot.length()) {
                    val row = snapshot.getJSONArray(index)
                    val original = row.getString(0)
                    row.put(original)
                    row.put(0, replacements.getString("$template/$index/$original", original))
                }
                pending = org.json.JSONObject().put("template", template).put("title", days.getJSONObject(day).getString("title"))
                    .put("items", snapshot).put("minReserve", if (cleared) 2 else 0).toString()
            }) { Text("Начать тренировку по плану") }
        }
    }
}

@Composable
private fun PlanChoice(title: String, choices: List<String>, selected: Int, choose: (Int) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    choices.forEachIndexed { index, text ->
        FilterChip(selected = selected == index, onClick = { choose(index) }, label = { Text(text) })
    }
}
