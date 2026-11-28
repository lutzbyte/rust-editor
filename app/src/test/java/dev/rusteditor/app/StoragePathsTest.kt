package dev.rusteditor.app

import dev.rusteditor.app.core.storage.StoragePaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StoragePathsTest {
    private val root = "/storage/emulated/0"

    @Test
    fun mapsPrimaryVolume() {
        assertEquals(
            "/storage/emulated/0/RustEditor/app",
            StoragePaths.documentIdToPath("primary:RustEditor/app", root)
        )
        assertEquals(root, StoragePaths.documentIdToPath("primary:", root))
    }

    @Test
    fun mapsSdCardVolume() {
        assertEquals(
            "/storage/1234-ABCD/Projects",
            StoragePaths.documentIdToPath("1234-ABCD:Projects", root)
        )
    }

    @Test
    fun rejectsUnsupportedIds() {
        assertNull(StoragePaths.documentIdToPath("home:Documents", root))
        assertNull(StoragePaths.documentIdToPath("garbage", root))
    }
}