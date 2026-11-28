package dev.rusteditor.app.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.rusteditor.app.editor.EditorSettings
import dev.rusteditor.app.editor.EditorTab
import dev.rusteditor.app.ui.components.EmptyState
import dev.rusteditor.app.ui.explorer.FileDialog
import dev.rusteditor.app.ui.explorer.FileDialogHost
import dev.rusteditor.app.ui.explorer.FileDialogState
import dev.rusteditor.app.ui.explorer.FileTreePanel
import dev.rusteditor.app.ui.explorer.creationTarget
import dev.rusteditor.app.workspace.WorkspaceViewModel
import kotlinx.coroutines.launch
import java.io.File

private val SYMBOLS = listOf(
    "{", "}", "(", ")", "[", "]", ";", ":", "\"", "'", "<", ">", "=", "&",
    "|", "!", "_", ".", ",", "::", "->", "#", "?", "*", "/"
)

@Composable
fun EditorScreen(
    workspace: WorkspaceViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val root = workspace.root
    if (root == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    } else {
        EditorContent(workspace, root, onBack, modifier)
    }
}

@Composable
private fun EditorContent(
    workspace: WorkspaceViewModel,
    root: File,
    onBack: () -> Unit,
    modifier: Modifier
) {
    val settings by workspace.settings.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dialogs = remember { FileDialogState() }
    var showTree by rememberSaveable { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    val find = workspace.find
    val active = workspace.activeTab
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(Unit) { workspace.messages.collect { snackbar.showSnackbar(it) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { workspace.checkExternalChanges() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { workspace.saveIfAutoSave() }
    BackHandler(enabled = find.visible) { find.visible = false }

    val matches = remember(
        active?.value?.text, find.visible, find.query, find.matchCase, find.wholeWord, find.useRegex
    ) {
        if (find.visible && active != null) find.matches(active.value.text) else emptyList()
    }

    fun openFind(withReplace: Boolean) {
        if (active != null) {
            val sel = active.value.selection
            if (!sel.collapsed && sel.length <= 100) {
                val selected = active.value.text.substring(sel.min, sel.max)
                if ('\n' !in selected) find.query = selected
            }
        }
        find.visible = true
        if (withReplace) find.showReplace = true
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            EditorTopBar(
                projectName = root.name,
                projectPath = root.path,
                active = active,
                onToggleTree = { showTree = !showTree },
                onBackToProjects = onBack,
                onCloseProject = {
                    workspace.closeProject()
                    onBack()
                },
                onSave = workspace::saveActive,
                onSaveAll = workspace::saveAll,
                onUndo = { workspace.withActive { t, _ -> t.undo() } },
                onRedo = { workspace.withActive { t, _ -> t.redo() } },
                onFind = { openFind(false) },
                onReplace = { openFind(true) },
                onNewFile = { dialogs.show(FileDialog.NewFile(workspace.creationTarget() ?: root)) },
                onRefresh = workspace::refreshTree,
                onSettings = { showSettings = true }
            )
            EditorTabsBar(
                tabs = workspace.tabs,
                activeIndex = workspace.activeIndex,
                onSelect = workspace::selectTab,
                onClose = workspace::requestClose,
                onNewFile = { dialogs.show(FileDialog.NewFile(workspace.creationTarget() ?: root)) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (showTree) {
                    FileTreePanel(
                        workspace = workspace,
                        dialogs = dialogs,
                        modifier = Modifier.width(156.dp).fillMaxHeight()
                    )
                    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (active == null) {
                        EmptyState(
                            icon = Icons.Outlined.Code,
                            title = "No file open",
                            message = "Select a file in the explorer, or tap + to create one.",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        key(active) {
                            CodeEditor(
                                tab = active,
                                settings = settings,
                                findMatches = matches,
                                onValueChange = { workspace.onTextChange(active, it) },
                                onSave = workspace::saveActive,
                                onUndo = { workspace.withActive { t, _ -> t.undo() } },
                                onRedo = { workspace.withActive { t, _ -> t.redo() } },
                                onFind = { openFind(false) },
                                onIndent = { workspace.withActive { t, s -> t.indent(s.tabSize) } },
                                onOutdent = { workspace.withActive { t, s -> t.outdent(s.tabSize) } }
                            )
                        }
                    }
                }
            }

            if (find.visible && active != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                FindBar(
                    find = find,
                    matches = matches,
                    selection = active.value.selection,
                    onNext = { find.findNext(active, true) },
                    onPrevious = { find.findNext(active, false) },
                    onReplace = {
                        find.replaceCurrent(active)
                        workspace.scheduleAutoSave()
                    },
                    onReplaceAll = {
                        val count = find.replaceAll(active)
                        workspace.scheduleAutoSave()
                        scope.launch { snackbar.showSnackbar("Replaced $count occurrence(s)") }
                    },
                    onClose = { find.visible = false }
                )
            }
            if (imeVisible && active != null) {
                SymbolBar(
                    canUndo = active.canUndo,
                    canRedo = active.canRedo,
                    onUndo = { workspace.withActive { t, _ -> t.undo() } },
                    onRedo = { workspace.withActive { t, _ -> t.redo() } },
                    onTab = { workspace.withActive { t, s -> t.indent(s.tabSize) } },
                    onInsert = { symbol -> workspace.withActive { t, _ -> t.insert(symbol) } }
                )
            }
            if (active != null) EditorStatusBar(active, settings)
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp))
    }

    FileDialogHost(dialogs, workspace)

    if (showSettings) {
        EditorSettingsDialog(
            settings = settings,
            onChange = workspace::updateSettings,
            onDismiss = { showSettings = false }
        )
    }

    workspace.pendingClose?.let { tab ->
        AlertDialog(
            onDismissRequest = workspace::dismissClose,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save changes?") },
            text = { Text("\"${tab.name}\" has unsaved changes.") },
            confirmButton = { TextButton(onClick = { workspace.confirmClose(true) }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { workspace.confirmClose(false) }) { Text("Discard") } }
        )
    }
}

@Composable
private fun EditorTopBar(
    projectName: String,
    projectPath: String,
    active: EditorTab?,
    onToggleTree: () -> Unit,
    onBackToProjects: () -> Unit,
    onCloseProject: () -> Unit,
    onSave: () -> Unit,
    onSaveAll: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFind: () -> Unit,
    onReplace: () -> Unit,
    onNewFile: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: () -> Unit
) {
    var projectMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggleTree) {
            Icon(Icons.Filled.Menu, contentDescription = "Toggle explorer")
        }
        Box(Modifier.weight(1f)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { projectMenu = true }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = projectName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp)
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = projectMenu, onDismissRequest = { projectMenu = false }) {
                DropdownMenuItem(
                    text = {
                        Text(
                            projectPath,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    enabled = false,
                    onClick = {}
                )
                DropdownMenuItem(
                    text = { Text("Back to projects") },
                    onClick = { projectMenu = false; onBackToProjects() }
                )
                DropdownMenuItem(
                    text = { Text("Close project") },
                    onClick = { projectMenu = false; onCloseProject() }
                )
            }
        }
        Box {
            IconButton(onClick = { moreMenu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
            }
            DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Save") },
                    enabled = active?.isDirty == true,
                    onClick = { moreMenu = false; onSave() }
                )
                DropdownMenuItem(text = { Text("Save all") }, onClick = { moreMenu = false; onSaveAll() })
                DropdownMenuItem(
                    text = { Text("Undo") },
                    enabled = active?.canUndo == true,
                    onClick = { moreMenu = false; onUndo() }
                )
                DropdownMenuItem(
                    text = { Text("Redo") },
                    enabled = active?.canRedo == true,
                    onClick = { moreMenu = false; onRedo() }
                )
                DropdownMenuItem(
                    text = { Text("Find") },
                    enabled = active != null,
                    onClick = { moreMenu = false; onFind() }
                )
                DropdownMenuItem(
                    text = { Text("Find & replace") },
                    enabled = active != null,
                    onClick = { moreMenu = false; onReplace() }
                )
                DropdownMenuItem(text = { Text("New file") }, onClick = { moreMenu = false; onNewFile() })
                DropdownMenuItem(text = { Text("Refresh files") }, onClick = { moreMenu = false; onRefresh() })
                DropdownMenuItem(text = { Text("Editor settings") }, onClick = { moreMenu = false; onSettings() })
            }
        }
    }
}

@Composable
private fun SymbolBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTab: () -> Unit,
    onInsert: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(scheme.surface)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", modifier = Modifier.size(20.dp))
        }
        SymbolKey("Tab", wide = true, onClick = onTab)
        SYMBOLS.forEach { symbol -> SymbolKey(symbol) { onInsert(symbol) } }
    }
}

@Composable
private fun SymbolKey(label: String, wide: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .width(if (wide || label.length > 1) 48.dp else 38.dp)
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EditorStatusBar(tab: EditorTab, settings: EditorSettings) {
    val pos = remember(tab.value.text, tab.value.selection) { tab.cursorPosition() }
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(scheme.surface)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(tab.language, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
        if (tab.isDirty) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(7.dp).background(scheme.primary, CircleShape))
        }
        Spacer(Modifier.weight(1f))
        val style = MaterialTheme.typography.labelMedium
        Text("Ln ${pos.first}, Col ${pos.second}", style = style, color = scheme.onSurfaceVariant)
        Text(
            "Spaces: ${settings.tabSize}",
            style = style,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 14.dp)
        )
        Text("UTF-8", style = style, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 14.dp))
    }
}