package com.csvocab.app.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.ProgressStore
import com.csvocab.app.data.SceneRepository
import com.csvocab.app.data.SharedPrefsProgressStore
import com.csvocab.app.data.StudyStats
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordEntry

/**
 * 纯 Kotlin 核心状态机（抽离以便 JUnit 直接测试，不依赖 Android Runtime）
 */
class VocabStateHolder(
    val scenes: List<HighlightScene>,
    private val store: ProgressStore,
) {
    val allWords: List<WordEntry> = scenes
        .flatMap { scene -> scene.words.map { WordEntry(it, scene) } }
        .distinctBy { it.word.word.lowercase() }

    var currentIndex by mutableIntStateOf(
        store.getCurrentIndex().coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
    )
        private set

    val sceneStatus = mutableStateMapOf<String, MasteryStatus>()
    val wordStatus = mutableStateMapOf<String, MasteryStatus>()

    init {
        scenes.forEach { scene ->
            store.getSceneStatus(scene.id)?.let { sceneStatus[scene.id] = it }
        }
        allWords.forEach { entry ->
            store.getWordStatus(entry.word.word)?.let {
                wordStatus[entry.word.word.lowercase()] = it
            }
        }
    }

    val currentScene: HighlightScene? get() = scenes.getOrNull(currentIndex)

    fun next() {
        if (scenes.isEmpty()) return
        goTo((currentIndex + 1) % scenes.size)
    }

    fun previous() {
        if (scenes.isEmpty()) return
        goTo((currentIndex - 1 + scenes.size) % scenes.size)
    }

    fun goTo(index: Int) {
        if (scenes.isEmpty()) return
        currentIndex = index.coerceIn(0, scenes.size - 1)
        store.setCurrentIndex(currentIndex)
    }

    fun goToSceneById(sceneId: String): Boolean {
        val idx = scenes.indexOfFirst { it.id == sceneId }
        if (idx < 0) return false
        goTo(idx)
        return true
    }

    /** 名场面级别标记：斩杀/残局 会同步应用到该场景下的所有核心词 */
    fun markScene(scene: HighlightScene, status: MasteryStatus) {
        sceneStatus[scene.id] = status
        scene.words.forEach { w -> wordStatus[w.word.lowercase()] = status }
        store.setSceneAndWordsStatus(scene.id, scene.words.map { it.word }, status)
    }

    /** 单词级别标记：同时自动推导所属场景状态（全部斩杀→场景斩杀，含残局→场景残局） */
    fun markWord(word: VocabWord, status: MasteryStatus) {
        val key = word.word.lowercase()
        wordStatus[key] = status
        store.setWordStatus(word.word, status)

        val owner = scenes.firstOrNull { s ->
            s.words.any { it.word.equals(word.word, ignoreCase = true) }
        } ?: return
        val statuses = owner.words.map { statusOf(it) }
        when {
            statuses.all { it == MasteryStatus.KILLED } -> {
                sceneStatus[owner.id] = MasteryStatus.KILLED
                store.setSceneStatus(owner.id, MasteryStatus.KILLED)
            }
            statuses.any { it == MasteryStatus.CLUTCH } -> {
                sceneStatus[owner.id] = MasteryStatus.CLUTCH
                store.setSceneStatus(owner.id, MasteryStatus.CLUTCH)
            }
        }
    }

    fun statusOf(word: VocabWord): MasteryStatus =
        wordStatus[word.word.lowercase()] ?: MasteryStatus.NEW

    fun sceneOf(word: VocabWord): HighlightScene? =
        allWords.firstOrNull { it.word.word.equals(word.word, ignoreCase = true) }?.scene

    fun computeStats(): StudyStats {
        var killed = 0
        var clutch = 0
        var cet4Total = 0
        var cet4Killed = 0
        var cet6Total = 0
        var cet6Killed = 0

        allWords.forEach { entry ->
            val st = statusOf(entry.word)
            if (st == MasteryStatus.KILLED) killed++
            if (st == MasteryStatus.CLUTCH) clutch++
            when (entry.word.level) {
                CetLevel.CET4 -> {
                    cet4Total++
                    if (st == MasteryStatus.KILLED) cet4Killed++
                }
                CetLevel.CET6 -> {
                    cet6Total++
                    if (st == MasteryStatus.KILLED) cet6Killed++
                }
            }
        }
        return StudyStats(
            totalWords = allWords.size,
            killedWords = killed,
            clutchWords = clutch,
            cet4Total = cet4Total,
            cet4Killed = cet4Killed,
            cet6Total = cet6Total,
            cet6Killed = cet6Killed,
        )
    }
}

class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val state: VocabStateHolder = VocabStateHolder(
        scenes = SceneRepository.load(app),
        store = SharedPrefsProgressStore(app),
    )
}
