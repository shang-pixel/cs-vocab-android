package com.csvocab.app.ui.drill

import android.view.LayoutInflater
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.csvocab.app.R
import com.csvocab.app.audio.TacticalFeedbackActions
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.VideoSourceMode
import com.csvocab.app.data.WordCategory
import com.csvocab.app.data.WordEntry
import com.csvocab.app.ui.components.OfficialEmbedVideoPlayer
import com.csvocab.app.ui.components.SceneRealThumbnail
import com.csvocab.app.ui.components.buildClozeAnnotatedString
import com.csvocab.app.ui.components.buildSingleWordHighlight
import com.csvocab.app.ui.theme.CategoryBadge
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.HudCornerBrackets
import com.csvocab.app.ui.theme.LevelBadge
import com.csvocab.app.ui.theme.ScreenHeader
import com.csvocab.app.ui.theme.StatusBadge
import com.csvocab.app.viewmodel.VocabStateHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.random.Random

private const val SWIPE_THRESHOLD = 105f

enum class DrillMode(val label: String) {
    CLOZE("听解说填空"),
    FLASHCARD("3D 闪卡"),
}

enum class DrillFilter(val label: String) {
    CLUTCH_FIRST("残局优先"),
    CALLOUT("地图报点"),
    TEAM("战队名"),
    CET4("CET-4"),
    CET6("CET-6"),
}

