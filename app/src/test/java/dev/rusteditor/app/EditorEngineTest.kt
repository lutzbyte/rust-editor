package dev.rusteditor.app

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.rusteditor.app.core.fs.FileOps
import dev.rusteditor.app.editor.AutoIndent
import dev.rusteditor.app.editor.BracketMatcher
import dev.rusteditor.app.editor.Edit
import dev.rusteditor.app.editor.EditHistory
import dev.rusteditor.app.editor.FindEngine
import dev.rusteditor.app.editor.FindOptions
import dev.rusteditor.app.editor.RustHighlighter
import dev.rusteditor.app.editor.TextDiff
import dev.rusteditor.app.editor.TokenType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TextDiffTest {
    @Test
    fun detectsInsertion() {
        val d = TextDiff.compute("hello", "heXllo")
        assertEquals(2, d.start)
        assertEquals("", d.removed)
        assertEquals("X", d.inserted)
    }
}

class EditHistoryTest {
    @Test
    fun mergesTypingThenUndoesAndRedoes() {
        val h = EditHistory()
        h.record(Edit(0, "", "a", TextRange(0), TextRange(1), 1000))
        h.record(Edit(1, "", "b", TextRange(1), TextRange(2), 1100))
        val undone = h.undo("ab")!!
        assertEquals("", undone.first)
        assertEquals(TextRange(0), undone.second)
        assertFalse(h.canUndo)
        val redone = h.redo("")!!
        assertEquals("ab", redone.first)
        assertEquals(TextRange(2), redone.second)
    }

    @Test
    fun separateEditsAfterTimeoutAreNotMerged() {
        val h = EditHistory()
        h.record(Edit(0, "", "a", TextRange(0), TextRange(1), 1000))
        h.record(Edit(1, "", "b", TextRange(1), TextRange(2), 5000))
        assertEquals("a", h.undo("ab")!!.first)
        assertTrue(h.canUndo)
    }
}

class AutoIndentTest {
    @Test
    fun indentsAfterOpeningBrace() {
        val old = "fn main() {"
        val new = TextFieldValue("fn main() {\n", TextRange(old.length + 1))
        val r = AutoIndent.apply(new, TextDiff.compute(old, new.text), 4)!!
        assertEquals("fn main() {\n    ", r.text)
        assertEquals(r.text.length, r.selection.start)
    }

    @Test
    fun splitsEmptyBlock() {
        val new = TextFieldValue("{\n}", TextRange(2))
        val r = AutoIndent.apply(new, TextDiff.compute("{}", new.text), 4)!!
        assertEquals("{\n    \n}", r.text)
        assertEquals(6, r.selection.start)
    }

    @Test
    fun dedentsClosingBrace() {
        val new = TextFieldValue("{\n    }", TextRange(6))
        val r = AutoIndent.apply(new, TextDiff.compute("{\n    ", new.text), 4)!!
        assertEquals("{\n}", r.text)
        assertEquals(3, r.selection.start)
    }
}

class RustHighlighterTest {
    private fun pairs(src: String) =
        RustHighlighter.tokenize(src).map { src.substring(it.start, it.end) to it.type }

    @Test
    fun classifiesBasicTokens() {
        val p = pairs("fn main() { println!(\"hi\"); // note\n let x: u8 = 0xFF; }")
        assertTrue(("fn" to TokenType.KEYWORD) in p)
        assertTrue(("main" to TokenType.FUNCTION) in p)
        assertTrue(("println!" to TokenType.MACRO) in p)
        assertTrue(("\"hi\"" to TokenType.STRING) in p)
        assertTrue(("// note" to TokenType.COMMENT) in p)
        assertTrue(("u8" to TokenType.PRIMITIVE) in p)
        assertTrue(("0xFF" to TokenType.NUMBER) in p)
    }

    @Test
    fun separatesLifetimesFromChars() {
        val p = pairs("fn f<'a>(x: &'a str) -> char { 'z' }")
        assertTrue(("'a" to TokenType.LIFETIME) in p)
        assertTrue(("'z'" to TokenType.CHAR) in p)
    }

    @Test
    fun handlesRawStringsAndNestedComments() {
        val raw = "r#\"say \"hi\" ok\"#"
        assertTrue((raw to TokenType.STRING) in pairs("let s = $raw;"))
        val comment = "/* a /* b */ c */"
        assertTrue((comment to TokenType.COMMENT) in pairs("$comment let"))
    }
}

class BracketMatcherTest {
    @Test
    fun matchesPairsAroundCursor() {
        val text = "fn a() { (1) }"
        val tokens = RustHighlighter.tokenize(text)
        assertEquals(7 to 13, BracketMatcher.find(text, tokens, 8))
        assertEquals(4 to 5, BracketMatcher.find(text, tokens, 5))
    }

    @Test
    fun ignoresBracketsInsideStrings() {
        val text = "f(\"(\", x)"
        val tokens = RustHighlighter.tokenize(text)
        assertEquals(1 to 8, BracketMatcher.find(text, tokens, 2))
    }
}

class FindEngineTest {
    @Test
    fun honorsOptions() {
        assertEquals(2, FindEngine.findAll("Foo foo", FindOptions("foo")).size)
        assertEquals(1, FindEngine.findAll("Foo foo", FindOptions("foo", matchCase = true)).size)
        assertEquals(1, FindEngine.findAll("foobar foo", FindOptions("foo", wholeWord = true)).size)
    }

    @Test
    fun rejectsInvalidRegex() {
        assertNull(FindEngine.compile(FindOptions("(", regex = true)))
        assertNotNull(FindEngine.compile(FindOptions("a+", regex = true)))
    }
}

class FileOpsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun roundTripPreservesCrlf() {
        val f = File(tmp.root, "a.rs")
        f.writeText("a\r\nb\r\n")
        val loaded = FileOps.load(f).getOrThrow()
        assertEquals("a\nb\n", loaded.text)
        assertTrue(loaded.crlf)
        FileOps.save(f, "x\ny\n", loaded.crlf).getOrThrow()
        assertEquals("x\r\ny\r\n", f.readText())
    }

    @Test
    fun rejectsBinaryFiles() {
        val f = File(tmp.root, "bin.dat")
        f.writeBytes(byteArrayOf(1, 2, 0, 3))
        assertTrue(FileOps.load(f).isFailure)
    }

    @Test
    fun createRenameDelete() {
        val file = FileOps.createFile(tmp.root, "lib.rs").getOrThrow()
        assertTrue(FileOps.createFile(tmp.root, "lib.rs").isFailure)
        assertTrue(FileOps.createFile(tmp.root, "a/b").isFailure)
        val renamed = FileOps.rename(file, "mod.rs").getOrThrow()
        assertTrue(renamed.exists())
        val dir = FileOps.createFolder(tmp.root, "sub").getOrThrow()
        File(dir, "x.txt").writeText("x")
        FileOps.delete(dir).getOrThrow()
        assertFalse(dir.exists())
    }
}