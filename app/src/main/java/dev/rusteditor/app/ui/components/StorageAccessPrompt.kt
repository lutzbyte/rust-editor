package dev.rusteditor.app.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.rusteditor.app.core.storage.StorageAccess

class StorageAccessState(
    val hasAccess: Boolean,
    val request: () -> Unit
)

@Composable
fun rememberStorageAccess(): StorageAccessState {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(StorageAccess.hasAccess(context)) }

    val legacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        granted = StorageAccess.hasAccess(context)
    }

    // Periksa ulang setiap kembali dari layar Settings sistem.
    LifecycleResumeEffect(Unit) {
        granted = StorageAccess.hasAccess(context)
        onPauseOrDispose { }
    }

    return StorageAccessState(
        hasAccess = granted,
        request = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            } else {
                legacyLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    )
}

@Composable
fun StorageAccessDialog(
    onDismiss: () -> Unit,
    onGrant: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Storage access needed") },
        text = {
            Text(
                "RustEditor keeps real Cargo projects on your device so rustc and Cargo " +
                    "can build them. Allow access to all files to continue."
            )
        },
        confirmButton = {
            TextButton(onClick = onGrant) { Text("Allow access") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not now") }
        }
    )
}