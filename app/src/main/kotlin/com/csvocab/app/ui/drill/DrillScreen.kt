package com.csvocab.app.ui.drill

import android.view.LayoutInflater
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import com.csvocab.app.ui.components.extractFocusedContext
import com.csvocab.app.ui.components.resolveClozeContext
import com.csvocab.app.ui.theme.CategoryBadge
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LevelBadge
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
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
    COMMENTARY("原声解说"),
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
            DrillFilter.COMMENTARY -> state.allWords.filter { it.word.category == WordCategory.COMMENTARY }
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
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 92.dp)
    ) {
        ScreenHeader(
            title = "战术刷词",
            subtitle = "听原声填空 · 3D 液态玻璃闪卡",
            trailing = {
                if (streak >= 2) {
                    KillstreakGlassBadge(streak)
                } else {
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.Pill,
                        accentTint = Hud.Amber,
                    ) {
                        Text(
                            text = "今日 ${today.studiedCount} 词",
                            color = Hud.AmberBright,
                            fontFamily = Hud.Mono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            },
        )

        Spacer(Modifier.height(12.dp))

        // Apple 风格滑动液态玻璃分段控制器：听解说填空 / 3D 闪卡
        GlassModeSegmentedControl(
            selected = mode,
            onSelect = { mode = it },
        )

        Spacer(Modifier.height(10.dp))

        // 单行无边框轻盈筛选胶囊
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            DrillFilter.entries.forEach { f ->
                val selected = filter == f
                Text(
                    text = f.label,
                    color = if (selected) Hud.CtBlue else Hud.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) Hud.CtBlue.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f)
                        )
                        .clickable { filter = f }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // 纤细柔和经济进度条
        Row(
            Modifier.padding(top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "斩杀 ${stats.killedWords}/${stats.totalWords}",
                color = Hud.AmberBright,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(stats.masteryRatio.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(Hud.CtBlue, Hud.AmberBright))
                        )
                )
            }
            Spacer(Modifier.width(10.dp))
            if (deck.isNotEmpty()) {
                Text(
                    text = "#${index % deck.size + 1}/${deck.size}",
                    color = Hud.TextTertiary,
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

@Composable
private fun GlassModeSegmentedControl(
    selected: DrillMode,
    onSelect: (DrillMode) -> Unit,
) {
    val modes = DrillMode.entries
    val activeIdx = modes.indexOf(selected).coerceAtLeast(0)

    LiquidGlassSurface(
        variant = LiquidGlassVariant.Pill,
        elevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val slotW = maxWidth / modes.size
            val offsetX by animateDpAsState(
                targetValue = slotW * activeIdx,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "drill_segment_slide",
            )
            Box(
                Modifier
                    .offset(x = offsetX)
                    .width(slotW)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Hud.AmberBright, Hud.Amber),
                        )
                    )
            )
            Row(Modifier.fillMaxSize()) {
                modes.forEach { m ->
                    val isSel = m == selected
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(interactionSource = interaction, indication = null) { onSelect(m) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = m.label,
                            color = if (isSel) Color(0xFF171005) else Hud.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════
//  模式 1：听解说填空模式（Cloze Test · Liquid Glass）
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
    var muted by rememberSaveable { mutableStateOf(false) } // 默认开启原声，支持一键静音
    var showMeaningHint by remember(entry.word.word, indexKey) { mutableStateOf(false) }

    val (rawContextSentence, isFromCommentary) = remember(entry.scene.id, entry.word.word) {
        resolveClozeContext(entry.scene, entry.word)
    }
    val contextSentence = remember(rawContextSentence, entry.word.word) {
        extractFocusedContext(rawContextSentence, entry.word, maxChars = 155)
    }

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
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. 顶部电影级大圆角视频区
        ClozeVideoHeader(
            scene = entry.scene,
            onlineSource = onlineSource,
            onSelectOnlineSource = onSelectOnlineSource,
            localVideoUrl = localVideoUrl,
            player = player,
            muted = muted,
            onToggleMute = { muted = !muted },
        )

        // 2. 液态玻璃挖空句卡片
        LiquidGlassSurface(
            variant = LiquidGlassVariant.Elevated,
            cornerRadius = 24.dp,
            accentTint = when {
                !answered -> Color.Transparent
                isCorrect -> Hud.SuccessGreen
                else -> Hud.TRed
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LevelBadge(entry.word.level, compact = true)
                    CategoryBadge(entry.word.category)
                    if (!isFromCommentary) {
                        Text(
                            text = "情报例句",
                            color = Hud.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (showMeaningHint) "收起提示" else "中文提示",
                        color = Hud.CtBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Hud.CtBlue.copy(alpha = 0.14f))
                            .clickable { showMeaningHint = !showMeaningHint }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Hud.Amber.copy(alpha = 0.15f))
                            .clickable { onSpeak(contextSentence) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "朗读句子",
                            tint = Hud.AmberBright,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                val clozeText = remember(contextSentence, entry.word.word, answered, isCorrect) {
                    buildClozeAnnotatedString(
                        commentary = contextSentence,
                        targetWord = entry.word,
                        answered = answered,
                        isCorrect = isCorrect,
                    )
                }
                Text(
                    text = clozeText,
                    color = Hud.TextPrimary,
                    fontSize = 16.5.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Medium,
                )

                AnimatedVisibility(visible = showMeaningHint || answered) {
                    Text(
                        text = "提示：${entry.word.pos}  ${entry.word.meaning}",
                        color = Hud.AmberBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }

        // 3. 2×2 立体重力液态玻璃选项键（零尖锐边框，答对翡翠光晕扩散）
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEachIndexed { colIdx, opt ->
                        val letter = ('A' + rowIdx * 2 + colIdx).toString()
                        val isRightOpt = opt.word.equals(entry.word.word, ignoreCase = true)
                        val isChosen = selectedWord.equals(opt.word, ignoreCase = true)

                        val accent = when {
                            !answered -> Color.Transparent
                            isRightOpt -> Hud.SuccessGreen
                            isChosen -> Hud.TRed
                            else -> Color.Transparent
                        }
                        val keycapColor = when {
                            !answered -> Hud.AmberBright
                            isRightOpt -> Hud.SuccessGreen
                            isChosen -> Hud.TRed
                            else -> Hud.TextTertiary
                        }

                        LiquidGlassSurface(
                            variant = if (answered && (isRightOpt || isChosen)) {
                                LiquidGlassVariant.Elevated
                            } else {
                                LiquidGlassVariant.Default
                            },
                            cornerRadius = 18.dp,
                            accentTint = accent,
                            elevation = if (answered && isRightOpt) 16.dp else 8.dp,
                            enabled = !answered,
                            onClick = {
                                selectedWord = opt.word
                                if (isRightOpt) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    feedback.onCorrectHeadshot()
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    feedback.onWrongMiss()
                                }
                                onResult(isRightOpt)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp),
                        ) {
                            Row(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        when {
                                            answered && isRightOpt -> Hud.SuccessGreen.copy(alpha = 0.16f)
                                            answered && isChosen -> Hud.TRed.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(keycapColor.copy(alpha = 0.16f)),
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
                                        color = if (answered && !isRightOpt && !isChosen) {
                                            Hud.TextSecondary
                                        } else {
                                            Hud.TextPrimary
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = opt.phonetic,
                                        color = Hud.TextTertiary,
                                        fontFamily = Hud.Mono,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (answered && isRightOpt) {
                                    Icon(Icons.Filled.CheckCircle, "正确", tint = Hud.SuccessGreen, modifier = Modifier.size(18.dp))
                                } else if (answered && isChosen) {
                                    Icon(Icons.Filled.Close, "错误", tint = Hud.TRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. 作答后液态玻璃解析卡 + 下一题 / 精听原片
        AnimatedVisibility(visible = answered) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Default,
                    cornerRadius = 22.dp,
                    accentTint = if (isCorrect) Hud.SuccessGreen else Hud.TRed,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isCorrect) {
                                    "HEADSHOT · 爆头斩杀已存档"
                                } else {
                                    "MISS · 正解 ${entry.word.word} · 已入残局"
                                },
                                color = if (isCorrect) Hud.SuccessGreen else Hud.TRed,
                                fontFamily = Hud.Mono,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Hud.Amber.copy(alpha = 0.14f))
                                    .clickable { onSpeak(entry.word.word) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, "发音", tint = Hud.AmberBright, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = entry.word.memoryTip,
                            color = Hud.TextPrimary.copy(alpha = 0.92f),
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.Pill,
                        accentTint = Hud.CtBlue,
                        onClick = { onWatchOriginalClip(entry.scene) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.PlayCircleOutline, null, tint = Hud.CtBlue, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("精听原片", color = Hud.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.Pill,
                        accentTint = Hud.Amber,
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp),
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Brush.horizontalGradient(listOf(Hud.AmberBright, Hud.Amber))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("下一个目标 →", color = Color(0xFF171005), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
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
    val activePlayer = if (!isPreview && !localVideoUrl.isNullOrBlank()) player else null
    val activeUrl = if (activePlayer != null) localVideoUrl else null
    val useLocal = activePlayer != null && activeUrl != null
    var isPlaying by remember { mutableStateOf(if (isPreview) true else activePlayer?.isPlaying == true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val mediaKey = "${scene.id}::${localVideoUrl.orEmpty()}"

    if (activePlayer != null && activeUrl != null) {
        LaunchedEffect(mediaKey) {
            loadError = null
            if (activePlayer.currentMediaItem?.mediaId != mediaKey) {
                activePlayer.setMediaItem(MediaItem.Builder().setMediaId(mediaKey).setUri(activeUrl).build())
                activePlayer.prepare()
            }
            activePlayer.seekTo(scene.loopStartMs)
            activePlayer.playWhenReady = true
        }
        LaunchedEffect(muted) { activePlayer.volume = if (muted) 0f else 1f }
        DisposableEffect(activePlayer) {
            val l = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                override fun onPlayerError(error: PlaybackException) { loadError = "本地视频异常：${error.errorCodeName}" }
            }
            activePlayer.addListener(l)
            onDispose { activePlayer.removeListener(l) }
        }
        LaunchedEffect(activePlayer, mediaKey) {
            while (isActive) {
                val pos = activePlayer.currentPosition
                if (pos >= scene.loopEndMs || pos < scene.loopStartMs - 400) {
                    activePlayer.seekTo(scene.loopStartMs)
                }
                delay(150)
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(156.dp)
            .shadow(16.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
    ) {
        if (isPreview) {
            SceneRealThumbnail(scene = scene, compact = true, showPlayBadge = true, modifier = Modifier.fillMaxSize())
        } else if (activePlayer != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable {
                        if (activePlayer.isPlaying) activePlayer.pause() else activePlayer.play()
                    }
            ) {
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
                loadError?.let { msg ->
                    Text(
                        text = msg,
                        color = Hud.AmberBright,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (!isPlaying) {
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.Elevated,
                        cornerRadius = 999.dp,
                        modifier = Modifier.align(Alignment.Center).size(44.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, tint = Hud.TextPrimary, modifier = Modifier.align(Alignment.Center).size(24.dp))
                    }
                }
            }
        } else {
            OfficialEmbedVideoPlayer(
                scene = scene,
                sourceMode = onlineSource,
                muted = muted,
                autoplay = false,
                onSwitchSource = onSelectOnlineSource,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 右上角：悬浮液态玻璃控制胶囊（官方源快切 + 原声/静音）
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!useLocal) {
                val nextSrc = if (onlineSource == VideoSourceMode.BILIBILI) VideoSourceMode.YOUTUBE else VideoSourceMode.BILIBILI
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Pill,
                    accentTint = Hud.Amber,
                    onClick = { onSelectOnlineSource(nextSrc) },
                ) {
                    Text(
                        text = if (onlineSource == VideoSourceMode.BILIBILI) "B站" else "YT",
                        color = Hud.AmberBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = if (muted) Color.Transparent else Hud.Amber,
                onClick = onToggleMute,
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "切换静音或原声",
                        tint = if (muted) Hud.TextSecondary else Hud.AmberBright,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (muted) "静音" else "原声",
                        color = if (muted) Hud.TextSecondary else Hud.AmberBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (useLocal) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Pill,
                    onClick = {
                        player?.seekTo(scene.loopStartMs)
                        player?.play()
                    },
                ) {
                    Box(Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Replay, "重播", tint = Hud.TextPrimary, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════
//  模式 2：3D 翻转液态玻璃闪卡（参考 cet6-master Dark Liquid Glass 美学）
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
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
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
                    rotationZ = (dragOffset / 36f).coerceIn(-6f, 6f)
                    rotationY = rotation
                    cameraDistance = 15f * density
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    feedback.onLightTap()
                    flipped = !flipped
                },
        ) {
            if (rotation <= 90f) {
                FlashcardFrontGlass(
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
                    FlashcardBackGlass(
                        entry = entry,
                        onSpeak = onSpeak,
                        onWatchOriginalClip = { onWatchOriginalClip(entry.scene) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 底部单手液态玻璃控制栏：上一词 / 斩杀 / 残局 / 下一词
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                onClick = onPrev,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "上一词", tint = Hud.TextPrimary, modifier = Modifier.align(Alignment.Center))
            }
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = Hud.SuccessGreen,
                onClick = onKill,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Hud.SuccessGreen.copy(alpha = 0.92f), Color(0xFF20B365))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GpsFixed, null, tint = Color(0xFF061B0F), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("斩杀", color = Color(0xFF061B0F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = Hud.CtBlue,
                onClick = onClutch,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.HourglassBottom, null, tint = Hud.CtBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("残局", color = Hud.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                onClick = onNext,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "下一词", tint = Hud.TextPrimary, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun FlashcardFrontGlass(
    entry: WordEntry,
    status: MasteryStatus,
    onSpeak: () -> Unit,
) {
    LiquidGlassSurface(
        variant = LiquidGlassVariant.Elevated,
        cornerRadius = 28.dp,
        elevation = 22.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 上半部：大画幅无边界真实赛事封面图
            SceneRealThumbnail(
                scene = entry.scene,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.2f),
            )

            // 下半部：巨幕级单词居中排版 + 液态玻璃发音钮
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LevelBadge(entry.word.level, compact = true)
                    CategoryBadge(entry.word.category)
                    StatusBadge(status)
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = entry.word.word,
                    color = Hud.TextPrimary,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word.phonetic,
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.width(10.dp))
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.Pill,
                        accentTint = Hud.Amber,
                        onClick = onSpeak,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "发音",
                            tint = Hud.AmberBright,
                            modifier = Modifier.align(Alignment.Center).size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Flip,
                        contentDescription = null,
                        tint = Hud.TextTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "轻触 3D 翻转查看释义与原声 · 左右滑动切词",
                        color = Hud.TextTertiary,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardBackGlass(
    entry: WordEntry,
    onSpeak: (String) -> Unit,
    onWatchOriginalClip: () -> Unit,
) {
    val (rawContextSentence, isFromCommentary) = remember(entry.scene.id, entry.word.word) {
        resolveClozeContext(entry.scene, entry.word)
    }
    val contextSentence = remember(rawContextSentence, entry.word.word) {
        extractFocusedContext(rawContextSentence, entry.word, maxChars = 150)
    }

    LiquidGlassSurface(
        variant = LiquidGlassVariant.Elevated,
        cornerRadius = 28.dp,
        accentTint = Hud.CtBlue,
        elevation = 22.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry.word.word,
                        color = Hud.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(top = 3.dp),
                    ) {
                        Text(
                            text = entry.word.phonetic,
                            color = Hud.TextSecondary,
                            fontFamily = Hud.Mono,
                            fontSize = 12.5.sp,
                        )
                        LevelBadge(entry.word.level, compact = true)
                        CategoryBadge(entry.word.category)
                    }
                }
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.Pill,
                    accentTint = Hud.Amber,
                    onClick = { onSpeak(entry.word.word) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, "发音", tint = Hud.AmberBright, modifier = Modifier.align(Alignment.Center).size(17.dp))
                }
            }

            Spacer(Modifier.height(11.dp))

            // 柔蓝玻璃主释义条（借鉴 cet6-master vocab-dark 释义胶囊）
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Hud.CtBlue.copy(alpha = 0.16f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${entry.word.pos}  ${entry.word.meaning}",
                    color = Color(0xFFC8E1FF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                )
            }

            Spacer(Modifier.height(10.dp))

            // 原声逐字解说 / 战场情报例句内凹玻璃块
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .padding(13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isFromCommentary) {
                            "🎙 ${entry.scene.casterName.ifBlank { entry.scene.event }} · 原声原句"
                        } else {
                            "战场情报例句 · ${entry.scene.map}"
                        },
                        color = Hud.CtBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "朗读例句",
                        tint = Hud.TextSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onSpeak(contextSentence) },
                    )
                }
                Spacer(Modifier.height(6.dp))
                val highlighted = remember(contextSentence, entry.word.word) {
                    buildSingleWordHighlight(contextSentence, entry.word)
                }
                Text(
                    text = highlighted,
                    color = Hud.TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                )
                if (isFromCommentary) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = entry.scene.translation,
                        color = Hud.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 温润琥珀速记点拨框
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Hud.Amber.copy(alpha = 0.11f))
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Hud.AmberBright,
                    modifier = Modifier.padding(top = 2.dp).size(14.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = entry.word.memoryTip,
                    color = Hud.AmberBright.copy(alpha = 0.94f),
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                )
            }

            Spacer(Modifier.height(12.dp))

            // 一键看原片大胶囊按钮
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = Hud.CtBlue,
                onClick = onWatchOriginalClip,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2B76FF), Color(0xFF4C8DFF)),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PlayCircleOutline, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("一键看原片 · 精听此名场面", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun KillstreakGlassBadge(streak: Int) {
    val label = when {
        streak >= 5 -> "ACE ×$streak"
        streak == 4 -> "4K QUADRA"
        streak == 3 -> "3K TRIPLE"
        else -> "2K DOUBLE"
    }
    val color = if (streak >= 5) Hud.TRed else Hud.AmberBright
    LiquidGlassSurface(
        variant = LiquidGlassVariant.Pill,
        accentTint = color,
    ) {
        Text(
            text = "★ $label",
            color = color,
            fontFamily = Hud.Mono,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        )
    }
}
