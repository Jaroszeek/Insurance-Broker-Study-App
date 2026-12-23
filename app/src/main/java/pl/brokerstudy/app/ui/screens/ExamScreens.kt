package pl.brokerstudy.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import pl.brokerstudy.app.ui.components.AccentTile
import pl.brokerstudy.app.ui.components.Confetti
import pl.brokerstudy.app.ui.components.LocalBarPadding
import pl.brokerstudy.app.ui.components.topicLook
import pl.brokerstudy.app.ui.theme.Accent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color
import pl.brokerstudy.app.ui.components.NoKeyNotice
import pl.brokerstudy.app.ui.components.ProgressRing
import pl.brokerstudy.app.ui.components.QuestionTransition
import pl.brokerstudy.app.ui.components.SlimProgress
import pl.brokerstudy.app.ui.theme.Motion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.brokerstudy.app.data.ExamView
import pl.brokerstudy.app.data.Repository
import pl.brokerstudy.app.data.SessionRow
import pl.brokerstudy.app.domain.Exam
import pl.brokerstudy.app.ui.components.AnswerOption
import pl.brokerstudy.app.ui.components.Banner
import pl.brokerstudy.app.ui.components.ExplanationView
import pl.brokerstudy.app.ui.components.OptionState
import pl.brokerstudy.app.ui.components.ReadingColumn
import pl.brokerstudy.app.ui.components.SectionTitle
import pl.brokerstudy.app.ui.components.StatusNotices
import pl.brokerstudy.app.ui.theme.LocalStatusColors
import pl.brokerstudy.app.ui.theme.QuestionTextStyle
import pl.brokerstudy.app.ui.theme.Spacing

fun sessionLabel(date: String?, set: String?): String {
    if (date == null) return "Egzamin losowy"
    val (y, m, d) = date.split("-")
    return "Sesja KNF $d.$m.$y, zestaw $set"
}

// ---------------- Setup ----------------

class ExamSetupViewModel(private val repo: Repository) : ViewModel() {
    var sessions by mutableStateOf<List<SessionRow>>(emptyList()); private set
    var openExamId by mutableStateOf<Long?>(null); private set
    var openExamLabel by mutableStateOf(""); private set

    fun refresh() = viewModelScope.launch {
        sessions = repo.sessions()
        val open = repo.openExam()
        openExamId = open?.id
        openExamLabel = open?.let { sessionLabel(it.examDate, it.examSet) } ?: ""
    }

    fun startRandom(onStarted: (Long) -> Unit) = viewModelScope.launch { onStarted(repo.startRandomExam()) }
    fun startSession(s: SessionRow, onStarted: (Long) -> Unit) = viewModelScope.launch { onStarted(repo.startSessionExam(s.examDate, s.examSet)) }
}

