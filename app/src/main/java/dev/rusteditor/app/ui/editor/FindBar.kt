package dev.rusteditor.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.rusteditor.app.editor.FindController
import dev.rusteditor.app.editor.FindEngine

@Composable
fun FindBar(
    find: FindController,
    matches: List<IntRange>,
    selection: TextRange,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onReplace: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = when {
        find.query.isEmpty() -> ""
        find.hasRegexError -> "Invalid regex"
        matches.isEmpty() -> "No results"
        else -> {
            val index = matches.indexOfFirst { it.first == selection.min && it.last + 1 == selection.max }
            val total = if (matches.size >= FindEngine.MAX_MATCHES) "${matches.size}+" else "${matches.size}"
            if (index >= 0) "${index + 1}/$total" else total
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            BarField(
                value = find.query,
                onValueChange = { find.query = it },
                placeholder = "Find",
                isError = find.hasRegexError,
                onAction = onNext,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onPrevious, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
            }
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Close find")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OptionToggle("Aa", find.matchCase) { find.matchCase = !find.matchCase }
            OptionToggle("W", find.wholeWord) { find.wholeWord = !find.wholeWord }
            OptionToggle(".*", find.useRegex) { find.useRegex = !find.useRegex }
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = if (find.hasRegexError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { find.showReplace = !find.showReplace }) {
                Text(if (find.showReplace) "Hide replace" else "Replace")
            }
        }
        if (find.showReplace) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                BarField(
                    value = find.replacement,
                    onValueChange = { find.replacement = it },
                    placeholder = "Replace with",
                    onAction = onReplace,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onReplace) { Text("Replace") }
                TextButton(onClick = onReplaceAll) { Text("All") }
            }
        }
    }
}

@Composable
private fun BarField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = if (isError) scheme.error else scheme.onSurface
        ),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { onAction() }),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.surfaceVariant)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
                inner()
            }
        }
    )
}

@Composable
private fun OptionToggle(label: String, checked: Boolean, onToggle: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) primary.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (checked) primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}