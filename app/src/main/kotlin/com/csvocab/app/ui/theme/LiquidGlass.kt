package com.csvocab.app.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 原生 Jetpack Compose 暗黑液态玻璃引擎（灵感源自 Apple iOS 26 & deepika-builds/liquid-glass）
 *
 * 光学配方：
 * 1. 动态多点径向环境光画布（AmbientGlassCanvas）：在深空黑曜石基底后方渲染克制的地图氛围光，
 *    为前景半透明液态玻璃提供真实可透射与折射的光源层次。
 * 2. Android 13+（API 33+）AGSL RuntimeShader 边缘折射与色散光边：
 *    仅在玻璃外缘频带产生微弱凸透镜折光、顶边镜面高光与极淡棱镜色散（青/琥珀），
 *    同时保持玻璃内部文字 100% 锐利清晰不糊字。
 * 3. API 26–32 及 Compose Preview 无缝降级：
 *    多层半透明深色玻璃梯度 + 顶部镜面高光弧 + 底部柔光回弹 + 微弱环境投影。
 */

private const val AGSL_LIQUID_GLASS_SURFACE = """
uniform float2 uSize;
uniform float uRadius;
uniform float4 uTopTint;
uniform float4 uBottomTint;
uniform float4 uAccent;
uniform float uIntensity;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0));
    float2 halfSize = uSize * 0.5;
    float2 p = fragCoord - halfSize;
    float r = min(uRadius, min(halfSize.x, halfSize.y));
    float d = sdRoundRect(p, halfSize, r);

    // 内部渐变玻璃基底（保持高对比度与可读性）
    float diag = clamp(uv.x * 0.25 + uv.y * 0.85, 0.0, 1.0);
    float4 col = mix(uTopTint, uBottomTint, diag);

    // 液态玻璃边缘弯折带（仅作用于边缘 ~14px，绝不干扰中心文字）
    float edgeDist = clamp(-d, 0.0, 32.0);
    float rimBand = exp(-edgeDist * 0.17);
    float fineRim = exp(-edgeDist * 0.95);

    // 顶部入射镜面高光（模拟 iOS 26 顶部强折光唇边）
    float topLight = pow(clamp(1.0 - uv.y * 2.1, 0.0, 1.0), 1.8) * rimBand;
    // 底部柔和环境回弹光
    float bottomBounce = pow(clamp((uv.y - 0.58) * 2.4, 0.0, 1.0), 1.7) * rimBand * 0.35;

    // 极淡棱镜色散（左上微蓝青、右下微暖琥珀，对应 liquid-glass.js chroma 配方）
    float3 prismCool = float3(0.46, 0.76, 1.0) * pow(clamp(1.0 - uv.x * 1.15, 0.0, 1.0), 1.6) * fineRim * 0.16 * uIntensity;
    float3 prismWarm = float3(0.96, 0.76, 0.42) * pow(clamp(uv.x * 1.15, 0.0, 1.0), 1.6) * fineRim * 0.14 * uIntensity;

    // 顶部柔和微弱玻璃透光面光晕
    float sheen = exp(-length(uv - float2(0.28, 0.08)) * 2.5) * 0.09 * uIntensity;

    float3 rgb = col.rgb
        + float3(1.0) * (topLight * 0.22 * uIntensity + bottomBounce * 0.08 + sheen)
        + uAccent.rgb * (rimBand * 0.10 * uAccent.a)
        + prismCool + prismWarm;

    float alpha = clamp(col.a + fineRim * 0.12, 0.0, 0.96);
    return half4(half3(clamp(rgb, 0.0, 1.0)), half(alpha));
}
"""

enum class LiquidGlassVariant {
    /** 标准内容卡片 */
    Default,
    /** 视觉焦点卡片（闪卡、主解说卡、统计 Hero） */
    Elevated,
    /** 悬浮底部导航胶囊 */
    Dock,
    /** 轻盈小胶囊按钮与筛选器 */
    Pill,
}

/** 地图驱动的环境光主题色（为前景玻璃提供克制而深邃的底层光池） */
data class AmbientPalette(
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val accentGlow: Color,
)

