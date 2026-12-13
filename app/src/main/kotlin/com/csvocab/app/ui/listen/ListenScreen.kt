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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.csvocab.app.data.VideoSourceMode
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.ui.components.OfficialEmbedVideoPlayer
import com.csvocab.app.ui.components.SceneRealThumbnail
import com.csvocab.app.ui.components.VideoSourceGlassPill
import com.csvocab.app.ui.components.buildCommentaryAnnotatedString
import com.csvocab.app.ui.components.partitionSceneWords
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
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
    val hasLocalVideo = state.hasCustomVideo(scene)

    var localPreferred by remember(scene.id, hasLocalVideo) { mutableStateOf(hasLocalVideo) }
    var clipReplayToken by remember(scene.id) { mutableIntStateOf(0) }
    val activeMode = if (hasLocalVideo && localPreferred) {
        VideoSourceMode.LOCAL
    } else {
        state.preferredOnlineSource
    }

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
            localPreferred = true
        }
    }

    DisposableEffect(player, activeMode) {
        if (activeMode != VideoSourceMode.LOCAL) {
            player?.pause()
        } else {
            player?.volume = 1f
        }
        onDispose { player?.pause() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // ── 1. 极简单行顶部栏：左精听标题 + 序号，右悬浮玻璃视频源胶囊 ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "名场面精听",
                    color = Hud.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${state.currentIndex + 1}/${state.scenes.size}",
                    color = Hud.AmberBright,
                    fontFamily = Hud.Mono,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.width(8.dp))
            VideoSourceGlassPill(
                scene = scene,
                activeMode = activeMode,
                hasLocalVideo = hasLocalVideo,
                onSelectMode = { mode ->
                    if (mode == VideoSourceMode.LOCAL) {
                        localPreferred = true
                    } else {
                        localPreferred = false
                        state.selectOnlineSource(mode)
                    }
                },
                onPickLocalVideo = { videoPicker.launch(arrayOf("video/*")) },
            )
        }

        // ── 2. 沉浸式大圆角电影视口（16:9 官方原声播放器 / 本地 Media3） ──
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = Color.Black.copy(alpha = 0.7f),
                    spotColor = Color.Black.copy(alpha = 0.75f),
                )
                .clip(RoundedCornerShape(22.dp))
        ) {
            if (activeMode == VideoSourceMode.LOCAL && hasLocalVideo) {
                LocalMedia3Player(
                    player = player,
                    scene = scene,
                    videoUrl = state.effectiveVideoUrl(scene),
                    replayJumpToken = replayJumpToken + clipReplayToken,
                    onClearLocalVideo = {
                        state.setCustomVideo(scene.id, null)
                        localPreferred = false
                    },
                )
            } else {
                OfficialEmbedVideoPlayer(
                    scene = scene,
                    sourceMode = activeMode,
                    muted = false,
                    autoplay = replayJumpToken > 0 || clipReplayToken > 0,
                    replayToken = replayJumpToken + clipReplayToken,
                    onSwitchSource = { mode ->
                        localPreferred = false
                        state.selectOnlineSource(mode)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
            }
        }

        // ── 3. 无边框轻盈场次胶囊速选条 ──
        SceneQuickStrip(
            scenes = state.scenes,
            selectedIndex = state.currentIndex,
            statusOf = { state.sceneStatus[it.id] },
            onSelect = state::goTo,
        )

        // ── 4. 主阅读区（左右滑动切场 + 杂志级液态玻璃逐字解说 + 战场情报词卡） ──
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
                val (inCommentaryWords, intelWords) = remember(targetScene.id) {
                    partitionSceneWords(targetScene)
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 无边框极简战术元数据行（替代旧版生硬 Killfeed 方框）
                    SceneEditorialHeader(
                        scene = targetScene,
                        status = state.sceneStatus[targetScene.id],
                    )

                    // 杂志级液态玻璃逐字原声解说卡
                    CommentaryGlassCard(
                        scene = targetScene,
                        inCommentaryWords = inCommentaryWords,
                        statusOf = state::statusOf,
                        onReplayClip = { clipReplayToken++ },
                        onSpeakSentence = { onSpeak(targetScene.commentary) },
                        onWordClick = onWordClick,
                    )

                    // 独立「战场情报词卡（地图报点 / 战队名）」：保持原声 100% 忠实同时完整覆盖报点与战队词
                    if (intelWords.isNotEmpty()) {
                        TacticalIntelGlassCard(
                            scene = targetScene,
                            intelWords = intelWords,
                            statusOf = state::statusOf,
                            onWordClick = onWordClick,
                        )
                    }

                    // 优雅内联单行场次操作条（与悬浮底栏彻底分离，不再双层叠罗汉遮挡文字）
                    SceneMasteryActionRow(
                        status = state.sceneStatus[targetScene.id],
                        onPrev = state::previous,
                        onNext = state::next,
                        onKill = { state.markScene(targetScene, MasteryStatus.KILLED) },
                        onClutch = { state.markScene(targetScene, MasteryStatus.CLUTCH) },
                    )
                }
            }
        }
    }
}

