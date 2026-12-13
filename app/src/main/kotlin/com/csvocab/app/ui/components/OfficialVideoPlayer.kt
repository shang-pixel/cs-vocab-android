package com.csvocab.app.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.VideoSourceMode
import com.csvocab.app.ui.theme.Hud

private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

/**
 * 官方原声嵌入式播放器（支持 B 站国内直连外链播放器 + YouTube 官方频道 IFrame）：
 * - B 站模式采用桌面 Chrome UA，跳过移动端残缺跳转页，直接渲染完整 HTML5 播放器并拦截 bilibili:// 跳出
 * - YouTube 模式采用标准 Referrer IFrame，直接播放 ESEA / HLTV / ESL / BLAST / Vitality / FNATIC 官方原片
 * - 切出前台或切换 Tab 时自动暂停并释放音视频，避免后台串音
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficialEmbedVideoPlayer(
    scene: HighlightScene,
    sourceMode: VideoSourceMode,
    muted: Boolean = false,
    autoplay: Boolean = false,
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

    val embedKey = "${scene.id}::${sourceMode.name}::$muted::$autoplay"
    var isLoading by remember(embedKey) { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val (baseUrl, html) = remember(embedKey) {
        when (sourceMode) {
            VideoSourceMode.BILIBILI -> {
                val src = "https://player.bilibili.com/player.html" +
                    "?isOutside=true&bvid=${scene.bilibiliBvid}&p=1&danmaku=0&high_quality=1" +
                    "&autoplay=${if (autoplay) 1 else 0}&muted=${if (muted) 1 else 0}"
                "https://www.bilibili.com/" to buildEmbedIframeHtml(src)
            }
            VideoSourceMode.YOUTUBE -> {
                val src = "https://www.youtube.com/embed/${scene.youtubeId}" +
                    "?playsinline=1&rel=0&modestbranding=1&fs=1" +
                    "&autoplay=${if (autoplay) 1 else 0}&mute=${if (muted) 1 else 0}"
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

    Box(modifier = modifier.background(Color.Black)) {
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
                        // 桌面 Chrome UA 确保 B 站启用完整 HTML5 外链播放器而非强制跳 App
                        userAgentString = DESKTOP_CHROME_UA
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val u = request?.url?.toString().orEmpty()
                            // 拦截 B 站 / 系统意图跳转，禁止弹出外部 App 破坏精听体验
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
                    wv.tag = embedKey
                    wv.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isLoading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = Hud.Amber,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

private fun buildEmbedIframeHtml(iframeSrc: String): String = """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
<style>
html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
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
 * 播放器下方/上方的官方视频源切换条：
 * 一键在「B站原声（国内直连）」「YouTube 官方」「本地原片（Media3 离线 A-B 循环）」间切换，并支持原页打开。
 */
@Composable
fun VideoSourceSwitcherBar(
    scene: HighlightScene,
    activeMode: VideoSourceMode,
    hasLocalVideo: Boolean,
    onSelectMode: (VideoSourceMode) -> Unit,
    onPickLocalVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Hud.Card)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SourcePill(
            label = "B站原声",
            selected = activeMode == VideoSourceMode.BILIBILI,
            accent = Hud.Amber,
            onClick = { onSelectMode(VideoSourceMode.BILIBILI) },
        )
        SourcePill(
            label = "YouTube",
            selected = activeMode == VideoSourceMode.YOUTUBE,
            accent = Hud.TRed,
            onClick = { onSelectMode(VideoSourceMode.YOUTUBE) },
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(
                    if (activeMode == VideoSourceMode.LOCAL) Hud.CtBlue.copy(alpha = 0.25f) else Hud.CardHigh
                )
                .border(
                    1.dp,
                    if (activeMode == VideoSourceMode.LOCAL) Hud.CtBlue else Hud.Line,
                    RoundedCornerShape(4.dp),
                )
                .clickable {
                    if (hasLocalVideo && activeMode != VideoSourceMode.LOCAL) {
                        onSelectMode(VideoSourceMode.LOCAL)
                    } else {
                        onPickLocalVideo()
                    }
                }
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.FolderOpen,
                contentDescription = "本地原片",
                tint = if (activeMode == VideoSourceMode.LOCAL) Hud.CtBlue else Hud.Amber,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (hasLocalVideo) "本地原片" else "导入MP4",
                color = if (activeMode == VideoSourceMode.LOCAL) Hud.TextPrimary else Hud.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.weight(1f))

        // 原页打开（直接拉起 B 站或 YouTube 查看 4K 完整原片）
        val externalUrl = when (activeMode) {
            VideoSourceMode.YOUTUBE -> "https://youtu.be/${scene.youtubeId}"
            else -> "https://www.bilibili.com/video/${scene.bilibiliBvid}"
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Hud.CardHigh)
                .clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
                    }
                }
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("原页", color = Hud.TextSecondary, fontSize = 10.sp)
            Spacer(Modifier.width(2.dp))
            Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "在外部打开原视频",
                tint = Hud.TextSecondary,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

@Composable
private fun SourcePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) accent else Hud.TextSecondary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Hud.CardHigh)
            .border(1.dp, if (selected) accent else Hud.Line, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
