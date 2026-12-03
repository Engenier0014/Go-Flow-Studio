package com.goflowstudio.core.model

import java.util.Locale

/** Bytes used by the app's private storage, measured on the device. */
data class StorageUsage(
    val dataBytes: Long,
    val cacheBytes: Long,
) {
    val totalBytes: Long get() = dataBytes + cacheBytes
}

/** Formats a byte count with binary units, for example `1.5 MB`. */
fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    val rounded = String.format(Locale.ROOT, if (value >= 100) "%.0f" else "%.1f", value)
    return "$rounded ${units[unit]}"
}
