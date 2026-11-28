package dev.rusteditor.app.editor

enum class TokenType {
    KEYWORD, TYPE, PRIMITIVE, FUNCTION, MACRO, STRING, CHAR, NUMBER,
    COMMENT, DOC_COMMENT, ATTRIBUTE, LIFETIME, CONSTANT
}

data class Token(val start: Int, val end: Int, val type: TokenType)

object RustHighlighter {
    private val KEYWORDS = setOf(
        "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum",
        "extern", "false", "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod", "move",
        "mut", "pub", "ref", "return", "self", "Self", "static", "struct", "super", "trait", "true",
        "type", "unsafe", "use", "where", "while"
    )
    private val PRIMITIVES = setOf(
        "i8", "i16", "i32", "i64", "i128", "isize", "u8", "u16", "u32", "u64", "u128", "usize",
        "f32", "f64", "bool", "char", "str"
    )

    fun tokenize(text: String): List<Token> {
        val out = ArrayList<Token>()
        val n = text.length
        var i = 0
        while (i < n) {
            val c = text[i]

            if (c == '/' && i + 1 < n && text[i + 1] == '/') {
                var j = i
                while (j < n && text[j] != '\n') j++
                val doc = (text.startsWith("///", i) && !text.startsWith("////", i)) || text.startsWith("//!", i)
                out.add(Token(i, j, if (doc) TokenType.DOC_COMMENT else TokenType.COMMENT))
                i = j
                continue
            }
            if (c == '/' && i + 1 < n && text[i + 1] == '*') {
                var j = i + 2
                var depth = 1
                while (j < n && depth > 0) {
                    if (text.startsWith("/*", j)) { depth++; j += 2 }
                    else if (text.startsWith("*/", j)) { depth--; j += 2 }
                    else j++
                }
                val end = minOf(j, n)
                out.add(Token(i, end, TokenType.COMMENT))
                i = end
                continue
            }
            if (c == '"') {
                val j = stringEnd(text, i + 1)
                out.add(Token(i, j, TokenType.STRING))
                i = j
                continue
            }
            if (c == 'b' && i + 1 < n) {
                val d = text[i + 1]
                if (d == '"') {
                    val j = stringEnd(text, i + 2)
                    out.add(Token(i, j, TokenType.STRING)); i = j; continue
                }
                if (d == '\'') {
                    val j = charEnd(text, i + 1)
                    if (j > 0) { out.add(Token(i, j, TokenType.CHAR)); i = j; continue }
                }
                if (d == 'r') {
                    val j = rawEnd(text, i + 1)
                    if (j >= 0) { out.add(Token(i, j, TokenType.STRING)); i = j; continue }
                }
            }
            if (c == 'r') {
                val j = rawEnd(text, i)
                if (j >= 0) { out.add(Token(i, j, TokenType.STRING)); i = j; continue }
            }
            if (c == '\'') {
                val j = charEnd(text, i)
                if (j > 0) { out.add(Token(i, j, TokenType.CHAR)); i = j; continue }
                if (i + 1 < n && isIdentStart(text[i + 1])) {
                    var k = i + 2
                    while (k < n && isIdentPart(text[k])) k++
                    out.add(Token(i, k, TokenType.LIFETIME)); i = k; continue
                }
                i++
                continue
            }
            if (c.isDigit()) {
                var j = i
                if (c == '0' && i + 1 < n && (text[i + 1] == 'x' || text[i + 1] == 'b' || text[i + 1] == 'o')) {
                    j = i + 2
                    while (j < n && (text[j].isLetterOrDigit() || text[j] == '_')) j++
                } else {
                    while (j < n) {
                        val ch = text[j]
                        if (ch.isLetterOrDigit() || ch == '_') j++
                        else if (ch == '.' && j + 1 < n && text[j + 1].isDigit()) j++
                        else if ((ch == '+' || ch == '-') && j > i && (text[j - 1] == 'e' || text[j - 1] == 'E') &&
                            j + 1 < n && text[j + 1].isDigit()
                        ) j++
                        else break
                    }
                }
                out.add(Token(i, j, TokenType.NUMBER))
                i = j
                continue
            }
            if (c == '#' && i + 1 < n &&
                (text[i + 1] == '[' || (text[i + 1] == '!' && i + 2 < n && text[i + 2] == '['))
            ) {
                var j = text.indexOf('[', i)
                var depth = 0
                while (j < n) {
                    val ch = text[j]
                    if (ch == '[') depth++
                    else if (ch == ']') {
                        depth--
                        if (depth == 0) { j++; break }
                    } else if (ch == '"') j = stringEnd(text, j + 1) - 1
                    j++
                }
                val end = minOf(j, n)
                out.add(Token(i, end, TokenType.ATTRIBUTE))
                i = end
                continue
            }
            if (isIdentStart(c)) {
                var j = i + 1
                while (j < n && isIdentPart(text[j])) j++
                val word = text.substring(i, j)
                when {
                    word in KEYWORDS -> out.add(Token(i, j, TokenType.KEYWORD))
                    word in PRIMITIVES -> out.add(Token(i, j, TokenType.PRIMITIVE))
                    j < n && text[j] == '!' && !(j + 1 < n && text[j + 1] == '=') -> {
                        out.add(Token(i, j + 1, TokenType.MACRO))
                        j++
                    }
                    word[0].isUpperCase() -> {
                        val constant = word.length > 1 && word.all { it.isUpperCase() || it.isDigit() || it == '_' }
                        out.add(Token(i, j, if (constant) TokenType.CONSTANT else TokenType.TYPE))
                    }
                    j < n && text[j] == '(' -> out.add(Token(i, j, TokenType.FUNCTION))
                }
                i = j
                continue
            }
            i++
        }
        return out
    }

