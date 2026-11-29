package io.github.yakov008.apexi

import io.github.yakov008.apexi.domain.exercise.*

internal val CatalogGroup.label: String get() = when (this) {
    CatalogGroup.QUADS -> "Квадрицепс"
    CatalogGroup.POSTERIOR_CHAIN -> "Ягодицы и задняя поверхность бедра"
    CatalogGroup.CALVES -> "Икры"
    CatalogGroup.CHEST -> "Грудь"
    CatalogGroup.BACK -> "Спина"
    CatalogGroup.SHOULDERS -> "Плечи"
    CatalogGroup.ARMS -> "Руки"
    CatalogGroup.FOREARMS -> "Предплечья"
    CatalogGroup.CORE -> "Кор"
    CatalogGroup.CARDIO -> "Кардио"
}

internal val Muscle.label: String get() = when (this) {
    Muscle.QUADRICEPS -> "квадрицепс"
    Muscle.HAMSTRINGS -> "задняя поверхность бедра"
    Muscle.GLUTES -> "ягодицы"
    Muscle.ADDUCTORS -> "приводящие мышцы"
    Muscle.CALVES -> "икры"
    Muscle.CHEST -> "грудные мышцы"
    Muscle.LATS -> "широчайшие"
    Muscle.UPPER_BACK -> "верх спины"
    Muscle.LOWER_BACK -> "разгибатели спины"
    Muscle.TRAPS -> "трапеции"
    Muscle.FRONT_DELTS -> "передние дельты"
    Muscle.SIDE_DELTS -> "средние дельты"
    Muscle.REAR_DELTS -> "задние дельты"
    Muscle.BICEPS -> "бицепс"
    Muscle.TRICEPS -> "трицепс"
    Muscle.FOREARMS -> "предплечья"
    Muscle.ABS -> "мышцы живота"
    Muscle.OBLIQUES -> "косые мышцы живота"
    Muscle.HIP_FLEXORS -> "сгибатели бедра"
    Muscle.CARDIOVASCULAR -> "сердечно-сосудистая система"
}

internal val Equipment.label: String get() = when (this) {
    Equipment.BARBELL -> "штанга"
    Equipment.EZ_BAR -> "изогнутый гриф"
    Equipment.TRAP_BAR -> "трэп-гриф"
    Equipment.DUMBBELLS -> "гантели"
    Equipment.SMITH_MACHINE -> "машина Смита"
    Equipment.CABLE -> "блок"
    Equipment.MACHINE -> "тренажёр"
    Equipment.PLATE_LOADED_MACHINE -> "тренажёр с блинами"
    Equipment.BENCH -> "скамья"
    Equipment.PULL_UP_BAR -> "турник"
    Equipment.DIP_BARS -> "брусья"
    Equipment.ASSISTED_MACHINE -> "гравитрон"
    Equipment.WEIGHT_BELT -> "пояс с отягощением"
    Equipment.BODYWEIGHT -> "собственный вес"
    Equipment.TREADMILL -> "беговая дорожка"
    Equipment.CARDIO_MACHINE -> "кардиотренажёр"
}

internal val Joint.label: String get() = when (this) {
    Joint.SHOULDER -> "плечо"
    Joint.ELBOW -> "локоть"
    Joint.WRIST -> "запястье"
    Joint.LOWER_BACK -> "поясница"
    Joint.HIP -> "тазобедренный сустав"
    Joint.KNEE -> "колено"
    Joint.ANKLE -> "голеностоп"
}

internal val Confidence.label: String get() = when (this) {
    Confidence.CONSENSUS -> "консенсус"
    Confidence.MODERATE -> "умеренные данные"
    Confidence.LOW -> "спорно / мало данных"
    Confidence.UNKNOWN -> "не знаю"
}
