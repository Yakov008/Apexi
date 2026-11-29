package io.github.yakov008.apexi.domain.exercise

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExerciseCatalogTest {

    private fun exercise(
        id: String,
        name: String = "Exercise $id",
        group: CatalogGroup = CatalogGroup.QUADS,
        substitutes: List<String> = emptyList(),
        technique: List<String> = listOf("Step 1", "Step 2", "Step 3"),
    ) = Exercise(
        id = id,
        name = name,
        group = group,
        primaryMuscles = listOf(Muscle.QUADRICEPS),
        secondaryMuscles = emptyList(),
        equipment = listOf(Equipment.MACHINE),
        joints = listOf(Joint.KNEE),
        loadType = LoadType.PLATES,
        difficulty = Difficulty.LOW,
        technique = technique,
        mistakes = listOf("Mistake"),
        safety = emptyList(),
        substitutes = substitutes,
        rationale = "Why",
        confidence = Confidence.MODERATE,
        sources = listOf(Source("Source", null)),
    )

    @Test
    fun `valid catalog has no problems`() {
        val catalog = ExerciseCatalog(
            listOf(
                exercise("hack_squat", substitutes = listOf("leg_press")),
                exercise("leg_press", substitutes = listOf("hack_squat")),
            ),
        )
        assertEquals(emptyList(), catalog.validate())
    }

    @Test
    fun `unknown and self substitutes are reported`() {
        val catalog = ExerciseCatalog(listOf(exercise("hack_squat", substitutes = listOf("hack_squat", "missing"))))
        val problems = catalog.validate()
        assertTrue(problems.any { "lists itself" in it })
        assertTrue(problems.any { "unknown substitute 'missing'" in it })
    }

    @Test
    fun `duplicate ids and short technique are reported`() {
        val catalog = ExerciseCatalog(
            listOf(exercise("a"), exercise("a", technique = listOf("Only one step"))),
        )
        val problems = catalog.validate()
        assertTrue(problems.any { "Duplicate id: a" in it })
        assertTrue(problems.any { "at least 3 steps" in it })
    }

    @Test
    fun `search ignores case and surrounding spaces`() {
        val catalog = ExerciseCatalog(listOf(exercise("leg_press", name = "Жим ногами"), exercise("hack_squat", name = "Гакк-присед")))
        assertEquals(listOf("leg_press"), catalog.search("  жим ").map { it.id })
        assertEquals(2, catalog.search("").size)
    }

    @Test
    fun `groups keep catalog order and skip empty sections`() {
        val catalog = ExerciseCatalog(
            listOf(exercise("bench", group = CatalogGroup.CHEST), exercise("squat", group = CatalogGroup.QUADS)),
        )
        assertEquals(listOf(CatalogGroup.QUADS, CatalogGroup.CHEST), catalog.byGroup().keys.toList())
    }
}
