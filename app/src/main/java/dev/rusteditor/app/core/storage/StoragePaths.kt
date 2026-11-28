package dev.rusteditor.app.core.storage

import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File

object StoragePaths {
    const val WORKSPACE_DIR_NAME = "RustEditor"
    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

    fun defaultWorkspace(): File =
        File(Environment.getExternalStorageDirectory(), WORKSPACE_DIR_NAME)

    /** Memastikan folder workspace ada agar picker bisa langsung membukanya. */
    fun ensureWorkspaceExists(): Boolean {
        val dir = defaultWorkspace()
        return dir.isDirectory || dir.mkdirs()
    }

    /** URI awal untuk OpenDocumentTree: langsung ke /storage/emulated/0/RustEditor/. */
    fun workspaceInitialUri(): Uri =
        DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, "primary:$WORKSPACE_DIR_NAME")

    /** Mengubah URI hasil OpenDocumentTree menjadi path; null jika tidak didukung. */
    fun treeUriToPath(uri: Uri): String? {
        val documentId = try {
            DocumentsContract.getTreeDocumentId(uri)
        } catch (e: IllegalArgumentException) {
            return null
        }
        return documentIdToPath(documentId, Environment.getExternalStorageDirectory().absolutePath)
    }

    /** Murni (tanpa Android) agar bisa di-unit-test. */
    fun documentIdToPath(documentId: String, primaryRoot: String): String? {
        val separator = documentId.indexOf(':')
        if (separator <= 0) return null
        val volume = documentId.substring(0, separator)
        val relative = documentId.substring(separator + 1).trim('/')
        val base = when (volume) {
            "primary" -> primaryRoot
            "home" -> return null
            else -> "/storage/$volume"
        }
        return if (relative.isEmpty()) base else "$base/$relative"
    }
}