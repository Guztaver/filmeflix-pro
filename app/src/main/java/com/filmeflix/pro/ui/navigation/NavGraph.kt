package com.filmeflix.pro.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.filmeflix.pro.ui.screens.detail.DetailScreen
import com.filmeflix.pro.ui.screens.home.HomeScreen
import com.filmeflix.pro.ui.screens.login.LoginScreen
import com.filmeflix.pro.ui.screens.watchlist.WatchlistScreen

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val DETAIL = "detail/{movieId}"
    const val WATCHLIST = "watchlist"

    fun detailRoute(movieId: Long) = "detail/$movieId"
}

@Composable
fun NavGraph(
    navController: NavHostController,
    isLoggedIn: Boolean
) {
    val startDestination = if (isLoggedIn) Routes.HOME else Routes.LOGIN

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onMovieClick = { movieId ->
                    navController.navigate(Routes.detailRoute(movieId))
                }
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument("movieId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getLong("movieId") ?: 0L
            DetailScreen(
                movieId = movieId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.WATCHLIST) {
            WatchlistScreen(
                onMovieClick = { movieId ->
                    navController.navigate(Routes.detailRoute(movieId))
                }
            )
        }
    }
}
