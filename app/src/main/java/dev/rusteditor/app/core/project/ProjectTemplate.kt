package dev.rusteditor.app.core.project

import java.io.File

enum class ProjectTemplate(
    val id: String,
    val title: String,
    val description: String,
    val entryFile: String
) {
    BINARY(
        id = "binary",
        title = "Binary Application",
        description = "Executable Rust application (src/main.rs)",
        entryFile = "src/main.rs"
    ),
    LIBRARY(
        id = "library",
        title = "Library",
        description = "Reusable Rust library (src/lib.rs)",
        entryFile = "src/lib.rs"
    );

    companion object {
        fun fromId(id: String?): ProjectTemplate? = entries.firstOrNull { it.id == id }

        fun detect(projectDir: File): ProjectTemplate? =
            entries.firstOrNull { File(projectDir, it.entryFile).isFile }
    }
}