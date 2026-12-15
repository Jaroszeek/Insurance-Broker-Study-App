package pl.brokerstudy.app.data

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
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** User progress, in a separate database file so that question updates never touch it. Keyed by stable question id. */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val questionId: String,
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easiness: Double = 2.5,
    val dueEpochDay: Long = 0,
    val timesSeen: Int = 0,
    val timesCorrect: Int = 0,
    val lastCorrect: Boolean = false,
    val lastAnsweredAt: Long = 0,
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "random" or "session". */
    val mode: String,
    val examDate: String?,
    val examSet: String?,
    val startedAt: Long,
    val deadlineAt: Long,
    val finishedAt: Long? = null,
    val score: Int? = null,
    val total: Int,
    val currentIndex: Int = 0,
)

@Entity(tableName = "exam_items", primaryKeys = ["examId", "position"])
data class ExamItemEntity(
    val examId: Long,
    val position: Int,
    val questionId: String,
    /** Display order of option ids, comma separated. */
    val optionOrder: String,
    /** Option id that scores this item (decided when the exam starts). */
    val scoringOptionId: String,
    val selectedOptionId: String? = null,
    val flagged: Boolean = false,
)

@Entity(tableName = "settings")
data class SettingEntity(@PrimaryKey val key: String, val value: String)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress")
    fun observeAll(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress")
    suspend fun all(): List<ProgressEntity>

    @Query("SELECT * FROM progress WHERE questionId = :id")
    suspend fun get(id: String): ProgressEntity?

    @Upsert
    suspend fun upsert(p: ProgressEntity)

    @Query("SELECT questionId FROM progress WHERE dueEpochDay <= :today AND timesSeen > 0 ORDER BY dueEpochDay, lastAnsweredAt")
    suspend fun dueIds(today: Long): List<String>

    @Query("SELECT COUNT(*) FROM progress WHERE dueEpochDay <= :today AND timesSeen > 0")
    fun observeDueCount(today: Long): Flow<Int>

    @Insert
    suspend fun insertExam(e: ExamEntity): Long

    @Insert
    suspend fun insertItems(items: List<ExamItemEntity>)

    @Query("SELECT * FROM exams WHERE id = :id")
    suspend fun exam(id: Long): ExamEntity?

    @Query("SELECT * FROM exams WHERE finishedAt IS NULL ORDER BY id DESC LIMIT 1")
    suspend fun openExam(): ExamEntity?

    @Query("SELECT * FROM exams WHERE finishedAt IS NOT NULL ORDER BY id DESC")
    fun observeFinishedExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exam_items WHERE examId = :id ORDER BY position")
    suspend fun items(id: Long): List<ExamItemEntity>

    @Query("UPDATE exam_items SET selectedOptionId = :optionId WHERE examId = :id AND position = :pos")
    suspend fun select(id: Long, pos: Int, optionId: String?)

    @Query("UPDATE exam_items SET flagged = :flagged WHERE examId = :id AND position = :pos")
    suspend fun flag(id: Long, pos: Int, flagged: Boolean)

    @Query("UPDATE exams SET currentIndex = :pos WHERE id = :id")
    suspend fun setCurrent(id: Long, pos: Int)

    @Query("UPDATE exams SET finishedAt = :at, score = :score WHERE id = :id")
    suspend fun finish(id: Long, at: Long, score: Int)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExam(id: Long)

    @Query("DELETE FROM exam_items WHERE examId = :id")
    suspend fun deleteItems(id: Long)

    @Transaction
    suspend fun discardExam(id: Long) {
        deleteItems(id); deleteExam(id)
    }

    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun setting(key: String): String?

    @Upsert
    suspend fun putSetting(s: SettingEntity)
}

@Database(entities = [ProgressEntity::class, ExamEntity::class, ExamItemEntity::class, SettingEntity::class], version = 1, exportSchema = true)
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun dao(): ProgressDao

    companion object {
        fun create(context: Context, name: String = "progress.db"): ProgressDatabase =
            Room.databaseBuilder(context, ProgressDatabase::class.java, name).build()
    }
}
