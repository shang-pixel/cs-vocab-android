package com.csvocab.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.geometry.Offset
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
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
import com.csvocab.app.ui.theme.ambientPaletteForMap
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
 * 电影级真实赛事名场面画布（加载 B 站 / YouTube 实拍比赛封面 + 地图氛围光晕）：
 * 去除粗糙角括号与杂乱边框，采用 Apple TV+ 风格的沉浸渐暗遮罩与液态玻璃播放钮。
 */
@Composable
fun SceneRealThumbnail(
    scene: HighlightScene,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showPlayBadge: Boolean = false,
) {
    val isPreview = LocalInspectionMode.current
    val palette = remember(scene.map) { ambientPaletteForMap(scene.map) }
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
                colors = listOf(Color(0xFF141B2B), Color(0xFF090D16)),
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
        } else {
            // 预览态或弱网加载中的柔和电影氛围光场（绝非生硬黑块）
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.primaryGlow.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.25f),
                        radius = size.maxDimension * 0.72f,
                    ),
                    radius = size.maxDimension * 0.72f,
                    center = Offset(size.width * 0.22f, size.height * 0.25f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.secondaryGlow.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.78f),
                        radius = size.maxDimension * 0.65f,
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.82f, size.height * 0.78f),
                )
            }
        }

        // 丝滑电影级暗角渐变遮罩，保证底部元数据永远清晰通透
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.32f),
                        0.36f to Color.Transparent,
                        0.66f to Color.Black.copy(alpha = 0.42f),
                        1.0f to Color(0xE806080E),
                    )
                )
        )

        // 左上角：极简液态玻璃胶囊（CS2 / CS:GO · 武器）
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = scene.eraTag,
                color = if (scene.eraTag == "CS2") Color(0xFF171005) else Hud.TextPrimary,
                fontFamily = Hud.Mono,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (scene.eraTag == "CS2") Hud.AmberBright else Hud.CtBlue.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Text(
                text = "${scene.map.uppercase()} · ${scene.weapon}",
                color = Hud.TextPrimary.copy(alpha = 0.92f),
                fontFamily = Hud.Mono,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }

        if (showPlayBadge) {
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Elevated,
                cornerRadius = 999.dp,
                elevation = 14.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (compact) 46.dp else 56.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "官方原声视频",
                    tint = Hud.TextPrimary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(if (compact) 24.dp else 30.dp),
                )
            }
        }

        // 左下角：赛事名 + 选手 + 解说员
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${scene.player}  ·  ${scene.event}",
                    color = Hud.TextPrimary,
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                )
                val sub = buildString {
                    if (scene.casterName.isNotBlank()) {
                        append("🎙 ${scene.casterName}")
                        if (scene.startSec > 0) append("  ·  空降 ${formatSec(scene.startSec)}")
                    } else if (scene.calloutZone.isNotBlank()) {
                        append(scene.calloutZone)
                    }
                }
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        color = Hud.AmberBright.copy(alpha = 0.90f),
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${scene.year}",
                color = Hud.TextPrimary.copy(alpha = 0.28f),
                fontFamily = Hud.Mono,
                fontSize = if (compact) 16.sp else 20.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

private fun formatSec(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)
