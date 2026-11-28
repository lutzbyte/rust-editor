package dev.rusteditor.app.ui.explorer

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import dev.rusteditor.app.core.fs.FileOps
import dev.rusteditor.app.workspace.WorkspaceViewModel
import java.io.File

sealed interface FileDialog {
    data class NewFile(val parent: File) : FileDialog
    data class NewFolder(val parent: File) : FileDialog
    data class Rename(val file: File) : FileDialog
    data class Delete(val file: File) : FileDialog
}

class FileDialogState {
    var current by mutableStateOf<FileDialog?>(null)
        private set

    fun show(dialog: FileDialog) {
        current = dialog
    }

    fun dismiss() {
        current = null
    }
}

/** Folder tujuan untuk file/folder baru: folder terpilih, atau induk file terpilih, atau root. */
fun WorkspaceViewModel.creationTarget(): File? {
    val base = root ?: return null
    val selected = tree?.selectedPath?.let { File(it) } ?: return base
    return if (selected.isDirectory) selected else selected.parentFile ?: base
}

@Composable
fun FileDialogHost(state: FileDialogState, workspace: WorkspaceViewModel) {
    when (val dialog = state.current) {
        null -> Unit
        is FileDialog.NewFile -> NameDialog(
            title = "New file",
            label = "File name",
            initial = "",
            confirmLabel = "Create",
            supporting = "In ${dialog.parent.name}",
            onConfirm = { workspace.createFile(dialog.parent, it); state.dismiss() },
            onDismiss = state::dismiss
        )
        is FileDialog.NewFolder -> NameDialog(
            title = "New folder",
            label = "Folder name",
            initial = "",
            confirmLabel = "Create",
            supporting = "In ${dialog.parent.name}",
            onConfirm = { workspace.createFolder(dialog.parent, it); state.dismiss() },
            onDismiss = state::dismiss
        )
        is FileDialog.Rename -> NameDialog(
            title = "Rename",
            label = "New name",
            initial = dialog.file.name,
            confirmLabel = "Rename",
            supporting = null,
            onConfirm = { workspace.rename(dialog.file, it); state.dismiss() },
            onDismiss = state::dismiss
        )
        is FileDialog.Delete -> AlertDialog(
            onDismissRequest = state::dismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete \"${dialog.file.name}\"?") },
            text = {
                Text(
                    if (dialog.file.isDirectory) "The folder and everything inside it will be deleted. This cannot be undone."
                    else "This file will be deleted. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = { workspace.delete(dialog.file); state.dismiss() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = state::dismiss) { Text("Cancel") } }
        )
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    initial: String,
    confirmLabel: String,
    supporting: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember {
        mutableStateOf(TextFieldValue(initial, TextRange(0, initial.substringBeforeLast('.', initial).length)))
    }
    val focus = remember { FocusRequester() }
    val error = if (value.text.isEmpty()) null else FileOps.validateName(value.text)
    val valid = value.text.isNotBlank() && error == null
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                label = { Text(label) },
                isError = error != null,
                supportingText = { Text(error ?: supporting.orEmpty()) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onDone = { if (valid) onConfirm(value.text.trim()) }),
                modifier = Modifier.focusRequester(focus)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.text.trim()) }, enabled = valid) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}