@Composable
fun ExamSetupScreen(vm: ExamSetupViewModel, onOpenExam: (Long) -> Unit) {
    LaunchedEffect(Unit) { vm.refresh() }
    var confirmStart by remember { mutableStateOf<(() -> Unit)?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text("Egzamin próbny", style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
        val start: (() -> Unit) -> Unit = { action -> if (vm.openExamId != null) confirmStart = action else action() }
        vm.openExamId?.let { id ->
            AccentTile(Accent.Amber, onClick = { onOpenExam(id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(32.dp))
                    Text("Wróć do trwającego egzaminu: ${vm.openExamLabel}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
            }
        }
        AccentTile(Accent.Teal, watermark = Icons.Rounded.EmojiEvents, padding = Spacing.xl) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    listOf("${Exam.QUESTIONS}" to "pytań", "${Exam.MINUTES}" to "minut", "${Exam.PASS_MARK}" to "próg").forEach { (n, l) ->
                        Column(Modifier.semantics(mergeDescendants = true) {}) {
                            Text(n, style = MaterialTheme.typography.displaySmall); Text(l, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Text("Bez podpowiedzi w trakcie. Możesz oznaczać pytania i wracać do nich. Czas biegnie także po zamknięciu aplikacji.", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = { start { vm.startRandom(onOpenExam) } }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Accent.Teal.end),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("startRandom"),
                ) { Text(if (vm.openExamId == null) "Rozpocznij egzamin losowy" else "Rozpocznij nowy egzamin losowy", style = MaterialTheme.typography.titleMedium) }
            }
        }
        SectionTitle("Archiwalne sesje KNF", Modifier.padding(top = Spacing.s))
        Text("Pytania i odpowiedzi w oryginalnej kolejności. Wynik liczony według klucza KNF z dnia egzaminu. Od 2025 r. KNF nie publikuje klucza, więc liczą się odpowiedzi ustalone z przepisów.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        vm.sessions.groupBy { it.examDate }.forEach { (date, sets) ->
            val (y, m, d) = date.split("-")
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$d.$m.$y", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text(if (sets.all { it.keyed == 0 }) "bez klucza KNF" else "klucz KNF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        sets.sortedBy { it.examSet.length }.forEach { s ->
                            FilledTonalButton(
                                onClick = { start { vm.startSession(s, onOpenExam) } },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = sessionLabel(s.examDate, s.examSet) },
                            ) { Text("Zestaw ${s.examSet}") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(LocalBarPadding.current))
    }
    confirmStart?.let { action ->
        AlertDialog(
            onDismissRequest = { confirmStart = null },
            title = { Text("Rozpocząć nowy egzamin?") },
            text = { Text("Trwający egzamin zostanie porzucony.") },
            confirmButton = { TextButton(onClick = { confirmStart = null; action() }) { Text("Rozpocznij") } },
            dismissButton = { TextButton(onClick = { confirmStart = null }) { Text("Anuluj") } },
        )
    }
}

// ---------------- Running exam ----------------

class ExamViewModel(private val repo: Repository, val examId: Long) : ViewModel() {
    var view by mutableStateOf<ExamView?>(null); private set
    var index by mutableIntStateOf(0); private set
    var finished by mutableStateOf(false); private set

    init {
        viewModelScope.launch {
            val v = repo.exam(examId)
            view = v
            index = v?.exam?.currentIndex ?: 0
            finished = v?.exam?.finishedAt != null
        }
    }

    fun select(optionId: String) {
        val v = view ?: return
        view = v.copy(items = v.items.map { if (it.position == index) it.copy(selected = optionId) else it })
        viewModelScope.launch { repo.select(examId, index, optionId) }
    }

    fun toggleFlag() {
        val v = view ?: return
        val now = !v.items[index].flagged
        view = v.copy(items = v.items.map { if (it.position == index) it.copy(flagged = now) else it })
        viewModelScope.launch { repo.flag(examId, index, now) }
    }

    fun goTo(i: Int) {
        val v = view ?: return
        index = i.coerceIn(0, v.items.lastIndex)
        viewModelScope.launch { repo.setCurrent(examId, index) }
    }

    fun finish(onDone: () -> Unit) = viewModelScope.launch {
        repo.finishExam(examId)
        finished = true
        onDone()
    }
}

private fun mmss(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

@Composable
fun ExamScreen(vm: ExamViewModel, onFinished: () -> Unit) {
    val v = vm.view
    if (v == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        return
    }
    if (vm.finished) { LaunchedEffect(Unit) { onFinished() }; return }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= v.exam.deadlineAt) { vm.finish(onFinished); break }
            delay(1000)
        }
    }
    var showGrid by remember { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }
    val item = v.items[vm.index]
    val remaining = Exam.remainingMs(v.exam.deadlineAt, now)
    val answered = v.items.count { it.selected != null }

    Column(Modifier.fillMaxSize()) {
        Surface(color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pytanie ${vm.index + 1} z ${v.items.size}", style = MaterialTheme.typography.titleSmall)
                    Text("Odpowiedzi: $answered/${v.items.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    mmss(remaining),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    color = if (remaining < 10 * 60_000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { contentDescription = "Pozostały czas ${remaining / 60000} minut" }.testTag("timer"),
                )
                IconToggleButton(checked = item.flagged, onCheckedChange = { vm.toggleFlag() }, modifier = Modifier.testTag("flag")) {
                    Icon(if (item.flagged) Icons.Filled.Flag else Icons.Outlined.Flag, contentDescription = if (item.flagged) "Usuń oznaczenie pytania" else "Oznacz pytanie, aby do niego wrócić", tint = if (item.flagged) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        SlimProgress(answered / v.items.size.toFloat(), Modifier.padding(horizontal = Spacing.l))
        Crossfade(showGrid, Modifier.weight(1f), animationSpec = tween(Motion.FAST), label = "overview") { overview ->
            if (overview) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text("Przegląd pytań", style = MaterialTheme.typography.titleLarge)
                Text("Wypełniony przycisk = odpowiedź zaznaczona, F = pytanie oznaczone. Dotknij numeru, aby przejść do pytania.", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    OutlinedButton(onClick = { showGrid = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Wróć do pytania") }
                    Button(onClick = { showGrid = false; confirmFinish = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("finishFromOverview")) { Text("Zakończ egzamin") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    v.items.forEach { it ->
                        val answeredIt = it.selected != null
                        val label = "${it.position + 1}${if (it.flagged) " F" else ""}"
                        val desc = "Pytanie ${it.position + 1}, ${if (answeredIt) "z odpowiedzią" else "bez odpowiedzi"}${if (it.flagged) ", oznaczone" else ""}"
                        val go = { vm.goTo(it.position); showGrid = false }
                        // Equal-width cells (widthIn) so one- and two-digit numbers line up in a grid.
                        val cell = Modifier.heightIn(min = 48.dp).widthIn(min = 72.dp).semantics { contentDescription = desc }
                        val pad = PaddingValues(horizontal = Spacing.xs)
                        if (answeredIt) Button(onClick = go, modifier = cell, contentPadding = pad) { Text(label) }
                        else OutlinedButton(onClick = go, modifier = cell, contentPadding = pad) { Text(label) }
                    }
                }
            } else QuestionTransition(item, { it.position }, Modifier.fillMaxSize()) { item ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l)) {
                    ReadingColumn {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                            if (item.flagged) Text("Oznaczone do powrotu", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text(item.question.text, style = QuestionTextStyle, modifier = Modifier.testTag("questionText"))
                            item.order.forEach { id ->
                                val o = item.question.option(id) ?: return@forEach
                                AnswerOption(o.text, if (item.selected == id) OptionState.Selected else OptionState.Neutral, enabled = true, onClick = { vm.select(id) }, modifier = Modifier.testTag("option_$id"))
                            }
                        }
                    }
                }
            }
        }
        Surface(color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
            // FlowRow: with a very large system font the buttons wrap to a second line instead of squeezing their labels.
            FlowRow(Modifier.fillMaxWidth().padding(Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                OutlinedButton(onClick = { vm.goTo(vm.index - 1) }, enabled = vm.index > 0, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null); Spacer(Modifier.width(Spacing.xs)); Text("Wstecz")
                }
                OutlinedButton(onClick = { showGrid = !showGrid }, modifier = Modifier.heightIn(min = 48.dp).testTag("overview")) {
                    Icon(Icons.Filled.GridView, contentDescription = null); Spacer(Modifier.width(Spacing.xs)); Text("Lista")
                }
                if (vm.index < v.items.lastIndex) {
                    Button(onClick = { vm.goTo(vm.index + 1) }, modifier = Modifier.heightIn(min = 48.dp).testTag("next")) {
                        Text("Dalej"); Spacer(Modifier.width(Spacing.xs)); Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(onClick = { confirmFinish = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("finish")) { Text("Zakończ") }
                }
            }
        }
    }
    if (confirmFinish) {
        val unanswered = v.items.size - answered
        val flagged = v.items.count { it.flagged }
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Zakończyć egzamin?") },
            text = { Text("Bez odpowiedzi: $unanswered. Oznaczone: $flagged.") },
            confirmButton = { TextButton(onClick = { confirmFinish = false; vm.finish(onFinished) }, modifier = Modifier.testTag("confirmFinish")) { Text("Zakończ") } },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Wróć do pytań") } },
        )
    }
}

// ---------------- Result and review ----------------

class ExamResultViewModel(private val repo: Repository, val examId: Long) : ViewModel() {
    var view by mutableStateOf<ExamView?>(null); private set
    var result by mutableStateOf<Exam.Result?>(null); private set
    var topicNames by mutableStateOf<Map<String, String>>(emptyMap()); private set

    init {
        viewModelScope.launch {
            val v = repo.exam(examId)
            view = v
            result = v?.let { repo.result(it) }
            topicNames = repo.topics().associate { it.code to it.name }
        }
    }
}

@Composable
fun ExamResultScreen(vm: ExamResultViewModel, onReview: (Int) -> Unit, onDone: () -> Unit) {
    // Saved, so returning from a reviewed question does not repeat the burst.
    var celebrated by rememberSaveable { mutableStateOf(false) }
    val celebrate = remember(vm.result) { vm.result?.passed == true && !celebrated }
    LaunchedEffect(celebrate) { if (celebrate) celebrated = true }
    Box(Modifier.fillMaxSize()) {
        ExamResultContent(vm, onReview, onDone)
        if (celebrate) Confetti()
    }
}

@Composable
private fun ExamResultContent(vm: ExamResultViewModel, onReview: (Int) -> Unit, onDone: () -> Unit) {
    val r = vm.result
    val v = vm.view
    if (r == null || v == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        return
    }
    val sc = LocalStatusColors.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text(sessionLabel(v.exam.examDate, v.exam.examSet), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AccentTile(if (r.passed) Accent.Teal else Accent.Rose, Modifier.fillMaxWidth().testTag("examResult"), padding = Spacing.xl) {
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                ProgressRing(r.score / r.total.coerceAtLeast(1).toFloat(), Color.White, Color.White.copy(alpha = 0.22f), diameter = 200.dp, stroke = 18.dp, sweep = 240f) { shown ->
                    Text(
                        "${(shown * r.total).roundToInt()}", modifier = Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = with(LocalDensity.current) { 64.dp.toSp() }, lineHeight = with(LocalDensity.current) { 72.dp.toSp() }),
                    )
                }
                Text(if (r.passed) "Zdany: ${r.score}/${r.total}" else "Niezdany: ${r.score}/${r.total}", style = MaterialTheme.typography.headlineSmall)
                Text("Próg zaliczenia: ${Exam.PASS_MARK} poprawnych odpowiedzi.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
        }
        if (v.exam.mode == "session" && v.items.all { it.question.officialOptionId == null }) {
            Banner(Icons.Filled.Info, "Sesja bez klucza KNF", "Wynik liczony według odpowiedzi ustalonych na podstawie przepisów, nie według klucza KNF.", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionTitle("Wynik według działów")
        Text("Od najsłabszego działu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        r.byTopic.forEach { t ->
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Row(Modifier.fillMaxWidth()) {
                    Text("${t.topic} ${vm.topicNames[t.topic] ?: ""}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("${t.correct}/${t.total}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                SlimProgress(t.correct / t.total.toFloat(), Modifier.padding(top = Spacing.xs), color = topicLook(t.topic).accent.start)
            }
        }
        SectionTitle("Omówienie błędów (${r.mistakes.size})")
        if (r.mistakes.isEmpty()) Text("Brak błędów.", style = MaterialTheme.typography.bodyLarge)
        v.items.filter { it.selected != it.scoring }.forEach { it ->
            Card(onClick = { onReview(it.position) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(Spacing.l)) {
                    Text("Pytanie ${it.position + 1}${if (it.selected == null) " · bez odpowiedzi" else ""}", style = MaterialTheme.typography.labelMedium, color = sc.incorrect)
                    Text(it.question.text, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                }
            }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Gotowe") }
    }
}

@Composable
fun ExamReviewScreen(vm: ExamResultViewModel, position: Int) {
    val v = vm.view ?: return
    val item = v.items.getOrNull(position) ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l)) {
        ReadingColumn {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text("Pytanie ${position + 1} · dział ${item.question.topic}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.question.text, style = QuestionTextStyle)
                item.order.forEach { id ->
                    val o = item.question.option(id) ?: return@forEach
                    val state = when {
                        id == item.selected && id == item.scoring -> OptionState.Correct
                        id == item.selected -> OptionState.Incorrect
                        id == item.scoring -> OptionState.MissedCorrect
                        else -> OptionState.Neutral
                    }
                    AnswerOption(o.text, state, enabled = false, onClick = {})
                }
                if (item.selected == null) Text("Nie zaznaczono odpowiedzi.", style = MaterialTheme.typography.titleSmall, color = LocalStatusColors.current.incorrect)
                StatusNotices(item.question)
                ExplanationView(item.question, item.order, scoringId = item.scoring)
                NoKeyNotice(item.question)
            }
        }
    }
}
