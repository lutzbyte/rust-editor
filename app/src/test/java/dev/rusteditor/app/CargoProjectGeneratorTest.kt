package dev.rusteditor.app

import dev.rusteditor.app.core.project.CargoProjectGenerator
import dev.rusteditor.app.core.project.ProjectTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CargoProjectGeneratorTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun createsBinaryProjectWithGit() {
        val result = CargoProjectGenerator.create(tmp.root, "demo-app", ProjectTemplate.BINARY, true)
        assertTrue(result.isSuccess)
        val dir = result.getOrThrow()
        assertTrue(File(dir, "Cargo.toml").readText().contains("name = \"demo-app\""))
        assertTrue(File(dir, "src/main.rs").readText().contains("fn main()"))
        assertFalse(File(dir, "src/lib.rs").exists())
        assertEquals("/target\n", File(dir, ".gitignore").readText())
        assertEquals("ref: refs/heads/main\n", File(dir, ".git/HEAD").readText())
        assertTrue(File(dir, ".git/refs/heads").isDirectory)
    }

    @Test
    fun createsLibraryProjectWithoutGit() {
        val result = CargoProjectGenerator.create(tmp.root, "mylib", ProjectTemplate.LIBRARY, false)
        assertTrue(result.isSuccess)
        val dir = result.getOrThrow()
        val lib = File(dir, "src/lib.rs").readText()
        assertTrue(lib.contains("#[test]"))
        assertTrue(lib.contains("fn it_works()"))
        assertFalse(File(dir, "src/main.rs").exists())
        assertFalse(File(dir, ".git").exists())
    }

    @Test
    fun failsWhenDirectoryIsNotEmpty() {
        val existing = File(tmp.root, "taken").apply { mkdirs() }
        File(existing, "file.txt").writeText("x")
        val result = CargoProjectGenerator.create(tmp.root, "taken", ProjectTemplate.BINARY, false)
        assertTrue(result.isFailure)
        assertTrue(File(existing, "file.txt").exists())
    }

    @Test
    fun failsOnInvalidNameAndLeavesNothingBehind() {
        val result = CargoProjectGenerator.create(tmp.root, "1bad", ProjectTemplate.BINARY, false)
        assertTrue(result.isFailure)
        assertFalse(File(tmp.root, "1bad").exists())
    }
}