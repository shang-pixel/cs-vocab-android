package com.csvocab.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.WordCategory

/**
 * CS2 暗黑液态玻璃设计令牌（Apple iOS 26 Liquid Glass × Linear 克制深空美学）
 */
object Hud {
    // 深空黑曜石基底
    val Bg = Color(0xFF06080E)
    val BgMid = Color(0xFF0A0F1A)
    val BgDeep = Color(0xFF04060B)

    // 半透明液态玻璃层底色
    val Card = Color(0xFF151B28)
    val CardHigh = Color(0xFF1E2638)
    val GlassTop = Color(0xFF2B354D)
    val GlassBottom = Color(0xFF121724)
    val GlassElevatedTop = Color(0xFF34405C)
    val GlassElevatedBottom = Color(0xFF141A29)

    // 品牌与语义色（克制发光，杜绝廉价高饱和框线）
    val Amber = Color(0xFFE5A93B)
    val AmberBright = Color(0xFFF6C86E)
    val CtBlue = Color(0xFF6BA5FF)
    val IndigoGlow = Color(0xFF6C6BFF)
    val TRed = Color(0xFFFF5E57)
    val SuccessGreen = Color(0xFF34D37B)

    // 文本层级
    val TextPrimary = Color(0xFFF3F5FA)
    val TextSecondary = Color(0xFF94A1B8)
    val TextTertiary = Color(0xFF616E87)

    // 极细玻璃分隔线与镜面高光
    val Line = Color(0x18FFFFFF)
    val SpecularTop = Color(0x52FFFFFF)
    val SpecularMid = Color(0x1EFFFFFF)
    val PrismCool = Color(0x457CC4FF)
    val PrismWarm = Color(0x38F5C469)

    val Mono = FontFamily.Monospace
}

private val HudColorScheme = darkColorScheme(
    primary = Hud.Amber,
    onPrimary = Color(0xFF171005),
    primaryContainer = Hud.Amber.copy(alpha = 0.18f),
    onPrimaryContainer = Hud.AmberBright,
    secondary = Hud.CtBlue,
    onSecondary = Color(0xFF061124),
    secondaryContainer = Hud.CtBlue.copy(alpha = 0.20f),
    onSecondaryContainer = Hud.TextPrimary,
    background = Hud.Bg,
    onBackground = Hud.TextPrimary,
    surface = Hud.Bg,
    onSurface = Hud.TextPrimary,
    surfaceVariant = Hud.Card,
    onSurfaceVariant = Hud.TextSecondary,
    surfaceContainerLowest = Hud.BgDeep,
    surfaceContainerLow = Hud.Bg,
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

/** 极简大标题页眉（Apple HIG / Linear 级留白与字号层级） */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Hud.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = Hud.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

/** 柔和无框液态玻璃胶囊标签：四六级等级 */
@Composable
fun LevelBadge(level: CetLevel, compact: Boolean = false) {
    val accent = if (level == CetLevel.CET4) Hud.CtBlue else Hud.AmberBright
    Text(
        text = if (compact) level.shortLabel else level.label,
        color = accent,
        fontFamily = if (compact) Hud.Mono else FontFamily.Default,
        fontSize = if (compact) 10.5.sp else 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** 柔和无框液态玻璃胶囊标签：来源维度（解说 / 地图报点 / 战队名） */
@Composable
fun CategoryBadge(category: WordCategory) {
    val accent = when (category) {
        WordCategory.COMMENTARY -> Hud.AmberBright
        WordCategory.CALLOUT -> Hud.CtBlue
        WordCategory.TEAM -> Hud.SuccessGreen
    }
    Text(
        text = category.label,
        color = accent,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** 带微光状态点的柔和胶囊标签：掌握状态 */
@Composable
fun StatusBadge(status: MasteryStatus) {
    val accent = when (status) {
        MasteryStatus.KILLED -> Hud.SuccessGreen
        MasteryStatus.CLUTCH -> Hud.CtBlue
        MasteryStatus.NEW -> Hud.TextSecondary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = status.shortLabel,
            color = accent,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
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
