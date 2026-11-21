package io.github.yakov008.apexi.domain.exercise

/** The full list of exercises with lookups used by the catalog screens. */
class ExerciseCatalog(val exercises: List<Exercise>) {

    private val byId: Map<String, Exercise> = exercises.associateBy { it.id }

    fun find(id: String): Exercise? = byId[id]

    fun substitutesOf(exercise: Exercise): List<Exercise> = exercise.substitutes.mapNotNull(byId::get)

    /** Exercises grouped by catalog section, in the order of [CatalogGroup]. */
    fun byGroup(): Map<CatalogGroup, List<Exercise>> =
        CatalogGroup.entries
            .associateWith { group -> exercises.filter { it.group == group } }
            .filterValues { it.isNotEmpty() }

    /** Case-insensitive search by name. */
    fun search(query: String): List<Exercise> {
        val q = query.trim()
        if (q.isEmpty()) return exercises
        return exercises.filter { it.name.contains(q, ignoreCase = true) }
    }

    /**
     * Checks the content rules every card must follow. Returns human-readable problems;
     * an empty list means the catalog is valid. Runs as a unit test on the bundled content.
     */
    fun validate(): List<String> {
        val problems = mutableListOf<String>()

        exercises.groupBy { it.id }
            .filterValues { it.size > 1 }
            .keys
            .forEach { problems += "Duplicate id: $it" }

        for (e in exercises) {
            val where = "Exercise '${e.id}'"
            if (!e.id.matches(ID_PATTERN)) problems += "$where: id must be lowercase snake_case"
            if (e.name.isBlank()) problems += "$where: name is blank"
            if (e.primaryMuscles.isEmpty()) problems += "$where: no primary muscles"
            if (e.equipment.isEmpty()) problems += "$where: no equipment"
            if (e.loadType != LoadType.CARDIO) {
                if (e.joints.isEmpty()) problems += "$where: no joints"
                if (e.technique.size < 3) problems += "$where: technique needs at least 3 steps"
                if (e.mistakes.isEmpty()) problems += "$where: no common mistakes"
            }
            if (e.rationale.isBlank()) problems += "$where: rationale is blank"
            if (e.sources.isEmpty()) problems += "$where: no sources"
            for (s in e.substitutes) {
                when {
                    s == e.id -> problems += "$where: lists itself as a substitute"
                    s !in byId -> problems += "$where: unknown substitute '$s'"
                }
            }
        }
        return problems
    }

    private companion object {
        val ID_PATTERN = Regex("[a-z][a-z0-9_]*")
    }
}
