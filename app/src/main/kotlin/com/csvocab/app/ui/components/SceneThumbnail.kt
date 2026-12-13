package com.csvocab.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.HudCornerBrackets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private object ThumbnailMemoryCache {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024) { // ~16 MB
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun get(url: String): Bitmap? = cache.get(url)
    fun put(url: String, bmp: Bitmap) { cache.put(url, bmp) }
}

private suspend fun fetchThumbnailBitmap(scene: HighlightScene): Bitmap? = withContext(Dispatchers.IO) {
    val candidates = buildList {
        if (scene.thumbnailUrl.isNotBlank()) add(scene.thumbnailUrl to "https://www.bilibili.com/")
        if (scene.youtubeId.isNotBlank()) add("https://i.ytimg.com/vi/${scene.youtubeId}/hqdefault.jpg" to "https://www.youtube.com/")
    }
    for ((urlStr, referer) in candidates) {
        ThumbnailMemoryCache.get(urlStr)?.let { return@withContext it }
        val bmp = runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36")
                setRequestProperty("Referer", referer)
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
        if (bmp != null) {
            ThumbnailMemoryCache.put(urlStr, bmp)
            return@withContext bmp
        }
    }
    null
}

/**
 * 真实赛事名场面截图画布（加载官方 B 站 / YouTube 比赛实景封面并内存缓存），
 * 用于 3D 闪卡正面截图区与视频预览占位，不再使用 AI 合成雷达图。
 */
@Composable
fun SceneRealThumbnail(
    scene: HighlightScene,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showPlayBadge: Boolean = false,
) {
    val isPreview = LocalInspectionMode.current
    var bitmap by remember(scene.id) {
        mutableStateOf(
            if (isPreview) null else ThumbnailMemoryCache.get(scene.thumbnailUrl)
        )
    }

    if (!isPreview) {
        LaunchedEffect(scene.id, scene.thumbnailUrl) {
            if (bitmap == null) {
                bitmap = fetchThumbnailBitmap(scene)
            }
        }
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(0xFF1D2430), Color(0xFF10141B)),
            )
        )
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = "${scene.event} ${scene.player} ${scene.map}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 上下暗角遮罩，保证比赛实拍封面上的 HUD 文字始终清晰可读
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.55f),
                        0.38f to Color.Transparent,
                        0.68f to Color.Black.copy(alpha = 0.45f),
                        1.0f to Color.Black.copy(alpha = 0.88f),
                    )
                )
        )

        HudCornerBrackets(Modifier.fillMaxSize())

        // 左上角：CS2 / CS:GO 赛事源标签
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = scene.eraTag,
                color = if (scene.eraTag == "CS2") Color(0xFF1A1206) else Hud.TextPrimary,
                fontFamily = Hud.Mono,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (scene.eraTag == "CS2") Hud.Amber else Hud.CtBlue)
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "OFFICIAL CLIP · ${scene.weapon}",
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        if (showPlayBadge) {
            Icon(
                imageVector = Icons.Filled.PlayCircleOutline,
                contentDescription = "官方原声视频",
                tint = Hud.Amber.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (compact) 42.dp else 52.dp),
            )
        }

        // 左下角：真实赛事名称与地图报点
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val zoneText = if (scene.calloutZone.isNotBlank()) {
                "${scene.map.uppercase()} // ${scene.calloutZone}"
            } else {
                scene.map.uppercase()
            }
            Text(
                text = zoneText,
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${scene.player} · ${scene.event}",
                color = Hud.TextPrimary,
                fontSize = if (compact) 12.sp else 13.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Text(
            text = "${scene.year}",
            color = Hud.TextPrimary.copy(alpha = 0.35f),
            fontFamily = Hud.Mono,
            fontSize = if (compact) 16.sp else 20.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
