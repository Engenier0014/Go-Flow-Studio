package com.goflowstudio.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StorageRepositoryTest {

    @get:Rule
    val elsewhere = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun usageSeparatesCacheFromData() = runTest {
        val repository = StorageRepository(context, StandardTestDispatcher(testScheduler))
        val before = repository.usage()

        File(context.filesDir, "project.bin").writeBytes(ByteArray(1_000))
        File(context.cacheDir, "thumbnails").mkdirs()
        File(context.cacheDir, "thumbnails/frame.bin").writeBytes(ByteArray(300))

        val after = repository.usage()
        assertEquals(300, after.cacheBytes - before.cacheBytes)
        assertEquals(1_000, after.dataBytes - before.dataBytes)
    }

    @Test
    fun clearCacheDeletesOnlyTheCache() = runTest {
        val repository = StorageRepository(context, StandardTestDispatcher(testScheduler))
        val kept = File(context.filesDir, "keep.bin").apply { writeBytes(ByteArray(500)) }
        File(context.cacheDir, "a.bin").writeBytes(ByteArray(200))
        File(context.cacheDir, "nested").mkdirs()
        File(context.cacheDir, "nested/b.bin").writeBytes(ByteArray(100))

        val freed = repository.clearCache()

        assertEquals(300, freed)
        assertTrue(context.cacheDir.exists())
        assertTrue(context.cacheDir.listFiles().isNullOrEmpty())
        assertTrue(kept.exists())
    }

    @Test
    fun sizeDoesNotFollowSymbolicLinks() {
        val outside = elsewhere.newFolder("outside")
        File(outside, "big.bin").writeBytes(ByteArray(50_000))
        val root = elsewhere.newFolder("root")
        File(root, "own.bin").writeBytes(ByteArray(10))
        Files.createSymbolicLink(File(root, "link").toPath(), outside.toPath())

        assertEquals(10, sizeOf(root))
    }

    @Test
    fun sizeOfMissingDirectoryIsZero() {
        val missing = File(elsewhere.root, "missing")
        assertFalse(missing.exists())
        assertEquals(0, sizeOf(missing))
        assertEquals(0, sizeOf(null))
    }
}
