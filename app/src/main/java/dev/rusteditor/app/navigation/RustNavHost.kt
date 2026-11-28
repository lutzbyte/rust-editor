package dev.rusteditor.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import dev.rusteditor.app.ui.components.PlaceholderScreen
import dev.rusteditor.app.ui.home.HomeScreen
import dev.rusteditor.app.ui.newproject.NewProjectScreen
import dev.rusteditor.app.ui.splash.SplashScreen

private const val HOME_MESSAGE_KEY = "home_message"

@Composable
fun RustNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Route.Splash.path,
        modifier = modifier
    ) {
        composable(Route.Splash.path) {
            SplashScreen(
                onFinished = {
                    navController.navigate(Route.Home.path) {
                        popUpTo(Route.Splash.path) { inclusive = true }
                    }
                }
            )
        }
        composable(Route.Home.path) { entry ->
            val message by entry.savedStateHandle
                .getStateFlow<String?>(HOME_MESSAGE_KEY, null)
                .collectAsState()
            HomeScreen(
                onNewProject = { navController.navigate(Route.NewProject.create()) },
                onUseTemplate = { template ->
                    navController.navigate(Route.NewProject.create(template.id))
                },
                externalMessage = message,
                onExternalMessageShown = { entry.savedStateHandle[HOME_MESSAGE_KEY] = null }
            )
        }
        composable(
            route = Route.NewProject.path,
            arguments = listOf(
                navArgument(Route.NewProject.ARG_TEMPLATE) {
                    type = NavType.StringType
                    defaultValue = "binary"
                }
            )
        ) {
            NewProjectScreen(
                onBack = { navController.popBackStack() },
                onCreated = { name ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(HOME_MESSAGE_KEY, "Project \"$name\" created")
                    navController.popBackStack()
                }
            )
        }
        composable(Route.Explorer.path) {
            PlaceholderScreen(
                title = "Explorer",
                icon = Icons.Outlined.Folder,
                message = "The file explorer and code editor arrive in Phase 3."
            )
        }
        composable(Route.Terminal.path) {
            PlaceholderScreen(
                title = "Terminal",
                icon = Icons.Outlined.Terminal,
                message = "The integrated terminal and build engine arrive in Phase 6."
            )
        }
        composable(Route.Settings.path) {
            PlaceholderScreen(
                title = "Settings",
                icon = Icons.Outlined.Settings,
                message = "Full settings are built up gradually until Phase 8."
            )
        }
    }
}