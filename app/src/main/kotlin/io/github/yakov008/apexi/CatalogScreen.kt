package io.github.yakov008.apexi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.yakov008.apexi.domain.exercise.*

@Composable
internal fun CatalogScreen(catalog: ExerciseCatalog, modifier: Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    var path by rememberSaveable { mutableStateOf(arrayOf<String>()) }
    val listState = rememberLazyListState()
    val card = path.lastOrNull()?.let(catalog::find)
    val back = { path = path.dropLast(1).toTypedArray() }
    BackHandler(enabled = card != null, onBack = back)
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (card == null) {
            Text("Каталог упражнений", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(query, { query = it }, singleLine = true,
                label = { Text("Поиск по названию") }, modifier = Modifier.fillMaxWidth())
            val groups = remember(query, catalog) { catalog.search(query).groupBy { it.group } }
            if (groups.isEmpty()) Text("Упражнений с таким названием нет")
            LazyColumn(state = listState) {
                for ((group, exercises) in groups) {
                    item { SectionTitle(group.label) }
                    items(exercises, key = { it.id }) { exercise ->
                        TextButton(onClick = { path = arrayOf(exercise.id) }) { Text(exercise.name) }
                    }
                }
            }
        } else {
            TextButton(onClick = back) { Text("Назад") }
            key(card.id) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)) {
                    item { Text(card.name, style = MaterialTheme.typography.headlineMedium) }
                    item { Text("Оборудование: " + card.equipment.joinToString { it.label }) }
                    item { Text("Основные мышцы: " + card.primaryMuscles.joinToString { it.label }) }
                    if (card.secondaryMuscles.isNotEmpty()) item { Text("Вспомогательные мышцы: " + card.secondaryMuscles.joinToString { it.label }) }
                    if (card.joints.isNotEmpty()) item { Text("Нагрузка на суставы: " + card.joints.joinToString { it.label }) }
                    item { SectionTitle("Техника") }
                    itemsIndexed(card.technique) { i, step -> Text("${i + 1}. $step") }
                    item { SectionTitle("Частые ошибки") }
                    items(card.mistakes) { Text(it) }
                    item { SectionTitle("Безопасность") }
                    items(card.safety) { Text(it) }
                    item { Text("Если сомневаетесь в технике, попросите дежурного тренера посмотреть один подход.") }
                    item { SectionTitle("Почему в программе") }
                    item { Text(card.rationale) }
                    item { Text("Уверенность: " + card.confidence.label) }
                    items(card.sources) { Text(it.title) }
                    item { SectionTitle("Чем заменить") }
                    items(catalog.substitutesOf(card)) { other ->
                        TextButton(onClick = { path = path + other.id }) { Text(other.name) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
}
