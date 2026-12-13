package com.csvocab.app.ui.bank

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.DailyStudyRecord
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.StudyStats
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.data.WordEntry
import com.csvocab.app.ui.theme.CategoryBadge
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LevelBadge
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
import com.csvocab.app.ui.theme.ScreenHeader
import com.csvocab.app.viewmodel.VocabStateHolder

enum class BankFilter(val label: String) {
    ALL("全部"),
    CLUTCH("残局错题"),
    KILLED("已斩杀"),
    UNLEARNED("未学"),
}

enum class CategoryFilter(val label: String) {
    ALL("全部维度"),
    COMMENTARY("原声解说"),
    CALLOUT("地图报点"),
    TEAM("战队名"),
}

enum class LevelFilter(val label: String) {
    ALL("四六级"),
    CET4("CET-4"),
    CET6("CET-6"),
}

@Composable
fun BankScreen(
    state: VocabStateHolder,
    onSpeak: (String) -> Unit,
    onWordClick: (VocabWord) -> Unit,
    initialFilter: BankFilter = BankFilter.ALL,
) {
    var filter by rememberSaveable { mutableStateOf(initialFilter) }
    var categoryFilter by rememberSaveable { mutableStateOf(CategoryFilter.ALL) }
    var levelFilter by rememberSaveable { mutableStateOf(LevelFilter.ALL) }
    var query by rememberSaveable { mutableStateOf("") }

    val stats = state.computeStats()
    val today = state.todayRecord()
    val sevenDays = state.lastSevenDays()
    val streak = state.streakDays()
    val trimmed = query.trim()

    val filtered = state.allWords.filter { entry ->
        val statusMatch = when (filter) {
            BankFilter.CLUTCH -> state.statusOf(entry.word) == MasteryStatus.CLUTCH
            BankFilter.KILLED -> state.statusOf(entry.word) == MasteryStatus.KILLED
            BankFilter.UNLEARNED -> state.statusOf(entry.word) == MasteryStatus.NEW
            BankFilter.ALL -> true
        }
        val catMatch = when (categoryFilter) {
            CategoryFilter.ALL -> true
            CategoryFilter.COMMENTARY -> entry.word.category == WordCategory.COMMENTARY
            CategoryFilter.CALLOUT -> entry.word.category == WordCategory.CALLOUT
            CategoryFilter.TEAM -> entry.word.category == WordCategory.TEAM
        }
        val levelMatch = when (levelFilter) {
            LevelFilter.ALL -> true
            LevelFilter.CET4 -> entry.word.level == CetLevel.CET4
            LevelFilter.CET6 -> entry.word.level == CetLevel.CET6
        }
        val queryMatch = trimmed.isEmpty() ||
            entry.word.word.contains(trimmed, ignoreCase = true) ||
            entry.word.meaning.contains(trimmed, ignoreCase = true) ||
            entry.scene.player.contains(trimmed, ignoreCase = true) ||
            entry.scene.map.contains(trimmed, ignoreCase = true) ||
            entry.scene.team.contains(trimmed, ignoreCase = true)
        statusMatch && catMatch && levelMatch && queryMatch
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "错题 · 词库",
                subtitle = "Room 离线存档 · ${stats.totalWords} 词四六级弹药库",
                trailing = {
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.Pill,
                        accentTint = Hud.Amber,
                    ) {
                        Row(
                            Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = Hud.AmberBright,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "连续 $streak 天",
                                color = Hud.AmberBright,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                },
            )
        }

        // Apple Fitness / Bento 风格液态玻璃统计主卡
        item(key = "stats_bento") {
            ArmoryBentoGlassCard(
                stats = stats,
                today = today,
                sevenDays = sevenDays,
            )
        }

        // 悬浮液态玻璃搜索胶囊
        item(key = "search") {
            GlassSearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索单词 / 释义 / 地图报点 / 战队 / 选手...",
            )
        }

        // 状态筛选（无边框柔光胶囊）
        item(key = "status_chips") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                BankFilter.entries.forEach { f ->
                    val count = when (f) {
                        BankFilter.CLUTCH -> stats.clutchWords
                        BankFilter.KILLED -> stats.killedWords
                        BankFilter.UNLEARNED -> stats.unlearnedWords
                        BankFilter.ALL -> stats.totalWords
                    }
                    GlassFilterPill(
                        label = "${f.label} $count",
                        selected = filter == f,
                        accent = Hud.AmberBright,
                        onClick = { filter = f },
                    )
                }
            }
        }

        // 来源维度 + 四六级等级
        item(key = "dim_filters") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryFilter.entries.forEach { cf ->
                    GlassFilterPill(
                        label = cf.label,
                        selected = categoryFilter == cf,
                        accent = Hud.CtBlue,
                        onClick = { categoryFilter = cf },
                    )
                }
                Spacer(Modifier.width(4.dp))
                LevelFilter.entries.forEach { lf ->
                    GlassFilterPill(
                        label = lf.label,
                        selected = levelFilter == lf,
                        accent = Hud.SuccessGreen,
                        onClick = { levelFilter = lf },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                Box(Modifier.height(200.dp)) {
                    EmptyState(
                        when {
                            trimmed.isNotEmpty() -> "未找到与「$trimmed」匹配的词汇"
                            filter == BankFilter.CLUTCH -> "暂无残局错题\n在听解说填空选错或点击「残局」即可自动加入"
                            else -> "当前条件下暂无词汇"
                        }
                    )
                }
            }
        } else {
            items(filtered, key = { it.word.word }) { entry ->
                BankWordGlassRow(
                    entry = entry,
                    status = state.statusOf(entry.word),
                    onSpeak = { onSpeak(entry.word.word) },
                    onClick = { onWordClick(entry.word) },
                )
            }
        }
    }
}

