package com.csvocab.app.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.VideoSourceMode
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
import kotlinx.coroutines.delay

private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

/**
 * 官方原声嵌入式播放器（支持 B 站国内直连外链 + YouTube 官方频道 IFrame）：
 * - 自动携带精确空降时间戳（B 站 `&t=` / YouTube `&start=`），点开即听该名场面逐字解说高光
 * - B 站采用桌面 Chrome UA，跳过移动端诱导下载页并拦截 bilibili:// 跳出
 * - 内置加载异常与超时诊断浮层，支持一键重试、切换备用源或原页打开
 * - 切出前台或切换 Tab 时自动暂停释放，避免后台串音
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficialEmbedVideoPlayer(
    scene: HighlightScene,
    sourceMode: VideoSourceMode,
    muted: Boolean = false,
    autoplay: Boolean = false,
    replayToken: Int = 0,
    onSwitchSource: ((VideoSourceMode) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    if (isPreview) {
        SceneRealThumbnail(
            scene = scene,
            showPlayBadge = true,
            modifier = modifier,
        )
        return
    }

    val context = LocalContext.current
    var manualReloadNonce by remember(scene.id, sourceMode) { mutableIntStateOf(0) }
    val embedKey = "${scene.id}::${sourceMode.name}::$muted::$autoplay::$replayToken::$manualReloadNonce"
    var isLoading by remember(embedKey) { mutableStateOf(true) }
    var loadError by remember(embedKey) { mutableStateOf<String?>(null) }
    var showSlowHint by remember(embedKey) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // 加载超过 9 秒仍未完成时显示柔和切源提示（防止国内直连 YouTube 或 B 站限流时黑屏干等）
    LaunchedEffect(embedKey, isLoading) {
        showSlowHint = false
        if (isLoading && loadError == null) {
            delay(9000)
            if (isLoading && loadError == null) {
                showSlowHint = true
            }
        }
    }

    val (baseUrl, html) = remember(embedKey) {
        when (sourceMode) {
            VideoSourceMode.BILIBILI -> {
                val startParam = if (scene.effectiveBilibiliStartSec > 0) "&t=${scene.effectiveBilibiliStartSec}" else ""
                val src = "https://player.bilibili.com/player.html" +
                    "?isOutside=true&bvid=${scene.bilibiliBvid}&p=1&danmaku=0&high_quality=1" +
                    "$startParam&autoplay=${if (autoplay) 1 else 0}&muted=${if (muted) 1 else 0}"
                "https://www.bilibili.com/" to buildEmbedIframeHtml(src)
            }
            VideoSourceMode.YOUTUBE -> {
                val startParam = if (scene.startSec > 0) "&start=${scene.startSec}" else ""
                val src = "https://www.youtube.com/embed/${scene.youtubeId}" +
                    "?playsinline=1&rel=0&modestbranding=1&fs=1" +
                    "$startParam&autoplay=${if (autoplay) 1 else 0}&mute=${if (muted) 1 else 0}"
                "https://www.youtube.com/" to buildEmbedIframeHtml(src)
            }
            VideoSourceMode.LOCAL -> "" to ""
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    webViewRef?.evaluateJavascript(
                        "document.querySelectorAll('video').forEach(function(v){v.pause();});",
                        null,
                    )
                    webViewRef?.onPause()
                }
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                onPause()
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    Box(modifier = modifier.background(Color(0xFF05070B))) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = DESKTOP_CHROME_UA
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            showSlowHint = false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                loadError = error?.description?.toString().orEmpty()
                                    .ifBlank { "视频外链加载失败" }
                            }
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val u = request?.url?.toString().orEmpty()
                            if (!u.startsWith("http://") && !u.startsWith("https://")) {
                                return true
                            }
                            val allowInline = u.contains("player.bilibili.com") ||
                                u.contains("youtube.com/embed") ||
                                u.contains("youtube-nocookie.com/embed") ||
                                u.contains("bilivideo.") ||
                                u.contains("googlevideo.")
                            return !allowInline
                        }
                    }
                    tag = embedKey
                    loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
                    webViewRef = this
                }
            },
            update = { wv ->
                if (wv.tag != embedKey && html.isNotEmpty()) {
                    isLoading = true
                    loadError = null
                    showSlowHint = false
                    wv.tag = embedKey
                    wv.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isLoading && loadError == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = Hud.AmberBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp),
                    )
                    if (showSlowHint) {
                        Spacer(Modifier.height(10.dp))
                        val altSource = if (sourceMode == VideoSourceMode.BILIBILI) {
                            VideoSourceMode.YOUTUBE
                        } else {
                            VideoSourceMode.BILIBILI
                        }
                        LiquidGlassSurface(
                            variant = LiquidGlassVariant.Pill,
                            onClick = { onSwitchSource?.invoke(altSource) },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    tint = Hud.AmberBright,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "加载较慢？切至 ${altSource.label}",
                                    color = Hud.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 加载失败时的友好诊断浮层（重试 / 切换源 / 原页打开）
        loadError?.let { err ->
            val altSource = if (sourceMode == VideoSourceMode.BILIBILI) {
                VideoSourceMode.YOUTUBE
            } else {
                VideoSourceMode.BILIBILI
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xD9060912)),
                contentAlignment = Alignment.Center,
            ) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Elevated,
                    cornerRadius = 20.dp,
                    modifier = Modifier.padding(horizontal = 20.dp),
                ) {
                    Column(
                        Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = Hud.AmberBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${sourceMode.label}暂不可用",
                            color = Hud.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = err,
                            color = Hud.TextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassSurface(
                                variant = LiquidGlassVariant.Pill,
                                accentTint = Hud.Amber,
                                onClick = {
                                    loadError = null
                                    isLoading = true
                                    manualReloadNonce++
                                },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Refresh, null, tint = Hud.AmberBright, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("重试", color = Hud.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (onSwitchSource != null) {
                                LiquidGlassSurface(
                                    variant = LiquidGlassVariant.Pill,
                                    accentTint = Hud.CtBlue,
                                    onClick = { onSwitchSource(altSource) },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.SwapHoriz, null, tint = Hud.CtBlue, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("切${altSource.label}", color = Hud.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            LiquidGlassSurface(
                                variant = LiquidGlassVariant.Pill,
                                onClick = {
                                    val url = externalSceneUrl(scene, sourceMode)
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("原页", color = Hud.TextSecondary, fontSize = 11.sp)
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Hud.TextSecondary, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun externalSceneUrl(scene: HighlightScene, sourceMode: VideoSourceMode): String =
    when (sourceMode) {
        VideoSourceMode.YOUTUBE -> {
            val t = if (scene.startSec > 0) "?t=${scene.startSec}" else ""
            "https://youtu.be/${scene.youtubeId}$t"
        }
        else -> {
            val t = if (scene.effectiveBilibiliStartSec > 0) "?t=${scene.effectiveBilibiliStartSec}" else ""
            "https://www.bilibili.com/video/${scene.bilibiliBvid}$t"
        }
    }

private fun buildEmbedIframeHtml(iframeSrc: String): String = """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
<style>
html, body { margin:0; padding:0; width:100%; height:100%; background:#05070B; overflow:hidden; }
iframe { border:0; width:100%; height:100%; display:block; }
</style>
</head>
<body>
<iframe src="$iframeSrc"
        scrolling="no"
        frameborder="0"
        allowfullscreen="true"
        referrerpolicy="strict-origin-when-cross-origin"
        allow="autoplay; encrypted-media; picture-in-picture; fullscreen">
</iframe>
</body>
</html>
""".trimIndent()

/**
 * 极简悬浮液态玻璃视频源胶囊栏：
 * 收拢「B站 / YT / 本地」切换与「原页打开」，无硬框线、高质感玻璃质感。
 */
