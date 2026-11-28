package dev.rusteditor.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import dev.rusteditor.app.ui.components.PlaceholderScreen
import dev.rusteditor.app.ui.splash.SplashScreen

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
        composable(Route.Home.path) {
            PlaceholderScreen(
                title = "Home",
                icon = Icons.Outlined.Home,
                message = "Project Manager (proyek terbaru, proyek baru, buka proyek) dikerjakan di Phase 2."
            )
        }
        composable(Route.Explorer.path) {
            PlaceholderScreen(
                title = "Explorer",
                icon = Icons.Outlined.Folder,
                message = "File Explorer dan editor kode dikerjakan di Phase 3."
            )
        }
        composable(Route.Terminal.path) {
            PlaceholderScreen(
                title = "Terminal",
                icon = Icons.Outlined.Terminal,
                message = "Terminal terintegrasi dan build engine dikerjakan di Phase 6."
            )
        }
        composable(Route.Settings.path) {
            PlaceholderScreen(
                title = "Settings",
                icon = Icons.Outlined.Settings,
                message = "Pengaturan lengkap dikerjakan bertahap sampai Phase 8."
            )
        }
    }
}