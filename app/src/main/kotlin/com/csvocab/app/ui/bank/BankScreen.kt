package com.csvocab.app.ui.bank

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.csvocab.app.ui.theme.ScreenHeader
import com.csvocab.app.viewmodel.VocabStateHolder

enum class BankFilter(val label: String) {
    CLUTCH("残局错题"),
    ALL("全部词库"),
    KILLED("已斩杀"),
    UNLEARNED("未学"),
}

enum class CategoryFilter(val label: String) {
    ALL("全部维度"),
    COMMENTARY("解说原词"),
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
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "错题 / 词库",
                tag = "ARMORY · ROOM DB",
            )
        }

        // Room 持久化每日学习统计 + 7 日活跃柱状图 + 四六级总进度
        item(key = "stats_hud") {
            ArmoryStatsCard(
                stats = stats,
                today = today,
                sevenDays = sevenDays,
                streakDays = streak,
            )
        }

        // 搜索框
        item(key = "search") {
            SearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索单词 / 释义 / 地图报点 / 战队 / 选手...",
            )
        }

        // 状态筛选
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
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text("${f.label} $count", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Hud.Card,
                            labelColor = Hud.TextSecondary,
                            selectedContainerColor = Hud.Amber.copy(alpha = 0.18f),
                            selectedLabelColor = Hud.Amber,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filter == f,
                            borderColor = Hud.Line,
                            selectedBorderColor = Hud.Amber,
                        ),
                    )
                }
            }
        }

        // 来源维度（解说/地图报点/战队名） + 四六级等级
        item(key = "dim_filters") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryFilter.entries.forEach { cf ->
                    val selected = categoryFilter == cf
                    Text(
                        text = cf.label,
                        color = if (selected) Hud.TextPrimary else Hud.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) Hud.CtBlue.copy(alpha = 0.28f) else Hud.Card)
                            .border(1.dp, if (selected) Hud.CtBlue else Hud.Line, RoundedCornerShape(4.dp))
                            .clickable { categoryFilter = cf }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                LevelFilter.entries.forEach { lf ->
                    val selected = levelFilter == lf
                    Text(
                        text = lf.label,
                        color = if (selected) Hud.Amber else Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) Hud.Amber.copy(alpha = 0.16f) else Hud.Card)
                            .border(1.dp, if (selected) Hud.Amber else Hud.Line, RoundedCornerShape(4.dp))
                            .clickable { levelFilter = lf }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                Box(Modifier.height(220.dp)) {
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
                BankWordRow(
                    entry = entry,
                    status = state.statusOf(entry.word),
                    onSpeak = { onSpeak(entry.word.word) },
                    onClick = { onWordClick(entry.word) },
                )
            }
        }
    }
}

@Composable
private fun ArmoryStatsCard(
    stats: StudyStats,
    today: DailyStudyRecord,
    sevenDays: List<DailyStudyRecord>,
    streakDays: Int,
) {
    val pct = (stats.masteryRatio * 100).toInt()
    Surface(
        color = Hud.Card,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Hud.Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            // 每日学习统计（来自 Room daily_study_stats 表）
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TODAY // 每日战绩统计",
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "连续打卡 $streakDays 天",
                    color = Hud.Amber,
                    fontFamily = Hud.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DailyStatTile("今日学习", "${today.studiedCount}", Hud.TextPrimary, Modifier.weight(1f))
                DailyStatTile("今日斩杀", "${today.masteredCount}", Hud.SuccessGreen, Modifier.weight(1f))
                DailyStatTile("填空爆头率", "${today.headshotRatePct}%", Hud.Amber, Modifier.weight(1f))
                DailyStatTile("待清残局", "${stats.clutchWords}", Hud.CtBlue, Modifier.weight(1f))
            }

            Spacer(Modifier.height(10.dp))

            // 近 7 日学习活跃度迷你柱状图
            SevenDayActivityBars(sevenDays)

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Hud.Line)
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "总斩杀率 $pct%",
                    color = Hud.Amber,
                    fontFamily = Hud.Mono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "解说 ${stats.commentaryCount} · 报点 ${stats.calloutCount} · 战队 ${stats.teamCount}",
                    color = Hud.TextSecondary,
                    fontSize = 10.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniLevelBar(
                    label = "CET-4",
                    done = stats.cet4Killed,
                    total = stats.cet4Total,
                    color = Hud.CtBlue,
                    modifier = Modifier.weight(1f),
                )
                MiniLevelBar(
                    label = "CET-6",
                    done = stats.cet6Killed,
                    total = stats.cet6Total,
                    color = Hud.Amber,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DailyStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Hud.Bg)
            .border(1.dp, Hud.Line, RoundedCornerShape(7.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = valueColor,
            fontFamily = Hud.Mono,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Hud.TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun SevenDayActivityBars(days: List<DailyStudyRecord>) {
    val maxVal = (days.maxOfOrNull { it.studiedCount } ?: 1).coerceAtLeast(1)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(Hud.Bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                        .height(26.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.56f)
                            .height((4 + 22 * frac).dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(
                                when {
                                    rec.studiedCount == 0 -> Hud.Line
                                    isToday -> Hud.Amber
                                    else -> Hud.CtBlue
                                }
                            )
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isToday) "今" else rec.dateIso.takeLast(2),
                    color = if (isToday) Hud.Amber else Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MiniLevelBar(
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
            Text(label, color = color, fontFamily = Hud.Mono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("$done/$total", color = Hud.TextSecondary, fontFamily = Hud.Mono, fontSize = 10.sp)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Hud.Line)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(5.dp)
                    .background(color)
            )
        }
    }
}

@Composable
private fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Hud.Card)
            .border(1.dp, Hud.Line, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, null, tint = Hud.TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = Hud.TextSecondary, fontSize = 12.5.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = Hud.TextPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(Hud.Amber),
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

@Composable
private fun BankWordRow(
    entry: WordEntry,
    status: MasteryStatus,
    onSpeak: () -> Unit,
    onClick: () -> Unit,
) {
    val accent = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Hud.Line
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(Hud.Card)
            .border(1.dp, Hud.Line, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(74.dp)
                .background(accent)
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = entry.word.word,
                    color = Hud.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = entry.word.phonetic,
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                )
                CategoryBadge(entry.word.category)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${entry.word.pos} ${entry.word.meaning}",
                color = Hud.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${entry.scene.year} · ${entry.scene.event} · ${entry.scene.player} · ${entry.scene.map}",
                color = Hud.CtBlue.copy(alpha = 0.85f),
                fontFamily = Hud.Mono,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onSpeak) {
            Icon(
                Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "发音",
                tint = Hud.Amber.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
