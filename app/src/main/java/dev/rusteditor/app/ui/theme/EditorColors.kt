package dev.rusteditor.app.ui.theme

import androidx.compose.ui.graphics.Color
import dev.rusteditor.app.editor.TokenType

data class EditorColors(
    val background: Color,
    val text: Color,
    val currentLine: Color,
    val gutterText: Color,
    val gutterTextActive: Color,
    val gutterDivider: Color,
    val cursor: Color,
    val selection: Color,
    val bracketMatch: Color,
    val findMatch: Color,
    val findMatchActive: Color,
    val tokenColors: Map<TokenType, Color>
) {
    fun colorFor(type: TokenType): Color = tokenColors[type] ?: text
}

private val DarkEditorColors = EditorColors(
    background = RustBackground,
    text = Color(0xFFE6E6E6),
    currentLine = Color(0x14FFFFFF),
    gutterText = Color(0xFF6B7280),
    gutterTextActive = Color(0xFFF5F5F5),
    gutterDivider = Color(0xFF252833),
    cursor = RustOrange,
    selection = Color(0x59F46623),
    bracketMatch = Color(0x66F46623),
    findMatch = Color(0x55FFC107),
    findMatchActive = Color(0xAAF46623),
    tokenColors = mapOf(
        TokenType.KEYWORD to Color(0xFFFF7F3F),
        TokenType.TYPE to Color(0xFF4EC9B0),
        TokenType.PRIMITIVE to Color(0xFF56B6C2),
        TokenType.FUNCTION to Color(0xFFE5C07B),
        TokenType.MACRO to Color(0xFFC792EA),
        TokenType.STRING to Color(0xFF98C379),
        TokenType.CHAR to Color(0xFF98C379),
        TokenType.NUMBER to Color(0xFFD19A66),
        TokenType.COMMENT to Color(0xFF6B7280),
        TokenType.DOC_COMMENT to Color(0xFF7C8AA0),
        TokenType.ATTRIBUTE to Color(0xFFD7BA7D),
        TokenType.LIFETIME to Color(0xFFC678DD),
        TokenType.CONSTANT to Color(0xFFD19A66)
    )
)

private val LightEditorColors = EditorColors(
    background = RustLightBackground,
    text = Color(0xFF24262B),
    currentLine = Color(0x12000000),
    gutterText = Color(0xFF9CA3AF),
    gutterTextActive = Color(0xFF24262B),
    gutterDivider = Color(0xFFE2E2E6),
    cursor = RustOrange,
    selection = Color(0x40F46623),
    bracketMatch = Color(0x55F46623),
    findMatch = Color(0x66FFC107),
    findMatchActive = Color(0xAAF46623),
    tokenColors = mapOf(
        TokenType.KEYWORD to Color(0xFFC2410C),
        TokenType.TYPE to Color(0xFF0F766E),
        TokenType.PRIMITIVE to Color(0xFF0E7490),
        TokenType.FUNCTION to Color(0xFF92400E),
        TokenType.MACRO to Color(0xFF7E22CE),
        TokenType.STRING to Color(0xFF15803D),
        TokenType.CHAR to Color(0xFF15803D),
        TokenType.NUMBER to Color(0xFFB45309),
        TokenType.COMMENT to Color(0xFF9CA3AF),
        TokenType.DOC_COMMENT to Color(0xFF6B7280),
        TokenType.ATTRIBUTE to Color(0xFF854D0E),
        TokenType.LIFETIME to Color(0xFF9333EA),
        TokenType.CONSTANT to Color(0xFFB45309)
    )
)

fun editorColors(dark: Boolean): EditorColors = if (dark) DarkEditorColors else LightEditorColors