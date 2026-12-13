package com.csvocab.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.HudCornerBrackets

/**
 * CS2 战术雷达风格名场面视觉截图画布：
 * 依据不同竞技地图（Mirage / Inferno / Nuke / Anubis / Ancient / Dust2 / Overpass）
 * 动态渲染专属地形氛围色、战术网格、狙击准星与报点坐标，用于闪卡正面截图区与视频回放占位。
 */
@Composable
fun TacticalSceneArtwork(
    scene: HighlightScene,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = mapAtmosphere(scene.map)
    Box(
        modifier = modifier.background(
            Brush.radialGradient(
                colors = listOf(palette.first, palette.second, Color(0xFF0B0E13)),
            )
        )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val gridColor = palette.third.copy(alpha = 0.14f)
            val step = (if (compact) 22.dp else 28.dp).toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }

            // 雷达扫描同心圆 + 战术包点方块
            val cx = size.width * 0.56f
            val cy = size.height * 0.48f
            val outerR = size.minDimension * 0.36f
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            drawCircle(
                color = palette.third.copy(alpha = 0.25f),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx(), pathEffect = dash),
            )
            // 包点框线
            val siteSize = outerR * 0.72f
            drawRect(
                color = Hud.Amber.copy(alpha = 0.12f),
                topLeft = Offset(cx - siteSize / 2f, cy - siteSize / 2f),
                size = Size(siteSize, siteSize),
            )
            drawRect(
                color = Hud.Amber.copy(alpha = 0.45f),
                topLeft = Offset(cx - siteSize / 2f, cy - siteSize / 2f),
                size = Size(siteSize, siteSize),
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // 中心狙击十字准星
            val r = (if (compact) 16.dp else 22.dp).toPx()
            val gap = 5.dp.toPx()
            val cross = Hud.Amber.copy(alpha = 0.7f)
            drawCircle(cross.copy(alpha = 0.28f), radius = r, center = Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
            drawLine(cross, Offset(cx - r - 7.dp.toPx(), cy), Offset(cx - gap, cy), 1.5.dp.toPx())
            drawLine(cross, Offset(cx + gap, cy), Offset(cx + r + 7.dp.toPx(), cy), 1.5.dp.toPx())
            drawLine(cross, Offset(cx, cy - r - 7.dp.toPx()), Offset(cx, cy - gap), 1.5.dp.toPx())
            drawLine(cross, Offset(cx, cy + gap), Offset(cx, cy + r + 7.dp.toPx()), 1.5.dp.toPx())
            drawCircle(Hud.TRed.copy(alpha = 0.85f), radius = 2.5.dp.toPx(), center = Offset(cx, cy))
        }

        HudCornerBrackets(Modifier.fillMaxSize())

        // 左上角：时代标签 + 武器
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = scene.eraTag,
                color = if (scene.eraTag == "CS2") Color(0xFF1A1206) else Hud.TextPrimary,
                fontFamily = Hud.Mono,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (scene.eraTag == "CS2") Hud.Amber else Hud.CtBlue.copy(alpha = 0.7f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "● ${scene.weapon}",
                color = Hud.Amber,
                fontFamily = Hud.Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        // 左下角：地图 + 报点区域 + 赛事名场面标识
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val zoneText = if (scene.calloutZone.isNotBlank()) {
                "${scene.map.uppercase()} // ${scene.calloutZone}"
            } else {
                "HLTV GOTV // ${scene.map.uppercase()}"
            }
            Text(
                text = zoneText,
                color = palette.third,
                fontFamily = Hud.Mono,
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${scene.player} · ${scene.event}",
                color = Hud.TextPrimary,
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // 右下角年份水印
        Text(
            text = "${scene.year}",
            color = Hud.TextPrimary.copy(alpha = 0.22f),
            fontFamily = Hud.Mono,
            fontSize = if (compact) 18.sp else 22.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

private fun mapAtmosphere(map: String): Triple<Color, Color, Color> = when (map.lowercase()) {
    "mirage" -> Triple(Color(0xFF2E2419), Color(0xFF161310), Color(0xFFE0A458))
    "inferno" -> Triple(Color(0xFF311D1B), Color(0xFF171112), Color(0xFFE3785B))
    "nuke" -> Triple(Color(0xFF182636), Color(0xFF0E141C), Color(0xFF6B93D6))
    "anubis" -> Triple(Color(0xFF192B2C), Color(0xFF0F1618), Color(0xFF52B5AA))
    "ancient" -> Triple(Color(0xFF192A20), Color(0xFF0E1612), Color(0xFF5DBE86))
    "dust2" -> Triple(Color(0xFF322719), Color(0xFF17130E), Color(0xFFE8BA6A))
    "overpass" -> Triple(Color(0xFF222530), Color(0xFF12141A), Color(0xFF8AA0C8))
    else -> Triple(Color(0xFF1F2735), Color(0xFF0D1015), Hud.CtBlue)
}
