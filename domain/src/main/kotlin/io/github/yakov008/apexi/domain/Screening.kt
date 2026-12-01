package io.github.yakov008.apexi.domain

enum class ScreeningResult { ADULT_ONLY, STOP, CONSULT, CAUTION, STANDARD }

fun screen(adult: Boolean, symptom: Boolean, diagnosis: Boolean, pregnancy: Boolean, injury: Boolean) = when {
    !adult -> ScreeningResult.ADULT_ONLY
    symptom || pregnancy -> ScreeningResult.STOP
    diagnosis -> ScreeningResult.CONSULT
    injury -> ScreeningResult.CAUTION
    else -> ScreeningResult.STANDARD
}
