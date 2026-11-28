package dev.rusteditor.app.editor

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dev.rusteditor.app.data.rustDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class EditorSettings(
    val fontSizeSp: Int = 14,
    val tabSize: Int = 4,
    val showLineNumbers: Boolean = true,
    val autoSave: Boolean = true,
    val autoIndent: Boolean = true
) {
    companion object {
        const val MIN_FONT = 10
        const val MAX_FONT = 24
        val TAB_SIZES = listOf(2, 4, 8)
    }
}

class EditorSettingsStore(context: Context) {
    private val dataStore = context.applicationContext.rustDataStore

    val settings: Flow<EditorSettings> = dataStore.data.map { decode(it) }

    suspend fun update(transform: (EditorSettings) -> EditorSettings) {
        dataStore.edit { prefs ->
            val next = transform(decode(prefs))
            prefs[FONT] = next.fontSizeSp
            prefs[TAB] = next.tabSize
            prefs[LINES] = next.showLineNumbers
            prefs[AUTOSAVE] = next.autoSave
            prefs[INDENT] = next.autoIndent
        }
    }

    private companion object {
        val FONT = intPreferencesKey("editor_font_size")
        val TAB = intPreferencesKey("editor_tab_size")
        val LINES = booleanPreferencesKey("editor_line_numbers")
        val AUTOSAVE = booleanPreferencesKey("editor_auto_save")
        val INDENT = booleanPreferencesKey("editor_auto_indent")

        fun decode(p: Preferences) = EditorSettings(
            fontSizeSp = (p[FONT] ?: 14).coerceIn(EditorSettings.MIN_FONT, EditorSettings.MAX_FONT),
            tabSize = (p[TAB] ?: 4).takeIf { it in EditorSettings.TAB_SIZES } ?: 4,
            showLineNumbers = p[LINES] ?: true,
            autoSave = p[AUTOSAVE] ?: true,
            autoIndent = p[INDENT] ?: true
        )
    }
}