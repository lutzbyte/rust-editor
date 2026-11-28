package dev.rusteditor.app.data

import dev.rusteditor.app.core.project.ProjectTemplate

data class RecentProject(
    val name: String,
    val path: String,
    val lastOpened: Long,
    val template: ProjectTemplate?
)