package dev.rusteditor.app.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.rusteditor.app.core.project.ProjectTemplate
import dev.rusteditor.app.core.storage.StorageAccess
import dev.rusteditor.app.core.storage.StoragePaths
import dev.rusteditor.app.data.RecentProject
import dev.rusteditor.app.data.RecentProjectsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class ProjectInfo(
    val project: RecentProject,
    val exists: Boolean,
    val hasCargoToml: Boolean,
    val hasGit: Boolean,
    val template: ProjectTemplate?
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val store = RecentProjectsStore(application)

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private val openChannel = Channel<String>(Channel.BUFFERED)

    /** Path proyek yang harus dibuka di editor. */
    val openRequests = openChannel.receiveAsFlow()

    /** null = sedang memuat. */
    val recents: StateFlow<List<RecentProject>?> = store.projects
        .map<List<RecentProject>, List<RecentProject>?> { it }
        .catch { e ->
            if (e is IOException) {
                messageChannel.trySend("Could not read project history")
                emit(emptyList())
            } else {
                throw e
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val queryState = MutableStateFlow("")
    val query: StateFlow<String> = queryState

    private val infoState = MutableStateFlow<ProjectInfo?>(null)
    val info: StateFlow<ProjectInfo?> = infoState

    fun setQuery(value: String) {
        queryState.value = value
    }

    fun openProject(project: RecentProject) {
        viewModelScope.launch {
            if (!StorageAccess.hasAccess(getApplication())) {
                messageChannel.send("Storage access is required to open projects")
                return@launch
            }
            val valid = withContext(Dispatchers.IO) { File(project.path, "Cargo.toml").isFile }
            if (!valid) {
                messageChannel.send(
                    "\"${project.name}\" was not found or has no Cargo.toml. " +
                        "Remove it from recent projects if it was moved."
                )
                return@launch
            }
            store.upsert(project.copy(lastOpened = System.currentTimeMillis()))
            openChannel.send(project.path)
        }
    }

    fun onTreePicked(uri: Uri) {
        viewModelScope.launch {
            val path = StoragePaths.treeUriToPath(uri)
            if (path == null) {
                messageChannel.send(
                    "This location is not supported. Choose a folder in internal storage or on an SD card."
                )
                return@launch
            }
            val dir = File(path)
            val hasCargo = withContext(Dispatchers.IO) { File(dir, "Cargo.toml").isFile }
            if (!hasCargo) {
                messageChannel.send(
                    "No Cargo.toml found in \"${dir.name}\". Choose the folder that contains Cargo.toml."
                )
                return@launch
            }
            val template = withContext(Dispatchers.IO) { ProjectTemplate.detect(dir) }
            store.upsert(
                RecentProject(dir.name, dir.absolutePath, System.currentTimeMillis(), template)
            )
            openChannel.send(dir.absolutePath)
        }
    }

    fun showInfo(project: RecentProject) {
        viewModelScope.launch {
            infoState.value = withContext(Dispatchers.IO) {
                val dir = File(project.path)
                ProjectInfo(
                    project = project,
                    exists = dir.isDirectory,
                    hasCargoToml = File(dir, "Cargo.toml").isFile,
                    hasGit = File(dir, ".git").exists(),
                    template = ProjectTemplate.detect(dir) ?: project.template
                )
            }
        }
    }

    fun dismissInfo() {
        infoState.value = null
    }

    fun remove(project: RecentProject) {
        viewModelScope.launch {
            store.remove(project.path)
            messageChannel.send("Removed \"${project.name}\" from recent projects")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            store.clear()
            messageChannel.send("Project history cleared")
        }
    }
}