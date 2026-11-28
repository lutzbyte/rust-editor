package dev.rusteditor.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Route(val path: String) {
    data object Splash : Route("splash")
    data object Home : Route("home")
    data object Explorer : Route("explorer")
    data object Terminal : Route("terminal")
    data object Settings : Route("settings")
    data object Editor : Route("editor")
    data object NewProject : Route("new_project?template={template}") {
        const val ARG_TEMPLATE = "template"
        fun create(template: String = "binary"): String = "new_project?template=$template"
    }
}

data class BottomItem(
    val route: Route,
    val label: String,
    val icon: ImageVector
)

/** Urutan sama dengan bottom navigation di mockup. */
val BottomItems: List<BottomItem> = listOf(
    BottomItem(Route.Home, "Home", Icons.Outlined.Home),
    BottomItem(Route.Explorer, "Explorer", Icons.Outlined.Folder),
    BottomItem(Route.Terminal, "Terminal", Icons.Outlined.Terminal),
    BottomItem(Route.Settings, "Settings", Icons.Outlined.Settings)
)