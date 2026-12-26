package com.lukeneedham.apphub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.video.VideoFrameDecoder
import coil3.video.videoFramePercent
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.ui.theme.AppTheme

/**
 * A still of the clip at [url], taken from the middle of it (a little before: the start is usually the bare screen and the end the result), on black
 * with a small play mark. Black alone while the frame loads, or when it cannot. The size is the caller's.
 */
@Composable
internal fun DemoThumbnail(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (!LocalInspectionMode.current) {
            val request = remember(url) {
                ImageRequest.Builder(context).data(url).decoderFactory(VideoFrameDecoder.Factory()).videoFramePercent(framePercent).build()
            }
            AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
    }
}

private const val framePercent = 0.4

@Preview
@Composable
private fun Preview() {
    AppTheme { DemoThumbnail("https://example.com/a.mp4", Modifier.size(width = 54.dp, height = 96.dp)) }
}
