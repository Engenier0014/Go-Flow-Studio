package com.goflowstudio.core.data.project

import android.content.ContentResolver
import android.net.Uri
import java.io.InputStream

/** A picture chosen in the system photo picker, read through its content URI. */
class ContentReferenceSource(private val resolver: ContentResolver, val uri: Uri) : ReferenceSource {
    override val mimeType: String? by lazy { runCatching { resolver.getType(uri) }.getOrNull() }

    override fun open(): InputStream? = resolver.openInputStream(uri)
}
