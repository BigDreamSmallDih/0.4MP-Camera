package com.bigdream.mp04camera.ui

import android.util.Size
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bigdream.mp04camera.media.MediaItem
import com.bigdream.mp04camera.media.MediaLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GalleryScreen(refreshKey: Int, onOpen: (MediaItem) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<MediaItem>?>(null) }

    LaunchedEffect(refreshKey) {
        items = withContext(Dispatchers.IO) { MediaLibrary.load(context) }
    }

    AeroScreen {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            StatusBar()
            SectionHeader("Gallery")
            Box(Modifier.weight(1f).fillMaxSize()) {
                val list = items
                when {
                    list == null -> Unit
                    list.isEmpty() -> BasicText(
                        "No images or videos yet",
                        style = Aero.Body,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize().padding(2.dp),
                    ) {
                        items(list, key = { it.uri.toString() }) { item ->
                            Thumbnail(item) { onOpen(item) }
                        }
                    }
                }
            }
            SoftKeyBar(
                left = "", center = items?.let { "${it.size} items" } ?: "", right = "Back",
                onLeft = {}, onCenter = {}, onRight = onBack,
            )
        }
    }
}

@Composable
private fun Thumbnail(item: MediaItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, item.uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(item.uri, Size(240, 240), null).asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        Modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .background(Color.Black)
            .clickable(onClick = onClick),
    ) {
        val alpha by animateFloatAsState(if (bitmap != null) 1f else 0f, tween(260), label = "thumb")
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha },
            )
        }
        if (item.isVideo) {
            BasicText(
                "REC",
                style = Aero.Body.copy(color = Color.White),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color(0x99000000))
                    .padding(horizontal = 4.dp),
            )
        }
    }
}
