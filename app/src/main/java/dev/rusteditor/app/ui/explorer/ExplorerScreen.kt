package dev.rusteditor.app.ui.explorer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rusteditor.app.ui.components.EmptyState
import dev.rusteditor.app.workspace.WorkspaceViewModel

@Composable
fun ExplorerScreen(
    workspace: WorkspaceViewModel,
    onOpenEditor: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val root = workspace.root
    val snackbar = remember { SnackbarHostState() }
    val dialogs = remember { FileDialogState() }

    LaunchedEffect(Unit) { workspace.messages.collect { snackbar.showSnackbar(it) } }

    Box(modifier.fillMaxSize()) {
        if (root == null) {
            Column(Modifier.fillMaxSize()) {
                Text(
                    "Explorer",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyState(
                            icon = Icons.Outlined.Folder,
                            title = "No project open",
                            message = "Open a project from Home to browse its files."
                        )
                        Button(onClick = onGoHome, shape = RoundedCornerShape(12.dp)) { Text("Go to Home") }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text("Explorer", style = MaterialTheme.typography.titleLarge)
                    Text(
                        root.path,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FileTreePanel(
                    workspace = workspace,
                    dialogs = dialogs,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    onFileOpened = { onOpenEditor() }
                )
                if (workspace.tabs.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Button(
                            onClick = onOpenEditor,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open editor (${workspace.tabs.size} open)") }
                    }
                }
            }
            FileDialogHost(dialogs, workspace)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
    }
}