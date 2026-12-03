package com.goflowstudio.core.designsystem.art

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.component.MediaPlaceholderBrush
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A picture from this phone, a picked photo ([Uri]) or a file in the app's storage ([File]),
 * decoded off the main thread at no more than [maxSizePx] on its longer side and cropped to fill.
 * Shows a placeholder while it loads and an image icon if it cannot be read.
 */
@Composable
fun LocalImage(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxSizePx: Int = 480,
) {
    val context = LocalContext.current
    val key = LocalImageCache.Key(model, maxSizePx)
    val bitmap by produceState<Result<ImageBitmap>?>(LocalImageCache.get(key)?.let { Result.success(it) }, key) {
        if (value == null) value = withContext(Dispatchers.IO) { LocalImageCache.load(context, key) }
    }
    val described = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Box(modifier.background(MediaPlaceholderBrush).then(described), contentAlignment = Alignment.Center) {
        val image = bitmap?.getOrNull()
        when {
            image != null -> Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            bitmap?.isFailure == true -> Icon(GoFlowIcons.Image, contentDescription = null, modifier = Modifier.size(22.dp), tint = GoFlowTheme.colors.textTertiary)
        }
    }
}

internal object LocalImageCache {
    data class Key(val model: Any, val maxSizePx: Int)

    // About 24 MB of decoded thumbnails.
    private val cache = object : LruCache<Key, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: Key, value: ImageBitmap): Int = value.width * value.height * 4
    }

    fun get(key: Key): ImageBitmap? = cache.get(key)

    fun load(context: Context, key: Key): Result<ImageBitmap> = runCatching {
        val source = when (val model = key.model) {
            is Uri -> ImageDecoder.createSource(context.contentResolver, model)
            is File -> ImageDecoder.createSource(model)
            is String -> ImageDecoder.createSource(File(model))
            else -> throw IllegalArgumentException("Unsupported image source ${model::class.java.simpleName}")
        }
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > key.maxSizePx) {
                val scale = key.maxSizePx.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }.asImageBitmap().also { cache.put(key, it) }
    }
}
