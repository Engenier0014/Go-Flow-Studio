package com.goflowstudio.core.data.project

import java.io.File
import java.io.InputStream
import java.io.IOException

/** Something a reference image can be read from: a picked photo, or a test fixture. */
interface ReferenceSource {
    /** MIME type reported by the provider, if any. */
    val mimeType: String?

    /** Opens the content, or returns `null` when it can no longer be read. */
    fun open(): InputStream?
}

/**
 * The folder tree of a project's files: `<root>/<project id>/references/`. Every path is checked
 * to stay inside [root], so a malformed ID can never reach other files.
 */
class ProjectFiles(private val root: File) {

    fun projectDir(projectId: String): File = inside(File(root, safeName(projectId)))

    fun referenceFile(projectId: String, fileName: String): File =
        inside(File(File(projectDir(projectId), "references"), safeName(fileName)))

    /**
     * Copies [source] into the project as [fileName], stopping at [maxBytes].
     * Returns the number of bytes written. Partial files are removed on failure.
     */
    fun copyReference(projectId: String, fileName: String, source: ReferenceSource, maxBytes: Long): Long {
        val target = referenceFile(projectId, fileName)
        target.parentFile?.mkdirs()
        val input = source.open() ?: throw IOException("The image can no longer be read.")
        var written = 0L
        try {
            input.use { stream ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        written += read
                        if (written > maxBytes) throw TooLargeException()
                        out.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        if (written == 0L) {
            target.delete()
            throw IOException("The image is empty.")
        }
        return written
    }

    fun copyProject(fromId: String, toId: String) {
        val from = projectDir(fromId)
        if (from.exists()) from.copyRecursively(projectDir(toId), overwrite = false)
    }

    fun deleteProject(projectId: String) {
        projectDir(projectId).deleteRecursively()
    }

    fun deleteReference(projectId: String, fileName: String) {
        referenceFile(projectId, fileName).delete()
    }

    class TooLargeException : IOException("The image is too large.")

    private fun inside(file: File): File {
        val canonicalRoot = root.canonicalFile
        val canonical = file.canonicalFile
        require(canonical.path.startsWith(canonicalRoot.path + File.separator)) { "Path escapes the projects folder." }
        return canonical
    }

    private fun safeName(name: String): String {
        require(name.isNotBlank() && name.length <= 80 && name.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' } && !name.startsWith(".")) {
            "Unsafe file name."
        }
        return name
    }
}
