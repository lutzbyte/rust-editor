package dev.rusteditor.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rusteditor.app.editor.BracketMatcher
import dev.rusteditor.app.editor.EditorSettings
import dev.rusteditor.app.editor.EditorTab
import dev.rusteditor.app.editor.GutterMarker
import dev.rusteditor.app.editor.GutterMarkerKind
import dev.rusteditor.app.editor.TokenType
import dev.rusteditor.app.ui.theme.EditorColors
import dev.rusteditor.app.ui.theme.RustError
import dev.rusteditor.app.ui.theme.RustOrange
import dev.rusteditor.app.ui.theme.RustSuccess
import dev.rusteditor.app.ui.theme.editorColors
import kotlin.math.ceil

private val PadH = 8.dp
private val PadV = 6.dp
private val MarkerColumnWidth = 18.dp

@Composable
fun CodeEditor(
    tab: EditorTab,
    settings: EditorSettings,
    findMatches: List<IntRange>,
    onValueChange: (TextFieldValue) -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFind: () -> Unit,
    onIndent: () -> Unit,
    onOutdent: () -> Unit,
    modifier: Modifier = Modifier,
    markers: Map<Int, GutterMarker> = emptyMap(),
    showMarkerColumn: Boolean = false,
    onMarkerClick: (GutterMarker) -> Unit = {}
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = remember(dark) { editorColors(dark) }
    val density = LocalDensity.current
    val padHPx = with(density) { PadH.toPx() }
    val padVPx = with(density) { PadV.toPx() }
    val marginPx = with(density) { 24.dp.toPx() }

    val textStyle = remember(settings.fontSizeSp, colors) {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = settings.fontSizeSp.sp,
            lineHeight = (settings.fontSizeSp * 1.5f).sp,
            color = colors.text,
            lineHeightStyle = LineHeightStyle(
                LineHeightStyle.Alignment.Center,
                LineHeightStyle.Trim.None
            )
        )
    }
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val value = tab.value
    val text = value.text
    val selection = value.selection
    val currentLine = remember(text, selection) { tab.cursorPosition().first - 1 }
    val lineCount = remember(text) { tab.lineCount() }
    val bracket = remember(text, selection) {
        if (selection.collapsed) BracketMatcher.find(text, tab.tokens(text), selection.start) else null
    }
    val transformation = remember(tab, colors) { RustVisualTransformation(tab, colors) }

    CompositionLocalProvider(
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = RustOrange,
            backgroundColor = colors.selection
        )
    ) {
        Row(modifier.fillMaxSize().background(colors.background)) {
            if (settings.showLineNumbers) {
                EditorGutter(
                    layout = layout,
                    vScroll = vScroll,
                    textStyle = textStyle,
                    colors = colors,
                    fontSizeSp = settings.fontSizeSp,
                    lineCount = lineCount,
                    currentLine = currentLine,
                    markers = markers,
                    showMarkerColumn = showMarkerColumn,
                    onMarkerClick = onMarkerClick
                )
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                val viewW = constraints.maxWidth.toFloat()
                val viewH = constraints.maxHeight.toFloat()
                val minW = maxWidth
                val minH = maxHeight

                // Menjaga kursor tetap terlihat (ketik, find next, symbol bar).
                val cursorOffset = selection.end
                LaunchedEffect(cursorOffset, layout, viewW, viewH) {
                    val l = layout ?: return@LaunchedEffect
                    val pos = cursorOffset.coerceIn(0, l.layoutInput.text.length)
                    val r = l.getCursorRect(pos)
                    val left = r.left + padHPx
                    val right = r.right + padHPx
                    val hs = hScroll.value
                    if (left < hs + marginPx) {
                        hScroll.scrollTo((left - marginPx).toInt().coerceAtLeast(0))
                    } else if (right > hs + viewW - marginPx) {
                        hScroll.scrollTo((right - viewW + marginPx).toInt())
                    }
                    val top = r.top + padVPx
                    val bottom = r.bottom + padVPx
                    val vs = vScroll.value
                    if (top < vs) {
                        vScroll.scrollTo(top.toInt().coerceAtLeast(0))
                    } else if (bottom > vs + viewH) {
                        vScroll.scrollTo((bottom - viewH).toInt())
                    }
                }

                Box(Modifier.fillMaxSize().verticalScroll(vScroll)) {
                    Box(Modifier.horizontalScroll(hScroll)) {
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            textStyle = textStyle,
                            cursorBrush = SolidColor(colors.cursor),
                            visualTransformation = transformation,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Default
                            ),
                            onTextLayout = { layout = it },
                            modifier = Modifier
                                .widthIn(min = minW)
                                .heightIn(min = minH)
                                .drawBehind {
                                    drawDecorations(
                                        layout = layout,
                                        selection = selection,
                                        bracket = bracket,
                                        matches = findMatches,
                                        colors = colors,
                                        padH = padHPx,
                                        padV = padVPx,
                                        scrollY = vScroll.value.toFloat(),
                                        viewH = viewH
                                    )
                                }
                                .onPreviewKeyEvent { e ->
                                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when {
                                        e.isCtrlPressed && e.key == Key.S -> { onSave(); true }
                                        e.isCtrlPressed && e.key == Key.Z && !e.isShiftPressed -> { onUndo(); true }
                                        e.isCtrlPressed && (e.key == Key.Y || (e.key == Key.Z && e.isShiftPressed)) -> {
                                            onRedo(); true
                                        }
                                        e.isCtrlPressed && e.key == Key.F -> { onFind(); true }
                                        e.key == Key.Tab && !e.isCtrlPressed -> {
                                            if (e.isShiftPressed) onOutdent() else onIndent()
                                            true
                                        }
                                        else -> false
                                    }
                                },
                            decorationBox = { inner ->
                                Box(Modifier.padding(horizontal = PadH, vertical = PadV)) { inner() }
                            }
                        )
                    }
                }
            }
        }
    }
}

