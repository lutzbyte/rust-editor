package dev.rusteditor.app.core.project

import java.io.File
import java.io.IOException

object CargoProjectGenerator {

    fun cargoToml(name: String): String =
        "[package]\n" +
            "name = \"$name\"\n" +
            "version = \"0.1.0\"\n" +
            "edition = \"2024\"\n" +
            "\n" +
            "[dependencies]\n"

    fun mainRs(): String =
        "fn main() {\n" +
            "    println!(\"Hello, world!\");\n" +
            "}\n"

        fun libRs(): String =
        "pub fn add(left: u64, right: u64) -> u64 {\n" +
            "    left + right\n" +
            "}\n" +
            "\n" +
            "#[cfg(test)]\n" +
            "mod tests {\n" +
            "    use super::*;\n" +
            "\n" +
            "    #[test]\n" +
            "    fn it_works() {\n" +
            "        let result = add(2, 2);\n" +
            "        assert_eq!(result, 4);\n" +
            "    }\n" +
            "}\n"

    /**
     * Membuat proyek di parentDir/name. Blocking: panggil dari Dispatchers.IO.
     * Jika gagal, folder yang baru dibuat dibersihkan.
     */
    fun create(
        parentDir: File,
        name: String,
        template: ProjectTemplate,
        initGit: Boolean
    ): Result<File> {
        val projectDir = File(parentDir, name)
        var createdByUs = false
        return try {
            ProjectNameValidator.validate(name)?.let { throw IllegalArgumentException(it) }

            if (!parentDir.isDirectory && !parentDir.mkdirs()) {
                throw IOException("Cannot create directory: ${parentDir.path}")
            }
            if (projectDir.exists()) {
                val existing = projectDir.list()
                if (!projectDir.isDirectory || existing == null || existing.isNotEmpty()) {
                    throw IOException("Directory already exists and is not empty: ${projectDir.path}")
                }
            } else {
                if (!projectDir.mkdirs()) throw IOException("Cannot create ${projectDir.path}")
                createdByUs = true
            }

            val src = File(projectDir, "src")
            if (!src.mkdirs() && !src.isDirectory) throw IOException("Cannot create ${src.path}")

            File(projectDir, "Cargo.toml").writeText(cargoToml(name))
            when (template) {
                ProjectTemplate.BINARY -> File(src, "main.rs").writeText(mainRs())
                ProjectTemplate.LIBRARY -> File(src, "lib.rs").writeText(libRs())
            }
            File(projectDir, ".gitignore").writeText("/target\n")
            if (initGit) GitInitializer.init(projectDir)

            Result.success(projectDir)
        } catch (e: Exception) {
            if (createdByUs) projectDir.deleteRecursively()
            Result.failure(e)
        }
    }
}