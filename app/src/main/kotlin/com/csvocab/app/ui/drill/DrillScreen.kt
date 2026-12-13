package com.csvocab.app.ui.drill

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.WordEntry
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LevelBadge
import com.csvocab.app.ui.theme.ScreenHeader
import com.csvocab.app.viewmodel.VocabStateHolder
import kotlin.math.abs
import kotlin.random.Random

private const val SWIPE_THRESHOLD = 110f

enum class DrillMode(val label: String) {
    FLASHCARD("翻卡精刷"),
    QUIZ("盲狙四选一"),
}

enum class DrillFilter(val label: String) {
    CLUTCH_FIRST("残局优先"),
    CET4("CET-4"),
    CET6("CET-6"),
}

@Composable
fun DrillScreen(
    state: VocabStateHolder,
    onSpeak: (String) -> Unit,
    onJumpToScene: (HighlightScene) -> Unit,
    initialMode: DrillMode = DrillMode.FLASHCARD,
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var filter by rememberSaveable { mutableStateOf(DrillFilter.CLUTCH_FIRST) }
    var index by rememberSaveable(filter) { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }

    // 牌组按筛选生成；CLUTCH_FIRST 模式把残局排在最前面
    val deck = remember(filter, state.allWords.size) {
        val base = when (filter) {
            DrillFilter.CLUTCH_FIRST -> state.allWords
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

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        ScreenHeader(
            title = "战术刷词",
            tag = "TACTICAL DRILL",
            trailing = {
                if (streak >= 2) {
                    KillstreakBadge(streak)
                }
            },
        )

        Spacer(Modifier.height(10.dp))

        // 模式切换 + 词库筛选
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrillMode.entries.forEach { m ->
                val selected = mode == m
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (selected) Hud.Amber else Hud.Card)
                        .border(
                            1.dp,
                            if (selected) Hud.Amber else Hud.Line,
                            RoundedCornerShape(7.dp),
                        )
                        .clickable { mode = m }
                        .padding(vertical = 8.dp),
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrillFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Hud.Card,
                        labelColor = Hud.TextSecondary,
                        selectedContainerColor = Hud.CtBlue.copy(alpha = 0.24f),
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

        Spacer(Modifier.height(6.dp))

        // 经济条风格总进度
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "斩杀 ${stats.killedWords}/${stats.totalWords}",
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Hud.Line)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(stats.masteryRatio.coerceIn(0f, 1f))
                        .height(6.dp)
                        .background(Hud.Amber)
                )
            }
            Spacer(Modifier.width(10.dp))
            if (deck.isNotEmpty()) {
                Text(
                    text = "#${index % deck.size + 1}/${deck.size}",
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (deck.isEmpty()) {
            EmptyState("当前筛选暂无词条")
            return
        }

        val entry = deck[index % deck.size]

        when (mode) {
            DrillMode.FLASHCARD -> FlashcardBody(
                entry = entry,
                indexKey = index,
                onSpeak = onSpeak,
                onJumpToScene = onJumpToScene,
                onNext = { index = (index + 1) % deck.size },
                onPrev = { index = (index - 1 + deck.size) % deck.size },
                onKill = {
                    state.markWord(entry.word, MasteryStatus.KILLED)
                    streak++
                    index = (index + 1) % deck.size
                },
                onClutch = {
                    state.markWord(entry.word, MasteryStatus.CLUTCH)
                    streak = 0
                    index = (index + 1) % deck.size
                },
                modifier = Modifier.weight(1f),
            )

            DrillMode.QUIZ -> QuizBody(
                entry = entry,
                allEntries = state.allWords,
                indexKey = index,
                onSpeak = onSpeak,
                onAnswer = { isCorrect ->
                    if (isCorrect) {
                        streak++
                        state.markWord(entry.word, MasteryStatus.KILLED)
                    } else {
                        streak = 0
                        state.markWord(entry.word, MasteryStatus.CLUTCH)
                    }
                },
                onNext = { index = (index + 1) % deck.size },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FlashcardBody(
    entry: WordEntry,
    indexKey: Int,
    onSpeak: (String) -> Unit,
    onJumpToScene: (HighlightScene) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onKill: () -> Unit,
    onClutch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by rememberSaveable(indexKey) { mutableStateOf(false) }
    var dragTotal by remember { mutableFloatStateOf(0f) }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = Hud.Card,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (revealed) Hud.Amber.copy(alpha = 0.55f) else Hud.Line,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { revealed = !revealed }
                .pointerInput(indexKey) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onDragEnd = {
                            if (abs(dragTotal) > SWIPE_THRESHOLD) {
                                if (dragTotal < 0) onNext() else onPrev()
                            }
                        },
                        onHorizontalDrag = { c, a -> dragTotal += a; c.consume() },
                    )
                },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                LevelBadge(entry.word.level)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = entry.word.word,
                    color = Hud.TextPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word.phonetic,
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { onSpeak(entry.word.word) },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Hud.Amber.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "发音",
                            tint = Hud.Amber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))

                if (revealed) {
                    Text(
                        text = "${entry.word.pos}  ${entry.word.meaning}",
                        color = Hud.Amber,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 25.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Hud.Bg)
                            .border(1.dp, Hud.Amber.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = entry.word.memoryTip,
                            color = Hud.TextPrimary.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Hud.CtBlue.copy(alpha = 0.16f))
                            .clickable { onJumpToScene(entry.scene) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.PlayCircleOutline,
                            contentDescription = null,
                            tint = Hud.CtBlue,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${entry.scene.event} · ${entry.scene.player} · ${entry.scene.map}",
                            color = Hud.CtBlue,
                            fontFamily = Hud.Mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Text(
                        text = "点击翻开查看释义与名场面联想\n左右滑动切换目标词",
                        color = Hud.TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onKill,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Hud.Amber,
                    contentColor = Color(0xFF1A1206),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Filled.GpsFixed, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("斩杀 · 已掌握", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onClutch,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Hud.CtBlue),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Hud.TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Filled.HourglassBottom, null, tint = Hud.CtBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("残局 · 需复习", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuizBody(
    entry: WordEntry,
    allEntries: List<WordEntry>,
    indexKey: Int,
    onSpeak: (String) -> Unit,
    onAnswer: (Boolean) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 确定性种子避免重组闪烁，同时保证每道题 4 个选项不同
    val options = remember(entry.word.word, indexKey) {
        val rng = Random(entry.word.word.hashCode() + indexKey * 31)
        val distractors = allEntries
            .filter { !it.word.word.equals(entry.word.word, ignoreCase = true) }
            .shuffled(rng)
            .take(3)
            .map { it.word }
        (distractors + entry.word).shuffled(rng)
    }
    var selectedWord by remember(entry.word.word, indexKey) { mutableStateOf<String?>(null) }
    val answered = selectedWord != null
    val isCorrect = selectedWord.equals(entry.word.word, ignoreCase = true)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 题目卡片
        Surface(
            color = Hud.Card,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Hud.Line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelBadge(entry.word.level, compact = true)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${entry.scene.player} · ${entry.scene.map}",
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = entry.word.word,
                    color = Hud.Amber,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word.phonetic,
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 14.sp,
                    )
                    IconButton(onClick = { onSpeak(entry.word.word) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "发音",
                            tint = Hud.Amber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // 四个中文释义选项
        options.forEachIndexed { i, opt ->
            val tag = ('A' + i).toString()
            val isRightOpt = opt.word.equals(entry.word.word, ignoreCase = true)
            val isChosen = selectedWord.equals(opt.word, ignoreCase = true)

            val borderColor = when {
                !answered -> Hud.Line
                isRightOpt -> Hud.Amber
                isChosen -> Hud.TRed
                else -> Hud.Line.copy(alpha = 0.5f)
            }
            val bgColor = when {
                !answered -> Hud.Card
                isRightOpt -> Hud.Amber.copy(alpha = 0.16f)
                isChosen -> Hud.TRed.copy(alpha = 0.18f)
                else -> Hud.Card.copy(alpha = 0.6f)
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .clickable(enabled = !answered) {
                        selectedWord = opt.word
                        onAnswer(isRightOpt)
                    }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tag,
                    color = if (answered && isRightOpt) Hud.Amber else Hud.CtBlue,
                    fontFamily = Hud.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${opt.pos} ${opt.meaning}",
                    color = Hud.TextPrimary,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (answered && isRightOpt) {
                    Icon(Icons.Filled.CheckCircle, null, tint = Hud.Amber, modifier = Modifier.size(18.dp))
                } else if (answered && isChosen) {
                    Icon(Icons.Filled.Close, null, tint = Hud.TRed, modifier = Modifier.size(18.dp))
                }
            }
        }

        // 答题解析与下一题
        if (answered) {
            Surface(
                color = Hud.CardHigh,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isCorrect) Hud.Amber else Hud.TRed),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = if (isCorrect) "HEADSHOT! 已自动标记「斩杀」" else "MISS! 已加入「残局错题」",
                        color = if (isCorrect) Hud.Amber else Hud.TRed,
                        fontFamily = Hud.Mono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = entry.word.memoryTip,
                        color = Hud.TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
            Button(
                onClick = onNext,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Hud.Amber,
                    contentColor = Color(0xFF1A1206),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text("下一个目标 →", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
