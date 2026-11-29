package io.github.yakov008.apexi.data.content

import io.github.yakov008.apexi.domain.exercise.CatalogGroup
import io.github.yakov008.apexi.domain.exercise.Confidence
import io.github.yakov008.apexi.domain.exercise.Difficulty
import io.github.yakov008.apexi.domain.exercise.Equipment
import io.github.yakov008.apexi.domain.exercise.Exercise
import io.github.yakov008.apexi.domain.exercise.ExerciseCatalog
import io.github.yakov008.apexi.domain.exercise.Joint
import io.github.yakov008.apexi.domain.exercise.LoadType
import io.github.yakov008.apexi.domain.exercise.Muscle
import io.github.yakov008.apexi.domain.exercise.Source
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads the bundled exercise content (assets/content/exercises.json) into domain models.
 *
 * The JSON shape lives here, in the data layer, so :domain stays free of serialization details.
 */
object ExerciseContent {

    const val ASSET_PATH = "content/exercises.json"

    private val json = Json { ignoreUnknownKeys = false }

    fun parse(text: String): ExerciseCatalog {
        val file = json.decodeFromString<ExerciseFileDto>(text)
        return ExerciseCatalog(file.exercises.map { it.toDomain() })
    }
}

@Serializable
internal data class ExerciseFileDto(
    val version: Int,
    val exercises: List<ExerciseDto>,
)

@Serializable
internal data class ExerciseDto(
    val id: String,
    val name: String,
    val group: CatalogGroup,
    val primaryMuscles: List<Muscle>,
    val secondaryMuscles: List<Muscle> = emptyList(),
    val equipment: List<Equipment>,
    val joints: List<Joint> = emptyList(),
    val loadType: LoadType,
    val difficulty: Difficulty,
    val technique: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val safety: List<String> = emptyList(),
    val substitutes: List<String> = emptyList(),
    val rationale: String,
    val confidence: Confidence,
    val sources: List<SourceDto>,
) {
    fun toDomain() = Exercise(
        id = id,
        name = name,
        group = group,
        primaryMuscles = primaryMuscles,
        secondaryMuscles = secondaryMuscles,
        equipment = equipment,
        joints = joints,
        loadType = loadType,
        difficulty = difficulty,
        technique = technique,
        mistakes = mistakes,
        safety = safety,
        substitutes = substitutes,
        rationale = rationale,
        confidence = confidence,
        sources = sources.map { Source(it.title, it.url) },
    )
}

@Serializable
internal data class SourceDto(val title: String, val url: String? = null)
