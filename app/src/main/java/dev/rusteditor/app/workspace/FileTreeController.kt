package dev.rusteditor.app.workspace

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class TreeNode(val file: File, val depth: Int, val isDirectory: Boolean, val expanded: Boolean)

class FileTreeController(val root: File) {
    var nodes by mutableStateOf<List<TreeNode>>(emptyList())
        private set
    var selectedPath by mutableStateOf<String?>(null)

    private val expanded = HashSet<String>()

    fun expand(dir: File) {
        expanded.add(dir.path)
    }

    fun toggle(dir: File) {
        if (!expanded.add(dir.path)) expanded.remove(dir.path)
    }

    fun renameExpanded(old: String, new: String) {
        val moved = expanded.filter { it == old || it.startsWith(old + File.separator) }
        expanded.removeAll(moved.toSet())
        moved.forEach { expanded.add(new + it.removePrefix(old)) }
    }

    suspend fun refresh() {
        val open = expanded.toSet()
        nodes = withContext(Dispatchers.IO) {
            listOf(TreeNode(root, 0, true, true)) + build(root, 1, open)
        }
    }

    private fun build(dir: File, depth: Int, open: Set<String>): List<TreeNode> {
        val children = dir.listFiles()
            ?.filter { it.name != ".git" }
            ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
            ?: return emptyList()
        val out = ArrayList<TreeNode>()
        for (f in children) {
            val isDir = f.isDirectory
            val isOpen = isDir && f.path in open
            out.add(TreeNode(f, depth, isDir, isOpen))
            if (isOpen) out.addAll(build(f, depth + 1, open))
        }
        return out
    }
}