@Composable
fun DrillScreen(
    state: VocabStateHolder,
    player: ExoPlayer?,
    feedback: TacticalFeedbackActions,
    onSpeak: (String) -> Unit,
    onWatchOriginalClip: (HighlightScene) -> Unit,
    initialMode: DrillMode = DrillMode.CLOZE,
    initialFlashcardFlipped: Boolean = false,
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var filter by rememberSaveable { mutableStateOf(DrillFilter.CLUTCH_FIRST) }
    var index by rememberSaveable(filter) { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }

    // 离开本页或切回闪卡模式时暂停视频并恢复音量
    DisposableEffect(player, mode) {
        if (mode == DrillMode.FLASHCARD) {
            player?.pause()
        }
        onDispose {
            player?.pause()
            player?.volume = 1f
        }
    }

    val deck = remember(filter, state.allWords.size) {
        val base = when (filter) {
            DrillFilter.CLUTCH_FIRST -> state.allWords
            DrillFilter.CALLOUT -> state.allWords.filter { it.word.category == WordCategory.CALLOUT }
            DrillFilter.TEAM -> state.allWords.filter { it.word.category == WordCategory.TEAM }
            DrillFilter.CET4 -> state.allWords.filter { it.word.level == CetLevel.CET4 }
            DrillFilter.CET6 -> state.allWords.filter { it.word.level == CetLevel.CET6 }
        }
        base.sortedBy {
            when (state.statusOf(it.word)) {
                MasteryStatus.CLUTCH -> 0
                MasteryStatus.NEW -> 1
                MasteryStatus.KILLED -> 2
            }
        }
    }

    val stats = state.computeStats()
    val today = state.todayRecord()

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        ScreenHeader(
            title = "战术刷词",
            tag = "TACTICAL DRILL",
            trailing = {
                if (streak >= 2) {
                    KillstreakBadge(streak)
                } else {
                    Text(
                        text = "今日 ${today.studiedCount} 词",
                        color = Hud.Amber,
                        fontFamily = Hud.Mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Hud.Amber.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            },
        )

        Spacer(Modifier.height(10.dp))

        // 双模式切换：听解说填空 / 3D 闪卡
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DrillMode.entries.forEach { m ->
                val selected = mode == m
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Hud.Amber else Hud.Card)
                        .border(
                            1.dp,
                            if (selected) Hud.Amber else Hud.Line,
                            RoundedCornerShape(8.dp),
                        )
                        .clickable { mode = m }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = m.label,
                        color = if (selected) Color(0xFF1A1206) else Hud.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 多维度卡组筛选（含残局、地图报点、战队名、四六级）
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            DrillFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Hud.Card,
                        labelColor = Hud.TextSecondary,
                        selectedContainerColor = Hud.CtBlue.copy(alpha = 0.25f),
                        selectedLabelColor = Hud.TextPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == f,
                        borderColor = Hud.Line,
                        selectedBorderColor = Hud.CtBlue,
                    ),
                )
            }
        }

        // 经济条总进度
        Row(
            Modifier.padding(top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "斩杀 ${stats.killedWords}/${stats.totalWords}",
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Hud.Line)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(stats.masteryRatio.coerceIn(0f, 1f))
                        .height(5.dp)
                        .background(Hud.Amber)
                )
            }
            Spacer(Modifier.width(8.dp))
            if (deck.isNotEmpty()) {
                Text(
                    text = "#${index % deck.size + 1}/${deck.size}",
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                )
            }
        }

        if (deck.isEmpty()) {
            EmptyState("当前筛选暂无词条")
            return
        }

        val entry = deck[index % deck.size]

        when (mode) {
            DrillMode.CLOZE -> ClozeTestBody(
                entry = entry,
                onlineSource = state.preferredOnlineSource,
                onSelectOnlineSource = state::selectOnlineSource,
                localVideoUrl = if (state.hasCustomVideo(entry.scene)) state.effectiveVideoUrl(entry.scene) else null,
                allEntries = state.allWords,
                indexKey = index,
                player = player,
                feedback = feedback,
                onSpeak = onSpeak,
                onWatchOriginalClip = onWatchOriginalClip,
                onResult = { correct ->
                    state.recordClozeAttempt(entry.word, isCorrect = correct)
                    streak = if (correct) streak + 1 else 0
                },
                onNext = { index = (index + 1) % deck.size },
                modifier = Modifier.weight(1f),
            )

            DrillMode.FLASHCARD -> Flashcard3DBody(
                entry = entry,
                status = state.statusOf(entry.word),
                indexKey = index,
                initialFlipped = initialFlashcardFlipped,
                feedback = feedback,
                onSpeak = onSpeak,
                onWatchOriginalClip = onWatchOriginalClip,
                onPrev = { index = (index - 1 + deck.size) % deck.size },
                onNext = { index = (index + 1) % deck.size },
                onKill = {
                    feedback.onCorrectHeadshot()
                    state.markWord(entry.word, MasteryStatus.KILLED)
                    streak++
                    index = (index + 1) % deck.size
                },
                onClutch = {
                    feedback.onLightTap()
                    state.markWord(entry.word, MasteryStatus.CLUTCH)
                    streak = 0
                    index = (index + 1) % deck.size
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════════
//  模式 1：听解说填空模式（Cloze Test）
//  视频播放（静音/原声可选）+ 挖空解说句 + 4 个拇指大按钮 + SoundPool 爆头音效 + 震动
// ════════════════════════════════════════════════════════════════════

@AndroidXOptIn(UnstableApi::class)
@Composable
private fun ClozeTestBody(
    entry: WordEntry,
    onlineSource: VideoSourceMode,
    onSelectOnlineSource: (VideoSourceMode) -> Unit,
    localVideoUrl: String?,
    allEntries: List<WordEntry>,
    indexKey: Int,
    player: ExoPlayer?,
    feedback: TacticalFeedbackActions,
    onSpeak: (String) -> Unit,
    onWatchOriginalClip: (HighlightScene) -> Unit,
    onResult: (Boolean) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var muted by rememberSaveable { mutableStateOf(true) } // 默认静音可一键切原声
    var showMeaningHint by remember(entry.word.word, indexKey) { mutableStateOf(false) }

    // 构建 4 个英文候选词（目标词 + 3 个干扰词，优先同词性/同等级）
    val options = remember(entry.word.word, indexKey) {
        val rng = Random(entry.word.word.hashCode() + indexKey * 37)
        val sameLevel = allEntries
            .filter { !it.word.word.equals(entry.word.word, ignoreCase = true) && it.word.level == entry.word.level }
            .shuffled(rng)
        val others = allEntries
            .filter { !it.word.word.equals(entry.word.word, ignoreCase = true) && it.word.level != entry.word.level }
            .shuffled(rng)
        val distractors = (sameLevel + others).take(3).map { it.word }
        (distractors + entry.word).shuffled(rng)
    }

    var selectedWord by remember(entry.word.word, indexKey) { mutableStateOf<String?>(null) }
    val answered = selectedWord != null
    val isCorrect = selectedWord.equals(entry.word.word, ignoreCase = true)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. 顶部名场面官方原声视频区（支持 B站直连 / YouTube / 本地原片，静音与原声一键切换）
        ClozeVideoHeader(
            scene = entry.scene,
            onlineSource = onlineSource,
            onSelectOnlineSource = onSelectOnlineSource,
            localVideoUrl = localVideoUrl,
            player = player,
            muted = muted,
            onToggleMute = { muted = !muted },
        )

        // 2. 挖空解说句卡片
        Surface(
            color = Hud.Card,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    !answered -> Hud.Line
                    isCorrect -> Hud.SuccessGreen
                    else -> Hud.TRed
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LevelBadge(entry.word.level, compact = true)
                    CategoryBadge(entry.word.category)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (showMeaningHint) "隐藏提示" else "中文提示",
                        color = Hud.CtBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Hud.CtBlue.copy(alpha = 0.14f))
                            .clickable { showMeaningHint = !showMeaningHint }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                    IconButton(
                        onClick = { onSpeak(entry.scene.commentary) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "TTS 朗读解说",
                            tint = Hud.Amber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val clozeText = remember(entry.scene.commentary, entry.word.word, answered, isCorrect) {
                    buildClozeAnnotatedString(
                        commentary = entry.scene.commentary,
                        targetWord = entry.word,
                        answered = answered,
                        isCorrect = isCorrect,
                    )
                }
                Text(
                    text = clozeText,
                    color = Hud.TextPrimary,
                    fontSize = 15.5.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Medium,
                )

                AnimatedVisibility(visible = showMeaningHint || answered) {
                    Text(
                        text = "提示：${entry.word.pos} ${entry.word.meaning}",
                        color = Hud.Amber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        // 3. 底部 4 个大尺寸战术风格选项按钮（2×2 布局，方便单手大拇指点击）
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEachIndexed { colIdx, opt ->
                        val letter = ('A' + rowIdx * 2 + colIdx).toString()
                        val isRightOpt = opt.word.equals(entry.word.word, ignoreCase = true)
                        val isChosen = selectedWord.equals(opt.word, ignoreCase = true)

                        val bg = when {
                            !answered -> Hud.Card
                            isRightOpt -> Hud.SuccessGreen.copy(alpha = 0.24f)
                            isChosen -> Hud.TRed.copy(alpha = 0.24f)
                            else -> Hud.Card.copy(alpha = 0.55f)
                        }
                        val border = when {
                            !answered -> Hud.Line
                            isRightOpt -> Hud.SuccessGreen
                            isChosen -> Hud.TRed
                            else -> Hud.Line.copy(alpha = 0.5f)
                        }
                        val keycapColor = when {
                            !answered -> Hud.Amber
                            isRightOpt -> Hud.SuccessGreen
                            isChosen -> Hud.TRed
                            else -> Hud.TextSecondary
                        }

                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (answered && (isRightOpt || isChosen)) 1.6.dp else 1.dp, border),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clickable(enabled = !answered) {
                                    selectedWord = opt.word
                                    if (isRightOpt) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        feedback.onCorrectHeadshot() // 轻震动 + SoundPool headshot.mp3
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        feedback.onWrongMiss() // 较强双段震动
                                    }
                                    onResult(isRightOpt)
                                },
                        ) {
                            Row(
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(keycapColor.copy(alpha = 0.16f))
                                        .border(1.dp, keycapColor.copy(alpha = 0.65f), RoundedCornerShape(5.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = letter,
                                        color = keycapColor,
                                        fontFamily = Hud.Mono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = opt.word,
                                        color = Hud.TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = opt.phonetic,
                                        color = Hud.TextSecondary,
                                        fontFamily = Hud.Mono,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (answered && isRightOpt) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "正确",
                                        tint = Hud.SuccessGreen,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else if (answered && isChosen) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "错误",
                                        tint = Hud.TRed,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. 作答后战术解析卡片 + 下一题 / 看原片
        AnimatedVisibility(visible = answered) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Hud.CardHigh,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isCorrect) Hud.SuccessGreen else Hud.TRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isCorrect) {
                                    "HEADSHOT! 爆头斩杀 · 已存档"
                                } else {
                                    "MISS! 正解 ${entry.word.word} · 已加入残局错题本"
                                },
                                color = if (isCorrect) Hud.SuccessGreen else Hud.TRed,
                                fontFamily = Hud.Mono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onSpeak(entry.word.word) },
                                modifier = Modifier.size(26.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "发音",
                                    tint = Hud.Amber,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = entry.word.memoryTip,
                            color = Hud.TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onWatchOriginalClip(entry.scene) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Hud.CtBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Hud.TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Icon(Icons.Filled.PlayCircleOutline, null, tint = Hud.CtBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("精听原片", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Hud.Amber,
                            contentColor = Color(0xFF1A1206),
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp),
                    ) {
                        Text("下一个目标 →", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@AndroidXOptIn(UnstableApi::class)
@Composable
private fun ClozeVideoHeader(
    scene: HighlightScene,
    onlineSource: VideoSourceMode,
    onSelectOnlineSource: (VideoSourceMode) -> Unit,
    localVideoUrl: String?,
    player: ExoPlayer?,
    muted: Boolean,
    onToggleMute: () -> Unit,
) {
    val isPreview = LocalInspectionMode.current
    val useLocal = !localVideoUrl.isNullOrBlank() && player != null && !isPreview
    var isPlaying by remember { mutableStateOf(if (isPreview) true else player?.isPlaying == true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val mediaKey = "${scene.id}::${localVideoUrl.orEmpty()}"

    if (useLocal && player != null && localVideoUrl != null) {
        LaunchedEffect(mediaKey) {
            loadError = null
            if (player.currentMediaItem?.mediaId != mediaKey) {
                player.setMediaItem(MediaItem.Builder().setMediaId(mediaKey).setUri(localVideoUrl).build())
                player.prepare()
            }
            player.seekTo(scene.loopStartMs)
            player.playWhenReady = true
        }
        LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
        DisposableEffect(player) {
            val l = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                override fun onPlayerError(error: PlaybackException) { loadError = "本地视频异常：${error.errorCodeName}" }
            }
            player.addListener(l)
            onDispose { player.removeListener(l) }
        }
        LaunchedEffect(player, mediaKey) {
            while (isActive) {
                val pos = player.currentPosition
                if (pos >= scene.loopEndMs || pos < scene.loopStartMs - 400) {
                    player.seekTo(scene.loopStartMs)
                }
                delay(150)
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(174.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Hud.Line, RoundedCornerShape(10.dp))
            .background(Color.Black)
    ) {
        if (isPreview) {
            SceneRealThumbnail(scene = scene, compact = true, showPlayBadge = true, modifier = Modifier.fillMaxSize())
        } else if (useLocal && player != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable {
                        if (player.isPlaying) player.pause() else player.play()
                    }
            ) {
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
                loadError?.let { msg ->
                    Text(
                        text = msg,
                        color = Hud.Amber,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                if (!isPlaying) {
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .border(1.dp, Hud.Amber, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, tint = Hud.Amber, modifier = Modifier.size(26.dp))
                    }
                }
            }
        } else {
            OfficialEmbedVideoPlayer(
                scene = scene,
                sourceMode = onlineSource,
                muted = muted,
                autoplay = false,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 右上角：官方源快切（B站 / YT）+ 静音 / 原声开关
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!useLocal) {
                val nextSrc = if (onlineSource == VideoSourceMode.BILIBILI) VideoSourceMode.YOUTUBE else VideoSourceMode.BILIBILI
                Text(
                    text = if (onlineSource == VideoSourceMode.BILIBILI) "B站原声" else "YouTube",
                    color = Hud.Amber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, Hud.Amber.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                        .clickable { onSelectOnlineSource(nextSrc) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, if (muted) Hud.Line else Hud.Amber, RoundedCornerShape(5.dp))
                    .clickable(onClick = onToggleMute)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "切换静音或原声",
                    tint = if (muted) Hud.TextSecondary else Hud.Amber,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (muted) "静音" else "原声",
                    color = if (muted) Hud.TextSecondary else Hud.Amber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (useLocal) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, Hud.Line, RoundedCornerShape(5.dp))
                        .clickable {
                            player?.seekTo(scene.loopStartMs)
                            player?.play()
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Replay, "重播", tint = Hud.TextPrimary, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════
//  模式 2：3D 翻转闪卡模式（Flashcard）
//  左右滑动切词 + 点击 3D Y 轴翻转 + 正面名场面视觉图 + 背面释义/原句/一键看原片
// ════════════════════════════════════════════════════════════════════

@Composable
private fun Flashcard3DBody(
    entry: WordEntry,
    status: MasteryStatus,
    indexKey: Int,
    initialFlipped: Boolean,
    feedback: TacticalFeedbackActions,
    onSpeak: (String) -> Unit,
    onWatchOriginalClip: (HighlightScene) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onKill: () -> Unit,
    onClutch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var flipped by rememberSaveable(indexKey) { mutableStateOf(initialFlipped) }
    var dragOffset by remember(indexKey) { mutableFloatStateOf(0f) }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "flashcard_3d_flip",
    )
    val density = LocalDensity.current.density

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer {
                    translationX = dragOffset * 0.42f
                    rotationZ = (dragOffset / 38f).coerceIn(-6f, 6f)
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .pointerInput(indexKey) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragOffset = 0f },
                        onDragEnd = {
                            if (abs(dragOffset) > SWIPE_THRESHOLD) {
                                if (dragOffset < 0) onNext() else onPrev()
                            }
                            dragOffset = 0f
                        },
                        onDragCancel = { dragOffset = 0f },
                        onHorizontalDrag = { change, amount ->
                            dragOffset += amount
                            change.consume()
                        },
                    )
                }
                .clickable {
                    feedback.onLightTap()
                    flipped = !flipped
                },
        ) {
            if (rotation <= 90f) {
                FlashcardFront(
                    entry = entry,
                    status = status,
                    onSpeak = { onSpeak(entry.word.word) },
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                ) {
                    FlashcardBack(
                        entry = entry,
                        onSpeak = onSpeak,
                        onWatchOriginalClip = { onWatchOriginalClip(entry.scene) },
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 底部单手控制栏：上一词 / 斩杀 / 残局 / 下一词
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Hud.Card)
                    .border(1.dp, Hud.Line, RoundedCornerShape(8.dp)),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "上一词", tint = Hud.TextPrimary)
            }
            Button(
                onClick = onKill,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Hud.Amber,
                    contentColor = Color(0xFF1A1206),
                ),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Icon(Icons.Filled.GpsFixed, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("斩杀", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = onClutch,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Hud.CtBlue),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Hud.TextPrimary),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Icon(Icons.Filled.HourglassBottom, null, tint = Hud.CtBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("残局", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Hud.Card)
                    .border(1.dp, Hud.Line, RoundedCornerShape(8.dp)),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "下一词", tint = Hud.TextPrimary)
            }
        }
    }
}

@Composable
private fun FlashcardFront(
    entry: WordEntry,
    status: MasteryStatus,
    onSpeak: () -> Unit,
) {
    Surface(
        color = Hud.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Hud.Amber.copy(alpha = 0.4f)),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 上半部：真实官方比赛名场面实拍截图
            SceneRealThumbnail(
                scene = entry.scene,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.5f),
            )

            // 下半部：核心单词 + 音标 + TTS + 翻转提示
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LevelBadge(entry.word.level, compact = true)
                    CategoryBadge(entry.word.category)
                    StatusBadge(status)
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = entry.word.word,
                    color = Hud.TextPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word.phonetic,
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Hud.Amber.copy(alpha = 0.14f))
                            .border(1.dp, Hud.Amber.copy(alpha = 0.45f), CircleShape),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "发音",
                            tint = Hud.Amber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Flip,
                        contentDescription = null,
                        tint = Hud.Amber.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "点击卡片 3D 翻转查看释义与原句 · 左右滑动切词",
                        color = Hud.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardBack(
    entry: WordEntry,
    onSpeak: (String) -> Unit,
    onWatchOriginalClip: () -> Unit,
) {
    Surface(
        color = Hud.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, Hud.CtBlue.copy(alpha = 0.7f)),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.word.word,
                    color = Hud.Amber,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = entry.word.phonetic,
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { onSpeak(entry.word.word) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, "发音", tint = Hud.Amber, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                LevelBadge(entry.word.level, compact = true)
                CategoryBadge(entry.word.category)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "${entry.word.pos}  ${entry.word.meaning}",
                color = Hud.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 24.sp,
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Hud.Line)
            Spacer(Modifier.height(12.dp))

            // 解说原句（高亮当前目标词）
            Text(
                text = "CASTER // ${entry.scene.event} · ${entry.scene.player} · ${entry.scene.map}",
                color = Hud.CtBlue,
                fontFamily = Hud.Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            val highlighted = remember(entry.scene.id, entry.word.word) {
                buildSingleWordHighlight(entry.scene.commentary, entry.word)
            }
            Text(
                text = highlighted,
                color = Hud.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = entry.scene.translation,
                color = Hud.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )

            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Hud.Bg)
                    .border(1.dp, Hud.Amber.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = entry.word.memoryTip,
                    color = Hud.TextPrimary.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }

            Spacer(Modifier.height(14.dp))

            // 一键看原片跳转按钮
            Button(
                onClick = onWatchOriginalClip,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Hud.CtBlue,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Icon(Icons.Filled.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("一键看原片 · 精听此名场面", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun KillstreakBadge(streak: Int) {
    val label = when {
        streak >= 5 -> "ACE ×$streak"
        streak == 4 -> "4K QUADRA"
        streak == 3 -> "3K TRIPLE"
        else -> "2K DOUBLE"
    }
    val color = if (streak >= 5) Hud.TRed else Hud.Amber
    Text(
        text = "★ $label",
        color = color,
        fontFamily = Hud.Mono,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
