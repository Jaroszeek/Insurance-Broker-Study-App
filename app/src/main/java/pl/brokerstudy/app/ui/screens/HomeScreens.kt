package pl.brokerstudy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import pl.brokerstudy.app.ui.components.AccentIcon
import pl.brokerstudy.app.ui.components.AccentTile
import pl.brokerstudy.app.ui.components.LocalBarPadding
import pl.brokerstudy.app.ui.components.pressScale
import pl.brokerstudy.app.ui.components.topicLook
import pl.brokerstudy.app.ui.theme.Accent
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import pl.brokerstudy.app.ui.components.ProgressRing
import pl.brokerstudy.app.ui.components.SlimProgress
import pl.brokerstudy.app.ui.theme.Brand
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
    var topics by mutableStateOf<List<TopicStat>>(emptyList()); private set

    fun refresh() = viewModelScope.launch {
        total = repo.activeCount()
        openExam = repo.openExam()
        topics = repo.topicStats().filter { it.questions > 0 }
    }
}

@Composable
fun HomeScreen(vm: HomeViewModel, onContinue: () -> Unit, onReviews: () -> Unit, onOpenExam: (Long) -> Unit, onExam: () -> Unit, onTopic: (String) -> Unit, onAbout: () -> Unit) {
    LaunchedEffect(Unit) { vm.refresh() }
    val due by vm.due.collectAsState(initial = 0)
    val progress by vm.progress.collectAsState(initial = emptyList<ProgressEntity>())
    val exams by vm.exams.collectAsState(initial = emptyList<ExamEntity>())
    val seen = progress.count { it.timesSeen > 0 }
    val answers = progress.sumOf { it.timesSeen }
    val correct = progress.sumOf { it.timesCorrect }
    val share = if (vm.total == 0) 0f else seen / vm.total.toFloat()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Row(Modifier.padding(start = Spacing.l, end = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                Text("Egzamin brokerski KNF", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(if (seen == 0) "Zaczynamy?" else "Uczymy się dalej", style = MaterialTheme.typography.displaySmall)
            }
            IconButton(onClick = onAbout) { Icon(Icons.Outlined.Info, contentDescription = "O aplikacji") }
        }
        Column(Modifier.padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            AccentTile(Accent.Violet, padding = Spacing.xl) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                        ProgressRing(share, Brand.gold, Color.White.copy(alpha = 0.22f), diameter = 116.dp, stroke = 12.dp) {
                            // Repeats the text beside it, so hidden from TalkBack; dp-based size keeps it inside the ring at any font scale.
                            Text(
                                if (seen > 0 && share < 0.01f) "<1%" else "${(share * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = with(LocalDensity.current) { 28.dp.toSp() }), modifier = Modifier.clearAndSetSemantics {},
                            )
                        }
                        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text("Przerobione pytania: $seen\u00A0z\u00A0${vm.total}", style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (answers == 0) "Skuteczność: brak odpowiedzi" else "Skuteczność: ${(100.0 * correct / answers).roundToInt()}% ($correct z $answers odpowiedzi)",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Button(
                        onClick = onContinue, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Accent.Violet.end),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("continue"),
                    ) {
                        Text(if (seen == 0) "Zacznij naukę" else "Kontynuuj naukę", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(Spacing.s)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                }
            }
            vm.openExam?.let { e ->
                AccentTile(Accent.Amber, Modifier.fillMaxWidth(), onClick = { onOpenExam(e.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(32.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Wróć do egzaminu", style = MaterialTheme.typography.titleMedium)
                            Text("${sessionLabel(e.examDate, e.examSet)} · czas biegnie", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                StatTile(Accent.Rose, Icons.Rounded.Replay, "$due", "do powtórki na dziś", onReviews, Modifier.weight(1f))
                val last = exams.firstOrNull()
                StatTile(Accent.Teal, Icons.Rounded.EmojiEvents, last?.let { "${it.score}/${it.total}" } ?: "100", if (last != null) "ostatni egzamin próbny" else "pytań w egzaminie próbnym", onExam, Modifier.weight(1f))
            }
        }
        if (vm.topics.isNotEmpty()) {
            SectionTitle("Ucz się działami", Modifier.padding(start = Spacing.l, top = Spacing.s))
            // Weakest first once there is enough data, otherwise the exam order.
            val weak = weakest(vm.topics)
            LazyRow(contentPadding = PaddingValues(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                items(weak + (vm.topics - weak.toSet()), key = { it.code }) { t ->
                    val look = topicLook(t.code)
                    AccentTile(look.accent, Modifier.width(176.dp).heightIn(min = 168.dp), onClick = { onTopic(t.code) }, watermark = look.icon) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text(t.code + if (t in weak) " · słaby" else "", style = MaterialTheme.typography.titleLarge)
                            Text(t.name.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            Text("${t.seen} z ${t.questions}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(LocalBarPadding.current))
    }
}

/** Square-ish dashboard tile with one big number. */
@Composable
private fun StatTile(accent: Accent, icon: ImageVector, value: String, label: String, onClick: () -> Unit, modifier: Modifier) {
    AccentTile(accent, modifier.fillMaxHeight().heightIn(min = 156.dp), onClick = onClick, watermark = icon) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(Spacing.m))
            Text(value, style = MaterialTheme.typography.displaySmall, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text("Nauka według działów", style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
        if (weak.isNotEmpty()) {
            SectionTitle("Najsłabsze działy")
            weak.forEach { TopicRow(it, weakFlag = true, onClick = { onTopic(it.code) }) }
        }
        listOf("I." to "Część I – teoria i prawo", "II." to "Część II – praktyka").forEach { (prefix, title) ->
            SectionTitle(title, Modifier.padding(top = Spacing.s))
            vm.stats.filter { it.code.startsWith(prefix) }.forEach { TopicRow(it, weakFlag = it in weak, onClick = { onTopic(it.code) }) }
        }
        Spacer(Modifier.height(LocalBarPadding.current))
    }
}

@Composable
private fun TopicRow(t: TopicStat, weakFlag: Boolean, onClick: () -> Unit) {
    val look = topicLook(t.code)
    val source = remember { MutableInteractionSource() }
    val on = t.questions > 0
    Surface(
        onClick = onClick, enabled = on, interactionSource = source, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (on) 2.dp else 0.dp, modifier = Modifier.fillMaxWidth().pressScale(source),
    ) {
        Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            if (on) AccentIcon(look.icon, look.accent, size = 52.dp)
            else Box(Modifier.size(52.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Icon(look.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (weakFlag) {
                        Spacer(Modifier.width(Spacing.s))
                        Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(" słaby", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
                Text(t.name.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (!on) "Brak pytań w bazie z tego działu"
                    else "Pytań: ${t.questions} · przerobione: ${t.seen} · skuteczność: ${t.accuracy?.let { "${(it * 100).roundToInt()}%" } ?: "–"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (on) SlimProgress(t.seen / t.questions.toFloat(), Modifier.padding(top = Spacing.xs), color = look.accent.start)
            }
        }
    }
}

// ---------------- About ----------------

class AboutViewModel(private val repo: Repository) : ViewModel() {
    var meta by mutableStateOf<Map<String, String>>(emptyMap()); private set
    init {
        viewModelScope.launch {
            meta = listOf("knfUrl", "legalStatusDate", "questionCount", "authoredCount", "sessionRange", "builtOn").associateWith { repo.meta(it) ?: "" }
        }
    }
}

@Composable
fun AboutScreen(vm: AboutViewModel) {
    val uri = LocalUriHandler.current
    val m = vm.meta
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        SectionTitle("Źródło pytań")
        Text("Pytania pochodzą z testów egzaminacyjnych dla brokerów ubezpieczeniowych opublikowanych przez Urząd Komisji Nadzoru Finansowego (${m["sessionRange"]}, ${m["questionCount"]} unikalnych pytań). Treść pytań przepisano dosłownie.", style = MaterialTheme.typography.bodyLarge)
        Text("Do działów, z których KNF opublikowała najwyżej kilka pytań, dodano ${m["authoredCount"]} pytań autorskich przygotowanych przez AI. Mają oznaczenie „Pytanie autorskie” i nie pojawiają się w egzaminie próbnym.", style = MaterialTheme.typography.bodyLarge)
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
