package dev.rusteditor.app.ui.newproject

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.rusteditor.app.core.project.CargoProjectGenerator
import dev.rusteditor.app.core.project.ProjectNameValidator
import dev.rusteditor.app.core.project.ProjectTemplate
import dev.rusteditor.app.core.storage.StorageAccess
import dev.rusteditor.app.core.storage.StoragePaths
import dev.rusteditor.app.data.RecentProject
import dev.rusteditor.app.data.RecentProjectsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class NewProjectUiState(
    val name: String = "",
    val useDefaultWorkspace: Boolean = true,
    val customDirectory: String? = null,
    val template: ProjectTemplate = ProjectTemplate.BINARY,
    val initGit: Boolean = true,
    val isCreating: Boolean = false,
    val nameError: String? = null,
    val locationError: String? = null,
    val generalError: String? = null
) {
    val canSubmit: Boolean
        get() = name.isNotEmpty() &&
            nameError == null &&
            !isCreating &&
            (useDefaultWorkspace || customDirectory != null)
}

class NewProjectViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val store = RecentProjectsStore(application)

    val defaultWorkspace: File = StoragePaths.defaultWorkspace()

    private val uiState = MutableStateFlow(
        NewProjectUiState(
            template = ProjectTemplate.fromId(savedStateHandle.get<String>("template"))
                ?: ProjectTemplate.BINARY
        )
    )
    val state: StateFlow<NewProjectUiState> = uiState.asStateFlow()

    private val createdChannel = Channel<String>(Channel.BUFFERED)
    val created = createdChannel.receiveAsFlow()

    fun onNameChange(value: String) {
        uiState.update {
            it.copy(
                name = value,
                nameError = if (value.isEmpty()) null else ProjectNameValidator.validate(value),
                generalError = null
            )
        }
    }

    fun onUseDefaultWorkspace() {
        uiState.update { it.copy(useDefaultWorkspace = true, locationError = null, generalError = null) }
    }

    fun onUseCustomDirectory() {
        uiState.update { it.copy(useDefaultWorkspace = false, locationError = null, generalError = null) }
    }

    fun onCustomDirectoryPicked(uri: Uri) {
        val path = StoragePaths.treeUriToPath(uri)
        uiState.update {
            if (path == null) {
                it.copy(
                    locationError = "This location is not supported. " +
                        "Choose a folder in internal storage or on an SD card."
                )
            } else {
                it.copy(
                    useDefaultWorkspace = false,
                    customDirectory = path,
                    locationError = null,
                    generalError = null
                )
            }
        }
    }

    fun onTemplateChange(template: ProjectTemplate) {
        uiState.update { it.copy(template = template) }
    }

    fun onInitGitChange(value: Boolean) {
        uiState.update { it.copy(initGit = value) }
    }

    fun create() {
        val s = uiState.value
        if (!s.canSubmit) return

        if (!StorageAccess.hasAccess(getApplication())) {
            uiState.update { it.copy(generalError = "Storage access is required to create projects.") }
            return
        }

        val parent = if (s.useDefaultWorkspace) defaultWorkspace else File(s.customDirectory.orEmpty())
        uiState.update { it.copy(isCreating = true, generalError = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                CargoProjectGenerator.create(parent, s.name, s.template, s.initGit)
            }
            result
                .onSuccess { dir ->
                    store.upsert(
                        RecentProject(s.name, dir.absolutePath, System.currentTimeMillis(), s.template)
                    )
                    uiState.update { it.copy(isCreating = false) }
                    createdChannel.send(s.name)
                }
                .onFailure { e ->
                    uiState.update {
                        it.copy(
                            isCreating = false,
                            generalError = e.message ?: "Failed to create project"
                        )
                    }
                }
        }
    }
}