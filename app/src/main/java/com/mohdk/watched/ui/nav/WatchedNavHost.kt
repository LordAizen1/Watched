package com.mohdk.watched.ui.nav

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mohdk.watched.ui.detail.MovieDetailScreen
import com.mohdk.watched.ui.library.LibraryScreen
import com.mohdk.watched.ui.profile.ProfileScreen
import com.mohdk.watched.ui.search.SearchScreen
import com.mohdk.watched.ui.stats.StatsScreen

@Composable
fun WatchedNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Hide the bottom bar on non-top-level destinations (e.g. Detail).
            val isTopLevel = TopLevelDestination.entries.any { it.route == currentRoute }
            if (isTopLevel) {
                // Match the screen background so there is no lighter strip at the bottom.
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp,
                ) {
                    TopLevelDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            composable(Routes.SEARCH) {
                SearchScreen(onMovieClick = { navController.navigate(Routes.detail(it)) })
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    onMovieClick = { navController.navigate(Routes.detail(it)) },
                    onProfileClick = { navController.navigate(Routes.PROFILE) },
                )
            }
            composable(Routes.STATS) { StatsScreen() }
            composable(Routes.PROFILE) {
                ProfileScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.DETAIL_PATTERN,
                arguments = listOf(
                    navArgument(Routes.DETAIL_ARG_MEDIA_TYPE) { type = NavType.StringType },
                    navArgument(Routes.DETAIL_ARG_TMDB_ID) { type = NavType.IntType },
                ),
            ) {
                MovieDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
