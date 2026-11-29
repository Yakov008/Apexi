package io.github.yakov008.apexi.domain.exercise

/**
 * One exercise card from the catalog (docs/stage2-exercises-shortlist.md, decision #18).
 *
 * Content is read-only: it ships inside the app and is approved by the founder before release.
 */
data class Exercise(
    /** Stable identifier used in templates, workout history and substitutes, e.g. "hack_squat". */
    val id: String,
    val name: String,
    val group: CatalogGroup,
    val primaryMuscles: List<Muscle>,
    val secondaryMuscles: List<Muscle>,
    val equipment: List<Equipment>,
    /** Joints the exercise loads; used to offer substitutes when a joint hurts (readiness rules, section 5). */
    val joints: List<Joint>,
    val loadType: LoadType,
    val difficulty: Difficulty,
    val technique: List<String>,
    val mistakes: List<String>,
    val safety: List<String>,
    /** Ids of exercises that can replace this one. */
    val substitutes: List<String>,
    /** Why this exercise is in Apexi, shown behind the "why?" button. */
    val rationale: String,
    val confidence: Confidence,
    val sources: List<Source>,
)

data class Source(val title: String, val url: String?)

/** Sections of the catalog screen. */
enum class CatalogGroup {
    QUADS,
    POSTERIOR_CHAIN,
    CALVES,
    CHEST,
    BACK,
    SHOULDERS,
    ARMS,
    FOREARMS,
    CORE,
    CARDIO,
}

enum class Muscle {
    QUADRICEPS,
    HAMSTRINGS,
    GLUTES,
    ADDUCTORS,
    CALVES,
    CHEST,
    LATS,
    UPPER_BACK,
    LOWER_BACK,
    TRAPS,
    FRONT_DELTS,
    SIDE_DELTS,
    REAR_DELTS,
    BICEPS,
    TRICEPS,
    FOREARMS,
    ABS,
    OBLIQUES,
    HIP_FLEXORS,
    CARDIOVASCULAR,
}

enum class Equipment {
    BARBELL,
    EZ_BAR,
    TRAP_BAR,
    DUMBBELLS,
    SMITH_MACHINE,
    CABLE,
    MACHINE,
    PLATE_LOADED_MACHINE,
    BENCH,
    PULL_UP_BAR,
    DIP_BARS,
    ASSISTED_MACHINE,
    WEIGHT_BELT,
    BODYWEIGHT,
    TREADMILL,
    CARDIO_MACHINE,
}

enum class Joint { SHOULDER, ELBOW, WRIST, LOWER_BACK, HIP, KNEE, ANKLE }

/** How weight is added, which decides the progression step (progression rules, rule 1). */
enum class LoadType {
    /** Barbell, Smith machine, plate-loaded machines: plates on both sides. */
    PLATES,
    DUMBBELLS,
    /** Cable and selectorized machines: weight stack. */
    STACK,
    /** Reps first, then a weight belt or less assistance. */
    BODYWEIGHT,
    /** Logged as minutes, not sets (decision #19). */
    CARDIO,
}

/** How hard the technique is for a self-taught lifter. */
enum class Difficulty { LOW, MEDIUM, HIGH }

/** Confidence labels from docs/stage2-sources-policy.md. */
enum class Confidence { CONSENSUS, MODERATE, LOW, UNKNOWN }
