@file:OptIn(ExperimentalFoundationApi::class)

package dev.rusteditor.app.ui.explorer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rusteditor.app.workspace.WorkspaceViewModel
import java.io.File

@Composable
fun FileTreePanel(
    workspace: WorkspaceViewModel,
    dialogs: FileDialogState,
    modifier: Modifier = Modifier,
    onFileOpened: (File) -> Unit = {}
) {
    val tree = workspace.tree
    val root = workspace.root
    var menuPath by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    Column(modifier.background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "FILES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = 6.dp)
            )
            IconButton(
                onClick = { root?.let { dialogs.show(FileDialog.NewFile(workspace.creationTarget() ?: it)) } },
                modifier = Modifier.size(32.dp)
            ) { Icon(Icons.Outlined.NoteAdd, "New file", Modifier.size(18.dp)) }
            IconButton(
                onClick = { root?.let { dialogs.show(FileDialog.NewFolder(workspace.creationTarget() ?: it)) } },
                modifier = Modifier.size(32.dp)
            ) { Icon(Icons.Outlined.CreateNewFolder, "New folder", Modifier.size(18.dp)) }
            IconButton(onClick = workspace::refreshTree, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Refresh, "Refresh", Modifier.size(18.dp))
            }
        }

        if (tree == null) {
            Box(Modifier.fillMaxSize())
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(tree.nodes, key = { it.file.path }) { node ->
                    val isRoot = node.depth == 0
                    val selected = tree.selectedPath == node.file.path
                    val targetDir = if (node.isDirectory) node.file else node.file.parentFile ?: node.file

                    Box {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else Color.Transparent
                                )
                                .combinedClickable(
                                    onClick = {
                                        tree.selectedPath = node.file.path
                                        if (node.isDirectory) {
                                            if (!isRoot) {
                                                tree.toggle(node.file)
                                                workspace.refreshTree()
                                            }
                                        } else {
                                            workspace.openFile(node.file)
                                            onFileOpened(node.file)
                                        }
                                    },
                                    onLongClick = {
                                        tree.selectedPath = node.file.path
                                        menuPath = node.file.path
                                    }
                                )
                                .padding(start = (6 + node.depth * 12).dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (node.isDirectory) {
                                Icon(
                                    if (node.expanded) Icons.Filled.KeyboardArrowDown
                                    else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Spacer(Modifier.width(16.dp))
                            }
                            Spacer(Modifier.width(2.dp))
                            FileTypeIcon(node.file.name, node.isDirectory, node.expanded)
                            Text(
                                text = node.file.name,
                                fontSize = 13.sp,
                                fontWeight = if (isRoot) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuPath == node.file.path,
                            onDismissRequest = { menuPath = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text("New file") },
                                onClick = { menuPath = null; dialogs.show(FileDialog.NewFile(targetDir)) }
                            )
                            DropdownMenuItem(
                                text = { Text("New folder") },
                                onClick = { menuPath = null; dialogs.show(FileDialog.NewFolder(targetDir)) }
                            )
                            if (!isRoot) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    onClick = { menuPath = null; dialogs.show(FileDialog.Rename(node.file)) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = { menuPath = null; dialogs.show(FileDialog.Delete(node.file)) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Copy path") },
                                onClick = { menuPath = null; clipboard.setText(AnnotatedString(node.file.path)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Ikon vektor per tipe file; dipakai di tree dan tab. */
@Composable
fun FileTypeIcon(
    name: String,
    isDirectory: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val size = 18.dp
    when {
        isDirectory -> Icon(
            if (expanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
            contentDescription = null,
            modifier = modifier.size(size),
            tint = scheme.primary
        )
        name.endsWith(".rs") -> Box(
            modifier.size(size).background(scheme.primary, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("R", color = scheme.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        name.endsWith(".toml") -> Icon(
            Icons.Outlined.Settings, null, modifier.size(size), tint = scheme.onSurfaceVariant
        )
        name.endsWith(".md") -> Icon(
            Icons.Outlined.Info, null, modifier.size(size), tint = Color(0xFF4FC3F7)
        )
        name.endsWith(".lock") -> Icon(
            Icons.Outlined.Lock, null, modifier.size(size), tint = scheme.onSurfaceVariant
        )
        else -> Icon(
            Icons.Outlined.Description, null, modifier.size(size), tint = scheme.onSurfaceVariant
        )
    }
}