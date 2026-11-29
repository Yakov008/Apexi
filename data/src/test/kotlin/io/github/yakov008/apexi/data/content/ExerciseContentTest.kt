package io.github.yakov008.apexi.data.content

import io.github.yakov008.apexi.domain.exercise.CatalogGroup
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ExerciseContentTest {

    /** The real bundled content must always pass the catalog rules; this guards every content edit. */
    @Test
    fun `bundled exercises pass validation`() {
        val text = File("src/main/assets/${ExerciseContent.ASSET_PATH}").readText()
        val catalog = ExerciseContent.parse(text)
        assertEquals(emptyList(), catalog.validate())
    }

    @Test
    fun `json is mapped to domain models`() {
        val text = """
            {
              "version": 1,
              "exercises": [
                {
                  "id": "leg_press",
                  "name": "Жим ногами",
                  "group": "QUADS",
                  "primaryMuscles": ["QUADRICEPS"],
                  "secondaryMuscles": ["GLUTES"],
                  "equipment": ["PLATE_LOADED_MACHINE"],
                  "joints": ["KNEE", "HIP"],
                  "loadType": "PLATES",
                  "difficulty": "LOW",
                  "technique": ["a", "b", "c"],
                  "mistakes": ["m"],
                  "rationale": "r",
                  "confidence": "MODERATE",
                  "sources": [{ "title": "s" }]
                }
              ]
            }
        """.trimIndent()

        val exercise = ExerciseContent.parse(text).exercises.single()

        assertEquals("leg_press", exercise.id)
        assertEquals(CatalogGroup.QUADS, exercise.group)
        assertEquals(emptyList(), exercise.substitutes)
        assertEquals(null, exercise.sources.single().url)
    }
}
