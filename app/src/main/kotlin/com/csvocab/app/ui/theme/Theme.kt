package com.csvocab.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.WordCategory

/** CS2 暗黑战术 HUD 强制深色配色表 */
object Hud {
    val Bg = Color(0xFF12151A)
    val Card = Color(0xFF1B2028)
    val CardHigh = Color(0xFF232A35)
    val Amber = Color(0xFFDE9B35)
    val CtBlue = Color(0xFF5D79AE)
    val TRed = Color(0xFFC9483C)
    val SuccessGreen = Color(0xFF38B26E)
    val TextPrimary = Color(0xFFE6E8EB)
    val TextSecondary = Color(0xFF8B94A3)
    val Line = Color(0xFF2A313C)
    val Mono = FontFamily.Monospace
}

private val HudColorScheme = darkColorScheme(
    primary = Hud.Amber,
    onPrimary = Color(0xFF1A1206),
    primaryContainer = Hud.Amber.copy(alpha = 0.18f),
    onPrimaryContainer = Hud.Amber,
    secondary = Hud.CtBlue,
    onSecondary = Color.White,
    secondaryContainer = Hud.CtBlue.copy(alpha = 0.22f),
    onSecondaryContainer = Hud.TextPrimary,
    background = Hud.Bg,
    onBackground = Hud.TextPrimary,
    surface = Hud.Bg,
    onSurface = Hud.TextPrimary,
    surfaceVariant = Hud.Card,
    onSurfaceVariant = Hud.TextSecondary,
    surfaceContainerLowest = Hud.Bg,
    surfaceContainerLow = Hud.Card,
    surfaceContainer = Hud.Card,
    surfaceContainerHigh = Hud.CardHigh,
    surfaceContainerHighest = Hud.CardHigh,
    outline = Hud.Line,
    outlineVariant = Hud.Line,
    error = Hud.TRed,
)

@Composable
fun CsHudTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HudColorScheme, content = content)
}

@Composable
fun ScreenHeader(
    title: String,
    tag: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 4.dp, height = 20.dp)
                .background(Hud.Amber)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = Hud.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = tag,
            color = Hud.TextSecondary,
            fontFamily = Hud.Mono,
            fontSize = 11.sp,
        )
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun LevelBadge(level: CetLevel, compact: Boolean = false) {
    val c = if (level == CetLevel.CET4) Hud.CtBlue else Hud.Amber
    Text(
        text = if (compact) level.shortLabel else level.label,
        color = c,
        fontFamily = if (compact) Hud.Mono else FontFamily.Default,
        fontSize = if (compact) 10.sp else 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(c.copy(alpha = 0.15f))
            .border(1.dp, c.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun CategoryBadge(category: WordCategory) {
    val color = when (category) {
        WordCategory.COMMENTARY -> Hud.Amber
        WordCategory.CALLOUT -> Hud.CtBlue
        WordCategory.TEAM -> Hud.SuccessGreen
    }
    Text(
        text = category.label,
        color = color,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun StatusBadge(status: MasteryStatus) {
    val c = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Hud.TextSecondary
    }
    Text(
        text = status.shortLabel,
        color = c,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(c.copy(alpha = 0.14f))
            .border(1.dp, c.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            color = Hud.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
    }
}

/** 视频区四角的 CS2 战术 HUD 取景框 */
@Composable
fun HudCornerBrackets(modifier: Modifier = Modifier) {
    Canvas(modifier.padding(6.dp)) {
        val len = 14.dp.toPx()
        val sw = 2.dp.toPx()
        val c = Hud.Amber.copy(alpha = 0.85f)
        val w = size.width
        val h = size.height
        drawLine(c, Offset(0f, 0f), Offset(len, 0f), sw)
        drawLine(c, Offset(0f, 0f), Offset(0f, len), sw)
        drawLine(c, Offset(w, 0f), Offset(w - len, 0f), sw)
        drawLine(c, Offset(w, 0f), Offset(w, len), sw)
        drawLine(c, Offset(0f, h), Offset(len, h), sw)
        drawLine(c, Offset(0f, h), Offset(0f, h - len), sw)
        drawLine(c, Offset(w, h), Offset(w - len, h), sw)
        drawLine(c, Offset(w, h), Offset(w, h - len), sw)
    }
}