private class RustVisualTransformation(
    private val tab: EditorTab,
    colors: EditorColors
) : VisualTransformation {
    private val styles = TokenType.entries.associateWith {
        SpanStyle(
            color = colors.colorFor(it),
            fontStyle = if (it == TokenType.COMMENT || it == TokenType.DOC_COMMENT) FontStyle.Italic else null
        )
    }

    override fun filter(text: AnnotatedString): TransformedText {
        val tokens = tab.tokens(text.text)
        if (tokens.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val spans = ArrayList<AnnotatedString.Range<SpanStyle>>(tokens.size)
        for (t in tokens) spans.add(AnnotatedString.Range(styles.getValue(t.type), t.start, t.end))
        return TransformedText(AnnotatedString(text.text, spans), OffsetMapping.Identity)
    }
}

/** Latar baris aktif, hasil pencarian, dan pasangan kurung (digambar di belakang teks). */
private fun DrawScope.drawDecorations(
    layout: TextLayoutResult?,
    selection: TextRange,
    bracket: Pair<Int, Int>?,
    matches: List<IntRange>,
    colors: EditorColors,
    padH: Float,
    padV: Float,
    scrollY: Float,
    viewH: Float
) {
    val l = layout ?: return
    val len = l.layoutInput.text.length

    if (selection.collapsed) {
        val line = l.getLineForOffset(selection.start.coerceIn(0, len))
        val top = l.getLineTop(line)
        drawRect(colors.currentLine, Offset(0f, padV + top), Size(size.width, l.getLineBottom(line) - top))
    }

    if (matches.isNotEmpty() && len > 0) {
        val firstLine = l.getLineForVerticalPosition((scrollY - padV).coerceAtLeast(0f))
        val lastLine = l.getLineForVerticalPosition((scrollY + viewH - padV).coerceAtLeast(0f))
        val visStart = l.getLineStart(firstLine)
        val visEnd = l.getLineEnd(lastLine)
        for (m in matches) {
            if (m.last < visStart) continue
            if (m.first > visEnd) break
            if (m.last + 1 > len) break
            val a = l.getBoundingBox(m.first)
            val b = l.getBoundingBox(m.last)
            if (a.top != b.top) continue
            val active = m.first == selection.min && m.last + 1 == selection.max
            drawRect(
                if (active) colors.findMatchActive else colors.findMatch,
                Offset(padH + a.left, padV + a.top),
                Size(b.right - a.left, a.height)
            )
        }
    }

    if (bracket != null) {
        for (idx in intArrayOf(bracket.first, bracket.second)) {
            if (idx >= len) continue
            val r = l.getBoundingBox(idx)
            drawRect(colors.bracketMatch, Offset(padH + r.left, padV + r.top), Size(r.width, r.height))
        }
    }
}

private fun lineHeightOf(layout: TextLayoutResult?, fallbackPx: Float): Float =
    if (layout != null) layout.getLineBottom(0) - layout.getLineTop(0) else ceil(fallbackPx)

@Composable
private fun EditorGutter(
    layout: TextLayoutResult?,
    vScroll: ScrollState,
    textStyle: TextStyle,
    colors: EditorColors,
    fontSizeSp: Int,
    lineCount: Int,
    currentLine: Int,
    markers: Map<Int, GutterMarker>,
    showMarkerColumn: Boolean,
    onMarkerClick: (GutterMarker) -> Unit
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 256)
    val digits = lineCount.toString().length.coerceAtLeast(2)
    val markerWidth = if (showMarkerColumn) MarkerColumnWidth else 0.dp
    val width = markerWidth + (fontSizeSp * 0.62f * digits).dp + 14.dp
    val numberStyle = remember(textStyle, colors) { textStyle.copy(color = colors.gutterText) }
    val activeStyle = remember(textStyle, colors) { textStyle.copy(color = colors.gutterTextActive) }
    val layoutState = rememberUpdatedState(layout)
    val padV = with(density) { PadV.toPx() }
    val markerPx = with(density) { markerWidth.toPx() }
    val rightPad = with(density) { 8.dp.toPx() }
    val fallbackLineHeight = with(density) { (fontSizeSp * 1.5f).sp.toPx() }

    Canvas(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .then(
                if (showMarkerColumn) {
                    Modifier.pointerInput(markers) {
                        detectTapGestures { offset ->
                            val lh = lineHeightOf(layoutState.value, fallbackLineHeight)
                            val line = ((offset.y + vScroll.value - padV) / lh).toInt()
                            if (offset.x <= markerPx) markers[line]?.let(onMarkerClick)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val lh = lineHeightOf(layout, fallbackLineHeight)
        val scrollY = vScroll.value.toFloat()
        val first = ((scrollY - padV) / lh).toInt().coerceIn(0, lineCount - 1)
        val last = (((scrollY + size.height - padV) / lh).toInt() + 1).coerceIn(0, lineCount - 1)
        for (i in first..last) {
            val top = padV + i * lh - scrollY
            if (i == currentLine) {
                drawRect(colors.currentLine, Offset(0f, top), Size(size.width, lh))
            }
            markers[i]?.let { drawMarker(it, markerPx, top, lh) }
            val result = measurer.measure(
                AnnotatedString((i + 1).toString()),
                if (i == currentLine) activeStyle else numberStyle
            )
            drawText(result, topLeft = Offset(size.width - rightPad - result.size.width, top))
        }
        drawLine(
            colors.gutterDivider,
            Offset(size.width - 0.5f, 0f),
            Offset(size.width - 0.5f, size.height),
            strokeWidth = 1f
        )
    }
}

private fun DrawScope.drawMarker(marker: GutterMarker, columnWidth: Float, top: Float, lineHeight: Float) {
    val s = lineHeight * 0.32f
    val cx = columnWidth / 2f
    val cy = top + lineHeight / 2f
    when (marker.kind) {
        GutterMarkerKind.RUN -> {
            val p = Path().apply {
                moveTo(cx - s * 0.55f, cy - s)
                lineTo(cx + s, cy)
                lineTo(cx - s * 0.55f, cy + s)
                close()
            }
            drawPath(p, RustOrange)
        }
        GutterMarkerKind.RUNNING ->
            drawCircle(color = RustOrange, radius = s, center = Offset(cx, cy), style = Stroke(width = 2f))
        GutterMarkerKind.SUCCESS ->
            drawCircle(color = RustSuccess, radius = s * 0.8f, center = Offset(cx, cy))
        GutterMarkerKind.FAILURE ->
            drawCircle(color = RustError, radius = s * 0.8f, center = Offset(cx, cy))
    }
}