package com.lukeneedham.apphub.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lukeneedham.apphub.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A small thumbnail of a PNG of a note; a tap on it calls [onClick] (the card opens the viewer). [load] reads the bytes (null when the file is not there: an empty frame stays); the bitmap is decoded
 * down to about twice the thumbnail, never full size.
 */
@Composable
internal fun FeedbackNoteImage(load: suspend () -> ByteArray?, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val bitmap by produceState<ImageBitmap?>(initialValue = null, load) {
        value = withContext(Dispatchers.Default) { load()?.let(::decodeThumbnail) }
    }
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.size(72.dp).clip(shape).background(colors.card).border(1.dp, colors.border, shape).clickable(onClick = onClick)) {
        bitmap?.let { Image(it, contentDescription = description, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp)) }
    }
}

private fun decodeThumbnail(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= THUMBNAIL_PX && bounds.outHeight / (sample * 2) >= THUMBNAIL_PX) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}

private const val THUMBNAIL_PX = 216

/** The file is missing, so only the frame shows. */
@Preview
@Composable
private fun Preview() {
    AppTheme { FeedbackNoteImage(load = { null }, description = "Component 1", onClick = {}) }
}
