package pl.brokerstudy.app.ui.screens

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import pl.brokerstudy.app.ui.components.AccentTile
import pl.brokerstudy.app.ui.theme.Accent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import pl.brokerstudy.app.ui.components.LocalBarPadding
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
import pl.brokerstudy.app.ui.components.AuthoredBadge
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
        val reviews = vm.mode == "reviews"
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Text(if (reviews) "Powtórki" else "Gotowe", style = MaterialTheme.typography.displaySmall)
            AccentTile(if (reviews) Accent.Rose else Accent.Teal, Modifier.fillMaxWidth(), padding = Spacing.xl) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Icon(if (reviews) Icons.Rounded.TaskAlt else Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(88.dp))
                    Text(if (reviews) "Brak powtórek na dziś" else "Koniec pytań w tym zestawie", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    if (vm.answeredCount > 0) Text("Odpowiedzi w tej sesji: ${vm.answeredCount}, poprawnych: ${vm.correctCount}.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Text(
                        if (reviews) "Pytania, na które odpowiadasz, wracają tu w najlepszym momencie do utrwalenia. Błędne już następnego dnia."
                        else "Wróć później, aby powtórzyć pytania w trybie powtórek.",
                        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    )
                    Button(onClick = onFinished, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Accent.Violet.end), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Wróć", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        return
    }
    val scoring = page.scoring!!
    Column(Modifier.fillMaxSize()) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.l)) {
        ReadingColumn {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text("Pytanie ${page.index + 1} z ${vm.queue.size} · dział ${q.topic}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SlimProgress((page.index + 1f) / vm.queue.size.coerceAtLeast(1))
                if (Status.needsBadge(q.status)) ReviewBadge()
                if (q.authored) AuthoredBadge()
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
                        StatusNotices(q)
                        ExplanationView(q, page.order, scoringId = scoring)
                        NoKeyNotice(q)
                    }
                }
            }
        }
    }
    AnimatedVisibility(page.selected != null, enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(Motion.FAST))) {
        ResultPanel(page.selected == scoring, onNext = { vm.next() })
    }
    // Reviews tab: the page ends above the floating tab bar.
    Spacer(Modifier.height(LocalBarPadding.current))
    }
}

/** Coloured panel that rises from the bottom after an answer; "next" is always within reach. */
@Composable
private fun ResultPanel(ok: Boolean, onNext: () -> Unit) {
    val sc = LocalStatusColors.current
    val inTab = LocalBarPadding.current > 0.dp
    Surface(
        color = if (ok) sc.correctContainer else sc.incorrectContainer, contentColor = if (ok) sc.onCorrectContainer else sc.onIncorrectContainer,
        shape = if (inTab) MaterialTheme.shapes.large else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (inTab) Spacing.l else 0.dp),
    ) {
        Column((if (inTab) Modifier else Modifier.navigationBarsPadding()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, contentDescription = null, tint = if (ok) sc.correct else sc.incorrect, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(Spacing.m))
                Text(
                    if (ok) "Dobrze! To poprawna odpowiedź." else "Niestety, błędna odpowiedź.", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }.testTag("resultText"),
                )
            }
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("nextButton")) { Text("Następne pytanie", style = MaterialTheme.typography.titleMedium) }
        }
    }
}
