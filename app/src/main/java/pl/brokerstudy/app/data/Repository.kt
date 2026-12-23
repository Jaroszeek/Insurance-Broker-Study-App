package pl.brokerstudy.app.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import pl.brokerstudy.app.domain.Exam
import pl.brokerstudy.app.domain.OptionShuffler
import pl.brokerstudy.app.domain.Scoring
import pl.brokerstudy.app.domain.Sm2
import java.time.LocalDate
import kotlin.random.Random

data class Source(val act: String, val provision: String, val url: String, val checkedOn: String)
data class LawChange(val amendingAct: String, val reference: String, val effectiveDate: String, val url: String, val description: String)
data class OptionView(val id: String, val text: String, val whyWrong: String?)

data class QuestionView(
    val id: String,
    val topic: String,
    val text: String,
    val options: List<OptionView>,
    val shuffleOptions: Boolean,
    val officialOptionId: String?,
    val currentOptionId: String,
    val status: String,
    val statusNote: String?,
    val summary: String,
    val whyCorrect: String,
    val sources: List<Source>,
    val lawChange: LawChange?,
) {
    fun option(id: String?) = options.firstOrNull { it.id == id }

    /** Own practice question (ids a_...), not published by KNF. */
    val authored: Boolean get() = id.startsWith("a_")
}

data class TopicStat(val code: String, val name: String, val questions: Int, val seen: Int, val answered: Int, val correct: Int) {
    val accuracy: Double? get() = if (answered == 0) null else correct.toDouble() / answered
}

data class ExamItemView(val position: Int, val question: QuestionView, val order: List<String>, val scoring: String, val selected: String?, val flagged: Boolean)
data class ExamView(val exam: ExamEntity, val items: List<ExamItemView>)