fun ambientPaletteForMap(mapName: String?): AmbientPalette = when (mapName?.lowercase()) {
    "mirage", "dust2", "anubis" -> AmbientPalette(
        primaryGlow = Color(0xFF246BFD),   // 深空战术蓝
        secondaryGlow = Color(0xFFDE9B35), // 荒漠暖琥珀
        accentGlow = Color(0xFF5E5CE6),    // 幽微靛紫
    )
    "inferno" -> AmbientPalette(
        primaryGlow = Color(0xFFE0822E),   // 炼狱暖焰橙
        secondaryGlow = Color(0xFF3366FF), // 冷静深海蓝
        accentGlow = Color(0xFF5856D6),    // 暮色紫
    )
    "nuke", "cache", "overpass" -> AmbientPalette(
        primaryGlow = Color(0xFF1E7BFF),   // 核子冷钴蓝
        secondaryGlow = Color(0xFF28C780), // 战术翡翠光
        accentGlow = Color(0xFFDE9B35),    // 温暖琥珀点缀
    )
    else -> AmbientPalette(
        primaryGlow = Color(0xFF1F75FE),
        secondaryGlow = Color(0xFF5E5CE6),
        accentGlow = Color(0xFFDE9B35),
    )
}

/**
 * 全屏深空液态光场背景（对应 cet6-master `.dark .lg-canvas` 氛围配方）：
 * 在深黑基底上铺设克制的径向微光，让液态玻璃产生真实的透光与层次深度。
 */
@Composable
fun AmbientGlassCanvas(
    mapName: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = remember(mapName) { ambientPaletteForMap(mapName) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF060912),
                    0.50f to Color(0xFF090E19),
                    1.0f to Color(0xFF05070D),
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // 左上主冷光
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primaryGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.11f),
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.14f, h * 0.11f),
            )
            // 右上微靛/暖光
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentGlow.copy(alpha = 0.17f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.26f),
                    radius = w * 0.78f,
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.88f, h * 0.26f),
            )
            // 右下深邃冷光
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Hud.SuccessGreen.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(w * 0.80f, h * 0.72f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.80f, h * 0.72f),
            )
            // 左下温润琥珀平衡光
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.secondaryGlow.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.88f),
                    radius = w * 0.75f,
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.18f, h * 0.88f),
            )
        }
        content()
    }
}

