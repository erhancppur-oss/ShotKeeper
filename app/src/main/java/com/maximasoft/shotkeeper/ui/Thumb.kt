package com.maximasoft.shotkeeper.ui

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Memory cache for MediaStore thumbnails (1/8 of the app heap). */
private object ThumbCache : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
}

/** Loads with ContentResolver.loadThumbnail: no image library, no network code. */
@Composable
fun Thumb(
    uri: String,
    modifier: Modifier = Modifier,
    sizePx: Int = 384,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val key = "$uri@$sizePx"
    val bitmap by produceState(initialValue = ThumbCache.get(key), key) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.loadThumbnail(Uri.parse(uri), Size(sizePx, sizePx), null)
                }.getOrNull()
            }?.also { ThumbCache.put(key, it) }
        }
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        val image = remember(bitmap) { bitmap?.asImageBitmap() }
        if (image != null) {
            Image(image, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = contentScale)
        }
    }
}
