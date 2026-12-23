package com.fitnesstracker.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object TodayRoute

@Serializable
data object TrainRoute

@Serializable
data object CardioRoute

@Serializable
data object BodyRoute

@Serializable
data object MetricsRoute

@Serializable
data object SettingsRoute

@Serializable
data class ActiveWorkoutRoute(val sessionId: Long)

@Serializable
data class ExerciseLibraryRoute(val selectForSessionId: Long? = null)

@Serializable
data class RoutineEditorRoute(val routineId: Long? = null)

@Serializable
data object ActiveRunRoute

@Serializable
data class CardioDetailRoute(val sessionId: Long)

@Serializable
data class PhotoCompareRoute(val leftPhotoId: Long, val rightPhotoId: Long)

@Serializable
data class ExerciseTrendRoute(val exerciseId: Long)
