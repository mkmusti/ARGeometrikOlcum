package com.karaosman.argeometrikolcum.feature.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.karaosman.argeometrikolcum.feature.history.HistoryScreen
import com.karaosman.argeometrikolcum.feature.home.HomeScreen
import com.karaosman.argeometrikolcum.feature.measure.MeasureScreen

object Routes {
    const val HOME = "home"
    const val MEASURE = "measure"
    const val HISTORY = "history"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onStartMeasure = { navController.navigate(Routes.MEASURE) },
                onOpenHistory = { navController.navigate(Routes.HISTORY) }
            )
        }

        composable(Routes.MEASURE) {
            MeasureScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}