class Repository(
    private val questions: QuestionDao,
    private val progress: ProgressDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
) {
    private var topicNames: Map<String, String>? = null

    fun today(): Long = LocalDate.now().toEpochDay()

    suspend fun topicName(code: String): String {
        val names = topicNames ?: questions.topics().associate { it.code to it.name }.also { topicNames = it }
        return names[code] ?: code
    }

    suspend fun topics(): List<TopicEntity> = questions.topics()

    suspend fun load(ids: List<String>): List<QuestionView> {
        if (ids.isEmpty()) return emptyList()
        val qs = ids.chunked(500).flatMap { questions.questions(it) }.associateBy { it.id }
        val opts = ids.chunked(500).flatMap { questions.options(it) }.groupBy { it.questionId }
        return ids.mapNotNull { id -> qs[id]?.let { toView(it, opts[id].orEmpty()) } }
    }

    suspend fun question(id: String): QuestionView? = load(listOf(id)).firstOrNull()

    private fun toView(q: QuestionEntity, opts: List<OptionEntity>) = QuestionView(
        id = q.id, topic = q.topic, text = q.text,
        options = opts.sortedBy { it.optionId }.map { OptionView(it.optionId, it.text, it.whyWrong) },
        shuffleOptions = q.shuffleOptions, officialOptionId = q.officialOptionId, currentOptionId = q.currentOptionId,
        status = q.status, statusNote = q.statusNote, summary = q.summary, whyCorrect = q.whyCorrect,
        sources = parseSources(q.sourcesJson), lawChange = q.lawChangeJson?.let(::parseLawChange),
    )

    fun displayOrder(q: QuestionView): List<String> = OptionShuffler.order(q.options.map { it.id }, q.shuffleOptions, random)

    // ---- Study and reviews ----

    /** Unseen questions first (newest sessions first), then the weakest seen ones. */
    suspend fun studyQueue(topic: String?): List<String> {
        val ids = if (topic == null) questions.activeIds() else questions.activeIdsByTopic(topic)
        val p = progress.all().associateBy { it.questionId }
        val unseen = ids.filter { (p[it]?.timesSeen ?: 0) == 0 }
        val seen = ids.filter { (p[it]?.timesSeen ?: 0) > 0 }
            .sortedWith(compareBy({ p[it]!!.timesCorrect.toDouble() / p[it]!!.timesSeen }, { p[it]!!.lastAnsweredAt }))
        return unseen + seen
    }

    suspend fun dueQueue(): List<String> {
        val active = questions.activeIds().toSet()
        return progress.dueIds(today()).filter { it in active }
    }

    fun dueCount(): Flow<Int> = progress.observeDueCount(today())

    fun observeProgress(): Flow<List<ProgressEntity>> = progress.observeAll()

    suspend fun activeCount() = questions.activeIds().size

    suspend fun recordAnswer(questionId: String, correct: Boolean) {
        val p = progress.get(questionId) ?: ProgressEntity(questionId)
        val next = Sm2.next(Sm2.State(p.repetitions, p.intervalDays, p.easiness), Sm2.quality(correct))
        progress.upsert(
            p.copy(
                repetitions = next.repetitions, intervalDays = next.intervalDays, easiness = next.easiness,
                dueEpochDay = today() + next.intervalDays, timesSeen = p.timesSeen + 1,
                timesCorrect = p.timesCorrect + if (correct) 1 else 0, lastCorrect = correct, lastAnsweredAt = clock(),
            )
        )
    }

    suspend fun topicStats(): List<TopicStat> {
        val counts = questions.topicCounts().associate { it.topic to it.count }
        val topicOf = questions.activeTopics().associate { it.id to it.topic }
        val p = progress.all().filter { it.questionId in topicOf }.groupBy { topicOf.getValue(it.questionId) }
        return questions.topics().map { t ->
            val ps = p[t.code].orEmpty()
            TopicStat(t.code, t.name, counts[t.code] ?: 0, ps.count { it.timesSeen > 0 }, ps.sumOf { it.timesSeen }, ps.sumOf { it.timesCorrect })
        }
    }

    // ---- Mock exam ----

    suspend fun sessions(): List<SessionRow> = questions.sessions()

    suspend fun openExam(): ExamEntity? = progress.openExam()

    fun finishedExams(): Flow<List<ExamEntity>> = progress.observeFinishedExams()

    suspend fun startRandomExam(): Long {
        val ids = Exam.pickRandom(questions.activeKnfIds(), random)
        val qs = load(ids)
        return createExam("random", null, null, qs.map { q ->
            Triple(q.id, displayOrder(q), Scoring.scoringOptionId(q.status, q.officialOptionId, q.currentOptionId, archivalSession = false))
        })
    }

    /** Archival KNF session: original order of questions and options, scored by the original key. */
    suspend fun startSessionExam(date: String, set: String): Long {
        val occ = questions.session(date, set)
        val qs = load(occ.map { it.questionId }).associateBy { it.id }
        return createExam("session", date, set, occ.mapNotNull { o ->
            val q = qs[o.questionId] ?: return@mapNotNull null
            val order = o.optionOrder.split(",")
            val official = order.getOrNull("ABCD".indexOf(o.officialLetter ?: "-")) ?: q.officialOptionId
            Triple(q.id, order, Scoring.scoringOptionId(q.status, official, q.currentOptionId, archivalSession = true))
        })
    }

    private suspend fun createExam(mode: String, date: String?, set: String?, items: List<Triple<String, List<String>, String>>): Long {
        progress.openExam()?.let { progress.discardExam(it.id) }
        val now = clock()
        val id = progress.insertExam(ExamEntity(mode = mode, examDate = date, examSet = set, startedAt = now, deadlineAt = now + Exam.DURATION_MS, total = items.size))
        progress.insertItems(items.mapIndexed { i, (qid, order, scoring) -> ExamItemEntity(id, i, qid, order.joinToString(","), scoring) })
        return id
    }

    suspend fun exam(id: Long): ExamView? {
        val e = progress.exam(id) ?: return null
        val items = progress.items(id)
        val qs = load(items.map { it.questionId }).associateBy { it.id }
        return ExamView(e, items.mapNotNull { it ->
            val q = qs[it.questionId] ?: return@mapNotNull null
            ExamItemView(it.position, q, it.optionOrder.split(","), it.scoringOptionId, it.selectedOptionId, it.flagged)
        })
    }

    suspend fun select(examId: Long, pos: Int, optionId: String?) = progress.select(examId, pos, optionId)
    suspend fun flag(examId: Long, pos: Int, flagged: Boolean) = progress.flag(examId, pos, flagged)
    suspend fun setCurrent(examId: Long, pos: Int) = progress.setCurrent(examId, pos)
    suspend fun discardExam(examId: Long) = progress.discardExam(examId)

    suspend fun finishExam(examId: Long): Exam.Result? {
        val v = exam(examId) ?: return null
        val result = result(v)
        if (v.exam.finishedAt == null) {
            progress.finish(examId, clock(), result.score)
            // Unanswered questions were not practised; obsolete ones never enter reviews or statistics.
            v.items.filter { it.selected != null && Scoring.eligibleForPractice(it.question.status) }
                .forEach { recordAnswer(it.question.id, it.selected == it.scoring) }
        }
        return result
    }

    fun result(v: ExamView): Exam.Result = Exam.result(v.items.map { Exam.Answer(it.question.id, it.question.topic, it.selected, it.scoring) })

    // ---- Meta ----
    suspend fun meta(key: String) = questions.meta(key)
    suspend fun occurrences(id: String) = questions.occurrences(id)

    companion object {
        fun parseSources(json: String): List<Source> {
            val a = JSONArray(json)
            return (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Source(o.optString("act"), o.optString("provision"), o.optString("url"), o.optString("checkedOn"))
            }
        }

        fun parseLawChange(json: String): LawChange? {
            val o = JSONObject(json)
            return LawChange(o.optString("amendingAct"), o.optString("reference"), o.optString("effectiveDate"), o.optString("url"), o.optString("description"))
        }
    }
}
