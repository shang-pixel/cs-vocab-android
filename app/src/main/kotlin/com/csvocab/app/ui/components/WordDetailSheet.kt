package com.csvocab.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.VocabWord
import com.csvocab.app.ui.theme.CategoryBadge
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LevelBadge
import com.csvocab.app.ui.theme.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailBottomSheet(
    word: VocabWord,
    status: MasteryStatus,
    sourceScene: HighlightScene?,
    onSpeak: (String) -> Unit,
    onMark: (MasteryStatus) -> Unit,
    onJumpToScene: ((HighlightScene) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Hud.Card,
        contentColor = Hud.TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Hud.Amber.copy(alpha = 0.6f)) },
    ) {
        WordDetailContent(
            word = word,
            status = status,
            sourceScene = sourceScene,
            onSpeak = onSpeak,
            onMark = onMark,
            onJumpToScene = onJumpToScene,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
        )
    }
}

/** 独立抽离内容体，便于 ModalBottomSheet 与 Compose Preview 复用 */
@Composable
fun WordDetailContent(
    word: VocabWord,
    status: MasteryStatus,
    sourceScene: HighlightScene?,
    onSpeak: (String) -> Unit,
    onMark: (MasteryStatus) -> Unit,
    onJumpToScene: ((HighlightScene) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // 顶部：单词 + 发音按钮
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = word.word,
                color = Hud.Amber,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { onSpeak(word.word) },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Hud.Amber.copy(alpha = 0.14f))
                    .border(1.dp, Hud.Amber.copy(alpha = 0.4f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "朗读单词",
                    tint = Hud.Amber,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 音标 + CET 等级 + 来源维度（解说/报点/战队） + 状态
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text(
                text = word.phonetic,
                color = Hud.TextSecondary,
                fontFamily = Hud.Mono,
                fontSize = 14.sp,
            )
            LevelBadge(word.level, compact = true)
            CategoryBadge(word.category)
            if (status != MasteryStatus.NEW) {
                StatusBadge(status)
            }
        }

        Spacer(Modifier.height(14.dp))

        // 词性与中文释义
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = word.pos,
                color = Hud.CtBlue,
                fontFamily = Hud.Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = word.meaning,
                color = Hud.TextPrimary,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(16.dp))

        // 名场面 / 报点 / 战队联想记忆法
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Hud.Bg)
                .border(1.dp, Hud.Amber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "◆ 名场面联想记忆法",
                    color = Hud.Amber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.weight(1f))
                if (sourceScene != null && onJumpToScene != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Hud.CtBlue.copy(alpha = 0.18f))
                            .border(1.dp, Hud.CtBlue.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .clickable { onJumpToScene(sourceScene) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.PlayCircleOutline,
                            contentDescription = null,
                            tint = Hud.CtBlue,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "一键看原片",
                            color = Hud.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            sourceScene?.let {
                Text(
                    text = "${it.event} · ${it.player} · ${it.map}",
                    color = Hud.CtBlue,
                    fontFamily = Hud.Mono,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = word.memoryTip,
                color = Hud.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
        }

        // 战局例句 + 跟读
        if (word.example.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Hud.CardHigh)
                    .clickable { onSpeak(word.example) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "EXAMPLE // 点击朗读例句",
                        color = Hud.TextSecondary,
                        fontFamily = Hud.Mono,
                        fontSize = 10.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = word.example,
                        color = Hud.TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "朗读例句",
                    tint = Hud.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // 底部双操作：斩杀 / 残局
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { onMark(MasteryStatus.KILLED) },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Hud.Amber,
                    contentColor = Color(0xFF1A1206),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Icon(Icons.Filled.GpsFixed, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("斩杀 · 已掌握", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = { onMark(MasteryStatus.CLUTCH) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Hud.CtBlue),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (status == MasteryStatus.CLUTCH) {
                        Hud.CtBlue.copy(alpha = 0.25f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = Hud.TextPrimary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Icon(
                    Icons.Filled.HourglassBottom,
                    null,
                    tint = Hud.CtBlue,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("残局 · 需复习", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