/**
 * Apple Fitness 灵感液态玻璃 Bento 统计卡：
 * 左侧今日核心战绩 + 右侧渐变进度环 + 柔和下凹 7 日活跃柱状图 + 四六级分项条
 */
@Composable
private fun ArmoryBentoGlassCard(
    stats: StudyStats,
    today: DailyStudyRecord,
    sevenDays: List<DailyStudyRecord>,
) {
    val pct = (stats.masteryRatio * 100).toInt()
    LiquidGlassSurface(
        variant = LiquidGlassVariant.Elevated,
        cornerRadius = 26.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "今日学习",
                        color = Hud.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(
                            text = "${today.studiedCount}",
                            color = Hud.TextPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                        )
                        Text(
                            text = " 词",
                            color = Hud.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompactStatPill("斩杀 ${today.masteredCount}", Hud.SuccessGreen)
                        CompactStatPill("爆头 ${today.headshotRatePct}%", Hud.AmberBright)
                        CompactStatPill("残局 ${stats.clutchWords}", Hud.CtBlue)
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Apple Fitness 渐变总斩杀环
                MasteryActivityRing(
                    ratio = stats.masteryRatio,
                    pct = pct,
                    modifier = Modifier.size(86.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            // 7 日活跃迷你柱状图（柔和下凹玻璃槽，零生硬框线）
            SevenDayGlassBars(sevenDays)

            Spacer(Modifier.height(14.dp))

            // 四六级掌握进度条
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MiniLevelGlassBar(
                    label = "CET-4",
                    done = stats.cet4Killed,
                    total = stats.cet4Total,
                    color = Hud.CtBlue,
                    modifier = Modifier.weight(1f),
                )
                MiniLevelGlassBar(
                    label = "CET-6",
                    done = stats.cet6Killed,
                    total = stats.cet6Total,
                    color = Hud.AmberBright,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "原声解说 ${stats.commentaryCount}  ·  地图报点 ${stats.calloutCount}  ·  战队名 ${stats.teamCount}",
                color = Hud.TextTertiary,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun CompactStatPill(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun MasteryActivityRing(
    ratio: Float,
    pct: Int,
    modifier: Modifier = Modifier,
) {
    val sweep = (ratio.coerceIn(0f, 1f) * 360f).coerceAtLeast(if (pct > 0) 14f else 0f)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.linearGradient(
                        listOf(Hud.CtBlue, Hud.AmberBright, Hud.SuccessGreen),
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                color = Hud.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "总斩杀",
                color = Hud.TextTertiary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SevenDayGlassBars(days: List<DailyStudyRecord>) {
    val maxVal = (days.maxOfOrNull { it.studiedCount } ?: 1).coerceAtLeast(1)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.26f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEachIndexed { idx, rec ->
            val frac = (rec.studiedCount.toFloat() / maxVal).coerceIn(0f, 1f)
            val isToday = idx == days.lastIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier
                            .width(12.dp)
                            .height((8 + 26 * frac).dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    rec.studiedCount == 0 -> Color.White.copy(alpha = 0.10f)
                                    isToday -> Hud.AmberBright
                                    else -> Hud.CtBlue.copy(alpha = 0.85f)
                                }
                            )
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (isToday) "今" else rec.dateIso.takeLast(2),
                    color = if (isToday) Hud.AmberBright else Hud.TextTertiary,
                    fontFamily = Hud.Mono,
                    fontSize = 9.5.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MiniLevelGlassBar(
    label: String,
    done: Int,
    total: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val ratio = if (total == 0) 0f else done.toFloat() / total
    Column(modifier = modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = color, fontFamily = Hud.Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("$done/$total", color = Hud.TextSecondary, fontFamily = Hud.Mono, fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun GlassSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    LiquidGlassSurface(
        variant = LiquidGlassVariant.Pill,
        elevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, null, tint = Hud.TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Hud.TextTertiary, fontSize = 13.sp)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Hud.TextPrimary, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(Hud.AmberBright),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "清除搜索",
                    tint = Hud.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onValueChange("") },
                )
            }
        }
    }
}

@Composable
private fun GlassFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) accent else Hud.TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun BankWordGlassRow(
    entry: WordEntry,
    status: MasteryStatus,
    onSpeak: () -> Unit,
    onClick: () -> Unit,
) {
    val dotColor = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Color.White.copy(alpha = 0.22f)
    }
    LiquidGlassSurface(
        variant = LiquidGlassVariant.Default,
        cornerRadius = 20.dp,
        elevation = 8.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 极简发光状态光点（取代粗糙的左竖条矩形）
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = entry.word.word,
                        color = Hud.TextPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = entry.word.phonetic,
                        color = Hud.TextTertiary,
                        fontFamily = Hud.Mono,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.weight(1f))
                    LevelBadge(entry.word.level, compact = true)
                    CategoryBadge(entry.word.category)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${entry.word.pos}  ${entry.word.meaning}",
                    color = Hud.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${entry.scene.year} · ${entry.scene.event} · ${entry.scene.player} · ${entry.scene.map}",
                    color = Hud.TextTertiary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Hud.Amber.copy(alpha = 0.14f))
                    .clickable(onClick = onSpeak),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "发音",
                    tint = Hud.AmberBright,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
