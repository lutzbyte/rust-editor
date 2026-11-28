package dev.rusteditor.app.workspace

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.rusteditor.app.core.fs.FileOps
import dev.rusteditor.app.editor.EditorSettings
import dev.rusteditor.app.editor.EditorSettingsStore
import dev.rusteditor.app.editor.EditorTab
import dev.rusteditor.app.editor.FindController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class WorkspaceViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = EditorSettingsStore(application)
    val settings: StateFlow<EditorSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, EditorSettings())

    var root by mutableStateOf<File?>(null)
        private set
    var tree by mutableStateOf<FileTreeController?>(null)
        private set
    val tabs = mutableStateListOf<EditorTab>()
    var activeIndex by mutableIntStateOf(-1)
        private set
    var pendingClose by mutableStateOf<EditorTab?>(null)
        private set
    val find = FindController()

    val activeTab: EditorTab? get() = tabs.getOrNull(activeIndex)

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()
    private var autoSaveJob: Job? = null

    // ---- Proyek ----

    fun openProject(path: String) {
        val dir = File(path)
        if (root?.path == dir.path) return
        viewModelScope.launch {
            saveAllDirty()
            tabs.clear()
            activeIndex = -1
            pendingClose = null
            find.visible = false
            root = dir
            val controller = FileTreeController(dir)
            tree = controller
            controller.refresh()
            listOf("src/main.rs", "src/lib.rs")
                .map { File(dir, it) }
                .firstOrNull { it.isFile }
                ?.let { openFile(it) }
        }
    }

    fun closeProject() {
        viewModelScope.launch {
            saveAllDirty()
            tabs.clear()
            activeIndex = -1
            pendingClose = null
            find.visible = false
            tree = null
            root = null
        }
    }

    fun refreshTree() {
        viewModelScope.launch { tree?.refresh() }
    }

    // ---- Tab ----

    fun openFile(file: File) {
        val existing = tabs.indexOfFirst { it.file.path == file.path }
        if (existing >= 0) {
            activeIndex = existing
            tree?.selectedPath = file.path
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.load(file) }
            result
                .onSuccess { loaded ->
                    val dup = tabs.indexOfFirst { it.file.path == file.path }
                    if (dup >= 0) {
                        activeIndex = dup
                    } else {
                        tabs.add(EditorTab(file, loaded.text, loaded.crlf, loaded.lastModified))
                        activeIndex = tabs.lastIndex
                    }
                    tree?.selectedPath = file.path
                }
                .onFailure { messageChannel.trySend(it.message ?: "Cannot open ${file.name}") }
        }
    }

    fun selectTab(index: Int) {
        if (index !in tabs.indices) return
        activeIndex = index
        tree?.selectedPath = tabs[index].file.path
    }

    fun requestClose(tab: EditorTab) {
        if (!tab.isDirty) {
            removeTab(tab)
            return
        }
        if (settings.value.autoSave) {
            viewModelScope.launch { if (saveTab(tab)) removeTab(tab) }
            return
        }
        pendingClose = tab
    }

    fun confirmClose(save: Boolean) {
        val tab = pendingClose ?: return
        pendingClose = null
        if (!save) {
            removeTab(tab)
            return
        }
        viewModelScope.launch { if (saveTab(tab)) removeTab(tab) }
    }

    fun dismissClose() {
        pendingClose = null
    }

    private fun removeTab(tab: EditorTab) {
        val idx = tabs.indexOf(tab)
        if (idx < 0) return
        tabs.removeAt(idx)
        activeIndex = when {
            tabs.isEmpty() -> -1
            idx < activeIndex -> activeIndex - 1
            idx == activeIndex -> minOf(idx, tabs.lastIndex)
            else -> activeIndex
        }
    }

    // ---- Edit ----

    fun onTextChange(tab: EditorTab, value: TextFieldValue) {
        tab.onValueChange(value, settings.value)
        scheduleAutoSave()
    }

    /** Menjalankan aksi edit pada tab aktif (undo, indent, symbol bar, find/replace). */
    fun withActive(action: (EditorTab, EditorSettings) -> Unit) {
        val tab = activeTab ?: return
        action(tab, settings.value)
        scheduleAutoSave()
    }

    fun updateSettings(transform: (EditorSettings) -> EditorSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
            scheduleAutoSave()
        }
    }

    // ---- Simpan ----

    fun saveActive() {
        val tab = activeTab ?: return
        viewModelScope.launch { saveTab(tab) }
    }

    fun saveAll() {
        viewModelScope.launch { saveAllDirty() }
    }

    /** Dipanggil saat aplikasi masuk background. */
    fun saveIfAutoSave() {
        if (settings.value.autoSave) saveAll()
    }

    fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        if (!settings.value.autoSave) return
        autoSaveJob = viewModelScope.launch {
            delay(AUTO_SAVE_DELAY_MS)
            saveAllDirty()
        }
    }

    private suspend fun saveAllDirty() {
        tabs.filter { it.isDirty }.forEach { saveTab(it) }
    }

    private suspend fun saveTab(tab: EditorTab): Boolean {
        val text = tab.value.text
        val result = withContext(Dispatchers.IO) { FileOps.save(tab.file, text, tab.crlf) }
        return result.fold(
            onSuccess = { modified ->
                tab.markSaved(text, modified)
                true
            },
            onFailure = { e ->
                messageChannel.trySend("Could not save ${tab.file.name}: ${e.message}")
                false
            }
        )
    }

    // ---- Perubahan dari luar (Acode/Termux) ----

    fun checkExternalChanges() {
        viewModelScope.launch {
            for (tab in tabs.toList()) {
                val file = tab.file
                val modified = withContext(Dispatchers.IO) { if (file.exists()) file.lastModified() else null }
                if (modified == null) {
                    if (!tab.isDirty) removeTab(tab)
                } else if (modified != tab.diskModified && !tab.isDirty) {
                    val loaded = withContext(Dispatchers.IO) { FileOps.load(file) }
                    loaded.onSuccess { tab.reload(it.text, it.lastModified) }
                }
            }
            tree?.refresh()
        }
    }

    // ---- Operasi file dari Explorer ----

    fun createFile(parent: File, name: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.createFile(parent, name) }
            result
                .onSuccess { file ->
                    tree?.expand(parent)
                    tree?.refresh()
                    openFile(file)
                }
                .onFailure { messageChannel.trySend(it.message ?: "Cannot create file") }
        }
    }

    fun createFolder(parent: File, name: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.createFolder(parent, name) }
            result
                .onSuccess { folder ->
                    tree?.expand(parent)
                    tree?.expand(folder)
                    tree?.selectedPath = folder.path
                    tree?.refresh()
                }
                .onFailure { messageChannel.trySend(it.message ?: "Cannot create folder") }
        }
    }

    fun rename(file: File, newName: String) {
        val base = root ?: return
        if (!isInside(base, file)) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.rename(file, newName) }
            result
                .onSuccess { target ->
                    val oldPath = file.path
                    tabs.forEach { tab ->
                        val p = tab.file.path
                        if (p == oldPath) tab.file = target
                        else if (p.startsWith(oldPath + File.separator)) {
                            tab.file = File(target.path + p.removePrefix(oldPath))
                        }
                    }
                    tree?.let {
                        if (it.selectedPath == oldPath) it.selectedPath = target.path
                        it.renameExpanded(oldPath, target.path)
                        it.refresh()
                    }
                }
                .onFailure { messageChannel.trySend(it.message ?: "Cannot rename") }
        }
    }

    fun delete(file: File) {
        val base = root ?: return
        if (!isInside(base, file)) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { FileOps.delete(file) }
            result
                .onSuccess {
                    val prefix = file.path + File.separator
                    tabs.filter { it.file.path == file.path || it.file.path.startsWith(prefix) }
                        .forEach { removeTab(it) }
                    tree?.let {
                        if (it.selectedPath?.startsWith(file.path) == true) it.selectedPath = null
                        it.refresh()
                    }
                }
                .onFailure { messageChannel.trySend(it.message ?: "Cannot delete") }
        }
    }

    /** true jika file berada di dalam root (root sendiri tidak dihitung). */
    private fun isInside(base: File, file: File): Boolean =
        file.canonicalPath.startsWith(base.canonicalPath + File.separator)

    private companion object {
        const val AUTO_SAVE_DELAY_MS = 1500L
    }
}