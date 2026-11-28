package dev.rusteditor.app

import dev.rusteditor.app.core.project.ProjectNameValidator
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProjectNameValidatorTest {
    @Test
    fun acceptsValidNames() {
        assertNull(ProjectNameValidator.validate("my-rust-project"))
        assertNull(ProjectNameValidator.validate("_hidden"))
        assertNull(ProjectNameValidator.validate("game_engine2"))
    }

    @Test
    fun rejectsInvalidNames() {
        assertNotNull(ProjectNameValidator.validate(""))
        assertNotNull(ProjectNameValidator.validate("1abc"))
        assertNotNull(ProjectNameValidator.validate("has space"))
        assertNotNull(ProjectNameValidator.validate("-dash"))
        assertNotNull(ProjectNameValidator.validate("a".repeat(65)))
    }

    @Test
    fun rejectsReservedNames() {
        assertNotNull(ProjectNameValidator.validate("test"))
        assertNotNull(ProjectNameValidator.validate("fn"))
        assertNotNull(ProjectNameValidator.validate("std"))
    }
}