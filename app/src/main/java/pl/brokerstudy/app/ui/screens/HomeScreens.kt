package pl.brokerstudy.app.ui.screens

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import pl.brokerstudy.app.ui.components.ActionCard
import pl.brokerstudy.app.ui.components.HeroCard
import pl.brokerstudy.app.ui.components.ProgressRing
import pl.brokerstudy.app.ui.components.SlimProgress
import pl.brokerstudy.app.ui.theme.Brand
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pl.brokerstudy.app.data.ExamEntity
import pl.brokerstudy.app.data.ProgressEntity
import pl.brokerstudy.app.data.Repository
import pl.brokerstudy.app.data.TopicStat
import pl.brokerstudy.app.ui.components.SectionTitle
import pl.brokerstudy.app.ui.components.clickableUrl
import pl.brokerstudy.app.ui.theme.Spacing
import kotlin.math.roundToInt

// ---------------- Start ----------------

class HomeViewModel(private val repo: Repository) : ViewModel() {
    val due = repo.dueCount()
    val progress = repo.observeProgress()
    val exams = repo.finishedExams()
    var total by mutableIntStateOf(0); private set
    var openExam by mutableStateOf<ExamEntity?>(null); private set

    fun refresh() = viewModelScope.launch {
        total = repo.activeCount()
        openExam = repo.openExam()
    }
}

