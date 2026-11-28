package dev.rusteditor.app.core.project

import java.io.File
import java.io.IOException

object GitInitializer {
    private val directories = listOf(
        "objects/info", "objects/pack", "refs/heads", "refs/tags",
        "branches", "hooks", "info"
    )

    fun init(projectDir: File, branch: String = "main") {
        val git = File(projectDir, ".git")
        for (relative in directories) {
            val dir = File(git, relative)
            if (!dir.mkdirs() && !dir.isDirectory) {
                throw IOException("Cannot create ${dir.path}")
            }
        }
        File(git, "HEAD").writeText("ref: refs/heads/$branch\n")
        File(git, "config").writeText(
            "[core]\n" +
                "\trepositoryformatversion = 0\n" +
                "\tfilemode = false\n" +
                "\tbare = false\n" +
                "\tlogallrefupdates = true\n"
        )
        File(git, "description").writeText(
            "Unnamed repository; edit this file 'description' to name the repository.\n"
        )
        File(git, "info/exclude").writeText(
            "# git ls-files --others --exclude-from=.git/info/exclude\n"
        )
    }
}