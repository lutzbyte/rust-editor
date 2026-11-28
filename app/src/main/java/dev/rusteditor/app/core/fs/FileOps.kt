package dev.rusteditor.app.core.fs

import java.io.File
import java.io.IOException
import java.nio.file.Files

object FileOps {
    const val MAX_FILE_BYTES = 512 * 1024L

    data class LoadedFile(val text: String, val crlf: Boolean, val lastModified: Long)

    fun validateName(name: String): String? = when {
        name.isBlank() -> "Name is required"
        name == "." || name == ".." -> "Invalid name"
        name.contains('/') || name.contains('\u0000') -> "Name cannot contain '/'"
        name.toByteArray().size > 255 -> "Name is too long"
        else -> null
    }

    fun load(file: File): Result<LoadedFile> = runCatching {
        if (!file.isFile) throw IOException("File not found: ${file.name}")
        if (file.length() > MAX_FILE_BYTES) {
            throw IOException("${file.name} is larger than ${MAX_FILE_BYTES / 1024} KB and cannot be opened yet")
        }
        val bytes = file.readBytes()
        for (i in 0 until minOf(bytes.size, 8000)) {
            if (bytes[i] == 0.toByte()) throw IOException("${file.name} looks like a binary file")
        }
        val raw = String(bytes, Charsets.UTF_8)
        val crlf = raw.contains("\r\n")
        LoadedFile(if (crlf) raw.replace("\r\n", "\n") else raw, crlf, file.lastModified())
    }

    /** Menulis secara atomik (file sementara lalu rename). Mengembalikan lastModified baru. */
    fun save(file: File, text: String, crlf: Boolean): Result<Long> = runCatching {
        val out = if (crlf) text.replace("\n", "\r\n") else text
        val parent = file.parentFile ?: throw IOException("Invalid path")
        val tmp = File(parent, ".${file.name}.rusteditor.tmp")
        try {
            tmp.writeText(out)
            if (!tmp.renameTo(file)) file.writeText(out)
        } finally {
            if (tmp.exists()) tmp.delete()
        }
        file.lastModified()
    }

    fun createFile(parent: File, name: String): Result<File> = runCatching {
        validateName(name)?.let { throw IOException(it) }
        if (!parent.isDirectory) throw IOException("Target folder does not exist")
        val target = File(parent, name)
        if (target.exists()) throw IOException("\"$name\" already exists")
        if (!target.createNewFile()) throw IOException("Cannot create \"$name\"")
        target
    }

    fun createFolder(parent: File, name: String): Result<File> = runCatching {
        validateName(name)?.let { throw IOException(it) }
        if (!parent.isDirectory) throw IOException("Target folder does not exist")
        val target = File(parent, name)
        if (target.exists()) throw IOException("\"$name\" already exists")
        if (!target.mkdir()) throw IOException("Cannot create folder \"$name\"")
        target
    }

    fun rename(file: File, newName: String): Result<File> = runCatching {
        validateName(newName)?.let { throw IOException(it) }
        val parent = file.parentFile ?: throw IOException("Invalid path")
        val target = File(parent, newName)
        if (target.path == file.path) return@runCatching file
        if (target.exists()) throw IOException("\"$newName\" already exists")
        if (!file.renameTo(target)) throw IOException("Cannot rename \"${file.name}\"")
        target
    }

    fun delete(file: File): Result<Unit> = runCatching {
        if (!file.exists() && !Files.isSymbolicLink(file.toPath())) throw IOException("Already deleted")
        if (!deleteTree(file)) throw IOException("Cannot delete \"${file.name}\"")
    }

    /** Symlink hanya dilepas, tidak pernah diikuti. */
    private fun deleteTree(f: File): Boolean {
        if (!Files.isSymbolicLink(f.toPath()) && f.isDirectory) {
            f.listFiles()?.forEach { if (!deleteTree(it)) return false }
        }
        return f.delete()
    }
}