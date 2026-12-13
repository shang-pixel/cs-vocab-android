package com.csvocab.app.data

import com.csvocab.app.data.local.AppPreferenceEntity
import com.csvocab.app.data.local.DailyStudyStatEntity
import com.csvocab.app.data.local.SceneProgressEntity
import com.csvocab.app.data.local.SceneVideoOverrideEntity
import com.csvocab.app.data.local.VocabProgressDao
import com.csvocab.app.data.local.WordProgressEntity

/** 启动时从本地数据库一次性加载的进度快照 */
data class ProgressSnapshot(
    val currentIndex: Int = 0,
    val sceneStatuses: Map<String, MasteryStatus> = emptyMap(),
    val wordStatuses: Map<String, MasteryStatus> = emptyMap(),
    val dailyStats: Map<String, DailyStudyRecord> = emptyMap(),
    val videoOverrides: Map<String, String> = emptyMap(),
)

/** 持久化仓库抽象（生产使用 RoomVocabRepository，单测与预览使用 InMemoryVocabRepository） */
interface VocabProgressRepository {
    suspend fun loadSnapshot(): ProgressSnapshot
    suspend fun saveCurrentIndex(index: Int)
    suspend fun saveSceneStatus(sceneId: String, status: MasteryStatus)
    suspend fun saveWordStatus(word: String, status: MasteryStatus, isCorrectDelta: Int = 0, isWrongDelta: Int = 0)
    suspend fun saveSceneAndWordsStatus(sceneId: String, words: List<String>, status: MasteryStatus)
    suspend fun saveDailyRecord(record: DailyStudyRecord)
    suspend fun saveVideoOverride(sceneId: String, uri: String?)
}

class RoomVocabRepository(
    private val dao: VocabProgressDao,
) : VocabProgressRepository {

    override suspend fun loadSnapshot(): ProgressSnapshot {
        val index = dao.getIntPref(KEY_CURRENT_INDEX) ?: 0
        val scenes = dao.getAllSceneProgress().mapNotNull { e ->
            parseStatus(e.status)?.let { e.sceneId to it }
        }.toMap()
        val words = dao.getAllWordProgress().mapNotNull { e ->
            parseStatus(e.status)?.let { e.wordKey.lowercase() to it }
        }.toMap()
        val daily = dao.getRecentDailyStats(30).associate { e ->
            e.dateIso to DailyStudyRecord(
                dateIso = e.dateIso,
                studiedCount = e.studiedCount,
                masteredCount = e.masteredCount,
                wrongCount = e.wrongCount,
                clozeCorrectCount = e.clozeCorrectCount,
                clozeTotalCount = e.clozeTotalCount,
            )
        }
        val overrides = dao.getAllVideoOverrides().associate { it.sceneId to it.videoUri }
        return ProgressSnapshot(
            currentIndex = index,
            sceneStatuses = scenes,
            wordStatuses = words,
            dailyStats = daily,
            videoOverrides = overrides,
        )
    }

    override suspend fun saveCurrentIndex(index: Int) {
        dao.upsertPref(AppPreferenceEntity(KEY_CURRENT_INDEX, index))
    }

    override suspend fun saveSceneStatus(sceneId: String, status: MasteryStatus) {
        dao.upsertSceneProgress(
            SceneProgressEntity(
                sceneId = sceneId,
                status = status.name,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun saveWordStatus(
        word: String,
        status: MasteryStatus,
        isCorrectDelta: Int,
        isWrongDelta: Int,
    ) {
        val key = word.lowercase()
        val existing = dao.getWordProgress(key)
        dao.upsertWordProgress(
            WordProgressEntity(
                wordKey = key,
                status = status.name,
                correctCount = (existing?.correctCount ?: 0) + isCorrectDelta,
                wrongCount = (existing?.wrongCount ?: 0) + isWrongDelta,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun saveSceneAndWordsStatus(
        sceneId: String,
        words: List<String>,
        status: MasteryStatus,
    ) {
        val now = System.currentTimeMillis()
        dao.upsertSceneProgress(SceneProgressEntity(sceneId, status.name, now))
        val entities = words.map { w ->
            val key = w.lowercase()
            val prev = dao.getWordProgress(key)
            WordProgressEntity(
                wordKey = key,
                status = status.name,
                correctCount = prev?.correctCount ?: 0,
                wrongCount = prev?.wrongCount ?: 0,
                updatedAtMs = now,
            )
        }
        dao.upsertWordProgressAll(entities)
    }

    override suspend fun saveDailyRecord(record: DailyStudyRecord) {
        dao.upsertDailyStat(
            DailyStudyStatEntity(
                dateIso = record.dateIso,
                studiedCount = record.studiedCount,
                masteredCount = record.masteredCount,
                wrongCount = record.wrongCount,
                clozeCorrectCount = record.clozeCorrectCount,
                clozeTotalCount = record.clozeTotalCount,
            )
        )
    }

    override suspend fun saveVideoOverride(sceneId: String, uri: String?) {
        if (uri.isNullOrBlank()) {
            dao.deleteVideoOverride(sceneId)
        } else {
            dao.upsertVideoOverride(SceneVideoOverrideEntity(sceneId, uri))
        }
    }

    private fun parseStatus(raw: String): MasteryStatus? =
        runCatching { MasteryStatus.valueOf(raw) }.getOrNull()

    companion object {
        private const val KEY_CURRENT_INDEX = "current_scene_index"
    }
}

/** 内存实现（用于 Compose Preview 与 JVM 单元测试） */
class InMemoryVocabRepository(
    private var snapshot: ProgressSnapshot = ProgressSnapshot(),
) : VocabProgressRepository {
    private val scenes = snapshot.sceneStatuses.toMutableMap()
    private val words = snapshot.wordStatuses.toMutableMap()
    private val daily = snapshot.dailyStats.toMutableMap()
    private val overrides = snapshot.videoOverrides.toMutableMap()
    private var idx = snapshot.currentIndex

    override suspend fun loadSnapshot(): ProgressSnapshot =
        ProgressSnapshot(idx, scenes.toMap(), words.toMap(), daily.toMap(), overrides.toMap())

    override suspend fun saveCurrentIndex(index: Int) { idx = index }

    override suspend fun saveSceneStatus(sceneId: String, status: MasteryStatus) {
        scenes[sceneId] = status
    }

    override suspend fun saveWordStatus(
        word: String,
        status: MasteryStatus,
        isCorrectDelta: Int,
        isWrongDelta: Int,
    ) {
        words[word.lowercase()] = status
    }

    override suspend fun saveSceneAndWordsStatus(
        sceneId: String,
        words: List<String>,
        status: MasteryStatus,
    ) {
        scenes[sceneId] = status
        words.forEach { this.words[it.lowercase()] = status }
    }

    override suspend fun saveDailyRecord(record: DailyStudyRecord) {
        daily[record.dateIso] = record
    }

    override suspend fun saveVideoOverride(sceneId: String, uri: String?) {
        if (uri.isNullOrBlank()) overrides.remove(sceneId) else overrides[sceneId] = uri
    }
}