// ── 轻盈无边框场次速选胶囊条 ──────────────────────────────────────────────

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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(scenes, key = { _, s -> s.id }) { idx, item ->
            val selected = idx == selectedIndex
            val st = statusOf(item)
            val dotColor = when {
                st == MasteryStatus.KILLED -> Hud.SuccessGreen
                st == MasteryStatus.CLUTCH -> Hud.CtBlue
                item.eraTag == "CS2" -> Hud.AmberBright
                else -> Hud.TextTertiary
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            Hud.Amber.copy(alpha = 0.22f)
                        } else {
                            Color.White.copy(alpha = 0.06f)
                        }
                    )
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
                    color = if (selected) Hud.AmberBright else Hud.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

// ── 极简无边框赛事与解说员元数据头 ────────────────────────────────────────

@Composable
private fun SceneEditorialHeader(
    scene: HighlightScene,
    status: MasteryStatus?,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${scene.player} · ${scene.event}",
                color = Hud.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.weight(1f),
            )
            if (status != null && status != MasteryStatus.NEW) {
                StatusBadge(status)
            } else {
                Text(
                    text = scene.eraTag,
                    color = if (scene.eraTag == "CS2") Hud.AmberBright else Hud.CtBlue,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            (if (scene.eraTag == "CS2") Hud.Amber else Hud.CtBlue).copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val metaLine = buildString {
            if (scene.casterName.isNotBlank()) {
                append("🎙 ${scene.casterName}")
                append(" · ")
            }
            append("${scene.map} · ${scene.weapon}")
            if (scene.startSec > 0) {
                append(" · ${formatSec(scene.startSec)}")
            }
        }
        Text(
            text = metaLine,
            color = Hud.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── 杂志级暗黑液态玻璃逐字原声解说卡 ──────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommentaryGlassCard(
    scene: HighlightScene,
    inCommentaryWords: List<VocabWord>,
    statusOf: (VocabWord) -> MasteryStatus,
    onReplayClip: () -> Unit,
    onSpeakSentence: () -> Unit,
    onWordClick: (VocabWord) -> Unit,
) {
    val annotated = remember(scene.id) {
        buildCommentaryAnnotatedString(scene.commentary, inCommentaryWords, onWordClick)
    }
    var showTranslation by rememberSaveable(scene.id) { mutableStateOf(true) }

    LiquidGlassSurface(
        variant = LiquidGlassVariant.Elevated,
        cornerRadius = 26.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            // 卡片顶部微操条：原声逐字标签 + 重听原声 / 离线朗读 / 译文切换
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Hud.AmberBright)
                )
                Text(
                    text = "原声逐字解说",
                    color = Hud.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                GlassMicroAction(
                    icon = Icons.Filled.Replay,
                    label = "重听",
                    tint = Hud.AmberBright,
                    onClick = onReplayClip,
                )
                GlassMicroAction(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = "跟读",
                    tint = Hud.TextPrimary,
                    onClick = onSpeakSentence,
                )
                GlassMicroAction(
                    icon = if (showTranslation) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    label = if (showTranslation) "译文" else "盲听",
                    tint = Hud.CtBlue,
                    onClick = { showTranslation = !showTranslation },
                )
            }

            Spacer(Modifier.height(14.dp))

            // 杂志级大字号高行距英文原声逐字稿
            Text(
                text = annotated,
                color = Hud.TextPrimary,
                fontSize = 17.5.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.15).sp,
            )

            Text(
                text = "轻触琥珀微光词查看音标与联想记忆法",
                color = Hud.TextTertiary,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp),
            )

            AnimatedVisibility(visible = showTranslation) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Hud.Line)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = scene.translation,
                        color = Hud.TextSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 22.sp,
                    )
                    if (scene.sourceNote.isNotBlank()) {
                        Text(
                            text = scene.sourceNote,
                            color = Hud.TextTertiary,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }

            if (inCommentaryWords.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "原声核心词 · ${inCommentaryWords.size}",
                    color = Hud.AmberBright,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(9.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    inCommentaryWords.forEach { w ->
                        GlassWordPill(
                            word = w,
                            status = statusOf(w),
                            onClick = { onWordClick(w) },
                        )
                    }
                }
            }
        }
    }
}

