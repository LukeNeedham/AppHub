package com.lukeneedham.apphub.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Text
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One image of a note in the viewer: [load] reads its bytes (null when the file is not there) and [description] is its content description. */
internal data class FeedbackViewerImage(
    val load: suspend () -> ByteArray?,
    val description: String,
)

/**
 * A fullscreen viewer of the images of one note: swipe sideways between them, back (or the close button) leaves. It opens at [startIndex].
 */
@Composable
internal fun FeedbackNoteImageViewer(images: List<FeedbackViewerImage>, startIndex: Int, onDismiss: () -> Unit) {
    val pagerState = rememberPagerState(initialPage = startIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) { images.size }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val image = images[page]
                val bitmap by produceState<ImageBitmap?>(initialValue = null, image) {
                    value = withContext(Dispatchers.Default) { image.load()?.let(ViewerDecoder::decode) }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    bitmap?.let { Image(it, contentDescription = image.description, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
                }
            }
            Box(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                CircleIconButton(R.drawable.ic_arrow_back, "Close", onClick = onDismiss)
            }
            if (images.size > 1) {
                Text(
                    "${pagerState.currentPage + 1} / ${images.size}",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.25.sp),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
                )
            }
        }
    }
}

/** Decodes an image down to at most about [maxPx] on its long side, so a big screenshot never fills the memory. */
private object ViewerDecoder {
    private const val maxPx = 2048

    fun decode(bytes: ByteArray): ImageBitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxPx) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }
}

/** Two images whose files are missing, so the pager shows empty pages. */
@Preview
@Composable
private fun Preview() {
    AppTheme {
        FeedbackNoteImageViewer(
            images = listOf(FeedbackViewerImage({ null }, "Component 1"), FeedbackViewerImage({ null }, "Component 1 on screen")),
            startIndex = 0,
            onDismiss = {},
        )
    }
}
