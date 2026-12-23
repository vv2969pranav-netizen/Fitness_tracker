package com.fitnesstracker.app.domain.model

enum class AppTab(val routeKey: String, val label: String) {
    TODAY("today", "Today"),
    TRAIN("train", "Train"),
    CARDIO("cardio", "Cardio"),
    BODY("body", "Body"),
    METRICS("metrics", "Metrics");

    companion object {
        fun fromRouteKey(key: String?): AppTab {
            return entries.firstOrNull { it.routeKey == key } ?: TODAY
        }
    }
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System");

    companion object {
        fun fromName(name: String?): ThemeMode {
            return entries.firstOrNull { it.name == name } ?: DARK
        }
    }
}

enum class UnitSystem(val label: String) {
    METRIC("Metric"),
    IMPERIAL("Imperial");

    companion object {
        fun fromName(name: String?): UnitSystem {
            return entries.firstOrNull { it.name == name } ?: METRIC
        }
    }
}

enum class MuscleGroup(val label: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    CALVES("Calves"),
    CORE("Core"),
    FULL_BODY("Full Body");

    companion object {
        fun fromName(name: String?): MuscleGroup {
            return entries.firstOrNull { it.name == name } ?: FULL_BODY
        }
    }
}

enum class Equipment(val label: String) {
    BARBELL("Barbell"),
    DUMBBELL("Dumbbell"),
    CABLE("Cable"),
    MACHINE("Machine"),
    BODYWEIGHT("Bodyweight"),
    KETTLEBELL("Kettlebell"),
    BAND("Band"),
    OTHER("Other");

    companion object {
        fun fromName(name: String?): Equipment {
            return entries.firstOrNull { it.name == name } ?: OTHER
        }
    }
}

enum class CardioActivityType(val label: String) {
    RUN("Run"),
    WALK("Walk"),
    CYCLE("Cycle"),
    OTHER("Other");

    companion object {
        fun fromName(name: String?): CardioActivityType {
            return entries.firstOrNull { it.name == name } ?: RUN
        }
    }
}

enum class PhotoAngle(val label: String) {
    FRONT("Front"),
    SIDE("Side"),
    BACK("Back");

    companion object {
        fun fromName(name: String?): PhotoAngle {
            return entries.firstOrNull { it.name == name } ?: FRONT
        }
    }
}

enum class TimeRange(val label: String, val days: Int?) {
    FOUR_WEEKS("4W", 28),
    TWELVE_WEEKS("12W", 84),
    ONE_YEAR("1Y", 365),
    ALL("ALL", null);

    fun startEpochMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val d = days ?: return 0L
        return (nowMillis - d.toLong() * MILLIS_PER_DAY).coerceAtLeast(0L)
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
