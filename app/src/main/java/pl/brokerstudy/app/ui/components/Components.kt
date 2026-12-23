package pl.brokerstudy.app.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import pl.brokerstudy.app.ui.theme.Accent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import pl.brokerstudy.app.ui.theme.Motion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.brokerstudy.app.data.QuestionView
import pl.brokerstudy.app.domain.Status
import pl.brokerstudy.app.ui.theme.LocalStatusColors
import pl.brokerstudy.app.ui.theme.Spacing

enum class OptionState { Neutral, Selected, Correct, Incorrect, MissedCorrect }

/** One answer option. Result states use colour + icon + text label. */
@Composable
fun AnswerOption(text: String, state: OptionState, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sc = LocalStatusColors.current
    val cs = MaterialTheme.colorScheme
    val (container, content, border, icon, label) = when (state) {
        OptionState.Neutral -> Style(cs.surface, cs.onSurface, cs.outline, Icons.Filled.RadioButtonUnchecked, null)
        OptionState.Selected -> Style(cs.primaryContainer, cs.onPrimaryContainer, cs.primary, Icons.Filled.RadioButtonChecked, "Zaznaczona")
        OptionState.Correct -> Style(sc.correctContainer, sc.onCorrectContainer, sc.correct, Icons.Filled.CheckCircle, "Twoja odpowiedź – poprawna")
        OptionState.Incorrect -> Style(sc.incorrectContainer, sc.onIncorrectContainer, sc.incorrect, Icons.Filled.Cancel, "Twoja odpowiedź – błędna")
        OptionState.MissedCorrect -> Style(sc.correctContainer, sc.onCorrectContainer, sc.correct, Icons.Filled.CheckCircle, "Poprawna odpowiedź")
    }
    val iconTint = when (state) {
        OptionState.Correct, OptionState.MissedCorrect -> sc.correct
        OptionState.Incorrect -> sc.incorrect
        OptionState.Selected -> cs.primary
        OptionState.Neutral -> cs.outline
    }
    val bg by animateColorAsState(container, tween(Motion.FAST), label = "optionBackground")
    val line by animateColorAsState(border, tween(Motion.FAST), label = "optionBorder")
    val source = remember { MutableInteractionSource() }
    Surface(
        color = bg, contentColor = content, shadowElevation = if (state == OptionState.Neutral) 2.dp else 0.dp, shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (state == OptionState.Neutral) 1.dp else 2.5.dp, line),
        modifier = modifier
            .fillMaxWidth()
            .pressScale(source, 0.98f)
            .heightIn(min = 64.dp)
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = state != OptionState.Neutral && state != OptionState.MissedCorrect, interactionSource = source, indication = ripple(), enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.padding(top = 2.dp).size(22.dp))
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f)) {
                if (label != null && state != OptionState.Selected) {
                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private data class Style(val container: Color, val content: Color, val border: Color, val icon: ImageVector, val label: String?)

@Composable
fun Banner(icon: ImageVector, title: String, body: String?, container: Color, content: Color, modifier: Modifier = Modifier) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.medium, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(Spacing.l)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(Spacing.m))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (!body.isNullOrBlank()) Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Small "do sprawdzenia" chip: icon + text. */
@Composable
fun ReviewBadge(modifier: Modifier = Modifier) {
    val sc = LocalStatusColors.current
    Surface(color = sc.reviewContainer, contentColor = sc.onReviewContainer, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Row(Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(Spacing.xs))
            Text("do sprawdzenia", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Shown above an own practice question, so it is never taken for a KNF one. */
@Composable
fun AuthoredBadge(modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Text("Pytanie autorskie", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs))
    }
}

/** Status notices shown with a question (key from KNF, law changes, review state). */
@Composable
fun StatusNotices(q: QuestionView, modifier: Modifier = Modifier) {
    val sc = LocalStatusColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (q.status == Status.CHANGED_BY_LAW) {
            val lc = q.lawChange
            val official = q.option(q.officialOptionId)?.text
            Banner(
                Icons.Filled.Gavel, "Zmiana prawa – odpowiedź według obecnych przepisów",
                buildString {
                    if (official != null) append("Klucz KNF z dnia egzaminu: „$official”.\n")
                    if (lc != null) append("${lc.description} (${lc.amendingAct}, ${lc.reference}, w mocy od ${lc.effectiveDate}).")
                },
                sc.infoContainer, sc.onInfoContainer,
            )
        }
        if (Status.needsBadge(q.status)) {
            Banner(
                Icons.Filled.ReportProblem, "Do sprawdzenia",
                (if (q.officialOptionId != null) "Zaliczana jest odpowiedź z klucza KNF. " else "") + (q.statusNote ?: ""),
                sc.reviewContainer, sc.onReviewContainer,
            )
        }
        if (q.status == Status.OBSOLETE) {
            Banner(Icons.Filled.Info, "Pytanie nieaktualne", q.statusNote ?: "Po zmianach prawa żadna odpowiedź nie jest dziś poprawna. Wynik liczony według klucza KNF z dnia egzaminu.", sc.infoContainer, sc.onInfoContainer)
        }
    }
}

/** Neutral background information, so it goes below the explanation. */
@Composable
fun NoKeyNotice(q: QuestionView, modifier: Modifier = Modifier) {
    if (q.authored) Banner(
        Icons.Filled.Info, "Pytanie autorskie, nie z egzaminu KNF",
        "KNF zadaje z tego działu bardzo mało pytań albo żadnych, więc to pytanie przygotowała i sprawdziła AI na podstawie podanych źródeł. Nie pojawia się w egzaminie próbnym.",
        MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, modifier,
    )
    else if (q.officialOptionId == null) Banner(
        Icons.Filled.Info, "KNF nie opublikowała klucza",
        "Od 2025 r. KNF publikuje pytania bez klucza odpowiedzi. Odpowiedź ustalono na podstawie przepisów i sprawdzono niezależnie.",
        MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, modifier,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.semantics { heading() })
}

/** One explanation section: gradient icon, title, content. */
@Composable
private fun InfoCard(icon: ImageVector, accent: Accent, title: String, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentIcon(icon, accent, size = 40.dp)
                Spacer(Modifier.width(Spacing.m))
                SectionTitle(title)
            }
            content()
        }
    }
}

