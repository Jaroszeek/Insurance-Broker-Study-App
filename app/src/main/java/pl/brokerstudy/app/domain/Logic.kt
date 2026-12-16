package pl.brokerstudy.app.domain

import kotlin.math.roundToInt
import kotlin.random.Random

/** Question statuses from the content pipeline (PROMPT.md, stage 8). */
object Status {
    const val CONFIRMED = "confirmed"
    const val CHANGED_BY_LAW = "changed_by_law"
    const val OBSOLETE = "obsolete"
    const val KEY_DISPUTED = "key_disputed"
    const val NEEDS_REVIEW = "needs_review"

    /** "do sprawdzenia" badge. */
    fun needsBadge(status: String) = status == NEEDS_REVIEW || status == KEY_DISPUTED
}

object Scoring {
    /**
     * Option id that counts as correct.
     * - Archival KNF session: the original KNF key; sessions without a published key (2025+) use the current answer.
     * - needs_review / key_disputed: the KNF key, when one exists.
     * - otherwise (confirmed, changed_by_law): the current answer under today's law.
     */
    fun scoringOptionId(status: String, officialOptionId: String?, currentOptionId: String, archivalSession: Boolean): String = when {
        archivalSession && officialOptionId != null -> officialOptionId
        Status.needsBadge(status) && officialOptionId != null -> officialOptionId
        else -> currentOptionId
    }

    /** Obsolete questions are only available inside archival sessions. */
    fun eligibleForPractice(status: String) = status != Status.OBSOLETE
}

/** Display order of options. Questions whose options refer to each other ("a i b") keep the printed order. */
object OptionShuffler {
    fun order(optionIds: List<String>, shuffle: Boolean, random: Random): List<String> =
        if (shuffle) optionIds.shuffled(random) else optionIds
}

/** SM-2 spaced repetition (Wozniak 1990). */
object Sm2 {
    data class State(val repetitions: Int, val intervalDays: Int, val easiness: Double)

    /** Quality: 5 = correct, 1 = wrong (wrong answers come back the next day and restart the sequence). */
    fun quality(correct: Boolean) = if (correct) 5 else 1

    fun next(s: State, quality: Int): State {
        val ef = (s.easiness + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))).coerceAtLeast(1.3)
        return if (quality < 3) State(0, 1, ef)
        else {
            val interval = when (s.repetitions) {
                0 -> 1
                1 -> 6
                else -> (s.intervalDays * s.easiness).roundToInt().coerceAtLeast(1)
            }
            State(s.repetitions + 1, interval, ef)
        }
    }
}

object Exam {
    const val QUESTIONS = 100
    const val MINUTES = 120
    const val PASS_MARK = 75
    const val DURATION_MS = MINUTES * 60_000L

    data class Answer(val questionId: String, val topic: String, val selected: String?, val scoring: String) {
        val correct get() = selected != null && selected == scoring
    }

    data class TopicResult(val topic: String, val correct: Int, val total: Int)

    data class Result(val score: Int, val total: Int, val passed: Boolean, val byTopic: List<TopicResult>, val mistakes: List<Answer>)

    fun result(answers: List<Answer>): Result {
        val score = answers.count { it.correct }
        val byTopic = answers.groupBy { it.topic }
            .map { (t, a) -> TopicResult(t, a.count { it.correct }, a.size) }
            .sortedWith(compareBy<TopicResult>({ it.correct.toDouble() / it.total }).thenBy { topicOrder(it.topic) })
        return Result(score, answers.size, score >= PASS_MARK, byTopic, answers.filter { !it.correct })
    }

    /** "I.10" sorts after "I.9"; part I before part II. */
    fun topicOrder(code: String): Int {
        val (part, n) = code.split(".").let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        return (if (part == "II") 100 else 0) + n
    }

    fun remainingMs(deadlineAt: Long, now: Long) = (deadlineAt - now).coerceAtLeast(0)

    /** Random exam: 100 distinct practice-eligible questions. */
    fun pickRandom(ids: List<String>, random: Random, count: Int = QUESTIONS): List<String> = ids.shuffled(random).take(count)
}
