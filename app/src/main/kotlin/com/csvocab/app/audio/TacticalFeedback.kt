package com.csvocab.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.csvocab.app.R

/**
 * 战术音效与震动反馈控制器：
 * - 使用 SoundPool 加载并播放 res/raw/headshot.mp3 爆头提示音（可替换为任意自定义 MP3）
 * - 选对时触发清脆轻微震动，选错时触发较强的双段警示震动
 */
class TacticalFeedbackController(context: Context) {

    private val appContext = context.applicationContext
    private var soundPool: SoundPool? = null
    private var headshotSoundId: Int = 0
    @Volatile
    private var soundReady: Boolean = false

    init {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0 && sampleId == headshotSoundId) {
                    soundReady = true
                }
            }
            // 加载 res/raw/headshot.mp3 爆头音效
            headshotSoundId = pool.load(appContext, R.raw.headshot, 1)
            soundPool = pool
        }
    }

    /** 听解说填空答对：轻震动 + SoundPool 播放爆头音效 */
    fun onCorrectHeadshot() {
        if (soundReady && headshotSoundId != 0) {
            soundPool?.play(headshotSoundId, 0.92f, 0.92f, 1, 0, 1.0f)
        }
        vibrate(VibrationEffect.createOneShot(34L, 115))
    }

    /** 听解说填空答错：较强双段震动反馈 */
    fun onWrongMiss() {
        val pattern = longArrayOf(0L, 75L, 45L, 115L)
        val amplitudes = intArrayOf(0, 210, 0, 245)
        vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
    }

    /** 卡片翻转/斩杀等轻量交互震动 */
    fun onLightTap() {
        vibrate(VibrationEffect.createOneShot(18L, 80))
    }

    private fun vibrate(effect: VibrationEffect) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(effect)
            }
        }
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        soundReady = false
    }
}

data class TacticalFeedbackActions(
    val onCorrectHeadshot: () -> Unit = {},
    val onWrongMiss: () -> Unit = {},
    val onLightTap: () -> Unit = {},
)

@Composable
fun rememberTacticalFeedback(): TacticalFeedbackActions {
    if (LocalInspectionMode.current) return remember { TacticalFeedbackActions() }
    val context = LocalContext.current
    val controller = remember(context) { TacticalFeedbackController(context) }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return remember(controller) {
        TacticalFeedbackActions(
            onCorrectHeadshot = controller::onCorrectHeadshot,
            onWrongMiss = controller::onWrongMiss,
            onLightTap = controller::onLightTap,
        )
    }
}