@Composable
fun VideoSourceGlassPill(
    scene: HighlightScene,
    activeMode: VideoSourceMode,
    hasLocalVideo: Boolean,
    onSelectMode: (VideoSourceMode) -> Unit,
    onPickLocalVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LiquidGlassSurface(
            variant = LiquidGlassVariant.Pill,
            elevation = 6.dp,
        ) {
            Row(
                Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SourceCapsuleTab(
                    label = "B站",
                    selected = activeMode == VideoSourceMode.BILIBILI,
                    accent = Hud.AmberBright,
                    onClick = { onSelectMode(VideoSourceMode.BILIBILI) },
                )
                SourceCapsuleTab(
                    label = "YT",
                    selected = activeMode == VideoSourceMode.YOUTUBE,
                    accent = Hud.CtBlue,
                    onClick = { onSelectMode(VideoSourceMode.YOUTUBE) },
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (activeMode == VideoSourceMode.LOCAL) {
                                Hud.SuccessGreen.copy(alpha = 0.22f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable {
                            if (hasLocalVideo && activeMode != VideoSourceMode.LOCAL) {
                                onSelectMode(VideoSourceMode.LOCAL)
                            } else {
                                onPickLocalVideo()
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.FolderOpen,
                        contentDescription = "本地原片",
                        tint = if (activeMode == VideoSourceMode.LOCAL) Hud.SuccessGreen else Hud.TextSecondary,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (hasLocalVideo) "本地" else "MP4",
                        color = if (activeMode == VideoSourceMode.LOCAL) Hud.SuccessGreen else Hud.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // 原页打开圆形玻璃钮
        LiquidGlassSurface(
            variant = LiquidGlassVariant.Pill,
            elevation = 4.dp,
            onClick = {
                val url = externalSceneUrl(scene, activeMode)
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            },
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "在外部打开原视频",
                tint = Hud.TextSecondary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(14.dp),
            )
        }
    }
}

@Composable
private fun SourceCapsuleTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) accent else Hud.TextSecondary,
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.20f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    )
}
