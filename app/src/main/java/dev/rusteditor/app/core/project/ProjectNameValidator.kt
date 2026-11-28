package dev.rusteditor.app.core.project

object ProjectNameValidator {
    private val pattern = Regex("^[A-Za-z_][A-Za-z0-9_-]*$")

    private val reserved = setOf(
        "test", "core", "std", "alloc", "proc_macro", "proc-macro",
        "as", "break", "const", "continue", "crate", "else", "enum", "extern",
        "false", "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod",
        "move", "mut", "pub", "ref", "return", "self", "static", "struct",
        "super", "trait", "true", "type", "unsafe", "use", "where", "while",
        "async", "await", "dyn", "abstract", "become", "box", "do", "final",
        "macro", "override", "priv", "typeof", "unsized", "virtual", "yield",
        "try", "gen"
    )

    /** Mengembalikan pesan error, atau null jika nama valid. */
    fun validate(name: String): String? {
        if (name.isEmpty()) return "Project name is required"
        if (name.length > 64) return "Name must be 64 characters or fewer"
        if (!pattern.matches(name)) {
            return "Use letters, digits, '-' and '_', starting with a letter or '_'"
        }
        if (name.lowercase() in reserved) return "\"$name\" is a reserved name"
        return null
    }
}