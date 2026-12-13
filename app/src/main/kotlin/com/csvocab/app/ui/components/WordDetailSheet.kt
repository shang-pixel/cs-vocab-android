package com.csvocab.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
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
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = Color(0xFF0E1320),
        contentColor = Hud.TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = Color.White.copy(alpha = 0.24f),
                width = 38.dp,
            )
        },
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
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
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
        // 顶部：醒目单词 + 圆形液态玻璃发音钮
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = word.word,
                color = Hud.TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.weight(1f),
            )
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = Hud.Amber,
                onClick = { onSpeak(word.word) },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "朗读单词",
                    tint = Hud.AmberBright,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(20.dp),
                )
            }
        }

        // 音标 + 柔和无框胶囊标签
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(top = 6.dp),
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

        Spacer(Modifier.height(16.dp))

        // 释义主横幅（借鉴 cet6-master 柔和蓝玻璃主释义条）
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Hud.CtBlue.copy(alpha = 0.14f))
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = word.pos,
                    color = Hud.CtBlue,
                    fontFamily = Hud.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = word.meaning,
                    color = Hud.TextPrimary,
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 液态玻璃：名场面 / 报点 / 战队联想记忆法
        LiquidGlassSurface(
            variant = LiquidGlassVariant.Default,
            cornerRadius = 22.dp,
            accentTint = Hud.Amber,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Hud.AmberBright,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "名场面速记点拨",
                        color = Hud.AmberBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    if (sourceScene != null && onJumpToScene != null) {
                        LiquidGlassSurface(
                            variant = LiquidGlassVariant.Pill,
                            accentTint = Hud.CtBlue,
                            onClick = { onJumpToScene(sourceScene) },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                                    text = "看原片",
                                    color = Hud.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                sourceScene?.let {
                    Text(
                        text = "${it.event} · ${it.player} · ${it.map}",
                        color = Hud.TextSecondary,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = word.memoryTip,
                    color = Hud.TextPrimary.copy(alpha = 0.94f),
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                )
            }
        }

        // 战局例句 + 点击朗读
        if (word.example.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Default,
                cornerRadius = 20.dp,
                onClick = { onSpeak(word.example) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "赛场例句 · 点击朗读",
                            color = Hud.TextTertiary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = word.example,
                            color = Hud.TextPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Hud.CtBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "朗读例句",
                            tint = Hud.CtBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // 底部双胶囊操作按钮：斩杀 / 残局
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = Hud.SuccessGreen,
                onClick = { onMark(MasteryStatus.KILLED) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Hud.SuccessGreen.copy(alpha = 0.90f), Color(0xFF22B567)),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GpsFixed, null, tint = Color(0xFF061B0F), modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "斩杀 · 已掌握",
                            color = Color(0xFF061B0F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
            LiquidGlassSurface(
                variant = LiquidGlassVariant.Pill,
                accentTint = if (status == MasteryStatus.CLUTCH) Hud.CtBlue else Color.Transparent,
                onClick = { onMark(MasteryStatus.CLUTCH) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.HourglassBottom,
                        null,
                        tint = Hud.CtBlue,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "残局 · 需复习",
                        color = Hud.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}
