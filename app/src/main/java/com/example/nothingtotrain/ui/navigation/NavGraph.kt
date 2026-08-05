package com.example.nothingtotrain.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nothingtotrain.ui.calendar.CalendarScreen
import com.example.nothingtotrain.ui.calendar.CalendarViewModel
import com.example.nothingtotrain.ui.dayplan.DayPlanScreen
import com.example.nothingtotrain.ui.dayplan.DayPlanViewModel
import com.example.nothingtotrain.ui.session.WorkoutSessionScreen
import com.example.nothingtotrain.ui.session.WorkoutSessionViewModel
import com.example.nothingtotrain.util.ServiceLocator
import com.example.nothingtotrain.util.ViewModelFactory
import java.time.LocalDate

private sealed class Screen(val route: String) {
    data object Calendar : Screen("calendar")

    data object DayPlan : Screen("day_plan/{date}") {
        fun createRoute(date: LocalDate) = "day_plan/${date.toEpochDay()}"
    }

    data object WorkoutSession : Screen("workout_session/{workoutId}") {
        fun createRoute(workoutId: Long) = "workout_session/$workoutId"
    }
}

@Composable
fun NothingToTrainNavGraph(
    serviceLocator: ServiceLocator,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(navController = navController, startDestination = Screen.Calendar.route, modifier = modifier) {
        composable(Screen.Calendar.route) {
            val viewModel: CalendarViewModel = viewModel(
                factory = ViewModelFactory { CalendarViewModel(serviceLocator.workoutRepository) }
            )
            CalendarScreen(
                viewModel = viewModel,
                onDayClick = { date -> navController.navigate(Screen.DayPlan.createRoute(date)) }
            )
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
                onStartWorkout = { workoutId -> navController.navigate(Screen.WorkoutSession.createRoute(workoutId)) }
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