/**
 * 暗黑液态玻璃表面容器：
 * - 自动在 Android 13+ 真机上启用 AGSL RuntimeShader 边缘折射与色散光边
 * - 在 API 26–32 与 Compose Preview 中以精细多层高光渐变优雅呈现
 * - 支持可选的弹性按压微缩反馈（Apple 弹簧手感）
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    variant: LiquidGlassVariant = LiquidGlassVariant.Default,
    cornerRadius: Dp = when (variant) {
        LiquidGlassVariant.Dock -> 30.dp
        LiquidGlassVariant.Elevated -> 26.dp
        LiquidGlassVariant.Default -> 22.dp
        LiquidGlassVariant.Pill -> 999.dp
    },
    accentTint: Color = Color.Transparent,
    elevation: Dp = when (variant) {
        LiquidGlassVariant.Dock -> 24.dp
        LiquidGlassVariant.Elevated -> 20.dp
        LiquidGlassVariant.Default -> 12.dp
        LiquidGlassVariant.Pill -> 6.dp
    },
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val isPreview = LocalInspectionMode.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && enabled) 0.976f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "liquid_glass_press",
    )

    val (topTint, bottomTint, rimAlpha, intensity) = remember(variant) {
        when (variant) {
            LiquidGlassVariant.Elevated -> GlassColors(
                top = Color(0xFF2F3A54).copy(alpha = 0.64f),
                bottom = Color(0xFF131826).copy(alpha = 0.80f),
                rimAlpha = 0.34f,
                intensity = 1.15f,
            )
            LiquidGlassVariant.Dock -> GlassColors(
                top = Color(0xFF252D42).copy(alpha = 0.78f),
                bottom = Color(0xFF101420).copy(alpha = 0.90f),
                rimAlpha = 0.36f,
                intensity = 1.2f,
            )
            LiquidGlassVariant.Pill -> GlassColors(
                top = Color(0xFF2E384F).copy(alpha = 0.60f),
                bottom = Color(0xFF181E2D).copy(alpha = 0.74f),
                rimAlpha = 0.26f,
                intensity = 0.85f,
            )
            LiquidGlassVariant.Default -> GlassColors(
                top = Color(0xFF262F44).copy(alpha = 0.58f),
                bottom = Color(0xFF131825).copy(alpha = 0.76f),
                rimAlpha = 0.24f,
                intensity = 0.95f,
            )
        }
    }

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.65f),
            spotColor = if (accentTint != Color.Transparent) {
                accentTint.copy(alpha = 0.32f)
            } else {
                Color.Black.copy(alpha = 0.70f)
            },
        )
        .clip(shape)
        .drawWithCache {
            val radiusPx = if (cornerRadius >= 500.dp) {
                size.minDimension / 2f
            } else {
                cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            }
            val cr = CornerRadius(radiusPx, radiusPx)
            val useAgsl = !isPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

            val agslBrush = if (useAgsl) {
                runCatching {
                    val shader = RuntimeShader(AGSL_LIQUID_GLASS_SURFACE)
                    shader.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    shader.setFloatUniform("uRadius", radiusPx)
                    shader.setFloatUniform("uTopTint", topTint.red, topTint.green, topTint.blue, topTint.alpha)
                    shader.setFloatUniform("uBottomTint", bottomTint.red, bottomTint.green, bottomTint.blue, bottomTint.alpha)
                    shader.setFloatUniform("uAccent", accentTint.red, accentTint.green, accentTint.blue, accentTint.alpha)
                    shader.setFloatUniform("uIntensity", intensity)
                    ShaderBrush(shader)
                }.getOrNull()
            } else {
                null
            }

            // 回退与预览层：与 AGSL 严格一致的多层玻璃填充 + 顶部镜面高光 + 棱镜细边
            val fallbackFill = Brush.linearGradient(
                colors = listOf(topTint, bottomTint),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.3f, size.height),
            )
            val accentOverlay = if (accentTint != Color.Transparent) {
                Brush.radialGradient(
                    colors = listOf(accentTint.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.maxDimension * 0.9f,
                )
            } else {
                null
            }
            val topSheen = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.11f * intensity),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.25f, 0f),
                radius = size.width * 0.75f,
            )
            // 顶部强镜面高光 -> 两侧极淡冷/暖棱镜折光 -> 底部柔光回弹（绝无廉价实心彩框）
            val rimBrush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = rimAlpha),
                0.18f to (if (accentTint != Color.Transparent) {
                    accentTint.copy(alpha = 0.34f)
                } else {
                    Hud.PrismCool.copy(alpha = 0.20f)
                }),
                0.55f to Color.White.copy(alpha = 0.07f),
                0.92f to Hud.PrismWarm.copy(alpha = 0.14f),
                1.0f to Color.White.copy(alpha = 0.16f),
            )
            val strokePx = 1.dp.toPx()

            onDrawBehind {
                if (agslBrush != null) {
                    drawRoundRect(brush = agslBrush, cornerRadius = cr)
                } else {
                    drawRoundRect(brush = fallbackFill, cornerRadius = cr)
                    drawRoundRect(brush = topSheen, cornerRadius = cr)
                }
                if (accentOverlay != null) {
                    drawRoundRect(brush = accentOverlay, cornerRadius = cr)
                }
                // 1px 镜面高光边缘（inset 0.5px 保持边缘晶莹）
                drawRoundRect(
                    brush = rimBrush,
                    topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                    size = Size(
                        (size.width - strokePx).coerceAtLeast(0f),
                        (size.height - strokePx).coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius(
                        (radiusPx - strokePx * 0.5f).coerceAtLeast(0f),
                        (radiusPx - strokePx * 0.5f).coerceAtLeast(0f),
                    ),
                    style = Stroke(width = strokePx),
                )
            }
        }
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                )
            } else {
                m
            }
        }

    Box(modifier = baseModifier, content = content)
}

private data class GlassColors(
    val top: Color,
    val bottom: Color,
    val rimAlpha: Float,
    val intensity: Float,
)
