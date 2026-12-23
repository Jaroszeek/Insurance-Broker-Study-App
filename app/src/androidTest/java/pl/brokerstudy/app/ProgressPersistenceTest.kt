package pl.brokerstudy.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import pl.brokerstudy.app.data.ProgressDatabase
import pl.brokerstudy.app.data.QuestionDatabase
import pl.brokerstudy.app.data.Repository

/** Updating the question database (new asset) must not lose user progress, which lives in a separate file. */
@RunWith(AndroidJUnit4::class)
class ProgressPersistenceTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun progressSurvivesQuestionDatabaseReplacement() = runTest {
        ctx.deleteDatabase("t_questions.db"); ctx.deleteDatabase("t_progress.db")
        var qdb = QuestionDatabase.create(ctx, "t_questions.db")
        var pdb = ProgressDatabase.create(ctx, "t_progress.db")
        var repo = Repository(qdb.dao(), pdb.dao())
        val ids = repo.studyQueue(null).take(3)
        repo.recordAnswer(ids[0], true)
        repo.recordAnswer(ids[1], false)
        val examId = repo.startRandomExam()
        repo.select(examId, 0, "o1")
        qdb.close(); pdb.close()

        // New app version: the question database file is replaced from the asset.
        assertTrue(ctx.deleteDatabase("t_questions.db"))
        qdb = QuestionDatabase.create(ctx, "t_questions.db")
        pdb = ProgressDatabase.create(ctx, "t_progress.db")
        repo = Repository(qdb.dao(), pdb.dao())

        val stats = repo.topicStats()
        assertEquals(2, stats.sumOf { it.answered })
        assertEquals(1, stats.sumOf { it.correct })
        // Wrong answer comes back tomorrow; correct one too (first repetition), neither today.
        assertTrue(repo.dueQueue().isEmpty())
        val open = repo.openExam()!!
        assertEquals(examId, open.id)
        assertEquals("o1", repo.exam(examId)!!.items[0].selected)
        // Answered questions move behind unseen ones in the study queue.
        val queue = repo.studyQueue(null)
        assertTrue(queue.indexOf(ids[0]) > queue.indexOf(ids[2]))
        qdb.close(); pdb.close()
        ctx.deleteDatabase("t_questions.db"); ctx.deleteDatabase("t_progress.db")
    }

    @Test
    fun archivalSessionUsesOriginalOrderAndKey() = runTest {
        ctx.deleteDatabase("t2_questions.db")
        val qdb = QuestionDatabase.create(ctx, "t2_questions.db")
        val pdb = androidx.room.Room.inMemoryDatabaseBuilder(ctx, ProgressDatabase::class.java).build()
        val repo = Repository(qdb.dao(), pdb.dao())
        val keyed = repo.sessions().first { it.keyed > 0 }
        val id = repo.startSessionExam(keyed.examDate, keyed.examSet)
        val v = repo.exam(id)!!
        assertEquals(keyed.count, v.items.size)
        val occ = qdb.dao().session(keyed.examDate, keyed.examSet)
        v.items.zip(occ).forEach { (item, o) ->
            assertEquals(o.questionId, item.question.id)
            assertEquals(o.optionOrder.split(","), item.order)
            if (o.officialLetter != null) assertEquals(item.order["ABCD".indexOf(o.officialLetter!!)], item.scoring)
        }
        qdb.close(); pdb.close()
    }

    /** Only answered, non-obsolete exam questions count towards progress and reviews. */
    @Test
    fun finishedExamRecordsOnlyAnsweredActiveQuestions() = runTest {
        ctx.deleteDatabase("t3_questions.db")
        val qdb = QuestionDatabase.create(ctx, "t3_questions.db")
        val pdb = androidx.room.Room.inMemoryDatabaseBuilder(ctx, ProgressDatabase::class.java).build()
        val repo = Repository(qdb.dao(), pdb.dao())
        val session = repo.sessions().first { s -> repo.load(qdb.dao().session(s.examDate, s.examSet).map { it.questionId }).any { it.status == "obsolete" } }
        val id = repo.startSessionExam(session.examDate, session.examSet)
        val items = repo.exam(id)!!.items
        val obsolete = items.first { it.question.status == "obsolete" }
        val active = items.first { it.question.status == "confirmed" }
        repo.select(id, obsolete.position, obsolete.scoring)
        repo.select(id, active.position, active.scoring)
        assertEquals(2, repo.finishExam(id)!!.score)
        assertEquals(listOf(active.question.id), pdb.dao().all().map { it.questionId })
        qdb.close(); pdb.close()
        ctx.deleteDatabase("t3_questions.db")
    }

    /** Own questions fill topics for study, but the mock exam uses KNF questions only. */
    @Test
    fun ownQuestionsAreStudiedButNeverInMockExam() = runTest {
        ctx.deleteDatabase("t4_questions.db")
        val qdb = QuestionDatabase.create(ctx, "t4_questions.db")
        val pdb = androidx.room.Room.inMemoryDatabaseBuilder(ctx, ProgressDatabase::class.java).build()
        val repo = Repository(qdb.dao(), pdb.dao())
        assertTrue(repo.topicStats().all { it.questions > 0 })
        assertTrue(repo.studyQueue("II.7").all { it.startsWith("a_") })
        repeat(20) { assertTrue(repo.exam(repo.startRandomExam())!!.items.none { it.question.authored }) }
        qdb.close(); pdb.close()
        ctx.deleteDatabase("t4_questions.db")
    }
}
