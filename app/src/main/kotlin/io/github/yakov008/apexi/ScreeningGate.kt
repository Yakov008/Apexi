package io.github.yakov008.apexi

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.yakov008.apexi.domain.ScreeningResult
import io.github.yakov008.apexi.domain.screen
import java.time.LocalDate
import kotlinx.coroutines.launch

private val questions = listOf(
    "Вам уже исполнилось 18 лет?",
    "Бывает ли боль, давление или дискомфорт в груди при нагрузке или в покое?",
    "Бывает ли необычная одышка в покое или при лёгкой нагрузке?",
    "Бывают ли обмороки или сильное головокружение?",
    "Бывают ли приступы сильного или неровного сердцебиения?",
    "Бывают ли одышка лёжа или ночью либо отёки лодыжек?",
    "Болят ли икры при ходьбе так, что боль проходит в покое?",
    "Говорил ли врач о болезни сердца или сосудов, инфаркте, инсульте или операции на сердце?",
    "Диагностировал ли врач сахарный диабет?",
    "Диагностировал ли врач заболевание почек?",
    "Есть ли повышенное давление, которое сейчас не контролируется лечением?",
    "Ограничивал ли врач физическую нагрузку по другой причине?",
    "Вы сейчас беременны или родили менее шести месяцев назад?",
    "Была ли за последние шесть месяцев травма или операция на мышцах, суставах или позвоночнике либо есть постоянная боль в суставе или спине?",
    "Тренировались ли вы хотя бы трижды в неделю последние три месяца?"
)

@Composable
internal fun ScreeningGate(catalog: io.github.yakov008.apexi.domain.exercise.ExerciseCatalog, prefs: SharedPreferences, modifier: Modifier, diary: @Composable (Modifier) -> Unit) {
    var result by remember { mutableStateOf(prefs.getString("result", null)?.let(ScreeningResult::valueOf)) }
    var diaryOpen by rememberSaveable { mutableStateOf(false) }
    var planOpen by rememberSaveable { mutableStateOf(false) }
    val fresh = LocalDate.ofEpochDay(prefs.getLong("date", 0)).plusYears(1) > LocalDate.now()
    var cleared by remember { mutableStateOf(prefs.getBoolean("cleared", false)) }
    val eligible = fresh && (result == ScreeningResult.STANDARD ||
        (result == ScreeningResult.CONSULT && cleared && prefs.getStringSet("joints", emptySet()).isNullOrEmpty()))
    if (eligible && planOpen) {
        val dao = io.github.yakov008.apexi.data.workout.WorkoutDatabase.get(androidx.compose.ui.platform.LocalContext.current).workouts()
        val scope = rememberCoroutineScope()
        var conflict by remember { mutableStateOf(false) }
        PlanScreen(catalog, prefs, modifier, cleared, onStart = { snapshot ->
            scope.launch {
                if (dao.startPlan(snapshot)) { planOpen = false; diaryOpen = true }
                else conflict = true
            }
        }) { planOpen = false }
        if (conflict) AlertDialog(onDismissRequest = { conflict = false },
            text = { Text("Уже есть незавершённая тренировка. Её можно продолжить в дневнике.") },
            confirmButton = { TextButton(onClick = { planOpen = false; diaryOpen = true }) { Text("В дневник") } },
            dismissButton = { TextButton(onClick = { conflict = false }) { Text("Назад") } })
        return
    }
    val answers = remember { mutableStateListOf<Boolean>() }
    val joints = remember { mutableStateListOf<String>() }
    var confirmed by remember { mutableStateOf(false) }
    fun finish(value: ScreeningResult) {
        prefs.edit().putString("result", value.name).putStringSet("joints", joints.toSet())
            .putLong("date", LocalDate.now().toEpochDay()).apply()
        answers.clear()
        joints.clear()
        confirmed = false
        result = value
    }
    if (diaryOpen && result != null && result != ScreeningResult.ADULT_ONLY) {
        Column(modifier) {
            TextButton(onClick = { diaryOpen = false }) { Text("Мой скрининг") }
            diary(Modifier.weight(1f))
        }
        return
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Перед началом тренировок", style = MaterialTheme.typography.headlineSmall)
        if (result != null) {
            Text(when (result) {
                ScreeningResult.ADULT_ONLY -> "Эта версия Apexi доступна с 18 лет."
                ScreeningResult.STOP -> "Шаблоны Apexi вам сейчас не предлагаются. Обсудите нагрузку с врачом."
                ScreeningResult.CONSULT -> "Перед подбором программы нужно разрешение врача на силовые тренировки."
                ScreeningResult.CAUTION -> "При подборе программы нужно учесть травму или боль. Обсудите ограничения со специалистом."
                else -> "По ответам анкеты ограничений для подбора обычного шаблона не отмечено."
            })
            if (LocalDate.ofEpochDay(prefs.getLong("date", 0)).plusYears(1) <= LocalDate.now())
                Text("Прошёл год. Обновите ответы перед подбором программы.")
            if (result != ScreeningResult.ADULT_ONLY)
                Button(onClick = { diaryOpen = true }) { Text("Открыть дневник") }
            if (fresh && result == ScreeningResult.CONSULT && !cleared) {
                TextButton(onClick = { prefs.edit().putBoolean("cleared", true).apply(); cleared = true }) {
                    Text("Врач разрешил мне силовые тренировки")
                }
            }
            if (eligible) Button(onClick = { planOpen = true }) { Text("Моя программа") }
            if (result == ScreeningResult.CAUTION || (cleared && !prefs.getStringSet("joints", emptySet()).isNullOrEmpty()))
                Text("Для подбора упражнений с учётом отмеченной травмы требуется индивидуальная проверка.")
            TextButton(onClick = { prefs.edit().clear().apply(); cleared = false; planOpen = false; result = null }) { Text("Пройти заново") }
        } else if (answers.size < questions.size) {
            Text("Вопрос ${answers.size + 1} из ${questions.size}")
            Text(questions[answers.size])
            Row {
                Button(onClick = { answers.add(true) }) { Text("Да") }
                TextButton(onClick = {
                    if (answers.isEmpty()) finish(ScreeningResult.ADULT_ONLY) else answers.add(false)
                }) { Text("Нет") }
            }
            if (answers.isNotEmpty()) TextButton(onClick = { answers.removeAt(answers.lastIndex); joints.clear() }) { Text("Назад") }
        } else {
            if (answers[13]) {
                Text("Отметьте области, которые нужно учитывать.")
                for (joint in listOf("Плечо","Локоть","Запястье","Спина","Тазобедренный сустав","Колено","Голеностоп","Другая область")) {
                    FilterChip(selected = joint in joints, onClick = {
                        if (!joints.remove(joint)) joints.add(joint)
                    }, label = { Text(joint) })
                }
            }
            Text("Я ответил(а) честно и понимаю, что Apexi не заменяет консультацию врача.")
            Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
            Button(enabled = confirmed && (!answers[13] || joints.isNotEmpty()), onClick = {
                finish(screen(answers[0], answers.subList(1,7).any { it }, answers.subList(7,12).any { it }, answers[12], answers[13]))
            }) { Text("Посмотреть результат") }
            TextButton(onClick = { answers.removeAt(answers.lastIndex); confirmed = false }) { Text("Назад") }
        }
    }
}
