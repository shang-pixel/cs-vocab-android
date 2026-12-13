package com.csvocab.app.data

import android.content.Context
import androidx.core.content.edit

/** 学习进度存储接口（便于单元测试使用内存实现） */
interface ProgressStore {
    fun getCurrentIndex(): Int
    fun setCurrentIndex(index: Int)
    fun getSceneStatus(sceneId: String): MasteryStatus?
    fun setSceneStatus(sceneId: String, status: MasteryStatus)
    fun getWordStatus(word: String): MasteryStatus?
    fun setWordStatus(word: String, status: MasteryStatus)
    fun setSceneAndWordsStatus(sceneId: String, words: List<String>, status: MasteryStatus)
}

class SharedPrefsProgressStore(context: Context) : ProgressStore {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getCurrentIndex(): Int = prefs.getInt(KEY_INDEX, 0)

    override fun setCurrentIndex(index: Int) {
        prefs.edit { putInt(KEY_INDEX, index) }
    }

    override fun getSceneStatus(sceneId: String): MasteryStatus? =
        prefs.getString(sceneKey(sceneId), null)?.let(::parseStatus)

    override fun setSceneStatus(sceneId: String, status: MasteryStatus) {
        prefs.edit { putString(sceneKey(sceneId), status.name) }
    }

    override fun getWordStatus(word: String): MasteryStatus? =
        prefs.getString(wordKey(word), null)?.let(::parseStatus)

    override fun setWordStatus(word: String, status: MasteryStatus) {
        prefs.edit { putString(wordKey(word), status.name) }
    }

    override fun setSceneAndWordsStatus(
        sceneId: String,
        words: List<String>,
        status: MasteryStatus,
    ) {
        prefs.edit {
            putString(sceneKey(sceneId), status.name)
            words.forEach { w -> putString(wordKey(w), status.name) }
        }
    }

    private fun parseStatus(raw: String): MasteryStatus? =
        runCatching { MasteryStatus.valueOf(raw) }.getOrNull()

    private fun sceneKey(id: String) = "scene_$id"
    private fun wordKey(w: String) = "word_${w.lowercase()}"

    companion object {
        private const val PREFS_NAME = "cs_vocab_progress"
        private const val KEY_INDEX = "current_index"
    }
}
