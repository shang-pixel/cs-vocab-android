package com.csvocab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.csvocab.app.ui.theme.CsHudTheme
import com.csvocab.app.ui.theme.EmptyState
import com.csvocab.app.ui.theme.Hud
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
    Listen("名场面精听", Icons.Filled.Headphones),
    Drill("战术刷词", Icons.Filled.GpsFixed),
    Bank("错题/词库", Icons.AutoMirrored.Filled.MenuBook),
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

    Scaffold(
        containerColor = Hud.Bg,
        bottomBar = { HudNavigationBar(selected = tab, onSelect = { tab = it }) },
    ) { innerPadding ->
        Box(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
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
        }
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

@Composable
fun HudNavigationBar(selected: HudTab, onSelect: (HudTab) -> Unit) {
    Column {
        HorizontalDivider(thickness = 1.dp, color = Hud.Amber.copy(alpha = 0.25f))
        NavigationBar(containerColor = Hud.Card, tonalElevation = 0.dp) {
            HudTab.entries.forEach { t ->
                NavigationBarItem(
                    selected = t == selected,
                    onClick = { onSelect(t) },
                    icon = { Icon(t.icon, contentDescription = t.label) },
                    label = {
                        Text(
                            text = t.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Hud.Amber,
                        selectedTextColor = Hud.Amber,
                        indicatorColor = Hud.Amber.copy(alpha = 0.16f),
                        unselectedIconColor = Hud.TextSecondary,
                        unselectedTextColor = Hud.TextSecondary,
                    ),
                )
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
