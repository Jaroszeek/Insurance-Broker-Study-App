package pl.brokerstudy.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.brokerstudy.app.domain.Exam
import pl.brokerstudy.app.domain.OptionShuffler
import pl.brokerstudy.app.domain.Scoring
import pl.brokerstudy.app.domain.Sm2
import pl.brokerstudy.app.domain.Status
import kotlin.random.Random

class Sm2Test {
    private val start = Sm2.State(0, 0, 2.5)

    @Test fun correctAnswersGrowIntervals() {
        val a = Sm2.next(start, 5)
        val b = Sm2.next(a, 5)
        val c = Sm2.next(b, 5)
        assertEquals(1, a.intervalDays)
        assertEquals(6, b.intervalDays)
        assertTrue(c.intervalDays > 6)
        assertEquals(3, c.repetitions)
    }

    @Test fun wrongAnswerResetsAndComesBackSooner() {
        val learned = Sm2.next(Sm2.next(Sm2.next(start, 5), 5), 5)
        val failed = Sm2.next(learned, Sm2.quality(false))
        assertEquals(0, failed.repetitions)
        assertEquals(1, failed.intervalDays)
        assertTrue(failed.easiness < learned.easiness)
    }

    @Test fun easinessNeverBelowFloor() {
        var s = start
        repeat(20) { s = Sm2.next(s, 1) }
        assertEquals(1.3, s.easiness, 1e-9)
    }
}

class ScoringTest {
    @Test fun confirmedUsesCurrent() = assertEquals("o2", Scoring.scoringOptionId(Status.CONFIRMED, "o2", "o2", false))

    @Test fun changedByLawUsesCurrentAnswerOutsideArchive() =
        assertEquals("o3", Scoring.scoringOptionId(Status.CHANGED_BY_LAW, "o1", "o3", archivalSession = false))

    @Test fun archivalSessionUsesOriginalKey() =
        assertEquals("o1", Scoring.scoringOptionId(Status.CHANGED_BY_LAW, "o1", "o3", archivalSession = true))

    @Test fun needsReviewAndKeyDisputedCountKnfKey() {
        assertEquals("o1", Scoring.scoringOptionId(Status.NEEDS_REVIEW, "o1", "o4", false))
        assertEquals("o1", Scoring.scoringOptionId(Status.KEY_DISPUTED, "o1", "o4", false))
        assertTrue(Status.needsBadge(Status.KEY_DISPUTED))
        assertFalse(Status.needsBadge(Status.CHANGED_BY_LAW))
    }

    @Test fun noKnfKeyFallsBackToCurrent() {
        assertEquals("o4", Scoring.scoringOptionId(Status.NEEDS_REVIEW, null, "o4", false))
        assertEquals("o4", Scoring.scoringOptionId(Status.CONFIRMED, null, "o4", true))
    }

    @Test fun obsoleteExcludedFromPractice() {
        assertFalse(Scoring.eligibleForPractice(Status.OBSOLETE))
        assertTrue(Scoring.eligibleForPractice(Status.NEEDS_REVIEW))
    }
}

class ShuffleTest {
    private val ids = listOf("o1", "o2", "o3", "o4")

    @Test fun shuffleKeepsTheSameOptionIds() {
        repeat(50) { seed ->
            val order = OptionShuffler.order(ids, true, Random(seed))
            assertEquals(ids.toSet(), order.toSet())
            assertEquals(4, order.size)
        }
    }

    @Test fun shuffleActuallyChangesOrderSometimes() {
        val orders = (0 until 50).map { OptionShuffler.order(ids, true, Random(it)) }.toSet()
        assertTrue(orders.size > 5)
    }

    @Test fun noShuffleKeepsPrintedOrder() {
        repeat(20) { assertEquals(ids, OptionShuffler.order(ids, false, Random(it))) }
    }
}

class ExamLogicTest {
    private fun answers(correct: Int, total: Int = 100) = (0 until total).map {
        Exam.Answer("q$it", if (it % 2 == 0) "I.9" else "II.6", if (it < correct) "o1" else "o2", "o1")
    }

    @Test fun passMarkIs75() {
        assertTrue(Exam.result(answers(75)).passed)
        assertFalse(Exam.result(answers(74)).passed)
        assertEquals(75, Exam.result(answers(75)).score)
    }

    @Test fun unansweredCountsAsMistake() {
        val r = Exam.result(listOf(Exam.Answer("q1", "I.1", null, "o1"), Exam.Answer("q2", "I.1", "o1", "o1")))
        assertEquals(1, r.score)
        assertEquals(listOf("q1"), r.mistakes.map { it.questionId })
    }

    @Test fun breakdownByTopicSumsUp() {
        val r = Exam.result(answers(60))
        assertEquals(100, r.byTopic.sumOf { it.total })
        assertEquals(60, r.byTopic.sumOf { it.correct })
        assertEquals(40, r.mistakes.size)
    }

    @Test fun randomExamHas100DistinctQuestions() {
        val pool = (1..2000).map { "q$it" }
        val pick = Exam.pickRandom(pool, Random(1))
        assertEquals(100, pick.size)
        assertEquals(100, pick.toSet().size)
        assertNotEquals(pick, Exam.pickRandom(pool, Random(2)))
    }

    @Test fun timerIs120MinutesAndNeverNegative() {
        assertEquals(120 * 60_000L, Exam.DURATION_MS)
        assertEquals(0, Exam.remainingMs(1_000, 5_000))
        assertEquals(4_000, Exam.remainingMs(9_000, 5_000))
    }
}

class TopicOrderTest {
    @Test fun naturalTopicOrder() {
        val codes = listOf("II.1", "I.10", "I.9", "I.1", "II.7")
        assertEquals(listOf("I.1", "I.9", "I.10", "II.1", "II.7"), codes.sortedBy { Exam.topicOrder(it) })
    }
}
