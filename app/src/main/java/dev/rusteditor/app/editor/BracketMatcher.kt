package dev.rusteditor.app.editor

object BracketMatcher {
    private const val OPEN = "([{"
    private const val CLOSE = ")]}"
    private const val MAX_SCAN = 200_000

    /** Pasangan (posisi pembuka, posisi penutup) di sekitar kursor, atau null. */
    fun find(text: String, tokens: List<Token>, cursor: Int): Pair<Int, Int>? {
        for (idx in intArrayOf(cursor - 1, cursor)) {
            if (idx < 0 || idx >= text.length || !isCode(tokens, idx)) continue
            val ch = text[idx]
            val o = OPEN.indexOf(ch)
            if (o >= 0) {
                scan(text, tokens, idx, ch, CLOSE[o], 1)?.let { return idx to it }
            }
            val c = CLOSE.indexOf(ch)
            if (c >= 0) {
                scan(text, tokens, idx, ch, OPEN[c], -1)?.let { return it to idx }
            }
        }
        return null
    }

    private fun scan(text: String, tokens: List<Token>, from: Int, same: Char, other: Char, step: Int): Int? {
        var depth = 1
        var k = from + step
        var scanned = 0
        while (k >= 0 && k < text.length && scanned < MAX_SCAN) {
            val ch = text[k]
            if ((ch == same || ch == other) && isCode(tokens, k)) {
                depth += if (ch == same) 1 else -1
                if (depth == 0) return k
            }
            k += step
            scanned++
        }
        return null
    }

    private fun isCode(tokens: List<Token>, index: Int): Boolean {
        val type = RustHighlighter.tokenAt(tokens, index)?.type ?: return true
        return type != TokenType.STRING && type != TokenType.CHAR &&
            type != TokenType.COMMENT && type != TokenType.DOC_COMMENT
    }
}