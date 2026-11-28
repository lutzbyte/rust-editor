package dev.rusteditor.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.util.regex.PatternSyntaxException

data class FindOptions(
    val query: String,
    val matchCase: Boolean = false,
    val wholeWord: Boolean = false,
    val regex: Boolean = false
)

object FindEngine {
    const val MAX_MATCHES = 5000

    /** Null jika query kosong atau regex tidak valid. */
    fun compile(o: FindOptions): Regex? {
        if (o.query.isEmpty()) return null
        return try {
            val body = if (o.regex) o.query else Regex.escape(o.query)
            val pattern = if (o.wholeWord) "\\b(?:$body)\\b" else body
            val options = buildSet {
                if (!o.matchCase) add(RegexOption.IGNORE_CASE)
                if (o.regex) add(RegexOption.MULTILINE)
            }
            Regex(pattern, options)
        } catch (e: PatternSyntaxException) {
            null
        }
    }

    fun findAll(text: String, o: FindOptions): List<IntRange> {
        val regex = compile(o) ?: return emptyList()
        return regex.findAll(text)
            .filter { it.value.isNotEmpty() }
            .take(MAX_MATCHES)
            .map { it.range }
            .toList()
    }
}

/** State bar cari/ganti dan operasinya terhadap sebuah tab. */
class FindController {
    var visible by mutableStateOf(false)
    var showReplace by mutableStateOf(false)
    var query by mutableStateOf("")
    var replacement by mutableStateOf("")
    var matchCase by mutableStateOf(false)
    var wholeWord by mutableStateOf(false)
    var useRegex by mutableStateOf(false)

    val options: FindOptions get() = FindOptions(query, matchCase, wholeWord, useRegex)
    val hasRegexError: Boolean
        get() = useRegex && query.isNotEmpty() && FindEngine.compile(options) == null

    fun matches(text: String): List<IntRange> = FindEngine.findAll(text, options)

    fun findNext(tab: EditorTab, forward: Boolean = true) {
        val all = matches(tab.value.text)
        if (all.isEmpty()) return
        val sel = tab.value.selection
        val target = if (forward) {
            all.firstOrNull { it.first >= sel.max } ?: all.first()
        } else {
            all.lastOrNull { it.last + 1 <= sel.min } ?: all.last()
        }
        tab.select(target)
    }

    fun replaceCurrent(tab: EditorTab) {
        val regex = FindEngine.compile(options) ?: return
        val text = tab.value.text
        val sel = tab.value.selection
        val current = FindEngine.findAll(text, options)
            .firstOrNull { it.first == sel.min && it.last + 1 == sel.max }
        if (current == null) {
            findNext(tab)
            return
        }
        tab.replaceRange(current.first, current.last + 1, expand(text, regex, current))
        findNext(tab)
    }

    /** Mengembalikan jumlah penggantian. */
    fun replaceAll(tab: EditorTab): Int {
        val regex = FindEngine.compile(options) ?: return 0
        val text = tab.value.text
        val count = regex.findAll(text).count { it.value.isNotEmpty() }
        if (count == 0) return 0
        val repl = if (useRegex) replacement else Regex.escapeReplacement(replacement)
        val out = try {
            regex.replace(text, repl)
        } catch (e: RuntimeException) {
            return 0
        }
        tab.applyProgrammatic(TextFieldValue(out, TextRange(minOf(tab.value.selection.start, out.length))))
        return count
    }

    private fun expand(text: String, regex: Regex, range: IntRange): String {
        if (!useRegex) return replacement
        return try {
            regex.find(text, range.first)
                ?.takeIf { it.range == range }
                ?.let { regex.replaceFirst(it.value, replacement) }
                ?: replacement
        } catch (e: RuntimeException) {
            replacement
        }
    }
}