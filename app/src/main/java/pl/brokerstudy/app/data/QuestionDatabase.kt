package pl.brokerstudy.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

/** Read-only question content. Shipped prepackaged in assets/databases/questions.db (built by scripts/build_db.py). */
@Entity(tableName = "questions", indices = [Index("topic")])
data class QuestionEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val text: String,
    val shuffleOptions: Boolean,
    val officialOptionId: String?,
    val currentOptionId: String,
    val status: String,
    val statusNote: String?,
    val summary: String,
    val whyCorrect: String,
    /** JSON array of {act, provision, url, checkedOn}. */
    val sourcesJson: String,
    /** JSON object {amendingAct, reference, effectiveDate, url, description} or null. */
    val lawChangeJson: String?,
    val newestExamDate: String,
)

@Entity(tableName = "options", primaryKeys = ["questionId", "optionId"])
data class OptionEntity(
    val questionId: String,
    val optionId: String,
    val text: String,
    /** Why this option is wrong; null for the option given by currentOptionId. */
    val whyWrong: String?,
)

@Entity(tableName = "occurrences", primaryKeys = ["examDate", "examSet", "number"], indices = [Index("questionId")])
data class OccurrenceEntity(
    val examDate: String,
    val examSet: String,
    val number: Int,
    val questionId: String,
    val officialLetter: String?,
    /** Option ids in the printed order A..D, comma separated. */
    val optionOrder: String,
)

@Entity(tableName = "topics")
data class TopicEntity(@PrimaryKey val code: String, val name: String, val position: Int)

@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val key: String, val value: String)

data class SessionRow(val examDate: String, val examSet: String, val count: Int, val keyed: Int)
data class TopicCount(val topic: String, val count: Int)

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun question(id: String): QuestionEntity?

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun questions(ids: List<String>): List<QuestionEntity>

    @Query("SELECT * FROM options WHERE questionId IN (:ids)")
    suspend fun options(ids: List<String>): List<OptionEntity>

    @Query("SELECT id FROM questions WHERE status != 'obsolete' ORDER BY newestExamDate DESC, id")
    suspend fun activeIds(): List<String>

    /** Questions published by KNF only: the mock exam stays true to the real one. */
    @Query("SELECT id FROM questions WHERE status != 'obsolete' AND id GLOB 'q_*'")
    suspend fun activeKnfIds(): List<String>

    @Query("SELECT id FROM questions WHERE status != 'obsolete' AND topic = :topic ORDER BY newestExamDate DESC, id")
    suspend fun activeIdsByTopic(topic: String): List<String>

    @Query("SELECT id, topic FROM questions WHERE status != 'obsolete'")
    suspend fun activeTopics(): List<IdTopic>

    @Query("SELECT topic, COUNT(*) AS count FROM questions WHERE status != 'obsolete' GROUP BY topic")
    suspend fun topicCounts(): List<TopicCount>

    @Query("SELECT * FROM topics ORDER BY position")
    suspend fun topics(): List<TopicEntity>

    @Query("SELECT examDate, examSet, COUNT(*) AS count, SUM(officialLetter IS NOT NULL) AS keyed FROM occurrences GROUP BY examDate, examSet ORDER BY examDate DESC, examSet")
    suspend fun sessions(): List<SessionRow>

    @Query("SELECT * FROM occurrences WHERE examDate = :date AND examSet = :set ORDER BY number")
    suspend fun session(date: String, set: String): List<OccurrenceEntity>

    @Query("SELECT * FROM occurrences WHERE questionId = :id ORDER BY examDate DESC, examSet")
    suspend fun occurrences(id: String): List<OccurrenceEntity>

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?
}

data class IdTopic(val id: String, val topic: String)

@Database(
    entities = [QuestionEntity::class, OptionEntity::class, OccurrenceEntity::class, TopicEntity::class, MetaEntity::class],
    version = QuestionDatabase.VERSION,
    exportSchema = true,
)
abstract class QuestionDatabase : RoomDatabase() {
    abstract fun dao(): QuestionDao

    companion object {
        /** Bump together with a new questions.db asset; progress lives in ProgressDatabase and survives. */
        const val VERSION = 2
        const val ASSET = "databases/questions.db"

        fun create(context: Context, name: String = "questions.db", asset: String = ASSET): QuestionDatabase =
            Room.databaseBuilder(context, QuestionDatabase::class.java, name)
                .createFromAsset(asset)
                // Content is read-only: a new version replaces the whole file from the asset.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
