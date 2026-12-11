package io.github.yakov008.apexi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.yakov008.apexi.data.workout.*
import io.github.yakov008.apexi.domain.exercise.*
import kotlinx.coroutines.launch

@Composable
internal fun DiaryHome(catalog: ExerciseCatalog, dao: WorkoutDao, modifier: Modifier) {
    var showCatalog by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    if (showHistory) {
        HistoryScreen(dao, catalog, modifier) { showHistory = false }
        return
    }
    if (showCatalog) {
        BackHandler { showCatalog = false }
        Column(modifier) {
            TextButton(onClick = { showCatalog = false }) { Text("К дневнику") }
            CatalogScreen(catalog, Modifier)
        }
        return
    }
    val active by remember(dao) { dao.active() }.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Дневник тренировок", style = MaterialTheme.typography.headlineMedium)
        Row {
            TextButton(onClick = { showCatalog = true }) { Text("Каталог упражнений") }
            TextButton(onClick = { showHistory = true }) { Text("История") }
        }
        val workout = active
        if (workout == null) {
            Button(onClick = { scope.launch { dao.start() } }) { Text("Начать свободную тренировку") }
        } else key(workout.id) {
            var help by rememberSaveable { mutableStateOf(false) }
            val context = androidx.compose.ui.platform.LocalContext.current
            TextButton(onClick = { help = true }) { Text("Мне плохо", color = MaterialTheme.colorScheme.error) }
            if (help) AlertDialog(
                onDismissRequest = { help = false },
                title = { Text("Останови тренировку") },
                text = { Text("Попроси кого-нибудь остаться рядом. При боли или давлении в груди, обмороке, выраженной одышке или резком ухудшении сразу звони 112 или 103. При головокружении или сильном сердцебиении прекрати нагрузку. Если симптомы сохраняются, вызови скорую.") },
                confirmButton = {
                    Button(onClick = {
                        val dial = android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:112"))
                        try {
                            context.startActivity(dial)
                        } catch (_: android.content.ActivityNotFoundException) {
                            android.widget.Toast.makeText(context, "Позвони 112 с другого телефона", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }) { Text("Открыть набор 112") }
                },
                dismissButton = { TextButton(onClick = { help = false }) { Text("Закрыть") } }
            )
            WorkoutEditor(workout.id, catalog, dao, workout.plan)
        }
    }
}

@Composable
private fun WorkoutEditor(id: Long, catalog: ExerciseCatalog, dao: WorkoutDao, snapshot: String?) {
    val plan = remember(snapshot) { snapshot?.let { org.json.JSONObject(it) } }
    val replacements = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("plan_replacements", 0)
    var replacing by remember { mutableIntStateOf(-1) }
    var candidate by remember { mutableStateOf("") }
    val entries by remember(id) { dao.entries(id) }.collectAsState(initial = emptyList())
    val cardio by remember(id) { dao.cardio(id) }.collectAsState(initial = emptyList())
    val measured by remember(id) { dao.measuredSets(id) }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var picking by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(plan?.getJSONArray("items")?.optJSONArray(0)?.getString(0).orEmpty()) }
    var warmup by rememberSaveable(selected) { mutableStateOf(false) }
    var weight by rememberSaveable(selected) { mutableStateOf("0") }
    var reps by rememberSaveable(selected) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var restStarted by rememberSaveable(id) { mutableStateOf<Long?>(null) }
    fun save(entry: SetEntry) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                dao.record(entry)
                restStarted = android.os.SystemClock.elapsedRealtime()
                error = false
            } catch (e: android.database.SQLException) {
                error = true
            } finally { saving = false }
        }
    }
    if (picking) {
        BackHandler { picking = false }
        TextButton(onClick = { picking = false }) { Text("Назад к тренировке") }
        OutlinedTextField(query, { query = it }, label = { Text("Поиск упражнения") }, singleLine = true)
        val matches = catalog.search(query)
        if (matches.isEmpty()) Text("Подходящих упражнений нет")
        LazyColumn {
            items(matches, key = { it.id }) { exercise ->
                TextButton(onClick = { selected = exercise.id; picking = false }) { Text(exercise.name) }
            }
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (plan != null) item {
            Text(plan.getString("title"), style = MaterialTheme.typography.titleLarge)
            if (plan.has("deloadUntil")) Text("Разгрузка · оставляй минимум 4 повтора в запасе, без прибавки веса")
            else if (plan.optBoolean("returning")) Text("Облегчённое возвращение после болезни")
            else if (plan.has("dayLevel")) Text(listOf("Зелёный день", "Жёлтый день", "Красный день")[plan.getInt("dayLevel")])
            if (plan.optInt("minReserve") > 0) Text("Оставляйте минимум 2 повтора в запасе.")
            val planned = plan.getJSONArray("items")
            val progress = countPlanSets(planned, entries.filterNot { it.warmup }, measured.filterNot { it.warmup })
            val required = progress.filterNot { it.optional }
            val total = required.sumOf { it.target }
            val done = required.sumOf { it.done }
            if (total > 0) {
                Text("Основные подходы · $done из $total · ${100 * done / total}%")
                LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
                Text(if (done == total) "Все основные подходы записаны" else "Осталось подходов · ${total - done}")
                Text("В прогресс входят только рабочие подходы.", style = MaterialTheme.typography.bodySmall)
            }
            for (i in 0 until planned.length()) {
                val row = planned.getJSONArray(i)
                val exerciseId = row.getString(0)
                val extra = plan.optInt("reserve$i")
                if (extra > 0) Text("Запас +$extra к обычному. Сегодня без плановой прибавки веса.")
                TextButton(onClick = { selected = exerciseId }) {
                    val count = progress[i]
                    val mark = if (count.done == count.target) "✓ " else ""
                    Text("$mark${catalog.find(exerciseId)?.name ?: exerciseId} · ${row.getString(1)} · ${count.done}/${count.target}")
                }
                val original = row.optString(2, exerciseId)
                val options = (listOf(original) + catalog.find(original)?.substitutes.orEmpty())
                    .distinct().mapNotNull { catalog.find(it) }
                    .filter { option -> option.joints.none { it.name == plan.optString("excludedJoint") } }
                if (options.size > 1) {
                    TextButton(onClick = { replacing = i; candidate = "" }) { Text("Заменить упражнение") }
                }
                if (replacing == i) {
                    val template = plan.optString("template")
                    fun replace(permanent: Boolean) {
                        val choice = catalog.find(candidate) ?: return
                        val updated = org.json.JSONObject(plan.toString())
                        val changed = updated.getJSONArray("items").getJSONArray(i)
                        val previous = changed.optJSONArray(3) ?: org.json.JSONArray()
                        if (choice.id != exerciseId && exerciseId !in (0 until previous.length()).map { previous.getString(it) }) {
                            previous.put(exerciseId)
                        }
                        changed.put(0, choice.id).put(2, original).put(3, previous)
                        scope.launch {
                            if (dao.changePlan(id, requireNotNull(snapshot), updated.toString()) == 1) {
                                if (permanent) {
                                    val key = "$template/$i/$original"
                                    val edit = replacements.edit()
                                    if (choice.id == original) edit.remove(key).remove("$key/name")
                                    else edit.putString(key, choice.id).putString("$key/name", choice.name)
                                    edit.apply()
                                }
                                selected = choice.id
                                replacing = -1
                            } else error = true
                        }
                    }
                    AlertDialog(
                        onDismissRequest = { replacing = -1 },
                        title = { Text("Замена для этого дня") },
                        text = {
                            LazyColumn {
                                items(options) { option ->
                                    TextButton(onClick = { candidate = option.id }) {
                                        Text((if (candidate == option.id) "✓ " else "") + option.name +
                                            if (option.id == original) " (исходное)" else "")
                                    }
                                }
                                item {
                                    Text("План подходов сохраняется. Подбери вес заново.")
                                    if (template.isEmpty()) Text("Для ранее начатой тренировки доступна только разовая замена.")
                                }
                            }
                        },
                        confirmButton = {
                            if (template.isNotEmpty()) TextButton(enabled = candidate.isNotEmpty(), onClick = { replace(true) }) {
                                Text("Сейчас и в дальнейшем")
                            }
                        },
                        dismissButton = {
                            TextButton(enabled = candidate.isNotEmpty(), onClick = { replace(false) }) { Text("Только сейчас") }
                            TextButton(onClick = { replacing = -1 }) { Text("Отмена") }
                        }
                    )
                }
            }
        }
        restStarted?.let { start ->
            item(key = "rest") {
                val seconds by produceState(0L, start) {
                    while (true) {
                        value = (android.os.SystemClock.elapsedRealtime() - start).coerceAtLeast(0) / 1000
                        kotlinx.coroutines.delay(500)
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Отдых %d:%02d".format(seconds / 60, seconds % 60))
                    TextButton(onClick = { restStarted = null }) { Text("Скрыть") }
                }
            }
        }
        item {
            OutlinedButton(onClick = { query = ""; picking = true }) { Text("Выбрать упражнение") }
        }
        val exercise = catalog.find(selected)
        if (exercise != null && plan != null && !warmup) item(key = "advice_$selected") {
            val history by remember(selected) { dao.previousWork(selected) }.collectAsState(initial = emptyList())
            val rows = plan.getJSONArray("items")
            val target = (0 until rows.length()).map { rows.getJSONArray(it) }
                .firstOrNull { it.getString(0) == selected }?.getString(1)
            val adjusted = (0 until rows.length()).any {
                rows.getJSONArray(it).getString(0) == selected && plan.optInt("reserve$it") > 0
            }
            if (!plan.has("deloadUntil") && !adjusted && target != null && Equipment.ASSISTED_MACHINE !in exercise.equipment) {
                val recent by remember(selected) { dao.plateauSets(selected) }.collectAsState(initial = emptyList())
                val plateau = plan.optInt("dayLevel", -1) == 0 &&
                    possiblePlateau(recent, target.substringBefore('×').toIntOrNull() ?: 0) &&
                    history.lastOrNull()?.entry?.workoutId == recent.lastOrNull()?.workoutId
                if (plateau) {
                    Text("В трёх сопоставимых тренировках вес и повторы не выросли. Возможен застой.")
                    Text("Можно снизить рабочий вес примерно на 10% и снова пройти диапазон или выбрать замену упражнения.")
                } else progressionHint(history, target, exercise.loadType)?.let { Text(it) }
            }
        }
        val repeatId = exercise?.id ?: entries.lastOrNull()?.exerciseId
        if (repeatId != null) item(key = "repeat_$repeatId") {
            val previous by remember(dao, repeatId) { dao.latest(repeatId) }.collectAsState(initial = null)
            previous?.let { last ->
                OutlinedButton(enabled = !saving, onClick = {
                    save(last.copy(id = 0, workoutId = id))
                }) { Text("Повторить рабочий: ${catalog.find(repeatId)?.name} · ${last.kg} кг × ${last.reps}") }
            }
        }
        if (exercise?.loadType == LoadType.CARDIO) item(key = exercise.id) {
            CardioForm(exercise, saving) { minutes, speed, incline ->
                if (!saving) {
                    saving = true
                    scope.launch {
                        try {
                            dao.recordCardio(CardioEntry(workoutId = id, exerciseId = exercise.id,
                                minutes = minutes, speed = speed, incline = incline))
                            error = false
                            selected = ""
                        } catch (e: android.database.SQLException) {
                            error = true
                        } finally { saving = false }
                    }
                }
            }
        } else if (exercise != null && exercise.id in setOf("plank","dead_hang","side_plank","farmer_walk")) item(key = exercise.id) {
            WarmupChoice(warmup) { warmup = it }
            MeasuredForm(id, exercise, saving) { entry ->
                if (!saving) {
                    saving = true
                    scope.launch {
                        try {
                            dao.recordMeasured(entry.copy(warmup = warmup))
                            error = false
                            restStarted = android.os.SystemClock.elapsedRealtime()
                        } catch (e: android.database.SQLException) {
                            error = true
                        } finally { saving = false }
                    }
                }
            }
        } else if (exercise != null) item {
            Text(exercise.name, style = MaterialTheme.typography.titleLarge)
            val label = when {
                Equipment.ASSISTED_MACHINE in exercise.equipment -> "Противовес, кг"
                exercise.loadType == LoadType.DUMBBELLS -> "Вес одной гантели, кг"
                exercise.loadType == LoadType.BODYWEIGHT -> "Дополнительный вес, кг"
                else -> "Рабочий вес, кг"
            }
            WarmupChoice(warmup) { warmup = it }
            OutlinedTextField(weight, { weight = it }, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            val currentWeight = weight.replace(',', '.').toBigDecimalOrNull()
            val weights = if (exercise.loadType == LoadType.DUMBBELLS)
                ((0..10) + (12..30 step 2) + listOf(34, 38, 40)).map { it.toBigDecimal() }
            else emptyList()
            val step = java.math.BigDecimal("2.5")
            val base = currentWeight ?: java.math.BigDecimal.ZERO
            val lower = weights.lastOrNull { it < base } ?: (base - step).max(java.math.BigDecimal.ZERO)
            val higher = weights.firstOrNull { it > base } ?: (base + step)
            Row {
                TextButton(enabled = base.signum() > 0, onClick = { weight = lower.stripTrailingZeros().toPlainString() }) { Text("− вес") }
                TextButton(onClick = { weight = higher.stripTrailingZeros().toPlainString() }) { Text("+ вес") }
            }
            OutlinedTextField(reps, { reps = it }, label = { Text("Повторы") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            val entered = reps.toIntOrNull() ?: 0
            Row {
                TextButton(enabled = entered > 1, onClick = { reps = (entered - 1).toString() }) { Text("− повтор") }
                TextButton(enabled = entered < Int.MAX_VALUE, onClick = { reps = (entered + 1).toString() }) { Text("+ повтор") }
            }
            val kg = weight.trim().replace(',', '.').toDoubleOrNull()
            val count = reps.toIntOrNull()
            Button(enabled = !saving && kg != null && kg.isFinite() && kg >= 0 && count != null && count > 0,
                onClick = {
                    if (!saving && kg != null && count != null) {
                        save(SetEntry(workoutId = id, exerciseId = exercise.id, kg = kg, reps = count, warmup = warmup))
                    }
                }) { Text("Записать подход") }
        }
        if (error) item { Text("Не удалось сохранить запись. Попробуйте ещё раз.") }
        items(cardio, key = { "cardio_${it.id}" }) { CardioRow(it, catalog) }
        items(measured, key = { "measured_${it.id}" }) { if (it.warmup) Text("Разминка")
                    MeasuredRow(it, catalog) }
        item { Text("Записано подходов: ${entries.size + measured.size}, из них разминочных — ${entries.count { it.warmup } + measured.count { it.warmup }}") }
        val lastByExercise = entries.filterNot { it.warmup }.associateBy { it.exerciseId }
        items(entries, key = { it.id }) { entry ->
            Text("${if (entry.warmup) "Разминка · " else ""}${catalog.find(entry.exerciseId)?.name ?: entry.exerciseId} · ${entry.kg} кг × ${entry.reps}")
            if (lastByExercise[entry.exerciseId]?.id == entry.id) {
                var expanded by remember { mutableStateOf(false) }
                TextButton(onClick = { expanded = true }) {
                    Text(entry.rir?.let { "Запас: $it повт." } ?: "Указать запас повторов")
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("Сколько ещё могли сделать?") }, enabled = false, onClick = {})
                    for (value in listOf(0, 1, 2, 3, 4, 5, null)) {
                        DropdownMenuItem(text = { Text(value?.let { "$it" } ?: "Не указан") }, onClick = {
                            expanded = false
                            scope.launch { dao.setLastReserve(entry.id, id, entry.exerciseId, value) }
                        })
                    }
                }
            }
        }
        item {
            OutlinedButton(enabled = !saving, onClick = { scope.launch { dao.finish(id, System.currentTimeMillis()) } }) {
                Text("Завершить тренировку")
            }
        }
    }
}

@Composable
private fun HistoryScreen(dao: WorkoutDao, catalog: ExerciseCatalog, modifier: Modifier, close: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    val back = { if (selected == null) close() else selected = null }
    BackHandler(onBack = back)
    val workouts by remember(dao) { dao.history() }.collectAsState(initial = emptyList())
    val date = remember { java.text.DateFormat.getDateTimeInstance() }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = back) { Text(if (selected == null) "К дневнику" else "К списку тренировок") }
        Text("История тренировок", style = MaterialTheme.typography.headlineMedium)
        val id = selected
        if (id == null) {
            val monday = java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY)
            val zone = java.time.ZoneId.systemDefault()
            val minutes by remember(monday, zone, dao) {
                dao.weeklyCardio(monday.atStartOfDay(zone).toInstant().toEpochMilli(),
                    monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli())
            }.collectAsState(initial = 0L)
            Text("Кардио за неделю: $minutes мин")
            if (workouts.isEmpty()) Text("Здесь появятся завершённые тренировки.")
            LazyColumn {
                items(workouts, key = { it.id }) { workout ->
                    TextButton(onClick = { selected = workout.id }) {
                        Text(date.format(java.util.Date(workout.startedAt)))
                    }
                }
            }
        } else {
            val entries by remember(id) { dao.entries(id) }.collectAsState(initial = emptyList())
            val cardio by remember(id) { dao.cardio(id) }.collectAsState(initial = emptyList())
            workouts.find { it.id == id }?.let { Text(date.format(java.util.Date(it.startedAt))) }
            val measured by remember(id) { dao.measuredSets(id) }.collectAsState(initial = emptyList())
            Text("Подходов: ${entries.size + measured.size}, из них разминочных — ${entries.count { it.warmup } + measured.count { it.warmup }}")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cardio, key = { "cardio_${it.id}" }) { CardioRow(it, catalog) }
                items(measured, key = { "measured_${it.id}" }) { if (it.warmup) Text("Разминка")
                    MeasuredRow(it, catalog) }
                items(entries, key = { it.id }) { entry ->
                    Text("${if (entry.warmup) "Разминка · " else ""}${catalog.find(entry.exerciseId)?.name ?: entry.exerciseId} · ${entry.kg} кг × ${entry.reps}")
                    entry.rir?.let { Text("Запас: $it повт.") }
                }
            }
        }
    }
}

@Composable
private fun WarmupChoice(warmup: Boolean, choose: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !warmup, onClick = { choose(false) }, label = { Text("Рабочий") })
        FilterChip(selected = warmup, onClick = { choose(true) }, label = { Text("Разминочный") })
    }
}