/** Explanation: summary, why correct, why each other option is wrong, provisions with links. */
@Composable
fun ExplanationView(q: QuestionView, order: List<String>, modifier: Modifier = Modifier, scoringId: String = q.currentOptionId) {
    val uri = LocalUriHandler.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        AccentTile(Accent.Violet, watermark = Icons.Rounded.Lightbulb, padding = Spacing.xl) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                SectionTitle("W skrócie")
                Text(q.summary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            }
        }
        InfoCard(Icons.Rounded.Check, Accent.Teal, "Dlaczego ta odpowiedź") {
            if (scoringId != q.currentOptionId) {
                Text(
                    if (q.status == Status.CHANGED_BY_LAW || q.status == Status.OBSOLETE)
                        "W tej sesji liczy się klucz KNF z dnia egzaminu. Wyjaśnienie opisuje obecny stan prawny."
                    else "Analiza przepisów wskazuje inną odpowiedź niż klucz KNF (patrz uwaga „Do sprawdzenia”).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            q.option(q.currentOptionId)?.let { Text("„${it.text}”", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
            Text(q.whyCorrect, style = MaterialTheme.typography.bodyLarge)
        }
        InfoCard(Icons.Rounded.Close, Accent.Rose, "Dlaczego nie pozostałe") {
            order.filter { it != q.currentOptionId }.mapNotNull { q.option(it) }.forEachIndexed { i, o ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text("„${o.text}”", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(o.whyWrong ?: "", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (q.sources.isNotEmpty()) InfoCard(Icons.Rounded.Gavel, Accent.Blue, "Przepisy i źródła") {
            q.sources.forEach { s ->
                Surface(
                    onClick = { runCatching { uri.openUri(s.url) } }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Row(Modifier.padding(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.provision.ifBlank { "Źródło" }, style = MaterialTheme.typography.titleSmall)
                            Text(s.act, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            // Host only: the full address opens on tap and long URLs are noise.
                            Text(s.url.substringAfter("://").substringBefore("/").removePrefix("www."), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(Spacing.s))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Otwórz źródło w przeglądarce", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Text("Stan prawny sprawdzony: ${q.sources.first().checkedOn}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Centers long text with a readable max width. */
@Composable
fun ReadingColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = Spacing.readingMaxWidth).fillMaxWidth()) { content() }
    }
}
