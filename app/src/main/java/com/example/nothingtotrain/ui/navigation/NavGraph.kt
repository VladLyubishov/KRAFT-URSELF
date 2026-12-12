package com.example.nothingtotrain.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nothingtotrain.ui.calendar.CalendarScreen
import com.example.nothingtotrain.ui.calendar.CalendarViewModel
import com.example.nothingtotrain.ui.categories.CategoriesScreen
import com.example.nothingtotrain.ui.categories.CategoriesViewModel
import com.example.nothingtotrain.ui.data.DataScreen
import com.example.nothingtotrain.ui.data.DataViewModel
import com.example.nothingtotrain.ui.dayplan.DayPlanScreen
import com.example.nothingtotrain.ui.dayplan.DayPlanViewModel
import com.example.nothingtotrain.ui.exercises.ExercisesScreen
import com.example.nothingtotrain.ui.exercises.ExercisesViewModel
import com.example.nothingtotrain.ui.session.WorkoutSessionScreen
import com.example.nothingtotrain.ui.session.WorkoutSessionViewModel
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.BgSurface
import com.example.nothingtotrain.ui.theme.TextSecondary
import com.example.nothingtotrain.util.ServiceLocator
import com.example.nothingtotrain.util.ViewModelFactory
import java.time.LocalDate

private sealed class Screen(val route: String) {
    data object Calendar : Screen("calendar")
    data object Categories : Screen("categories")
    data object Exercises : Screen("exercises")
    data object Data : Screen("data")

    data object DayPlan : Screen("day_plan/{date}") {
        fun createRoute(date: LocalDate) = "day_plan/${date.toEpochDay()}"
    }

    data object WorkoutSession : Screen("workout_session/{workoutId}") {
        fun createRoute(workoutId: Long) = "workout_session/$workoutId"
    }
}

private data class TabItem(val route: String, val label: String, val icon: String)

private val TAB_ITEMS = listOf(
    TabItem(Screen.Calendar.route, "Тренировки", "📅"),
    TabItem(Screen.Categories.route, "Категории", "🏷"),
    TabItem(Screen.Exercises.route, "Упражнения", "🏋"),
    TabItem(Screen.Data.route, "Данные", "💾")
)

@Composable
fun NothingToTrainNavGraph(
    serviceLocator: ServiceLocator,
    modifier: Modifier = Modifier,
    initialWorkoutId: Long? = null,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevelRoute = TAB_ITEMS.any { it.route == currentRoute }

    LaunchedEffect(initialWorkoutId) {
        if (initialWorkoutId != null) {
            navController.navigate(Screen.WorkoutSession.createRoute(initialWorkoutId)) {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // Ime is deliberately excluded here: Scaffold would otherwise pad the whole NavHost
        // (including the bottom nav bar) up when the keyboard opens. Screens with text fields
        // near the bottom of the content (e.g. DayPlanScreen) handle the keyboard themselves
        // via Modifier.imePadding() on their own scrollable container.
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        bottomBar = {
            if (isTopLevelRoute) {
                NavigationBar(containerColor = BgSurface) {
                    TAB_ITEMS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Text(
                                    text = tab.icon,
                                    modifier = Modifier.clearAndSetSemantics { }
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AmberPrimary,
                                selectedTextColor = AmberPrimary,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Calendar.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Calendar.route) {
                val viewModel: CalendarViewModel = viewModel(
                    factory = ViewModelFactory { CalendarViewModel(serviceLocator.workoutRepository) }
                )
                CalendarScreen(
                    viewModel = viewModel,
                    onDayClick = { date -> navController.navigate(Screen.DayPlan.createRoute(date)) }
                )
            }
            composable(Screen.Categories.route) {
                val viewModel: CategoriesViewModel = viewModel(
                    factory = ViewModelFactory { CategoriesViewModel(serviceLocator.workoutRepository) }
                )
                CategoriesScreen(viewModel = viewModel)
            }
            composable(Screen.Exercises.route) {
                val viewModel: ExercisesViewModel = viewModel(
                    factory = ViewModelFactory { ExercisesViewModel(serviceLocator.workoutRepository) }
                )
                ExercisesScreen(viewModel = viewModel)
            }
            composable(Screen.Data.route) {
                val viewModel: DataViewModel = viewModel(
                    factory = ViewModelFactory { DataViewModel(serviceLocator.workoutRepository) }
                )
                DataScreen(viewModel = viewModel)
            }
            composable(
                route = Screen.DayPlan.route,
                arguments = listOf(navArgument("date") { type = NavType.LongType })
            ) { backStackEntry ->
                val epochDay = backStackEntry.arguments?.getLong("date") ?: LocalDate.now().toEpochDay()
                val date = LocalDate.ofEpochDay(epochDay)
                val viewModel: DayPlanViewModel = viewModel(
                    factory = ViewModelFactory { DayPlanViewModel(serviceLocator.workoutRepository, date) }
                )
                DayPlanScreen(
                    viewModel = viewModel,
                    onStartWorkout = { workoutId ->
                        navController.navigate(Screen.WorkoutSession.createRoute(workoutId))
                    }
                )
            }
            composable(
                route = Screen.WorkoutSession.route,
                arguments = listOf(navArgument("workoutId") { type = NavType.LongType })
            ) { backStackEntry ->
                val workoutId = backStackEntry.arguments?.getLong("workoutId") ?: -1L
                val viewModel: WorkoutSessionViewModel = viewModel(
                    factory = ViewModelFactory { WorkoutSessionViewModel(serviceLocator.workoutRepository, workoutId) }
                )
                WorkoutSessionScreen(viewModel = viewModel)
            }
        }
    }
}
