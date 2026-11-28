package dev.rusteditor.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import dev.rusteditor.app.ui.components.PlaceholderScreen
import dev.rusteditor.app.ui.editor.EditorScreen
import dev.rusteditor.app.ui.explorer.ExplorerScreen
import dev.rusteditor.app.ui.home.HomeScreen
import dev.rusteditor.app.ui.home.HomeViewModel
import dev.rusteditor.app.ui.newproject.NewProjectScreen
import dev.rusteditor.app.ui.splash.SplashScreen
import dev.rusteditor.app.workspace.WorkspaceViewModel

private const val HOME_MESSAGE_KEY = "home_message"

@Composable
fun RustNavHost(
    navController: NavHostController,
    workspace: WorkspaceViewModel,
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
            val homeViewModel: HomeViewModel = viewModel()
            LaunchedEffect(homeViewModel) {
                homeViewModel.openRequests.collect { path ->
                    workspace.openProject(path)
                    navController.navigate(Route.Editor.path)
                }
            }
            HomeScreen(
                onNewProject = { navController.navigate(Route.NewProject.create()) },
                onUseTemplate = { template ->
                    navController.navigate(Route.NewProject.create(template.id))
                },
                externalMessage = message,
                onExternalMessageShown = { entry.savedStateHandle[HOME_MESSAGE_KEY] = null },
                viewModel = homeViewModel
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
        composable(Route.Editor.path) {
            EditorScreen(
                workspace = workspace,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Route.Explorer.path) {
            ExplorerScreen(
                workspace = workspace,
                onOpenEditor = { navController.navigate(Route.Editor.path) },
                onGoHome = {
                    navController.navigate(Route.Home.path) {
                        launchSingleTop = true
                        popUpTo(Route.Home.path)
                    }
                }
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