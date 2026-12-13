package com.csvocab.app.ui.listen

import android.content.Intent
import android.view.LayoutInflater
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.csvocab.app.R
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.ui.components.TacticalSceneArtwork
import com.csvocab.app.ui.components.buildCommentaryAnnotatedString
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.HudCornerBrackets
import com.csvocab.app.ui.theme.StatusBadge
import com.csvocab.app.viewmodel.VocabStateHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val SWIPE_THRESHOLD = 110f
private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f)

@Composable
fun ListenScreen(
    state: VocabStateHolder,
    player: ExoPlayer?,
    replayJumpToken: Int,
    onSpeak: (String) -> Unit,
    onWordClick: (VocabWord) -> Unit,
) {
    val scene = state.currentScene ?: return
    val context = LocalContext.current
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            state.setCustomVideo(scene.id, uri.toString())
        }
    }

    DisposableEffect(player) {
        player?.volume = 1f
        onDispose { player?.pause() }
    }

    Column(Modifier.fillMaxSize()) {
        // ── 顶部：16:9 Media3 视频播放器 + 纤细战术控制条 ──
        HudVideoPlayer(
            player = player,
            scene = scene,
            videoUrl = state.effectiveVideoUrl(scene),
            isCustomVideo = state.hasCustomVideo(scene),
            replayJumpToken = replayJumpToken,
            onPickLocalVideo = { videoPicker.launch(arrayOf("video/*")) },
            onResetBuiltInVideo = { state.setCustomVideo(scene.id, null) },
        )

        // ── 12 场名场面横向快速切换条（含近五年 CS2 标识） ──
        SceneQuickStrip(
            scenes = state.scenes,
            selectedIndex = state.currentIndex,
            statusOf = { state.sceneStatus[it.id] },
            onSelect = state::goTo,
        )

        // ── 中下部：Killfeed + 英文解说原句（左右滑动切换名场面） ──
        var dragTotal by remember { mutableFloatStateOf(0f) }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(state.currentIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onDragEnd = {
                            if (dragTotal < -SWIPE_THRESHOLD) state.next()
                            else if (dragTotal > SWIPE_THRESHOLD) state.previous()
                            dragTotal = 0f
                        },
                        onDragCancel = { dragTotal = 0f },
                        onHorizontalDrag = { change, amount ->
                            dragTotal += amount
                            change.consume()
                        },
                    )
                }
        ) {
            AnimatedContent(
                targetState = state.currentIndex,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it * dir / 3 } + fadeOut())
                },
                label = "scene_transition",
            ) { index ->
                val targetScene = state.scenes[index]
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 114.dp)
                ) {
                    KillfeedBar(
                        scene = targetScene,
                        status = state.sceneStatus[targetScene.id],
                    )
                    Spacer(Modifier.height(10.dp))
                    CommentaryCard(
                        scene = targetScene,
                        statusOf = state::statusOf,
                        onSpeakSentence = { onSpeak(targetScene.commentary) },
                        onWordClick = onWordClick,
                    )
                }
            }

            // 底部渐隐遮罩
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Hud.Bg.copy(alpha = 0.94f), Hud.Bg),
                        )
                    )
            )

            // ── 底部悬浮战术操作条 ──
            SceneActionBar(
                index = state.currentIndex,
                total = state.scenes.size,
                status = state.sceneStatus[scene.id],
                onPrev = state::previous,
                onNext = state::next,
                onKill = { state.markScene(scene, MasteryStatus.KILLED) },
                onClutch = { state.markScene(scene, MasteryStatus.CLUTCH) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

// ── 12 场名场面速选栏 ────────────────────────────────────────────────

@Composable
private fun SceneQuickStrip(
    scenes: List<HighlightScene>,
    selectedIndex: Int,
    statusOf: (HighlightScene) -> MasteryStatus?,
    onSelect: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in scenes.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Hud.Bg),
    ) {
        itemsIndexed(scenes, key = { _, s -> s.id }) { idx, item ->
            val selected = idx == selectedIndex
            val st = statusOf(item)
            val dotColor = when {
                st == MasteryStatus.KILLED -> Hud.SuccessGreen
                st == MasteryStatus.CLUTCH -> Hud.CtBlue
                item.eraTag == "CS2" -> Hud.Amber
                else -> Hud.TextSecondary.copy(alpha = 0.5f)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) Hud.Amber.copy(alpha = 0.18f) else Hud.Card)
                    .border(
                        width = 1.dp,
                        color = if (selected) Hud.Amber else Hud.Line,
                        shape = RoundedCornerShape(6.dp),
                    )
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${item.year % 100}' ${item.player} · ${item.map}",
                    color = if (selected) Hud.Amber else Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

// ── 16:9 战术视频播放器 ─────────────────────────────────────────────

@AndroidXOptIn(UnstableApi::class)
@Composable
fun HudVideoPlayer(
    player: ExoPlayer?,
    scene: HighlightScene,
    videoUrl: String = scene.videoUrl,
    isCustomVideo: Boolean = false,
    replayJumpToken: Int = 0,
    onPickLocalVideo: () -> Unit = {},
    onResetBuiltInVideo: () -> Unit = {},
) {
    val isPreview = LocalInspectionMode.current || player == null
    var isPlaying by remember { mutableStateOf(if (isPreview) true else player!!.isPlaying) }
    var isBuffering by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableLongStateOf(if (isPreview) scene.loopStartMs + 2200L else 0L) }
    var duration by remember { mutableLongStateOf(if (isPreview) 15_000L else 0L) }
    var loopOn by rememberSaveable(scene.id) { mutableStateOf(isPreview) }
    var speedIndex by rememberSaveable { mutableStateOf(1) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val mediaKey = "${scene.id}::$videoUrl"

    if (!isPreview && player != null) {
        LaunchedEffect(mediaKey, replayJumpToken) {
            player.volume = 1f
            if (player.currentMediaItem?.mediaId != mediaKey) {
                error = null
                player.setMediaItem(
                    MediaItem.Builder().setMediaId(mediaKey).setUri(videoUrl).build()
                )
                player.prepare()
            }
            if (replayJumpToken > 0) {
                loopOn = true
                player.seekTo(scene.loopStartMs)
            }
            player.playWhenReady = true
        }

        LaunchedEffect(speedIndex) {
            player.playbackParameters = PlaybackParameters(SPEED_OPTIONS[speedIndex])
        }

        DisposableEffect(player) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(state: Int) {
                    isBuffering = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY) error = null
                }

                override fun onPlayerError(e: PlaybackException) {
                    error = "视频加载失败：${e.errorCodeName}"
                }
            }
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }

        LaunchedEffect(player, scene.id, loopOn) {
            if (loopOn) {
                player.seekTo(scene.loopStartMs)
                player.play()
            }
            while (isActive) {
                val d = player.duration
                if (d != C.TIME_UNSET && d > 0) duration = d
                position = player.currentPosition
                if (loopOn) {
                    val end = if (duration > 0) scene.loopEndMs.coerceAtMost(duration) else scene.loopEndMs
                    if (position >= end || position < scene.loopStartMs - 300) {
                        player.seekTo(scene.loopStartMs)
                    }
                }
                delay(100)
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .clickable {
                    if (!isPreview && player != null) {
                        if (player.isPlaying) player.pause() else player.play()
                    } else {
                        isPlaying = !isPlaying
                    }
                }
        ) {
            if (isPreview || player == null) {
                TacticalSceneArtwork(scene = scene, modifier = Modifier.fillMaxSize())
            } else {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.view_hud_player, null) as PlayerView).apply {
                            this.player = player
                        }
                    },
                    update = { it.player = player },
                    onRelease = { it.player = null },
                    modifier = Modifier.fillMaxSize(),
                )
                HudCornerBrackets(Modifier.fillMaxSize())
            }

            // 右上角：导入本地视频 + 倍速切换按钮
            val speedLabel = "${SPEED_OPTIONS[speedIndex]}x"
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isCustomVideo) {
                    Text(
                        text = "恢复内置",
                        color = Hud.CtBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .border(1.dp, Hud.CtBlue, RoundedCornerShape(3.dp))
                            .clickable(onClick = onResetBuiltInVideo)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(1.dp, Hud.Line, RoundedCornerShape(3.dp))
                        .clickable(onClick = onPickLocalVideo)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.FolderOpen,
                        contentDescription = "换本地视频",
                        tint = Hud.Amber,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("换视频", color = Hud.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
                Text(
                    text = speedLabel,
                    color = if (speedIndex != 1) Hud.Amber else Hud.TextPrimary,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(
                            width = 1.dp,
                            color = if (speedIndex != 1) Hud.Amber else Hud.Line,
                            shape = RoundedCornerShape(3.dp),
                        )
                        .clickable { speedIndex = (speedIndex + 1) % SPEED_OPTIONS.size }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            if (isBuffering && error == null) {
                CircularProgressIndicator(
                    color = Hud.Amber,
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center),
                )
            }
            if (!isPlaying && !isBuffering && error == null) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.5.dp, Hud.Amber.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "播放",
                        tint = Hud.Amber,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            error?.let { errMsg ->
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.ErrorOutline, null, tint = Hud.TRed)
                    Spacer(Modifier.height(4.dp))
                    Text(errMsg, color = Hud.TextPrimary, fontSize = 12.sp)
                    Text(
                        text = if (isCustomVideo) "恢复内置离线视频" else "点击重试",
                        color = Hud.Amber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clickable {
                                error = null
                                if (isCustomVideo) {
                                    onResetBuiltInVideo()
                                } else {
                                    player?.prepare()
                                    player?.play()
                                }
                            },
                    )
                }
            }
        }

        // 纤细战术控制条
        Row(
            Modifier
                .fillMaxWidth()
                .background(Hud.Card)
                .padding(start = 4.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    if (!isPreview && player != null) {
                        if (player.isPlaying) player.pause() else player.play()
                    } else {
                        isPlaying = !isPlaying
                    }
                }
            ) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    tint = Hud.Amber,
                )
            }
            Text(
                text = formatMs(if (scrubbing) scrubValue.toLong() else position),
                color = Hud.TextPrimary,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
            )
            val max = duration.coerceAtLeast(1L).toFloat()
            val currentFrac = ((if (scrubbing) scrubValue else position.toFloat()) / max).coerceIn(0f, 1f)
            val loopStartFrac = if (duration > 0) (scene.loopStartMs / max).coerceIn(0f, 1f) else 0f
            val loopEndFrac = if (duration > 0) (scene.loopEndMs.coerceAtMost(duration) / max).coerceIn(0f, 1f) else 0f
            TacticalSeekBar(
                progress = currentFrac,
                loopStart = loopStartFrac,
                loopEnd = loopEndFrac,
                loopActive = loopOn,
                onScrub = { frac ->
                    scrubbing = true
                    scrubValue = frac * max
                },
                onScrubFinished = { frac ->
                    val target = (frac * max).toLong()
                    if (loopOn && (target < scene.loopStartMs || target > scene.loopEndMs)) {
                        loopOn = false
                    }
                    player?.seekTo(target)
                    position = target
                    scrubbing = false
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .height(28.dp),
            )
            Text(
                text = formatMs(duration),
                color = Hud.TextSecondary,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
            )
            Spacer(Modifier.width(6.dp))
            LoopToggle(loopOn = loopOn, onToggle = { loopOn = !loopOn })
        }

        AnimatedVisibility(visible = loopOn) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Hud.Card)
                    .padding(start = 16.dp, end = 12.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "A-B 片段循环中  ${formatMs(scene.loopStartMs)} – ${formatMs(scene.loopEndMs)}",
                    color = Hud.CtBlue,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = Hud.Line)
    }
}

