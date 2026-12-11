package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.formatDuration
import com.example.ui.screens.ActiveWorkoutScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DataBackupScreen
import com.example.ui.screens.ExercisesScreen
import com.example.ui.screens.RoutinesScreen

const val ROUTE_ROUTINES = "routines"
const val ROUTE_EXERCISES = "exercises"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_BACKUP = "backup"
const val ROUTE_ACTIVE_WORKOUT = "active_workout"

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    TopDestination(ROUTE_ROUTINES, "Workouts", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_routines"),
    TopDestination(ROUTE_EXERCISES, "Exercises", Icons.Filled.ListAlt, Icons.Outlined.ListAlt, "nav_exercises"),
    TopDestination(ROUTE_ANALYTICS, "Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_analytics"),
    TopDestination(ROUTE_BACKUP, "Backup", Icons.Filled.Backup, Icons.Outlined.Backup, "nav_backup")
)

@Composable
fun StrengthLogApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isInActiveWorkout = currentDestination?.route == ROUTE_ACTIVE_WORKOUT

    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val routineExercises by viewModel.routineExercises.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val activeSessionSets by viewModel.activeSessionSets.collectAsStateWithLifecycle()
    val allSets by viewModel.allSets.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val muscleSummaries by viewModel.muscleSummaries.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val openWorkoutEvent by viewModel.openWorkoutEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(openWorkoutEvent) {
        if (openWorkoutEvent) {
            viewModel.consumeOpenWorkoutEvent()
            navController.navigate(ROUTE_ACTIVE_WORKOUT) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && !isInActiveWorkout) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (activeSession != null) {
                            MiniActiveWorkoutBar(
                                title = activeSession!!.routineTitleSnapshot,
                                elapsedSeconds = elapsedSeconds,
                                restRemaining = if (restTimer.isActive) restTimer.remainingSeconds else null,
                                onClick = {
                                    navController.navigate(ROUTE_ACTIVE_WORKOUT) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && !isInActiveWorkout) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_ROUTINES,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_ROUTINES) {
                            RoutinesScreen(
                                routines = routines,
                                routineExercises = routineExercises,
                                exercises = exercises,
                                sessions = sessions,
                                allSets = allSets,
                                activeSession = activeSession,
                                elapsedSeconds = elapsedSeconds,
                                muscleSummaries = muscleSummaries,
                                onStartRoutine = viewModel::startWorkoutFromRoutine,
                                onStartEmptyWorkout = viewModel::startEmptyWorkout,
                                onResumeActiveWorkout = {
                                    navController.navigate(ROUTE_ACTIVE_WORKOUT) {
                                        launchSingleTop = true
                                    }
                                },
                                onSaveRoutine = viewModel::saveRoutine,
                                onDeleteRoutine = viewModel::deleteRoutine,
                                onDeleteSession = viewModel::deleteSession
                            )
                        }

                        composable(ROUTE_EXERCISES) {
                            ExercisesScreen(
                                exercises = exercises,
                                allSets = allSets,
                                onSaveExercise = viewModel::saveExercise,
                                onDeleteExercise = viewModel::deleteExercise,
                                loadProgressionAdvice = viewModel::getProgressionAdviceForExercise
                            )
                        }

                        composable(ROUTE_ANALYTICS) {
                            AnalyticsScreen(
                                exercises = exercises,
                                sessions = sessions,
                                allSets = allSets,
                                muscleSummaries = muscleSummaries
                            )
                        }

                        composable(ROUTE_BACKUP) {
                            DataBackupScreen(
                                themeMode = themeMode,
                                exerciseCount = exercises.size,
                                routineCount = routines.size,
                                sessionCount = sessions.count { it.endTime != null },
                                setCount = allSets.count { it.isCompleted },
                                onSetThemeMode = viewModel::setThemeMode,
                                onExportJson = viewModel::exportJsonToUri,
                                onImportJson = viewModel::importJsonFromUri,
                                onExportCsv = viewModel::exportCsvToUri,
                                onImportCsv = viewModel::importCsvFromUri
                            )
                        }

                        composable(ROUTE_ACTIVE_WORKOUT) {
                            ActiveWorkoutScreen(
                                session = activeSession,
                                sessionSets = activeSessionSets,
                                exercises = exercises,
                                routineExercises = routineExercises,
                                elapsedSeconds = elapsedSeconds,
                                restTimer = restTimer,
                                getPreviousSets = viewModel::getPreviousSetsForExercise,
                                onBackMinimize = { navController.popBackStack() },
                                onFinishWorkout = {
                                    viewModel.finishActiveWorkout {
                                        navController.popBackStack()
                                    }
                                },
                                onDiscardWorkout = {
                                    viewModel.discardActiveWorkout {
                                        navController.popBackStack()
                                    }
                                },
                                onUpdateSessionMeta = viewModel::updateActiveSessionMeta,
                                onAddExercise = viewModel::addExerciseToActiveSession,
                                onRemoveExercise = viewModel::removeExerciseFromActiveSession,
                                onAddSet = viewModel::addSet,
                                onUpdateSet = viewModel::updateSet,
                                onDeleteSet = viewModel::deleteSet,
                                onStartRest = viewModel::startRestTimer,
                                onAdjustRest = viewModel::adjustRestTimer,
                                onSkipRest = viewModel::skipRestTimer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniActiveWorkoutBar(
    title: String,
    elapsedSeconds: Long,
    restRemaining: Int?,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("mini_active_workout_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title.ifBlank { "Active Workout" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (restRemaining != null) {
                    "Rest ${formatDuration(restRemaining.toLong())} • ${formatDuration(elapsedSeconds)}"
                } else {
                    formatDuration(elapsedSeconds)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