// ── 独立「战场情报词卡（Map Callout & Team Intel）」 ───────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TacticalIntelGlassCard(
    scene: HighlightScene,
    intelWords: List<VocabWord>,
    statusOf: (VocabWord) -> MasteryStatus,
    onWordClick: (VocabWord) -> Unit,
) {
    LiquidGlassSurface(
        variant = LiquidGlassVariant.Default,
        cornerRadius = 22.dp,
        accentTint = Hud.CtBlue,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Explore,
                    contentDescription = null,
                    tint = Hud.CtBlue,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "战场情报词卡 · ${scene.map} 报点与战队",
                    color = Hud.CtBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (scene.calloutZone.isNotBlank()) {
                Text(
                    text = "关键交火点位：${scene.calloutZone}",
                    color = Hud.TextTertiary,
                    fontFamily = Hud.Mono,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                intelWords.forEach { w ->
                    GlassWordPill(
                        word = w,
                        status = statusOf(w),
                        onClick = { onWordClick(w) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassMicroAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = Hud.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun GlassWordPill(
    word: VocabWord,
    status: MasteryStatus,
    onClick: () -> Unit,
) {
    val dotColor = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Color.White.copy(alpha = 0.25f)
    }
    val tagColor = when (word.category) {
        WordCategory.COMMENTARY -> Hud.AmberBright
        WordCategory.CALLOUT -> Hud.CtBlue
        WordCategory.TEAM -> Hud.SuccessGreen
    }
    val tagText = when (word.category) {
        WordCategory.COMMENTARY -> word.level.shortLabel.removePrefix("CET-")
        WordCategory.CALLOUT -> "报点"
        WordCategory.TEAM -> "战队"
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                when (status) {
                    MasteryStatus.KILLED -> Hud.SuccessGreen.copy(alpha = 0.13f)
                    MasteryStatus.CLUTCH -> Hud.CtBlue.copy(alpha = 0.15f)
                    MasteryStatus.NEW -> Color.White.copy(alpha = 0.07f)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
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
            text = word.word,
            color = Hud.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = tagText,
            color = tagColor.copy(alpha = 0.9f),
            fontFamily = Hud.Mono,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ── 极简单行内联场次掌握操作栏（告别厚重双底栏叠加） ──────────────────────

@Composable
private fun SceneMasteryActionRow(
    status: MasteryStatus?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onKill: () -> Unit,
    onClutch: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LiquidGlassSurface(
            variant = LiquidGlassVariant.Pill,
            onClick = onPrev,
            modifier = Modifier.size(46.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "上一场",
                tint = Hud.TextPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        LiquidGlassSurface(
            variant = LiquidGlassVariant.Pill,
            accentTint = if (status == MasteryStatus.KILLED) Hud.SuccessGreen else Hud.Amber,
            onClick = onKill,
            modifier = Modifier
                .weight(1f)
                .height(46.dp),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            if (status == MasteryStatus.KILLED) {
                                listOf(Hud.SuccessGreen.copy(alpha = 0.92f), Color(0xFF20B365))
                            } else {
                                listOf(Hud.AmberBright, Hud.Amber)
                            }
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GpsFixed, null, tint = Color(0xFF140E04), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (status == MasteryStatus.KILLED) "本场已斩杀" else "斩杀本场",
                        color = Color(0xFF140E04),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }

        LiquidGlassSurface(
            variant = LiquidGlassVariant.Pill,
            accentTint = if (status == MasteryStatus.CLUTCH) Hud.CtBlue else Color.Transparent,
            onClick = onClutch,
            modifier = Modifier
                .weight(1f)
                .height(46.dp),
        ) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.HourglassBottom, null, tint = Hud.CtBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (status == MasteryStatus.CLUTCH) "已在残局" else "加入残局",
                    color = Hud.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                )
            }
        }

        LiquidGlassSurface(
            variant = LiquidGlassVariant.Pill,
            onClick = onNext,
            modifier = Modifier.size(46.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "下一场",
                tint = Hud.TextPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

// ── 本地真视频 Media3 ExoPlayer（支持 A-B 循环与倍速） ──────────────────────

@AndroidXOptIn(UnstableApi::class)
@Composable
private fun LocalMedia3Player(
    player: ExoPlayer?,
    scene: HighlightScene,
    videoUrl: String,
    replayJumpToken: Int,
    onClearLocalVideo: () -> Unit,
) {
    val isPreview = LocalInspectionMode.current || player == null
    var isPlaying by remember { mutableStateOf(if (isPreview) true else player!!.isPlaying) }
    var isBuffering by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var loopOn by rememberSaveable(scene.id) { mutableStateOf(false) }
    var speedIndex by rememberSaveable { mutableIntStateOf(1) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val mediaKey = "${scene.id}::$videoUrl"

    val activePlayer = if (isPreview) null else player
    if (activePlayer != null) {
        LaunchedEffect(mediaKey, replayJumpToken) {
            activePlayer.volume = 1f
            if (activePlayer.currentMediaItem?.mediaId != mediaKey) {
                error = null
                activePlayer.setMediaItem(MediaItem.Builder().setMediaId(mediaKey).setUri(videoUrl).build())
                activePlayer.prepare()
            }
            if (replayJumpToken > 0) {
                activePlayer.seekTo(scene.loopStartMs)
            }
            activePlayer.playWhenReady = true
        }

        LaunchedEffect(speedIndex) {
            activePlayer.playbackParameters = PlaybackParameters(SPEED_OPTIONS[speedIndex])
        }

        DisposableEffect(activePlayer) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                override fun onPlaybackStateChanged(state: Int) {
                    isBuffering = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY) error = null
                }
                override fun onPlayerError(e: PlaybackException) {
                    error = "本地视频读取失败：${e.errorCodeName}"
                }
            }
            activePlayer.addListener(listener)
            onDispose { activePlayer.removeListener(listener) }
        }

        LaunchedEffect(activePlayer, mediaKey, loopOn) {
            while (isActive) {
                val d = activePlayer.duration
                if (d != C.TIME_UNSET && d > 0) duration = d
                position = activePlayer.currentPosition
                if (loopOn && duration > 0) {
                    val end = scene.loopEndMs.coerceAtMost(duration)
                    if (position >= end || position < scene.loopStartMs - 300) {
                        activePlayer.seekTo(scene.loopStartMs)
                    }
                }
                delay(100)
            }
        }
    }

    Column(Modifier.fillMaxWidth().background(Color(0xFF0A0D14))) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .clickable {
                    if (activePlayer != null) {
                        if (activePlayer.isPlaying) activePlayer.pause() else activePlayer.play()
                    }
                }
        ) {
            if (activePlayer == null) {
                SceneRealThumbnail(scene = scene, showPlayBadge = true, modifier = Modifier.fillMaxSize())
            } else {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.view_hud_player, null) as PlayerView).apply {
                            this.player = activePlayer
                        }
                    },
                    update = { it.player = activePlayer },
                    onRelease = { it.player = null },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // 右上角：悬浮玻璃胶囊（切回在线 + 倍速）
            val speedLabel = "${SPEED_OPTIONS[speedIndex]}x"
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Pill,
                    accentTint = Hud.CtBlue,
                    onClick = onClearLocalVideo,
                ) {
                    Text(
                        text = "切在线",
                        color = Hud.CtBlue,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Pill,
                    accentTint = if (speedIndex != 1) Hud.Amber else Color.Transparent,
                    onClick = { speedIndex = (speedIndex + 1) % SPEED_OPTIONS.size },
                ) {
                    Text(
                        text = speedLabel,
                        color = if (speedIndex != 1) Hud.AmberBright else Hud.TextPrimary,
                        fontFamily = Hud.Mono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            if (isBuffering && error == null) {
                CircularProgressIndicator(
                    color = Hud.AmberBright,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(32.dp).align(Alignment.Center),
                )
            }
            if (!isPlaying && !isBuffering && error == null) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Elevated,
                    cornerRadius = 999.dp,
                    modifier = Modifier.align(Alignment.Center).size(52.dp),
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        "播放",
                        tint = Hud.TextPrimary,
                        modifier = Modifier.align(Alignment.Center).size(28.dp),
                    )
                }
            }
            error?.let { errMsg ->
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Elevated,
                    cornerRadius = 18.dp,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 20.dp),
                ) {
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Filled.ErrorOutline, null, tint = Hud.TRed)
                        Spacer(Modifier.height(4.dp))
                        Text(errMsg, color = Hud.TextPrimary, fontSize = 12.sp)
                        Text(
                            text = "切回在线官方视频",
                            color = Hud.AmberBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp).clickable(onClick = onClearLocalVideo),
                        )
                    }
                }
            }
        }

        // 本地 Media3 控制条（进度拖动 + A-B 循环）
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF101521))
                .padding(start = 4.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (player?.isPlaying == true) player.pause() else player?.play() }) {
                Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "播放暂停", tint = Hud.AmberBright)
            }
            Text(formatMs(if (scrubbing) scrubValue.toLong() else position), color = Hud.TextPrimary, fontFamily = Hud.Mono, fontSize = 11.sp)
            val max = duration.coerceAtLeast(1L).toFloat()
            val curFrac = ((if (scrubbing) scrubValue else position.toFloat()) / max).coerceIn(0f, 1f)
            TacticalSeekBar(
                progress = curFrac,
                loopStart = if (duration > 0) (scene.loopStartMs / max).coerceIn(0f, 1f) else 0f,
                loopEnd = if (duration > 0) (scene.loopEndMs.coerceAtMost(duration) / max).coerceIn(0f, 1f) else 0f,
                loopActive = loopOn,
                onScrub = { frac -> scrubbing = true; scrubValue = frac * max },
                onScrubFinished = { frac ->
                    val target = (frac * max).toLong()
                    player?.seekTo(target)
                    position = target
                    scrubbing = false
                },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(28.dp),
            )
            Text(formatMs(duration), color = Hud.TextSecondary, fontFamily = Hud.Mono, fontSize = 11.sp)
            Spacer(Modifier.width(8.dp))
            LoopToggle(loopOn = loopOn, onToggle = { loopOn = !loopOn })
        }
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
        drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, cy), Offset(trackW, cy), railStroke, StrokeCap.Round)
        if (loopEnd > loopStart) {
            drawLine(
                color = if (loopActive) Hud.CtBlue else Hud.CtBlue.copy(alpha = 0.35f),
                start = Offset(trackW * loopStart, cy),
                end = Offset(trackW * loopEnd, cy),
                strokeWidth = railStroke + 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val thumbX = (trackW * progress).coerceIn(0f, trackW)
        drawLine(Hud.AmberBright, Offset(0f, cy), Offset(thumbX, cy), railStroke, StrokeCap.Round)
        drawCircle(Hud.AmberBright.copy(alpha = 0.28f), 9.dp.toPx(), Offset(thumbX, cy))
        drawCircle(Hud.AmberBright, 5.dp.toPx(), Offset(thumbX, cy))
    }
}

@Composable
private fun LoopToggle(loopOn: Boolean, onToggle: () -> Unit) {
    val color = if (loopOn) Hud.CtBlue else Hud.TextSecondary
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (loopOn) Hud.CtBlue.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f))
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (loopOn) Icons.Filled.RepeatOne else Icons.Filled.Repeat, "片段循环", tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text("循环", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatMs(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

private fun formatSec(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)