@Composable
private fun TacticalSeekBar(
    progress: Float,
    loopStart: Float,
    loopEnd: Float,
    loopActive: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var latestFrac by remember { mutableFloatStateOf(progress) }
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestFrac = frac
                    onScrubFinished(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestFrac = frac
                        onScrub(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestFrac = frac
                        onScrub(frac)
                        change.consume()
                    },
                    onDragEnd = { onScrubFinished(latestFrac) },
                    onDragCancel = { onScrubFinished(latestFrac) },
                )
            }
    ) {
        val cy = size.height / 2f
        val trackW = size.width
        val railStroke = 4.dp.toPx()

        drawLine(Hud.Line, Offset(0f, cy), Offset(trackW, cy), railStroke, StrokeCap.Round)
        if (loopEnd > loopStart) {
            drawLine(
                color = if (loopActive) Hud.CtBlue else Hud.CtBlue.copy(alpha = 0.4f),
                start = Offset(trackW * loopStart, cy),
                end = Offset(trackW * loopEnd, cy),
                strokeWidth = railStroke + 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val thumbX = (trackW * progress).coerceIn(0f, trackW)
        drawLine(Hud.Amber, Offset(0f, cy), Offset(thumbX, cy), railStroke, StrokeCap.Round)
        drawCircle(Hud.Amber.copy(alpha = 0.25f), 9.dp.toPx(), Offset(thumbX, cy))
        drawCircle(Hud.Amber, 5.dp.toPx(), Offset(thumbX, cy))
    }
}

@Composable
private fun LoopToggle(loopOn: Boolean, onToggle: () -> Unit) {
    val color = if (loopOn) Hud.CtBlue else Hud.TextSecondary
    Row(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .background(if (loopOn) Hud.CtBlue.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onToggle)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (loopOn) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            contentDescription = "片段循环",
            tint = color,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text("循环", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// ── Killfeed 击杀播报条 ──────────────────────────────────────────────

@Composable
fun KillfeedBar(scene: HighlightScene, status: MasteryStatus?) {
    val borderColor = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        else -> Hud.TRed.copy(alpha = 0.9f)
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, borderColor, RoundedCornerShape(5.dp))
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = scene.player,
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "[${scene.weapon}]",
                color = Hud.TextPrimary,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .background(Hud.CardHigh, RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
            Spacer(Modifier.width(5.dp))
            Icon(Icons.Filled.GpsFixed, null, tint = Hud.TRed, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                text = scene.map,
                color = Hud.CtBlue,
                fontFamily = Hud.Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Spacer(Modifier.weight(1f))
            if (status != null && status != MasteryStatus.NEW) {
                StatusBadge(status)
            } else {
                Text(
                    text = scene.eraTag,
                    color = if (scene.eraTag == "CS2") Hud.Amber else Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${scene.event} · ${scene.player} · ${scene.map}",
            color = Hud.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        val sub = if (scene.calloutZone.isNotBlank()) {
            "${scene.team} · ${scene.stage} · 报点 ${scene.calloutZone}"
        } else {
            "${scene.team} · ${scene.stage}"
        }
        Text(
            text = sub,
            color = Hud.TextSecondary,
            fontSize = 11.sp,
            fontFamily = Hud.Mono,
        )
    }
}

// ── 英文解说原句卡片 ─────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommentaryCard(
    scene: HighlightScene,
    statusOf: (VocabWord) -> MasteryStatus,
    onSpeakSentence: () -> Unit,
    onWordClick: (VocabWord) -> Unit,
) {
    val annotated = remember(scene.id) {
        buildCommentaryAnnotatedString(scene.commentary, scene.words, onWordClick)
    }
    var showTranslation by rememberSaveable(scene.id) { mutableStateOf(true) }

    Surface(
        color = Hud.Card,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Hud.Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 3.dp, height = 14.dp)
                        .background(Hud.Amber)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "CASTER // 英文解说",
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Hud.CardHigh)
                        .clickable(onClick = onSpeakSentence)
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, "朗读", tint = Hud.Amber, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("朗读", color = Hud.TextPrimary, fontSize = 10.sp)
                }
                Spacer(Modifier.width(6.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Hud.CardHigh)
                        .clickable { showTranslation = !showTranslation }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (showTranslation) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = "切换译文",
                        tint = Hud.CtBlue,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(if (showTranslation) "译文" else "盲听", color = Hud.TextPrimary, fontSize = 10.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = annotated,
                color = Hud.TextPrimary,
                fontSize = 16.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.TouchApp, null, tint = Hud.Amber.copy(alpha = 0.75f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "点击琥珀橙高亮词（含报点与战队词）查看记忆法",
                    color = Hud.TextSecondary,
                    fontSize = 11.sp,
                )
            }

            AnimatedVisibility(visible = showTranslation) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Hud.Line)
                    Spacer(Modifier.height(9.dp))
                    Text(
                        text = scene.translation,
                        color = Hud.TextSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp,
                    )
                    if (scene.sourceNote.isNotBlank()) {
                        Text(
                            text = "※ ${scene.sourceNote}",
                            color = Hud.TextSecondary.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 5.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "本场核心词 · ${scene.words.size}（解说 / 报点 / 战队）",
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                scene.words.forEach { w ->
                    WordChip(word = w, status = statusOf(w), onClick = { onWordClick(w) })
                }
            }
        }
    }
}

@Composable
private fun WordChip(word: VocabWord, status: MasteryStatus, onClick: () -> Unit) {
    val border = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Hud.Line
    }
    val tagColor = when (word.category) {
        WordCategory.COMMENTARY -> Hud.Amber
        WordCategory.CALLOUT -> Hud.CtBlue
        WordCategory.TEAM -> Hud.SuccessGreen
    }
    val tagText = when (word.category) {
        WordCategory.COMMENTARY -> word.level.shortLabel.removePrefix("CET-")
        WordCategory.CALLOUT -> "点位"
        WordCategory.TEAM -> "战队"
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(5.dp))
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .background(Hud.CardHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(word.word, color = Hud.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(5.dp))
        Text(
            text = tagText,
            color = tagColor,
            fontFamily = Hud.Mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ── 底部悬浮战术操作条 ──────────────────────────────────────────────

@Composable
fun SceneActionBar(
    index: Int,
    total: Int,
    status: MasteryStatus?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onKill: () -> Unit,
    onClutch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Hud.Card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Hud.Amber.copy(alpha = 0.45f)),
        shadowElevation = 14.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "SCENE ${index + 1} / $total  ·  左右滑动或点选上方场次",
                color = Hud.TextSecondary,
                fontFamily = Hud.Mono,
                fontSize = 10.sp,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "上一个名场面", tint = Hud.TextPrimary)
                }
                Button(
                    onClick = onKill,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (status == MasteryStatus.KILLED) Hud.SuccessGreen else Hud.Amber,
                        contentColor = Color(0xFF12151A),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.GpsFixed, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("斩杀", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onClutch,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Hud.CtBlue),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (status == MasteryStatus.CLUTCH) {
                            Hud.CtBlue.copy(alpha = 0.30f)
                        } else {
                            Color.Transparent
                        },
                        contentColor = Hud.TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.HourglassBottom, null, tint = Hud.CtBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("残局", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "下一个名场面", tint = Hud.TextPrimary)
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
