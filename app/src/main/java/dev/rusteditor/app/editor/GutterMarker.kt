package dev.rusteditor.app.editor

enum class GutterMarkerKind { RUN, RUNNING, SUCCESS, FAILURE }

/** Marker di gutter. [line] berbasis 0; [id] mengidentifikasi runnable asalnya. */
data class GutterMarker(
    val line: Int,
    val kind: GutterMarkerKind,
    val description: String,
    val id: String
)