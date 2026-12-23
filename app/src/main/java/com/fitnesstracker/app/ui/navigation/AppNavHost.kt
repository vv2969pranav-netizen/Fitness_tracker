package com.fitnesstracker.app.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.AppTab
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.WorkoutSession
import com.fitnesstracker.app.ui.body.BodyScreen
import com.fitnesstracker.app.ui.body.PhotoCompareScreen
import com.fitnesstracker.app.ui.cardio.ActiveRunScreen
import com.fitnesstracker.app.ui.cardio.CardioDetailScreen
import com.fitnesstracker.app.ui.cardio.CardioScreen
import com.fitnesstracker.app.ui.metrics.ExerciseTrendScreen
import com.fitnesstracker.app.ui.metrics.MetricsScreen
import com.fitnesstracker.app.ui.settings.SettingsScreen
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import com.fitnesstracker.app.ui.today.TodayScreen
import com.fitnesstracker.app.ui.train.ActiveWorkoutScreen
import com.fitnesstracker.app.ui.train.ExerciseLibraryScreen
import com.fitnesstracker.app.ui.train.RoutineEditorScreen
import com.fitnesstracker.app.ui.train.TrainScreen
import kotlinx.coroutines.delay

@Composable
fun AppNavHost(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()

    val colors = TelemetryTheme.colors

    if (!settingsLoaded) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background),
        )
        return
    }

    val navController = rememberNavController()
    val startDestination = remember { settings.startTab.toRoute() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTab = currentDestination?.toAppTab()
    val showBottomBar = currentTab != null

    val isOnActiveWorkout = currentDestination?.hasRoute<ActiveWorkoutRoute>() == true
    val isOnActiveRun = currentDestination?.hasRoute<ActiveRunRoute>() == true
    val isSelectingExerciseForWorkout = currentDestination?.hasRoute<ExerciseLibraryRoute>() == true

    val showWorkoutStrip = activeWorkout != null &&
        !isOnActiveWorkout &&
        !isSelectingExerciseForWorkout &&
        !isOnActiveRun

    val showRunStrip = gpsState.isActive && !isOnActiveRun

    fun navigateToTab(tab: AppTab) {
        navController.navigate(tab.toRoute()) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showRunStrip || showWorkoutStrip || showBottomBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (showBottomBar) colors.surface else colors.surfaceRaised)
                        .navigationBarsPadding(),
                ) {
                    if (showRunStrip) {
                        ActiveRunStrip(
                            activityLabel = gpsState.activityType.label.uppercase(),
                            isPaused = gpsState.isPaused,
                            distanceMeters = gpsState.distanceMeters,
                            elapsedMs = gpsState.elapsedMs,
                            unitSystem = settings.unitSystem,
                            onClick = {
                                navController.navigate(ActiveRunRoute) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                    if (showWorkoutStrip) {
                        activeWorkout?.let { session ->
                            ActiveWorkoutStrip(
                                session = session,
                                onClick = {
                                    navController.navigate(ActiveWorkoutRoute(session.id)) {
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }
                    }
                    if (showBottomBar && currentTab != null) {
                        BottomNavBar(
                            currentTab = currentTab,
                            onSelectTab = ::navigateToTab,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            composable<TodayRoute> {
                TodayScreen(
                    onOpenSettings = {
                        navController.navigate(SettingsRoute) {
                            launchSingleTop = true
                        }
                    },
                    onStartEmptyWorkout = { sessionId ->
                        navController.navigate(ActiveWorkoutRoute(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenActiveWorkout = { sessionId ->
                        navController.navigate(ActiveWorkoutRoute(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onStartGpsRun = {
                        if (gpsState.isActive) {
                            navController.navigate(ActiveRunRoute) {
                                launchSingleTop = true
                            }
                        } else {
                            navigateToTab(AppTab.CARDIO)
                        }
                    },
                    onNavigateTab = ::navigateToTab,
                    onOpenCardioDetail = { sessionId ->
                        navController.navigate(CardioDetailRoute(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenBody = {
                        navigateToTab(AppTab.BODY)
                    },
                )
            }

            composable<TrainRoute> {
                TrainScreen(
                    onOpenActiveWorkout = { sessionId ->
                        navController.navigate(ActiveWorkoutRoute(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenRoutineEditor = { routineId ->
                        navController.navigate(RoutineEditorRoute(routineId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenExerciseLibrary = {
                        navController.navigate(ExerciseLibraryRoute(selectForSessionId = null)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenExerciseTrend = { exerciseId ->
                        navController.navigate(ExerciseTrendRoute(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<CardioRoute> {
                CardioScreen(
                    onStartActiveRun = {
                        navController.navigate(ActiveRunRoute) {
                            launchSingleTop = true
                        }
                    },
                    onOpenCardioDetail = { sessionId ->
                        navController.navigate(CardioDetailRoute(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<BodyRoute> {
                BodyScreen(
                    onOpenCompare = { leftPhotoId, rightPhotoId ->
                        navController.navigate(PhotoCompareRoute(leftPhotoId, rightPhotoId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<MetricsRoute> {
                MetricsScreen(
                    onOpenExerciseTrend = { exerciseId ->
                        navController.navigate(ExerciseTrendRoute(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable<ActiveWorkoutRoute> { entry ->
                val route = entry.toRoute<ActiveWorkoutRoute>()
                ActiveWorkoutScreen(
                    sessionId = route.sessionId,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenExerciseLibrary = { sessionId ->
                        navController.navigate(ExerciseLibraryRoute(selectForSessionId = sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onFinished = {
                        navController.popBackStack()
                    },
                )
            }

            composable<ExerciseLibraryRoute> { entry ->
                val route = entry.toRoute<ExerciseLibraryRoute>()
                ExerciseLibraryScreen(
                    selectForSessionId = route.selectForSessionId,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenExerciseTrend = { exerciseId ->
                        navController.navigate(ExerciseTrendRoute(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<RoutineEditorRoute> { entry ->
                val route = entry.toRoute<RoutineEditorRoute>()
                RoutineEditorScreen(
                    routineId = route.routineId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable<ActiveRunRoute> {
                ActiveRunScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onFinished = { savedSessionId ->
                        if (savedSessionId != null && savedSessionId > 0L) {
                            navController.navigate(CardioDetailRoute(savedSessionId)) {
                                popUpTo<ActiveRunRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<CardioDetailRoute> { entry ->
                val route = entry.toRoute<CardioDetailRoute>()
                CardioDetailScreen(
                    sessionId = route.sessionId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable<PhotoCompareRoute> { entry ->
                val route = entry.toRoute<PhotoCompareRoute>()
                PhotoCompareScreen(
                    leftPhotoId = route.leftPhotoId,
                    rightPhotoId = route.rightPhotoId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable<ExerciseTrendRoute> { entry ->
                val route = entry.toRoute<ExerciseTrendRoute>()
                ExerciseTrendScreen(
                    exerciseId = route.exerciseId,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun ActiveWorkoutStrip(
    session: WorkoutSession,
    onClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    var nowMillis by remember(session.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.id) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised)
            .clickable(onClick = onClick),
    ) {
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(colors.accent),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ACTIVE WORKOUT",
                        style = type.sectionLabel,
                        color = colors.accent,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = session.name.ifBlank { "Workout" },
                        style = type.body,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = UnitConverter.formatDuration(session.durationMs(nowMillis)),
                        style = type.monoCompact,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.width(spacing.md))
                    Text(
                        text = "RESUME",
                        style = type.sectionLabel,
                        color = colors.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveRunStrip(
    activityLabel: String,
    isPaused: Boolean,
    distanceMeters: Double,
    elapsedMs: Long,
    unitSystem: UnitSystem,
    onClick: () -> Unit,
) {
    val colors = TelemetryTheme.colors
    val spacing = TelemetryTheme.spacing
    val type = TelemetryTheme.type

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised)
            .clickable(onClick = onClick),
    ) {
        HorizontalDivider(thickness = spacing.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(if (isPaused) colors.textMuted else colors.accent),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPaused) "GPS $activityLabel · PAUSED" else "GPS $activityLabel",
                        style = type.sectionLabel,
                        color = if (isPaused) colors.textSecondary else colors.accent,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = UnitConverter.formatDistance(distanceMeters, unitSystem),
                        style = type.bodyNumeric,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = UnitConverter.formatDuration(elapsedMs),
                        style = type.monoCompact,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.width(spacing.md))
                    Text(
                        text = "OPEN",
                        style = type.sectionLabel,
                        color = colors.accent,
                    )
                }
            }
        }
    }
}

private fun AppTab.toRoute(): Any = when (this) {
    AppTab.TODAY -> TodayRoute
    AppTab.TRAIN -> TrainRoute
    AppTab.CARDIO -> CardioRoute
    AppTab.BODY -> BodyRoute
    AppTab.METRICS -> MetricsRoute
}

private fun NavDestination.toAppTab(): AppTab? = when {
    hasRoute<TodayRoute>() -> AppTab.TODAY
    hasRoute<TrainRoute>() -> AppTab.TRAIN
    hasRoute<CardioRoute>() -> AppTab.CARDIO
    hasRoute<BodyRoute>() -> AppTab.BODY
    hasRoute<MetricsRoute>() -> AppTab.METRICS
    else -> null
}
