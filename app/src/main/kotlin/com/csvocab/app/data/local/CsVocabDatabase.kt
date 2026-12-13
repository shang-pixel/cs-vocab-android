package com.csvocab.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

/** 单词掌握状态持久化表（NEW 未学 / CLUTCH 复习中 / KILLED 已斩杀） */
@Entity(tableName = "word_progress")
data class WordProgressEntity(
    @PrimaryKey val wordKey: String,
    val status: String,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val updatedAtMs: Long = 0L,
)

/** 名场面掌握状态持久化表 */
@Entity(tableName = "scene_progress")
data class SceneProgressEntity(
    @PrimaryKey val sceneId: String,
    val status: String,
    val updatedAtMs: Long = 0L,
)

/** 每日学习统计持久化表（主键 YYYY-MM-DD） */
@Entity(tableName = "daily_study_stats")
data class DailyStudyStatEntity(
    @PrimaryKey val dateIso: String,
    val studiedCount: Int = 0,
    val masteredCount: Int = 0,
    val wrongCount: Int = 0,
    val clozeCorrectCount: Int = 0,
    val clozeTotalCount: Int = 0,
)

/** 轻量级应用状态表（如上次浏览的名场面索引） */
@Entity(tableName = "app_preferences")
data class AppPreferenceEntity(
    @PrimaryKey val key: String,
    val intValue: Int,
)

@Dao
interface VocabProgressDao {

    @Query("SELECT * FROM word_progress")
    suspend fun getAllWordProgress(): List<WordProgressEntity>

    @Query("SELECT * FROM word_progress WHERE wordKey = :wordKey LIMIT 1")
    suspend fun getWordProgress(wordKey: String): WordProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordProgress(entity: WordProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordProgressAll(entities: List<WordProgressEntity>)

    @Query("SELECT * FROM scene_progress")
    suspend fun getAllSceneProgress(): List<SceneProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSceneProgress(entity: SceneProgressEntity)

    @Query("SELECT * FROM daily_study_stats ORDER BY dateIso DESC LIMIT :limit")
    suspend fun getRecentDailyStats(limit: Int = 30): List<DailyStudyStatEntity>

    @Query("SELECT * FROM daily_study_stats WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getDailyStat(dateIso: String): DailyStudyStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyStat(entity: DailyStudyStatEntity)

    @Query("SELECT intValue FROM app_preferences WHERE `key` = :key LIMIT 1")
    suspend fun getIntPref(key: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPref(entity: AppPreferenceEntity)
}

@Database(
    entities = [
        WordProgressEntity::class,
        SceneProgressEntity::class,
        DailyStudyStatEntity::class,
        AppPreferenceEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class CsVocabDatabase : RoomDatabase() {
    abstract fun progressDao(): VocabProgressDao

    companion object {
        @Volatile
        private var instance: CsVocabDatabase? = null

        fun getInstance(context: Context): CsVocabDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CsVocabDatabase::class.java,
                    "cs_vocab.db",
                ).build().also { instance = it }
            }
    }
}
