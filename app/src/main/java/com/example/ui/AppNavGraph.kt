package com.example.ui

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.BaqiyatNavItem
import com.example.ui.components.FloatingNavBar
import com.example.ui.screens.AiServicesScreen
import com.example.ui.screens.AzkarScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.FeedbackScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HisnBookScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.WirdEditorScreen
import com.example.ui.screens.WirdsScreen
import com.example.ui.screens.JourneyScreen
import com.example.ui.screens.TasbihScreen

sealed class Screen(
    val route: String,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Home : Screen("home", "الرئيسية", Icons.Default.Home)
    object Tasbih : Screen("tasbih", "المسبحة", Icons.Default.AutoAwesome)
    /** المسار القديم "stats" محفوظ حتى لا ينكسر أي رابط داخلي. */
    object Journey : Screen("stats", "رحلتي", Icons.Default.Spa)
    object More : Screen("more", "المزيد", Icons.Default.MoreHoriz)
}

val bottomNavItems = listOf(Screen.Home, Screen.Tasbih, Screen.Journey, Screen.More)

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun AppNavGraph(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = "home",
    reminderId: Int? = null,
    onReminderOpened: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val unreadFeedback by viewModel.unreadFeedbackCount.collectAsStateWithLifecycle()

    LaunchedEffect(reminderId) {
        if (reminderId != null) {
            val category = when (reminderId) { 1001 -> "sabah"; 1002 -> "masaa"; 1003 -> "sleep"; else -> null }
            val route = if (category != null && com.example.data.RecordedAzkar.available(category)) "azkar/$category" else "reminders"
            navController.navigate(route) { launchSingleTop = true }
            onReminderOpened()
        }
    }

    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                val navItems = remember(unreadFeedback) {
                    bottomNavItems.map { BaqiyatNavItem(it.title, it.icon, badge = it == Screen.More && unreadFeedback > 0) }
                }
                val selectedIndex = bottomNavItems.indexOfFirst { screen ->
                    currentDestination?.hierarchy?.any { it.route == screen.route } == true
                }.coerceAtLeast(0)
                FloatingNavBar(
                    items = navItems,
                    selectedIndex = selectedIndex,
                    onSelect = { index -> openTab(bottomNavItems[index].route) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(160)) + slideInHorizontally(tween(160, easing = EaseOutCubic)) { it / 14 } },
            exitTransition = { fadeOut(tween(110)) + slideOutHorizontally(tween(160, easing = EaseOutCubic)) { -it / 14 } },
            popEnterTransition = { fadeIn(tween(160)) },
            popExitTransition = { fadeOut(tween(110)) }
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToAzkar = { category -> navController.navigate("azkar/$category") },
                    onNavigateToSearch = { navController.navigate("search") },
                    onNavigateToTasbih = { openTab("tasbih") },
                    onNavigateToAssistant = { navController.navigate("ai_services") },
                    onNavigateToJourney = { openTab("stats") },
                    onNavigateToFavorites = { navController.navigate("favorites") },
                    onNavigateToReminders = { navController.navigate("reminders") }
                )
            }

            composable("tasbih") { TasbihScreen(viewModel = viewModel) }

            composable("stats") { JourneyScreen(viewModel = viewModel) }

            composable("more") {
                MoreScreen(
                    viewModel = viewModel,
                    onOpenAssistant = { navController.navigate("ai_services") },
                    onOpenFeedback = { navController.navigate("feedback") },
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenFavorites = { navController.navigate("favorites") },
                    onOpenWirds = { navController.navigate("wirds") }
                )
            }

            composable("wirds") {
                WirdsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onRead = { id -> navController.navigate("azkar/wird_$id") },
                    onEdit = { id -> navController.navigate("wird_edit/${id ?: "new"}") }
                )
            }

            composable("wird_edit/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")?.takeIf { it != "new" }
                WirdEditorScreen(
                    viewModel = viewModel,
                    wirdId = id,
                    onDone = { navController.popBackStack() }
                )
            }

            composable("favorites") {
                FavoritesScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onRead = { navController.navigate("azkar/favorites") },
                    onReadZekr = { id -> navController.navigate("azkar/recorded_$id?play=true") }
                )
            }

            composable("search") {
                SearchScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenCategory = { category -> navController.navigate("azkar/$category") }
                )
            }

            composable("azkar/{category}?play={play}", arguments = listOf(
                navArgument("play") { type = NavType.BoolType; defaultValue = false }
            )) { backStackEntry ->
                val category = backStackEntry.arguments?.getString("category") ?: "sabah"
                if (category == "hisn") {
                    HisnBookScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onOpenChapter = { chapterId -> navController.navigate("azkar/$chapterId") }
                    )
                } else {
                    AzkarScreen(
                        category = category,
                        viewModel = viewModel,
                        playOnOpen = backStackEntry.arguments?.getBoolean("play") == true,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            composable("feedback") {
                FeedbackScreen(viewModel = viewModel)
            }

            composable("settings") {
                SettingsScreen(viewModel = viewModel, onOpenReminders = { navController.navigate("reminders") })
            }

            composable("reminders") {
                RemindersScreen(viewModel, onBack = { navController.popBackStack() })
            }

            composable("ai_services") {
                AiServicesScreen(viewModel = viewModel, onNavigateBack = { navController.popBackStack() },
                    onOpenRoute = { route -> navController.navigate(route) { launchSingleTop = true } })
            }
        }
    }
}
