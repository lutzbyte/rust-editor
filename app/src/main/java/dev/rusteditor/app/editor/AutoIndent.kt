package dev.rusteditor.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

object AutoIndent {
    /** Mengembalikan nilai yang sudah disesuaikan, atau null bila tidak ada penyesuaian. */
    fun apply(new: TextFieldValue, diff: TextDiff.Diff, tabSize: Int): TextFieldValue? {
        if (diff.removed.isNotEmpty() || diff.inserted.length != 1) return null
        if (!new.selection.collapsed || new.composition != null) return null
        val pos = diff.start
        if (new.selection.start != pos + 1) return null
        val text = new.text

        if (diff.inserted == "\n") {
            val lineStart = text.lastIndexOf('\n', pos - 1) + 1
            val prevLine = text.substring(lineStart, pos)
            val indent = prevLine.takeWhile { it == ' ' || it == '\t' }
            val opens = prevLine.trimEnd().lastOrNull().let { it == '{' || it == '(' || it == '[' }
            val extra = if (opens) " ".repeat(tabSize) else ""
            if (indent.isEmpty() && extra.isEmpty()) return null
            val after = pos + 1
            val closeNext = opens && after < text.length && text[after] in "})]"
            val insertion = if (closeNext) indent + extra + "\n" + indent else indent + extra
            val newText = text.substring(0, after) + insertion + text.substring(after)
            return new.copy(text = newText, selection = TextRange(after + indent.length + extra.length))
        }

        if (diff.inserted == "}") {
            val lineStart = text.lastIndexOf('\n', pos - 1) + 1
            val before = text.substring(lineStart, pos)
            if (before.length >= tabSize && before.all { it == ' ' }) {
                val newText = text.substring(0, pos - tabSize) + text.substring(pos)
                return new.copy(text = newText, selection = TextRange(pos - tabSize + 1))
            }
        }
        return null
    }
}