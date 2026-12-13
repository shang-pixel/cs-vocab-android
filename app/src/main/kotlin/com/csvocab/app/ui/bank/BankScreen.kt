package com.csvocab.app.ui.bank

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.StudyStats
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordEntry
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.ScreenHeader
import com.csvocab.app.viewmodel.VocabStateHolder

enum class BankFilter(val label: String) {
    CLUTCH("残局错题"),
    ALL("全部词库"),
    KILLED("已斩杀"),
}

enum class LevelFilter(val label: String) {
    ALL("全部等级"),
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
    var levelFilter by rememberSaveable { mutableStateOf(LevelFilter.ALL) }
    var query by rememberSaveable { mutableStateOf("") }

    val stats = state.computeStats()
    val trimmed = query.trim()

    val filtered = state.allWords.filter { entry ->
        val statusMatch = when (filter) {
            BankFilter.CLUTCH -> state.statusOf(entry.word) == MasteryStatus.CLUTCH
            BankFilter.KILLED -> state.statusOf(entry.word) == MasteryStatus.KILLED
            BankFilter.ALL -> true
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
            entry.scene.map.contains(trimmed, ignoreCase = true)
        statusMatch && levelMatch && queryMatch
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        ScreenHeader(title = "错题 / 词库", tag = "ARMORY")
        Spacer(Modifier.height(10.dp))

        // 战绩统计 HUD 面板
        ArmoryStatsCard(stats = stats)
        Spacer(Modifier.height(10.dp))

        // 战术搜索框
        SearchBar(
            value = query,
            onValueChange = { query = it },
            placeholder = "搜索单词 / 释义 / 选手 / 地图...",
        )
        Spacer(Modifier.height(8.dp))

        // 状态筛选条
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BankFilter.entries.forEach { f ->
                val count = when (f) {
                    BankFilter.CLUTCH -> stats.clutchWords
                    BankFilter.KILLED -> stats.killedWords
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

        // 四六级等级切换
        Row(
            Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LevelFilter.entries.forEach { lf ->
                val selected = levelFilter == lf
                Text(
                    text = lf.label,
                    color = if (selected) Hud.TextPrimary else Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) Hud.CtBlue.copy(alpha = 0.28f) else Hud.Card)
                        .border(
                            1.dp,
                            if (selected) Hud.CtBlue else Hud.Line,
                            RoundedCornerShape(4.dp),
                        )
                        .clickable { levelFilter = lf }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyState(
                when {
                    trimmed.isNotEmpty() -> "未找到与「$trimmed」匹配的词汇"
                    filter == BankFilter.CLUTCH -> "暂无残局错题\n在名场面页或刷词页点击「残局」即可加入复习"
                    else -> "还没有已斩杀的词汇，先去名场面交火吧"
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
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
}

@Composable
private fun ArmoryStatsCard(stats: StudyStats) {
    val pct = (stats.masteryRatio * 100).toInt()
    Surface(
        color = Hud.Card,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Hud.Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "MASTERY // 词汇斩杀率",
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 10.sp,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$pct%",
                            color = Hud.Amber,
                            fontFamily = Hud.Mono,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${stats.killedWords}/${stats.totalWords} 词已斩杀 · ${stats.clutchWords} 残局",
                            color = Hud.TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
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
private fun MiniLevelBar(
    label: String,
    done: Int,
    total: Int,
    color: androidx.compose.ui.graphics.Color,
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
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = Hud.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = Hud.TextSecondary, fontSize = 13.sp)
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
        MasteryStatus.KILLED -> Hud.Amber
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Hud.Line
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Hud.Card)
            .border(1.dp, Hud.Line, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(68.dp)
                .background(accent)
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.word.word,
                    color = Hud.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = entry.word.phonetic,
                    color = Hud.TextSecondary,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = entry.word.level.shortLabel,
                    color = if (entry.word.level == CetLevel.CET4) Hud.CtBlue else Hud.Amber,
                    fontFamily = Hud.Mono,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "${entry.word.pos} ${entry.word.meaning}",
                color = Hud.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${entry.scene.event} · ${entry.scene.player} · ${entry.scene.map}",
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
