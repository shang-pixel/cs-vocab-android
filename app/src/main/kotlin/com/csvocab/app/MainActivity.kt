package com.csvocab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.csvocab.app.audio.TacticalFeedbackActions
import com.csvocab.app.audio.rememberTacticalFeedback
import com.csvocab.app.audio.rememberWordTts
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.VocabWord
import com.csvocab.app.ui.bank.BankScreen
import com.csvocab.app.ui.components.WordDetailBottomSheet
import com.csvocab.app.ui.drill.DrillScreen
import com.csvocab.app.ui.listen.ListenScreen
import com.csvocab.app.ui.theme.AmbientGlassCanvas
import com.csvocab.app.ui.theme.CsHudTheme
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.ui.theme.LiquidGlassSurface
import com.csvocab.app.ui.theme.LiquidGlassVariant
import com.csvocab.app.viewmodel.VocabStateHolder
import com.csvocab.app.viewmodel.VocabViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 强制深色沉浸式系统栏
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            CsHudTheme {
                val vm: VocabViewModel = viewModel()
                val player = rememberExoPlayer()
                val speak = rememberWordTts()
                val feedback = rememberTacticalFeedback()
                CsVocabShell(
                    state = vm.state,
                    player = player,
                    feedback = feedback,
                    onSpeak = speak,
                )
            }
        }
    }
}

enum class HudTab(val label: String, val icon: ImageVector) {
    Listen("名场面", Icons.Filled.Headphones),
    Drill("战术刷词", Icons.Filled.GpsFixed),
    Bank("词库", Icons.AutoMirrored.Filled.MenuBook),
}

@Composable
fun CsVocabShell(
    state: VocabStateHolder,
    player: ExoPlayer?,
    feedback: TacticalFeedbackActions,
    onSpeak: (String) -> Unit,
    initialTab: HudTab = HudTab.Listen,
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var sheetWord by remember { mutableStateOf<VocabWord?>(null) }
    var replayJumpToken by remember { mutableIntStateOf(0) }

    val jumpToOriginalClip: (HighlightScene) -> Unit = { scene ->
        state.goToSceneById(scene.id)
        replayJumpToken++
        tab = HudTab.Listen
    }

    AmbientGlassCanvas(mapName = state.currentScene?.map) {
        if (state.scenes.isEmpty()) {
            EmptyState("未能加载 assets/scenes.json")
        } else {
            when (tab) {
                HudTab.Listen -> ListenScreen(
                    state = state,
                    player = player,
                    replayJumpToken = replayJumpToken,
                    onSpeak = onSpeak,
                    onWordClick = { sheetWord = it },
                )

                HudTab.Drill -> DrillScreen(
                    state = state,
                    player = player,
                    feedback = feedback,
                    onSpeak = onSpeak,
                    onWatchOriginalClip = jumpToOriginalClip,
                )

                HudTab.Bank -> BankScreen(
                    state = state,
                    onSpeak = onSpeak,
                    onWordClick = { sheetWord = it },
                )
            }
        }

        // 底部柔和渐隐层，让内容优雅滑入悬浮液态玻璃胶囊下方
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color(0xBB05070D),
                        1.0f to Color(0xEE05070D),
                    )
                )
        )

        // Apple iOS 26 风格悬浮液态玻璃胶囊底栏
        FloatingLiquidGlassDock(
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }

    sheetWord?.let { word ->
        WordDetailBottomSheet(
            word = word,
            status = state.statusOf(word),
            sourceScene = state.sceneOf(word),
            onSpeak = onSpeak,
            onMark = { state.markWord(word, it) },
            onJumpToScene = if (tab != HudTab.Listen) {
                { scene ->
                    sheetWord = null
                    jumpToOriginalClip(scene)
                }
            } else {
                null
            },
            onDismiss = { sheetWord = null },
        )
    }
}

/**
 * Apple iOS 26 悬浮液态玻璃导航胶囊（带弹簧滑动高亮玻璃指示器）
 */
@Composable
fun FloatingLiquidGlassDock(
    selected: HudTab,
    onSelect: (HudTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = HudTab.entries
    val activeIdx = tabs.indexOf(selected).coerceAtLeast(0)

    LiquidGlassSurface(
        variant = LiquidGlassVariant.Dock,
        cornerRadius = 30.dp,
        elevation = 24.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIdx,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "dock_indicator_slide",
            )

            // 滑动液态玻璃高亮胶囊指示器
            Box(
                Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            0.0f to Hud.Amber.copy(alpha = 0.28f),
                            1.0f to Hud.Amber.copy(alpha = 0.14f),
                        )
                    )
            )

            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selected
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) { onSelect(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) Hud.AmberBright else Hud.TextSecondary.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (isSelected) Hud.AmberBright else Hud.TextSecondary.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun rememberExoPlayer(): ExoPlayer {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.release()
        }
    }
    return player
}