@Composable
fun HomeScreen(vm: HomeViewModel, onContinue: () -> Unit, onReviews: () -> Unit, onOpenExam: (Long) -> Unit, onExam: () -> Unit) {
    LaunchedEffect(Unit) { vm.refresh() }
    val due by vm.due.collectAsState(initial = 0)
    val progress by vm.progress.collectAsState(initial = emptyList<ProgressEntity>())
    val exams by vm.exams.collectAsState(initial = emptyList<ExamEntity>())
    val seen = progress.count { it.timesSeen > 0 }
    val answers = progress.sumOf { it.timesSeen }
    val correct = progress.sumOf { it.timesCorrect }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Text("Egzamin brokerski KNF", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        val share = if (vm.total == 0) 0f else seen / vm.total.toFloat()
        HeroCard {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    ProgressRing(share, Brand.gold, Color.White.copy(alpha = 0.16f)) {
                        // Repeats the text beside it, so hidden from TalkBack; dp-based size keeps it inside the ring at any font scale.
                        Text(
                            if (seen > 0 && share < 0.01f) "<1%" else "${(share * 100).toInt()}%", color = Brand.onHero,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = with(LocalDensity.current) { 22.dp.toSp() }), modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Twój postęp", style = MaterialTheme.typography.labelLarge, color = Brand.gold)
                        Text("Przerobione pytania: $seen\u00A0z\u00A0${vm.total}", style = MaterialTheme.typography.titleMedium, color = Brand.onHero)
                        Text(
                            if (answers == 0) "Skuteczność: brak odpowiedzi" else "Skuteczność: ${(100.0 * correct / answers).roundToInt()}% ($correct z $answers odpowiedzi)",
                            style = MaterialTheme.typography.bodyMedium, color = Brand.onHeroMuted,
                        )
                    }
                }
                Button(
                    onClick = onContinue, colors = ButtonDefaults.buttonColors(containerColor = Brand.gold, contentColor = Brand.onGold),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("continue"),
                ) {
                    Text(if (seen == 0) "Zacznij naukę" else "Kontynuuj naukę", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(Spacing.s)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
        vm.openExam?.let { e ->
            ActionCard(
                Icons.Rounded.Timer, "Wróć do egzaminu: ${sessionLabel(e.examDate, e.examSet)}", "Czas biegnie dalej", { onOpenExam(e.id) },
                container = MaterialTheme.colorScheme.tertiaryContainer, content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        ActionCard(Icons.Rounded.Replay, "Powtórki na dziś: $due", if (due == 0) "Na dziś nie masz powtórek" else "Najlepszy moment, żeby je utrwalić", onReviews)
        ActionCard(
            Icons.Rounded.Quiz, "Egzamin próbny",
            exams.firstOrNull()?.let { e -> "Ostatni egzamin: ${e.score}/${e.total} – ${if ((e.score ?: 0) >= 75) "zdany" else "niezdany"}" } ?: "100 pytań, 120 minut, próg 75", onExam,
        )
    }
}

// ---------------- Topics ----------------

class TopicsViewModel(private val repo: Repository) : ViewModel() {
    var stats by mutableStateOf<List<TopicStat>>(emptyList()); private set
    fun refresh() = viewModelScope.launch { stats = repo.topicStats() }
}

/** Weakest topics: lowest accuracy among topics with at least 5 answers. */
fun weakest(stats: List<TopicStat>, n: Int = 3) = stats.filter { it.answered >= 5 }.sortedBy { it.accuracy }.take(n)

@Composable
fun TopicsScreen(vm: TopicsViewModel, onTopic: (String) -> Unit) {
    LaunchedEffect(Unit) { vm.refresh() }
    val weak = weakest(vm.stats)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text("Nauka według działów", style = MaterialTheme.typography.headlineSmall)
        if (weak.isNotEmpty()) {
            SectionTitle("Najsłabsze działy")
            weak.forEach { TopicRow(it, weakFlag = true, onClick = { onTopic(it.code) }) }
            Spacer(Modifier.size(Spacing.s))
        }
        SectionTitle("Wszystkie działy (zakres egzaminu)")
        vm.stats.forEach { TopicRow(it, weakFlag = it in weak, onClick = { onTopic(it.code) }) }
    }
}

@Composable
private fun TopicRow(t: TopicStat, weakFlag: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick, enabled = t.questions > 0, modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(t.code, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.widthIn(min = 48.dp).padding(end = Spacing.s))
                Text(t.name.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            val acc = t.accuracy
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (t.questions == 0) "Brak pytań w bazie z tego działu"
                    else "Pytań: ${t.questions} · przerobione: ${t.seen} · skuteczność: ${acc?.let { "${(it * 100).roundToInt()}%" } ?: "–"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                if (weakFlag) {
                    Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(" słaby", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
            }
            if (t.questions > 0) SlimProgress(t.seen / t.questions.toFloat())
        }
    }
}

// ---------------- About ----------------

class AboutViewModel(private val repo: Repository) : ViewModel() {
    var meta by mutableStateOf<Map<String, String>>(emptyMap()); private set
    init {
        viewModelScope.launch {
            meta = listOf("knfUrl", "legalStatusDate", "questionCount", "sessionRange", "builtOn").associateWith { repo.meta(it) ?: "" }
        }
    }
}

@Composable
fun AboutScreen(vm: AboutViewModel) {
    val uri = LocalUriHandler.current
    val m = vm.meta
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text("O aplikacji", style = MaterialTheme.typography.headlineSmall)
        SectionTitle("Źródło pytań")
        Text("Pytania pochodzą z testów egzaminacyjnych dla brokerów ubezpieczeniowych opublikowanych przez Urząd Komisji Nadzoru Finansowego (${m["sessionRange"]}, ${m["questionCount"]} unikalnych pytań). Treść pytań przepisano dosłownie.", style = MaterialTheme.typography.bodyLarge)
        Text(
            m["knfUrl"] ?: "", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline,
            modifier = Modifier.heightIn(min = 48.dp).clickableUrl { m["knfUrl"]?.let { runCatching { uri.openUri(it) } } }.padding(vertical = Spacing.s),
        )
        SectionTitle("Stan prawny")
        Text("Wyjaśnienia uwzględniają przepisy według stanu na ${m["legalStatusDate"]}. Przy każdym wyjaśnieniu podano przepis, link i datę sprawdzenia.", style = MaterialTheme.typography.bodyLarge)
        SectionTitle("Wyjaśnienia przygotowała AI")
        Text("Odpowiedzi i wyjaśnienia przygotowały modele sztucznej inteligencji (Claude, Anthropic) na podstawie tekstów aktów prawnych z ISAP, ELI i EUR-Lex. Każde wyjaśnienie sprawdził niezależny agent, ale mogą zdarzyć się błędy – w razie wątpliwości sięgnij do przepisu.", style = MaterialTheme.typography.bodyLarge)
        SectionTitle("Oznaczenia")
        Text("• Zmiana prawa – pokazujemy odpowiedź według obecnych przepisów, a pod nią klucz KNF z dnia egzaminu.\n• Do sprawdzenia – wątpliwe pytanie; zaliczana jest odpowiedź z klucza KNF.\n• Nieaktualne – po zmianach prawa żadna odpowiedź nie jest poprawna; pytanie występuje tylko w archiwalnej sesji.\n• KNF nie opublikowała klucza – od 2025 r. KNF publikuje pytania bez klucza; odpowiedź ustalono z przepisów i potwierdzono niezależnie.\n• W archiwalnej sesji KNF wynik liczony jest według oryginalnego klucza.", style = MaterialTheme.typography.bodyLarge)
        SectionTitle("Prywatność")
        Text("Aplikacja działa w całości offline. Nie ma kont, reklam ani analityki. Postęp jest zapisywany tylko na tym urządzeniu.", style = MaterialTheme.typography.bodyLarge)
        Text("Baza pytań z ${m["builtOn"]}. Czcionka Plus Jakarta Sans (SIL Open Font License 1.1).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)
    }
}
