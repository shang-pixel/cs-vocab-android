package com.csvocab.app.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.DailyStudyRecord
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.RoomVocabRepository
import com.csvocab.app.data.SceneRepository
import com.csvocab.app.data.StudyStats
import com.csvocab.app.data.VideoSourceMode
import com.csvocab.app.data.VocabProgressRepository
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.data.WordEntry
import com.csvocab.app.data.local.CsVocabDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 纯 Kotlin 核心状态机：
 * 内存快照即时响应 UI，同时异步写入 Room 数据库（单词掌握状态 + 每日学习统计），
 * 彻底关闭 App 重启后完整恢复。
 */
class VocabStateHolder(
    val scenes: List<HighlightScene>,
    private val repository: VocabProgressRepository,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) {
    val allWords: List<WordEntry> = scenes
        .flatMap { scene -> scene.words.map { WordEntry(it, scene) } }
        .distinctBy { it.word.word.lowercase() }

    var currentIndex by mutableIntStateOf(0)
        private set

    /** 全局偏好的在线原声源（默认 B 站国内直连，可一键切 YouTube） */
    var preferredOnlineSource by androidx.compose.runtime.mutableStateOf(VideoSourceMode.BILIBILI)
        private set

    val sceneStatus = mutableStateMapOf<String, MasteryStatus>()
    val wordStatus = mutableStateMapOf<String, MasteryStatus>()
    val dailyStats = mutableStateMapOf<String, DailyStudyRecord>()
    val videoOverrides = mutableStateMapOf<String, String>()

    init {
        scope.launch(ioDispatcher) {
            val snap = repository.loadSnapshot()
            currentIndex = snap.currentIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
            sceneStatus.putAll(snap.sceneStatuses)
            wordStatus.putAll(snap.wordStatuses)
            dailyStats.putAll(snap.dailyStats)
            videoOverrides.putAll(snap.videoOverrides)
        }
    }

    fun selectOnlineSource(mode: VideoSourceMode) {
        if (mode == VideoSourceMode.BILIBILI || mode == VideoSourceMode.YOUTUBE) {
            preferredOnlineSource = mode
        }
    }

    fun effectiveVideoUrl(scene: HighlightScene): String =
        videoOverrides[scene.id] ?: scene.videoUrl

    fun hasCustomVideo(scene: HighlightScene): Boolean =
        !videoOverrides[scene.id].isNullOrBlank()

    fun setCustomVideo(sceneId: String, uri: String?) {
        if (uri.isNullOrBlank()) {
            videoOverrides.remove(sceneId)
        } else {
            videoOverrides[sceneId] = uri
        }
        scope.launch(ioDispatcher) { repository.saveVideoOverride(sceneId, uri) }
    }

    val currentScene: HighlightScene? get() = scenes.getOrNull(currentIndex)

    fun todayRecord(): DailyStudyRecord {
        val today = todayProvider().toString()
        return dailyStats[today] ?: DailyStudyRecord(dateIso = today)
    }

    /** 返回最近 7 个自然日的学习统计（从早到今天，用于 7 日柱状图） */
    fun lastSevenDays(): List<DailyStudyRecord> {
        val today = todayProvider()
        return (6 downTo 0).map { offset ->
            val iso = today.minusDays(offset.toLong()).toString()
            dailyStats[iso] ?: DailyStudyRecord(dateIso = iso)
        }
    }

    /** 连续打卡天数（截至今天或昨天） */
    fun streakDays(): Int {
        val today = todayProvider()
        var cursor = if ((dailyStats[today.toString()]?.studiedCount ?: 0) > 0) {
            today
        } else {
            today.minusDays(1)
        }
        var streak = 0
        while ((dailyStats[cursor.toString()]?.studiedCount ?: 0) > 0) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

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
        val idx = currentIndex
        scope.launch(ioDispatcher) { repository.saveCurrentIndex(idx) }
    }

    fun goToSceneById(sceneId: String): Boolean {
        val idx = scenes.indexOfFirst { it.id == sceneId }
        if (idx < 0) return false
        goTo(idx)
        return true
    }

    /** 名场面级别标记：斩杀 / 残局 同步到该场景下全部词条并更新今日统计 */
    fun markScene(scene: HighlightScene, status: MasteryStatus) {
        sceneStatus[scene.id] = status
        var newMastered = 0
        var newWrong = 0
        scene.words.forEach { w ->
            val key = w.word.lowercase()
            val prev = wordStatus[key] ?: MasteryStatus.NEW
            wordStatus[key] = status
            if (status == MasteryStatus.KILLED && prev != MasteryStatus.KILLED) newMastered++
            if (status == MasteryStatus.CLUTCH) newWrong++
        }
        val words = scene.words.map { it.word }
        val updatedToday = bumpToday(
            studiedDelta = scene.words.size,
            masteredDelta = newMastered,
            wrongDelta = newWrong,
        )
        scope.launch(ioDispatcher) {
            repository.saveSceneAndWordsStatus(scene.id, words, status)
            repository.saveDailyRecord(updatedToday)
        }
    }

    /** 单词级别标记（支持未学 / 复习中 / 已斩杀），自动联动场景状态与今日统计 */
    fun markWord(word: VocabWord, status: MasteryStatus) {
        val key = word.word.lowercase()
        val prev = wordStatus[key] ?: MasteryStatus.NEW
        wordStatus[key] = status

        val ownerUpdate = syncOwnerScene(word)
        val updatedToday = bumpToday(
            studiedDelta = 1,
            masteredDelta = if (status == MasteryStatus.KILLED && prev != MasteryStatus.KILLED) 1 else 0,
            wrongDelta = if (status == MasteryStatus.CLUTCH) 1 else 0,
        )
        scope.launch(ioDispatcher) {
            repository.saveWordStatus(
                word = word.word,
                status = status,
                isCorrectDelta = if (status == MasteryStatus.KILLED) 1 else 0,
                isWrongDelta = if (status == MasteryStatus.CLUTCH) 1 else 0,
            )
            ownerUpdate?.let { (sid, st) -> repository.saveSceneStatus(sid, st) }
            repository.saveDailyRecord(updatedToday)
        }
    }

    /** 听解说填空答题记录：答对→已斩杀 + 爆头计数；答错→自动加入残局错题本 */
    fun recordClozeAttempt(word: VocabWord, isCorrect: Boolean) {
        val targetStatus = if (isCorrect) MasteryStatus.KILLED else MasteryStatus.CLUTCH
        val key = word.word.lowercase()
        val prev = wordStatus[key] ?: MasteryStatus.NEW
        wordStatus[key] = targetStatus

        val ownerUpdate = syncOwnerScene(word)
        val updatedToday = bumpToday(
            studiedDelta = 1,
            masteredDelta = if (isCorrect && prev != MasteryStatus.KILLED) 1 else 0,
            wrongDelta = if (!isCorrect) 1 else 0,
            clozeCorrectDelta = if (isCorrect) 1 else 0,
            clozeTotalDelta = 1,
        )
        scope.launch(ioDispatcher) {
            repository.saveWordStatus(
                word = word.word,
                status = targetStatus,
                isCorrectDelta = if (isCorrect) 1 else 0,
                isWrongDelta = if (!isCorrect) 1 else 0,
            )
            ownerUpdate?.let { (sid, st) -> repository.saveSceneStatus(sid, st) }
            repository.saveDailyRecord(updatedToday)
        }
    }

    private fun syncOwnerScene(word: VocabWord): Pair<String, MasteryStatus>? {
        val owner = scenes.firstOrNull { s ->
            s.words.any { it.word.equals(word.word, ignoreCase = true) }
        } ?: return null
        val statuses = owner.words.map { statusOf(it) }
        val newSceneStatus = when {
            statuses.all { it == MasteryStatus.KILLED } -> MasteryStatus.KILLED
            statuses.any { it == MasteryStatus.CLUTCH } -> MasteryStatus.CLUTCH
            else -> return null
        }
        sceneStatus[owner.id] = newSceneStatus
        return owner.id to newSceneStatus
    }

    private fun bumpToday(
        studiedDelta: Int = 0,
        masteredDelta: Int = 0,
        wrongDelta: Int = 0,
        clozeCorrectDelta: Int = 0,
        clozeTotalDelta: Int = 0,
    ): DailyStudyRecord {
        val cur = todayRecord()
        val next = cur.copy(
            studiedCount = cur.studiedCount + studiedDelta,
            masteredCount = cur.masteredCount + masteredDelta,
            wrongCount = cur.wrongCount + wrongDelta,
            clozeCorrectCount = cur.clozeCorrectCount + clozeCorrectDelta,
            clozeTotalCount = cur.clozeTotalCount + clozeTotalDelta,
        )
        dailyStats[next.dateIso] = next
        return next
    }

    fun statusOf(word: VocabWord): MasteryStatus =
        wordStatus[word.word.lowercase()] ?: MasteryStatus.NEW

    fun sceneOf(word: VocabWord): HighlightScene? =
        allWords.firstOrNull { it.word.word.equals(word.word, ignoreCase = true) }?.scene

    fun computeStats(): StudyStats {
        var killed = 0
        var clutch = 0
        var unlearned = 0
        var cet4Total = 0
        var cet4Killed = 0
        var cet6Total = 0
        var cet6Killed = 0
        var commentary = 0
        var callout = 0
        var team = 0

        allWords.forEach { entry ->
            val st = statusOf(entry.word)
            when (st) {
                MasteryStatus.KILLED -> killed++
                MasteryStatus.CLUTCH -> clutch++
                MasteryStatus.NEW -> unlearned++
            }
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
            when (entry.word.category) {
                WordCategory.COMMENTARY -> commentary++
                WordCategory.CALLOUT -> callout++
                WordCategory.TEAM -> team++
            }
        }
        return StudyStats(
            totalWords = allWords.size,
            killedWords = killed,
            clutchWords = clutch,
            unlearnedWords = unlearned,
            cet4Total = cet4Total,
            cet4Killed = cet4Killed,
            cet6Total = cet6Total,
            cet6Killed = cet6Killed,
            commentaryCount = commentary,
            calloutCount = callout,
            teamCount = team,
        )
    }
}

class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val state: VocabStateHolder = VocabStateHolder(
        scenes = SceneRepository.load(app),
        repository = RoomVocabRepository(CsVocabDatabase.getInstance(app).progressDao()),
        scope = viewModelScope,
    )
}
