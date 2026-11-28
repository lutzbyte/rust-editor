package dev.rusteditor.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.rusteditor.app.editor.EditorSettings

@Composable
fun EditorSettingsDialog(
    settings: EditorSettings,
    onChange: ((EditorSettings) -> EditorSettings) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Editor settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Font size", Modifier.weight(1f))
                    Pill("−") {
                        onChange { it.copy(fontSizeSp = (it.fontSizeSp - 1).coerceAtLeast(EditorSettings.MIN_FONT)) }
                    }
                    Text("${settings.fontSizeSp} sp", Modifier.padding(horizontal = 12.dp))
                    Pill("+") {
                        onChange { it.copy(fontSizeSp = (it.fontSizeSp + 1).coerceAtMost(EditorSettings.MAX_FONT)) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tab size", Modifier.weight(1f))
                    EditorSettings.TAB_SIZES.forEach { size ->
                        Pill(size.toString(), selected = settings.tabSize == size) {
                            onChange { it.copy(tabSize = size) }
                        }
                        Spacer(Modifier.padding(horizontal = 3.dp))
                    }
                }
                SwitchRow("Line numbers", settings.showLineNumbers) { v -> onChange { it.copy(showLineNumbers = v) } }
                SwitchRow("Auto save", settings.autoSave) { v -> onChange { it.copy(autoSave = v) } }
                SwitchRow("Auto indentation", settings.autoIndent) { v -> onChange { it.copy(autoIndent = v) } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun Pill(label: String, selected: Boolean = false, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium
        )
    }
}