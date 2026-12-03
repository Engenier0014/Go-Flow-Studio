package com.goflowstudio.core.designsystem.art

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.goflowstudio.core.designsystem.R

/**
 * Built-in artwork, generated from code by `tools/artwork/generate_art.py` (original, no stock
 * images). One image per built-in video style, plus a general sky image.
 */
enum class GoFlowArt(@param:DrawableRes val res: Int, val description: String) {
    Sky(R.drawable.art_sky, "A bright sky with soft clouds and flowing ribbons of light"),
    Melody(R.drawable.art_melody, "A smiling crescent moon among music notes, stars and clouds"),
    Calm(R.drawable.art_calm, "A mosque silhouette at dawn under a crescent moon and a star"),
    Cinematic(R.drawable.art_cinematic, "Sun rays breaking over layered mountains"),
}

/**
 * Decoded artwork, shared by every screen so that each image is decoded once per size. Full size
 * is 800 x 1000 px (about 3 MB in memory); thumbnails are decoded at half size.
 */
internal object ArtBitmaps {
    private val cache = HashMap<Pair<Int, Int>, ImageBitmap>()

    fun get(resources: Resources, @DrawableRes res: Int, sampleSize: Int): ImageBitmap = synchronized(cache) {
        cache.getOrPut(res to sampleSize) {
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(resources, res, options).asImageBitmap()
        }
    }
}

/** Shows [art] cropped to fill [modifier]'s bounds. Use [thumbnail] for small cards. */
@Composable
fun ArtImage(
    art: GoFlowArt,
    modifier: Modifier = Modifier,
    thumbnail: Boolean = false,
    decorative: Boolean = true,
) {
    val resources = LocalContext.current.resources
    val bitmap = remember(art, thumbnail) { ArtBitmaps.get(resources, art.res, if (thumbnail) 2 else 1) }
    Image(
        bitmap = bitmap,
        contentDescription = if (decorative) null else art.description,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

/**
 * Decodes the full-size artwork ahead of time. Call it off the main thread at start-up so the
 * first frames of Home do not wait for image decoding.
 */
fun preloadArt(resources: Resources) {
    GoFlowArt.entries.forEach { ArtBitmaps.get(resources, it.res, 1) }
}