    /** Token yang mencakup index, atau null. Daftar token terurut dan tidak tumpang tindih. */
    fun tokenAt(tokens: List<Token>, index: Int): Token? {
        var lo = 0
        var hi = tokens.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val t = tokens[mid]
            when {
                index < t.start -> hi = mid - 1
                index >= t.end -> lo = mid + 1
                else -> return t
            }
        }
        return null
    }

    private fun isIdentStart(c: Char) = Character.isLetter(c) || c == '_'
    private fun isIdentPart(c: Char) = Character.isLetterOrDigit(c) || c == '_'

    private fun stringEnd(text: String, from: Int): Int {
        var j = from
        while (j < text.length) {
            val ch = text[j]
            if (ch == '\\') j += 2
            else if (ch == '"') return j + 1
            else j++
        }
        return text.length
    }

    /** i di posisi 'r'. Mengembalikan akhir raw string atau -1. */
    private fun rawEnd(text: String, i: Int): Int {
        var j = i + 1
        var hashes = 0
        while (j < text.length && text[j] == '#') { hashes++; j++ }
        if (j >= text.length || text[j] != '"') return -1
        j++
        while (j < text.length) {
            if (text[j] == '"') {
                var k = 0
                while (k < hashes && j + 1 + k < text.length && text[j + 1 + k] == '#') k++
                if (k == hashes) return j + 1 + hashes
            }
            j++
        }
        return text.length
    }

    /** i di posisi tanda kutip tunggal. Mengembalikan akhir literal char atau -1. */
    private fun charEnd(text: String, i: Int): Int {
        val n = text.length
        if (i + 1 >= n) return -1
        if (text[i + 1] == '\\') {
            var j = i + 2
            if (j + 1 < n && text[j] == 'u' && text[j + 1] == '{') {
                while (j < n && text[j] != '}') j++
                j++
            } else j++
            return if (j < n && text[j] == '\'') j + 1 else -1
        }
        if (text[i + 1] == '\'') return -1
        val len = if (Character.isHighSurrogate(text[i + 1]) && i + 2 < n) 2 else 1
        val close = i + 1 + len
        return if (close < n && text[close] == '\'') close + 1 else -1
    }
}