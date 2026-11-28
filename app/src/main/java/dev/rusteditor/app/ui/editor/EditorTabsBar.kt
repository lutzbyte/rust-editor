package dev.rusteditor.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rusteditor.app.editor.EditorTab
import dev.rusteditor.app.ui.explorer.FileTypeIcon

@Composable
fun EditorTabsBar(
    tabs: List<EditorTab>,
    activeIndex: Int,
    onSelect: (Int) -> Unit,
    onClose: (EditorTab) -> Unit,
    onNewFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(MaterialTheme.colorScheme.surface),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState())) {
            tabs.forEachIndexed { index, tab ->
                TabItem(
                    tab = tab,
                    active = index == activeIndex,
                    onSelect = { onSelect(index) },
                    onClose = { onClose(tab) }
                )
            }
        }
        IconButton(onClick = onNewFile) {
            Icon(Icons.Filled.Add, contentDescription = "New file")
        }
    }
}

@Composable
private fun TabItem(
    tab: EditorTab,
    active: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxHeight()
            .background(if (active) primary.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onSelect)
    ) {
        Row(
            Modifier.fillMaxHeight().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileTypeIcon(tab.name, isDirectory = false, expanded = false)
            Text(
                text = tab.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (active) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            if (tab.isDirty) {
                Box(Modifier.size(7.dp).background(primary, CircleShape))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Close ${tab.name}", modifier = Modifier.size(16.dp))
            }
        }
        if (active) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(primary)
            )
        }
    }
}