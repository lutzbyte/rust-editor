package dev.rusteditor.app.editor

import androidx.compose.ui.text.TextRange

object TextDiff {
    data class Diff(val start: Int, val removed: String, val inserted: String)

    fun compute(old: String, new: String): Diff {
        val min = minOf(old.length, new.length)
        var prefix = 0
        while (prefix < min && old[prefix] == new[prefix]) prefix++
        var suffix = 0
        while (suffix < min - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
        return Diff(
            start = prefix,
            removed = old.substring(prefix, old.length - suffix),
            inserted = new.substring(prefix, new.length - suffix)
        )
    }
}

data class Edit(
    val start: Int,
    val removed: String,
    val inserted: String,
    val selBefore: TextRange,
    val selAfter: TextRange,
    val time: Long
)

class EditHistory(private val maxDepth: Int = 300) {
    private val undoStack = ArrayDeque<Edit>()
    private val redoStack = ArrayDeque<Edit>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    fun record(edit: Edit) {
        redoStack.clear()
        val last = undoStack.lastOrNull()
        val merged = if (last != null) merge(last, edit) else null
        if (merged != null) {
            undoStack.removeLast()
            undoStack.addLast(merged)
        } else {
            undoStack.addLast(edit)
            if (undoStack.size > maxDepth) undoStack.removeFirst()
        }
    }

    /** Mengembalikan teks dan seleksi baru, atau null jika tidak ada yang bisa di-undo. */
    fun undo(current: String): Pair<String, TextRange>? {
        val e = undoStack.removeLastOrNull() ?: return null
        val end = e.start + e.inserted.length
        if (end > current.length || !current.startsWith(e.inserted, e.start)) {
            clear()
            return null
        }
        redoStack.addLast(e)
        return (current.substring(0, e.start) + e.removed + current.substring(end)) to e.selBefore
    }

    fun redo(current: String): Pair<String, TextRange>? {
        val e = redoStack.removeLastOrNull() ?: return null
        val end = e.start + e.removed.length
        if (end > current.length || !current.startsWith(e.removed, e.start)) {
            clear()
            return null
        }
        undoStack.addLast(e)
        return (current.substring(0, e.start) + e.inserted + current.substring(end)) to e.selAfter
    }

    private fun merge(last: Edit, e: Edit): Edit? {
        if (e.time - last.time > MERGE_WINDOW_MS) return null
        if (last.removed.isEmpty() && e.removed.isEmpty() &&
            e.start == last.start + last.inserted.length &&
            '\n' !in last.inserted && '\n' !in e.inserted
        ) {
            return Edit(last.start, "", last.inserted + e.inserted, last.selBefore, e.selAfter, e.time)
        }
        if (last.inserted.isEmpty() && e.inserted.isEmpty() && e.start + e.removed.length == last.start) {
            return Edit(e.start, e.removed + last.removed, "", last.selBefore, e.selAfter, e.time)
        }
        return null
    }

    private companion object {
        const val MERGE_WINDOW_MS = 1000L
    }
}