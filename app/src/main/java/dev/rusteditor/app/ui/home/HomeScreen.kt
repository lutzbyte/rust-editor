package dev.rusteditor.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.rusteditor.app.R
import dev.rusteditor.app.core.project.ProjectTemplate
import dev.rusteditor.app.core.storage.StoragePaths
import dev.rusteditor.app.core.util.TimeFormat
import dev.rusteditor.app.data.RecentProject
import dev.rusteditor.app.ui.components.EmptyState
import dev.rusteditor.app.ui.components.StorageAccessDialog
import dev.rusteditor.app.ui.components.rememberStorageAccess

private const val PREVIEW_COUNT = 3

@Composable
fun HomeScreen(
    onNewProject: () -> Unit,
    onUseTemplate: (ProjectTemplate) -> Unit,
    externalMessage: String?,
    onExternalMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val recents by viewModel.recents.collectAsState()
    val query by viewModel.query.collectAsState()
    val info by viewModel.info.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val storage = rememberStorageAccess()
    val openTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.onTreePicked(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    LaunchedEffect(externalMessage) {
        if (externalMessage != null) {
            snackbar.showSnackbar(externalMessage)
            onExternalMessageShown()
        }
    }

    val openExisting: () -> Unit = {
        if (storage.hasAccess) {
            StoragePaths.ensureWorkspaceExists()
            openTree.launch(StoragePaths.workspaceInitialUri())
        } else {
            showStorageDialog = true
        }
    }

    val filtered = remember(recents, query) {
        recents?.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.path.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            HomeTopBar(
                searching = searching,
                query = query,
                onQueryChange = viewModel::setQuery,
                onStartSearch = { searching = true },
                onStopSearch = {
                    searching = false
                    viewModel.setQuery("")
                },
                hasHistory = !recents.isNullOrEmpty(),
                onClearHistory = { confirmClear = true }
            )

            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                HomeTab("Projects", Icons.Outlined.Folder, tab == 0) { tab = 0 }
                HomeTab("Recent", Icons.Outlined.History, tab == 1) { tab = 1 }
                HomeTab("Templates", Icons.Outlined.ViewInAr, tab == 2) { tab = 2 }
            }

            when (tab) {
                0 -> ProjectsTab(
                    projects = filtered,
                    searching = query.isNotBlank(),
                    onNewProject = onNewProject,
                    onOpenExisting = openExisting,
                    onSeeAll = { tab = 1 },
                    onOpen = viewModel::openProject,
                    onInfo = viewModel::showInfo,
                    onRemove = viewModel::remove
                )

                1 -> RecentTab(
                    projects = filtered,
                    onOpen = viewModel::openProject,
                    onInfo = viewModel::showInfo,
                    onRemove = viewModel::remove
                )

                else -> TemplatesTab(onUseTemplate = onUseTemplate)
            }
        }
    }

    if (showStorageDialog) {
        StorageAccessDialog(
            onDismiss = { showStorageDialog = false },
            onGrant = {
                showStorageDialog = false
                storage.request()
            }
        )
    }

    info?.let { ProjectInfoDialog(it, onDismiss = viewModel::dismissInfo) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Clear history?") },
            text = {
                Text("Projects stay on your device. Only the recent list is cleared.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearHistory()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HomeTopBar(
    searching: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onStartSearch: () -> Unit,
    onStopSearch: () -> Unit,
    hasHistory: Boolean,
    onClearHistory: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (searching) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            IconButton(onClick = onStopSearch) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search")
            }
            TextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Search projects") },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "RustEditor logo",
                modifier = Modifier.size(52.dp)
            )
            Text(
                text = "Rust",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Editor",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onStartSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search")
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Clear history") },
                    enabled = hasHistory,
                    onClick = {
                        menuOpen = false
                        onClearHistory()
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeTab(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Tab(
        selected = selected,
        onClick = onClick,
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ProjectsTab(
    projects: List<RecentProject>?,
    searching: Boolean,
    onNewProject: () -> Unit,
    onOpenExisting: () -> Unit,
    onSeeAll: () -> Unit,
    onOpen: (RecentProject) -> Unit,
    onInfo: (RecentProject) -> Unit,
    onRemove: (RecentProject) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Button(
                onClick = onNewProject,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("New Project", style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            Button(
                onClick = onOpenExisting,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Open Existing Project", style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Projects",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (!projects.isNullOrEmpty()) {
                    TextButton(onClick = onSeeAll) {
                        Text("See all")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        projectListItems(
            projects = projects,
            limit = if (searching) Int.MAX_VALUE else PREVIEW_COUNT,
            onOpen = onOpen,
            onInfo = onInfo,
            onRemove = onRemove
        )
    }
}

@Composable
private fun RecentTab(
    projects: List<RecentProject>?,
    onOpen: (RecentProject) -> Unit,
    onInfo: (RecentProject) -> Unit,
    onRemove: (RecentProject) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Project History",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        projectListItems(
            projects = projects,
            limit = Int.MAX_VALUE,
            onOpen = onOpen,
            onInfo = onInfo,
            onRemove = onRemove
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.projectListItems(
    projects: List<RecentProject>?,
    limit: Int,
    onOpen: (RecentProject) -> Unit,
    onInfo: (RecentProject) -> Unit,
    onRemove: (RecentProject) -> Unit
) {
    when {
        projects == null -> item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        projects.isEmpty() -> item {
            EmptyState(
                icon = Icons.Outlined.FolderOpen,
                title = "No projects found",
                message = "Create a new project or open an existing Cargo project to get started."
            )
        }

        else -> items(projects.take(limit), key = { it.path }) { project ->
            ProjectCard(
                project = project,
                onClick = { onOpen(project) },
                onInfo = { onInfo(project) },
                onRemove = { onRemove(project) }
            )
        }
    }
}

@Composable
private fun ProjectCard(
    project: RecentProject,
    onClick: () -> Unit,
    onInfo: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = project.path,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Last opened · ${TimeFormat.lastOpened(project.lastOpened)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Project options")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Project info") },
                        onClick = {
                            menuOpen = false
                            onInfo()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove from recent") },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplatesTab(onUseTemplate: (ProjectTemplate) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Project Templates",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        items(ProjectTemplate.entries.toList(), key = { it.id }) { template ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = template.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                    Button(
                        onClick = { onUseTemplate(template) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Use template")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectInfoDialog(info: ProjectInfo, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(info.project.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoRow("Location", info.project.path)
                InfoRow("Type", info.template?.title ?: "Unknown")
                InfoRow("Last opened", TimeFormat.full(info.project.lastOpened))
                InfoRow("Cargo.toml", if (info.hasCargoToml) "Found" else "Missing")
                InfoRow("Git repository", if (info.hasGit) "Yes" else "No")
                if (!info.exists) {
                    Text(
                        text = "This folder no longer exists on the device.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}