package pl.brokerstudy.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.brokerstudy.app.ui.theme.Brand
import pl.brokerstudy.app.ui.theme.Motion
import pl.brokerstudy.app.ui.theme.Spacing

/** Navy gradient card with two soft circles: the one strong brand surface on a screen. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(Brand.heroStart, Brand.heroEnd)))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.05f), radius = size.width * 0.42f, center = Offset(size.width, 0f))
                drawCircle(Color.White.copy(alpha = 0.04f), radius = size.width * 0.30f, center = Offset(size.width * 0.9f, size.height))
            }
            .padding(Spacing.xl),
    ) { content() }
}

/** Progress ring that fills once when it appears. Decorative: the caller also gives the value as text. */
@Composable
fun ProgressRing(progress: Float, color: Color, track: Color, modifier: Modifier = Modifier, diameter: Dp = 96.dp, stroke: Dp = 9.dp, center: @Composable BoxScope.() -> Unit) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), tween(Motion.SLOW, easing = Motion.emphasized)) }
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(stroke / 2)) {
            val s = Stroke(stroke.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, useCenter = false, style = s)
            if (shown.value > 0f) drawArc(color, -90f, 360f * shown.value, useCenter = false, style = s)
        }
        center()
    }
}

/** Slim rounded progress bar that animates to its value. */
@Composable
fun SlimProgress(progress: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), tween(Motion.MEDIUM, easing = Motion.emphasized)) }
    LinearProgressIndicator(
        progress = { shown.value }, modifier = modifier.fillMaxWidth().heightIn(min = 6.dp).clip(CircleShape), color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
    )
}

/** Full-width action: icon badge, title, optional subtitle, chevron. */
@Composable
fun ActionCard(
    icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit, modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer, content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.small).background(container), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Slides between questions in reading direction. The outgoing question keeps its own [state] snapshot,
 * so it never flashes the next question's text; changes within one question do not animate the page.
 */
@Composable
fun <T> QuestionTransition(state: T, position: (T) -> Int, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = state, modifier = modifier, contentKey = position, label = "question",
        transitionSpec = {
            val dir = if (position(targetState) >= position(initialState)) 1 else -1
            (slideInHorizontally(tween(Motion.MEDIUM, easing = Motion.emphasized)) { dir * it / 5 } + fadeIn(tween(Motion.MEDIUM - 80, delayMillis = 80))) togetherWith
                (slideOutHorizontally(tween(Motion.MEDIUM, easing = Motion.emphasized)) { -dir * it / 5 } + fadeOut(tween(Motion.FAST / 2))) using SizeTransform(clip = false)
        },
    ) { s ->
        // The page on its way out must not be read by TalkBack or receive accessibility actions.
        val leaving = position(s) != position(state)
        Box(if (leaving) Modifier.clearAndSetSemantics {} else Modifier) { content(s) }
    }
}
