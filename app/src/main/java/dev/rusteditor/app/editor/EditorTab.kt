package dev.rusteditor.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.io.File

class EditorTab(file: File, text: String, val crlf: Boolean, diskModified: Long) {
    var file by mutableStateOf(file)
    var value by mutableStateOf(TextFieldValue(text))
        private set
    var isDirty by mutableStateOf(false)
        private set
    var diskModified: Long = diskModified
        private set

    private var savedText: String = text
    private val history = EditHistory()
    private var historyVersion by mutableIntStateOf(0)
    private var tokenText: String? = null
    private var tokenCache: List<Token> = emptyList()

    val name: String get() = file.name
    val isRust: Boolean get() = file.extension == "rs"
    val language: String
        get() = when (file.extension) {
            "rs" -> "Rust"
            "toml" -> "TOML"
            "md" -> "Markdown"
            "json" -> "JSON"
            else -> "Plain Text"
        }

    val canUndo: Boolean get() = historyVersion >= 0 && history.canUndo
    val canRedo: Boolean get() = historyVersion >= 0 && history.canRedo

    /** Token Rust untuk teks ini (di-cache). Kosong untuk file non-Rust. */
    fun tokens(text: String): List<Token> {
        if (!isRust) return emptyList()
        val cached = tokenText
        if (cached != null && (cached === text || cached == text)) return tokenCache
        val computed = RustHighlighter.tokenize(text)
        tokenText = text
        tokenCache = computed
        return computed
    }

    /** Dipanggil oleh editor untuk setiap perubahan dari keyboard/IME. */
    fun onValueChange(new: TextFieldValue, settings: EditorSettings) {
        val old = value
        if (new.text == old.text) {
            value = new
            return
        }
        var result = new
        if (settings.autoIndent) {
            val diff = TextDiff.compute(old.text, new.text)
            AutoIndent.apply(new, diff, settings.tabSize)?.let { result = it }
        }
        commit(old, result)
    }

    /** Edit dari kode (find/replace, symbol bar, indent). */
    fun applyProgrammatic(new: TextFieldValue) {
        if (new.text == value.text) value = new else commit(value, new)
    }

    private fun commit(old: TextFieldValue, new: TextFieldValue) {
        val d = TextDiff.compute(old.text, new.text)
        history.record(
            Edit(d.start, d.removed, d.inserted, old.selection, new.selection, System.currentTimeMillis())
        )
        historyVersion++
        value = new
        isDirty = new.text != savedText
    }

    fun insert(text: String) {
        val t = value.text
        val s = value.selection
        applyProgrammatic(
            TextFieldValue(t.substring(0, s.min) + text + t.substring(s.max), TextRange(s.min + text.length))
        )
    }

    fun replaceRange(start: Int, endExclusive: Int, text: String) {
        val t = value.text
        applyProgrammatic(
            TextFieldValue(t.substring(0, start) + text + t.substring(endExclusive), TextRange(start + text.length))
        )
    }

    fun select(range: IntRange) {
        value = value.copy(selection = TextRange(range.first, range.last + 1))
    }

    fun indent(tabSize: Int) {
        val sel = value.selection
        if (sel.collapsed) {
            val t = value.text
            val col = sel.start - (t.lastIndexOf('\n', sel.start - 1) + 1)
            insert(" ".repeat(tabSize - col % tabSize))
        } else {
            transformLines { if (it.isEmpty()) it else " ".repeat(tabSize) + it }
        }
    }

    fun outdent(tabSize: Int) {
        val sel = value.selection
        if (sel.collapsed) {
            val t = value.text
            val ls = t.lastIndexOf('\n', sel.start - 1) + 1
            var n = 0
            while (n < tabSize && ls + n < t.length && t[ls + n] == ' ') n++
            if (n == 0) return
            applyProgrammatic(TextFieldValue(t.removeRange(ls, ls + n), TextRange((sel.start - n).coerceAtLeast(ls))))
        } else {
            transformLines { line ->
                var n = 0
                while (n < tabSize && n < line.length && line[n] == ' ') n++
                line.substring(n)
            }
        }
    }

    private fun transformLines(transform: (String) -> String) {
        val t = value.text
        val sel = value.selection
        val start = t.lastIndexOf('\n', sel.min - 1) + 1
        var endExclusive = sel.max
        if (sel.max > sel.min && t[sel.max - 1] == '\n') endExclusive = sel.max - 1
        val end = t.indexOf('\n', endExclusive).let { if (it < 0) t.length else it }
        val block = t.substring(start, end)
        val newBlock = block.split('\n').joinToString("\n", transform = transform)
        applyProgrammatic(
            TextFieldValue(
                t.substring(0, start) + newBlock + t.substring(end),
                TextRange(start, end + newBlock.length - block.length)
            )
        )
    }

    fun undo() {
        val r = history.undo(value.text) ?: return
        value = TextFieldValue(r.first, r.second)
        isDirty = r.first != savedText
        historyVersion++
    }

    fun redo() {
        val r = history.redo(value.text) ?: return
        value = TextFieldValue(r.first, r.second)
        isDirty = r.first != savedText
        historyVersion++
    }

    /** (baris, kolom) berbasis 1 dari ujung seleksi. */
    fun cursorPosition(): Pair<Int, Int> {
        val t = value.text
        val pos = value.selection.end.coerceIn(0, t.length)
        var line = 1
        var lineStart = 0
        for (i in 0 until pos) {
            if (t[i] == '\n') {
                line++
                lineStart = i + 1
            }
        }
        return line to (pos - lineStart + 1)
    }

    fun lineCount(): Int {
        var n = 1
        for (ch in value.text) if (ch == '\n') n++
        return n
    }

    fun markSaved(savedSnapshot: String, modified: Long) {
        savedText = savedSnapshot
        diskModified = modified
        isDirty = value.text != savedSnapshot
    }

    /** Memuat ulang dari disk (perubahan eksternal). Riwayat undo direset. */
    fun reload(text: String, modified: Long) {
        value = TextFieldValue(text)
        savedText = text
        diskModified = modified
        isDirty = false
        history.clear()
        historyVersion++
    }
}