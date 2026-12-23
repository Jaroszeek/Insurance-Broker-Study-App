package pl.brokerstudy.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.brokerstudy.app.ui.theme.Accent
import pl.brokerstudy.app.ui.theme.Brand
import pl.brokerstudy.app.ui.theme.Motion
import pl.brokerstudy.app.ui.theme.Spacing
import kotlin.random.Random

/** Space taken by the floating tab bar; scrolling tab screens add it below their content. 0 on detail screens. */
val LocalBarPadding = staticCompositionLocalOf { 0.dp }

/** Soft coloured light behind every screen. */
@Composable
fun AuroraBackground(content: @Composable BoxScope.() -> Unit) {
    val dark = isSystemInDarkTheme()
    val base = MaterialTheme.colorScheme.background
    val a = if (dark) 0.42f else 0.22f
    Box(
        Modifier.fillMaxSize().background(base).drawBehind {
            fun glow(c: Color, x: Float, y: Float, r: Float, alpha: Float) {
                val center = Offset(size.width * x, size.height * y)
                val radius = size.maxDimension * r
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)), center, radius), radius, center)
            }
            glow(Accent.Violet.start, 0.05f, 0.0f, 0.42f, a)
            glow(Accent.Rose.start, 1.0f, 0.10f, 0.32f, a * 0.75f)
            glow(Accent.Teal.start, 1.05f, 0.85f, 0.36f, a * 0.55f)
        },
        content = content,
    )
}

/** Springy shrink while pressed. */
@Composable
fun Modifier.pressScale(source: InteractionSource, to: Float = 0.96f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) to else 1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "press")
    return graphicsLayer { scaleX = s; scaleY = s }
}

/** Gradient tile with large translucent rings and an oversized icon in the corner. White text on every accent passes 4.5:1. */
@Composable
fun AccentTile(
    accent: Accent, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, watermark: ImageVector? = null,
    padding: Dp = Spacing.l, content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val base = if (onClick != null) modifier.pressScale(source) else modifier
    Box(
        base.clip(MaterialTheme.shapes.large).background(Brush.linearGradient(listOf(accent.start, accent.end)))
            .drawBehind {
                val w = Color.White
                drawCircle(w.copy(alpha = 0.07f), size.minDimension * 0.62f, Offset(size.width, 0f))
                drawCircle(w.copy(alpha = 0.10f), size.minDimension * 0.40f, Offset(size.width, 0f), style = Stroke(1.5.dp.toPx()))
            }
            .then(if (onClick != null) Modifier.clickable(source, ripple(color = Color.White), role = Role.Button, onClick = onClick) else Modifier),
    ) {
        if (watermark != null) Icon(
            watermark, contentDescription = null, tint = Color.White.copy(alpha = 0.13f),
            modifier = Modifier.align(Alignment.BottomEnd).size(116.dp).graphicsLayer { translationX = 26.dp.toPx(); translationY = 26.dp.toPx(); rotationZ = -14f },
        )
        CompositionLocalProvider(LocalContentColor provides Color.White) { Box(Modifier.fillMaxWidth().padding(padding), content = content) }
    }
}

/** Icon on a gradient squircle. */
@Composable
fun AccentIcon(icon: ImageVector, accent: Accent, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Box(modifier.size(size).clip(MaterialTheme.shapes.medium).background(Brush.linearGradient(listOf(accent.start, accent.end))), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.52f))
    }
}

/**
 * Progress arc that fills once when it appears. [sweep] 360 = ring, 240 = gauge.
 * Decorative: the caller also gives the value as text.
 */
@Composable
fun ProgressRing(
    progress: Float, color: Color, track: Color, modifier: Modifier = Modifier, diameter: Dp = 96.dp, stroke: Dp = 10.dp, sweep: Float = 360f,
    center: @Composable BoxScope.(Float) -> Unit = {},
) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), tween(Motion.SLOW, easing = Motion.emphasized)) }
    val from = if (sweep >= 360f) -90f else 90f + (360f - sweep) / 2
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(stroke / 2)) {
            val s = Stroke(stroke.toPx(), cap = StrokeCap.Round)
            drawArc(track, from, sweep, useCenter = false, style = s)
            if (shown.value > 0f) drawArc(color, from, sweep * shown.value, useCenter = false, style = s)
        }
        center(shown.value)
    }
}

/** Slim rounded progress bar that animates to its value. */
@Composable
fun SlimProgress(progress: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), tween(Motion.MEDIUM, easing = Motion.emphasized)) }
    LinearProgressIndicator(
        progress = { shown.value }, modifier = modifier.fillMaxWidth().heightIn(min = 8.dp).clip(CircleShape), color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
    )
}

/** One burst of confetti for a passed exam. With system animations off it draws nothing. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val colors = listOf(Accent.Violet.start, Accent.Rose.start, Accent.Teal.start, Accent.Amber.start, Brand.gold)
    val bits = remember { List(90) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }
    Canvas(modifier.fillMaxSize()) {
        val p = t.value
        if (p <= 0f || p >= 1f) return@Canvas
        bits.forEachIndexed { i, b ->
            val y = size.height * (-0.15f - b[1] * 0.35f + p * (1.25f + b[2] * 0.5f))
            val x = size.width * b[0] + (b[3] - 0.5f) * size.width * 0.35f * p
            rotate(b[3] * 360f + p * 540f, Offset(x, y)) {
                drawRect(colors[i % colors.size].copy(alpha = (1f - p) * 1.6f.coerceAtMost(1f)), Offset(x, y), Size(8.dp.toPx(), 13.dp.toPx()))
            }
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
            (slideInHorizontally(tween(Motion.MEDIUM, easing = Motion.emphasized)) { dir * it / 3 } + fadeIn(tween(Motion.MEDIUM - 80, delayMillis = 80))) togetherWith
                (slideOutHorizontally(tween(Motion.MEDIUM, easing = Motion.emphasized)) { -dir * it / 3 } + fadeOut(tween(Motion.FAST / 2))) using SizeTransform(clip = false)
        },
    ) { s ->
        // The page on its way out must not be read by TalkBack or receive accessibility actions.
        val leaving = position(s) != position(state)
        Box(if (leaving) Modifier.clearAndSetSemantics {} else Modifier) { content(s) }
    }
}
