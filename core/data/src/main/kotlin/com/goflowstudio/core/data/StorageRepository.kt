package com.goflowstudio.core.data

import android.content.Context
import com.goflowstudio.core.model.StorageUsage
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Measures and cleans the app's private storage. Only Go-Flow's own directories are touched. */
class StorageRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun usage(): StorageUsage = withContext(ioDispatcher) {
        val cache = sizeOf(context.cacheDir) + sizeOf(context.codeCacheDir)
        val all = sizeOf(context.dataDir)
        StorageUsage(dataBytes = (all - cache).coerceAtLeast(0), cacheBytes = cache)
    }

    /** Deletes everything in the cache directory and returns the number of bytes freed. */
    suspend fun clearCache(): Long = withContext(ioDispatcher) {
        val dir = context.cacheDir
        val before = sizeOf(dir)
        dir.listFiles()?.forEach { it.deleteRecursively() }
        (before - sizeOf(dir)).coerceAtLeast(0)
    }
}

/** Total size of regular files under [root]. Symbolic links are not followed. */
internal fun sizeOf(root: File?): Long {
    if (root == null || !root.exists()) return 0
    var total = 0L
    val stack = ArrayDeque<File>()
    stack.addLast(root)
    while (stack.isNotEmpty()) {
        val file = stack.removeLast()
        if (Files.isSymbolicLink(file.toPath())) continue
        if (file.isDirectory) {
            file.listFiles()?.forEach { stack.addLast(it) }
        } else if (file.isFile) {
            total += file.length()
        }
    }
    return total
}
