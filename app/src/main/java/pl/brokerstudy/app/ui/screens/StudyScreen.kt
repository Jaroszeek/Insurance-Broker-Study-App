package pl.brokerstudy.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import pl.brokerstudy.app.ui.components.NoKeyNotice
import pl.brokerstudy.app.ui.components.QuestionTransition
import pl.brokerstudy.app.ui.components.SlimProgress
import pl.brokerstudy.app.ui.theme.Motion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pl.brokerstudy.app.data.QuestionView
import pl.brokerstudy.app.data.Repository
import pl.brokerstudy.app.domain.Scoring
import pl.brokerstudy.app.ui.components.AnswerOption
import pl.brokerstudy.app.ui.components.ExplanationView
import pl.brokerstudy.app.ui.components.OptionState
import pl.brokerstudy.app.ui.components.ReadingColumn
import pl.brokerstudy.app.ui.components.ReviewBadge
import pl.brokerstudy.app.ui.components.StatusNotices
import pl.brokerstudy.app.domain.Status
import pl.brokerstudy.app.ui.theme.LocalStatusColors
import pl.brokerstudy.app.ui.theme.QuestionTextStyle
import pl.brokerstudy.app.ui.theme.Spacing

/** mode: "study" (all or one topic) or "reviews" (SM-2 due questions). */
class StudyViewModel(private val repo: Repository, val mode: String, val topic: String?) : ViewModel() {
    var loading by mutableStateOf(true); private set
    var title by mutableStateOf(""); private set
    var queue by mutableStateOf<List<String>>(emptyList()); private set
    var index by mutableIntStateOf(0); private set
    var question by mutableStateOf<QuestionView?>(null); private set
    var order by mutableStateOf<List<String>>(emptyList()); private set
    var selected by mutableStateOf<String?>(null); private set
    var answeredCount by mutableIntStateOf(0); private set
    var correctCount by mutableIntStateOf(0); private set

    init {
        viewModelScope.launch {
            title = when {
                mode == "reviews" -> "Powtórki"
                topic != null -> "${topic} ${repo.topicName(topic)}"
                else -> "Nauka"
            }
            queue = if (mode == "reviews") repo.dueQueue() else repo.studyQueue(topic)
            show(0)
            loading = false
        }
    }

    val scoringId: String? get() = question?.let { Scoring.scoringOptionId(it.status, it.officialOptionId, it.currentOptionId, archivalSession = false) }

    private suspend fun show(i: Int) {
        val q = queue.getOrNull(i)?.let { repo.question(it) }
        // Assigned together after loading, so the page changes in one step.
        index = i
        selected = null
        question = q
        order = q?.let { repo.displayOrder(it) } ?: emptyList()
    }

    fun answer(optionId: String) {
        val q = question ?: return
        if (selected != null) return
        selected = optionId
        val correct = optionId == scoringId
        answeredCount++
        if (correct) correctCount++
        viewModelScope.launch { repo.recordAnswer(q.id, correct) }
    }

    fun next() = viewModelScope.launch { show(index + 1) }
}

private data class StudyPage(val index: Int, val question: QuestionView?, val order: List<String>, val selected: String?, val scoring: String?)

@Composable
fun StudyScreen(vm: StudyViewModel, onFinished: () -> Unit) {
    if (vm.loading) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        return
    }
    QuestionTransition(StudyPage(vm.index, vm.question, vm.order, vm.selected, vm.scoringId), { it.index }, Modifier.fillMaxSize()) { StudyPageContent(vm, it, onFinished) }
}

@Composable
private fun StudyPageContent(vm: StudyViewModel, page: StudyPage, onFinished: () -> Unit) {
    val q = page.question
    val haptic = LocalHapticFeedback.current
    if (q == null) {
        Column(Modifier.fillMaxSize().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Text(if (vm.mode == "reviews") "Brak powtórek na dziś" else "Koniec pytań w tym zestawie", style = MaterialTheme.typography.headlineSmall)
            if (vm.answeredCount > 0) Text("Odpowiedzi w tej sesji: ${vm.answeredCount}, poprawnych: ${vm.correctCount}.", style = MaterialTheme.typography.bodyLarge)
            Text(
                if (vm.mode == "reviews") "Pytania, na które odpowiadasz w trybie nauki, wracają tu według algorytmu SM-2. Błędne wracają już następnego dnia."
                else "Wróć później, aby powtórzyć pytania w trybie powtórek.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onFinished, modifier = Modifier.heightIn(min = 48.dp)) { Text("Wróć") }
        }
        return
    }
    val scoring = page.scoring!!
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l)) {
        ReadingColumn {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text("Pytanie ${page.index + 1} z ${vm.queue.size} · dział ${q.topic}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SlimProgress((page.index + 1f) / vm.queue.size.coerceAtLeast(1))
                if (Status.needsBadge(q.status)) ReviewBadge()
                Text(q.text, style = QuestionTextStyle, modifier = Modifier.testTag("questionText"))
                page.order.forEach { id ->
                    val o = q.option(id) ?: return@forEach
                    val state = when {
                        page.selected == null -> OptionState.Neutral
                        id == page.selected && id == scoring -> OptionState.Correct
                        id == page.selected -> OptionState.Incorrect
                        id == scoring -> OptionState.MissedCorrect
                        else -> OptionState.Neutral
                    }
                    AnswerOption(o.text, state, enabled = page.selected == null, onClick = {
                        haptic.performHapticFeedback(if (id == scoring) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                        vm.answer(id)
                    }, modifier = Modifier.testTag("option_$id"))
                }
                AnimatedVisibility(page.selected != null, enter = fadeIn(tween(Motion.MEDIUM)) + slideInVertically(tween(Motion.MEDIUM, easing = Motion.emphasized)) { it / 12 }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        val ok = page.selected == scoring
                        val sc = LocalStatusColors.current
                        Text(
                            if (ok) "Dobrze! To poprawna odpowiedź." else "Niestety, błędna odpowiedź.",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (ok) sc.correct else sc.incorrect,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("resultText"),
                        )
                        StatusNotices(q)
                        ExplanationView(q, page.order, scoringId = scoring)
                        NoKeyNotice(q)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(onClick = { vm.next() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("nextButton")) { Text("Następne pytanie") }
                        }
                    }
                }
            }
        }
    }
}
