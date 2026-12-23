package pl.brokerstudy.app.ui

import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import pl.brokerstudy.app.ui.components.AuroraBackground
import pl.brokerstudy.app.ui.components.LocalBarPadding
import pl.brokerstudy.app.ui.theme.Accent
import pl.brokerstudy.app.ui.theme.Spacing
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import pl.brokerstudy.app.ui.theme.Motion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.brokerstudy.app.data.Repository
import pl.brokerstudy.app.ui.screens.AboutScreen
import pl.brokerstudy.app.ui.screens.AboutViewModel
import pl.brokerstudy.app.ui.screens.ExamResultScreen
import pl.brokerstudy.app.ui.screens.ExamResultViewModel
import pl.brokerstudy.app.ui.screens.ExamReviewScreen
import pl.brokerstudy.app.ui.screens.ExamScreen
import pl.brokerstudy.app.ui.screens.ExamSetupScreen
import pl.brokerstudy.app.ui.screens.ExamSetupViewModel
import pl.brokerstudy.app.ui.screens.ExamViewModel
import pl.brokerstudy.app.ui.screens.HomeScreen
import pl.brokerstudy.app.ui.screens.HomeViewModel
import pl.brokerstudy.app.ui.screens.StudyScreen
import pl.brokerstudy.app.ui.screens.StudyViewModel
import pl.brokerstudy.app.ui.screens.TopicsScreen
import pl.brokerstudy.app.ui.screens.TopicsViewModel

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("home", "Start", Icons.Outlined.Home, Icons.Rounded.Home),
    Tab("topics", "Działy", Icons.Outlined.Category, Icons.Rounded.Category),
    Tab("exam", "Egzamin", Icons.Outlined.Quiz, Icons.Rounded.Quiz),
    Tab("reviews", "Powtórki", Icons.Outlined.Replay, Icons.Rounded.Replay),
)

@Composable
private inline fun <reified VM : androidx.lifecycle.ViewModel> vm(key: String? = null, noinline create: () -> VM): VM =
    viewModel(key = key, factory = viewModelFactory { initializer { create() } })

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav(repo: Repository, nav: NavHostController = rememberNavController()) {
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val isTab = tabs.any { it.route == route }
    fun goTab(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    // Height of the tab bar; tab pages keep this much space at the bottom.
    var barHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current

    @Composable
    fun TabPage(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalBarPadding provides barHeight) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 720.dp)) { content() }
            }
        }

    @Composable
    fun DetailPage(title: String, edgeToEdge: Boolean = false, content: @Composable () -> Unit) = Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Wstecz") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { pad ->
        // edgeToEdge: the page draws behind the system navigation bar and pads its own bottom.
        Box(if (edgeToEdge) Modifier.padding(top = pad.calculateTopPadding()).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)) else Modifier.padding(pad)) { content() }
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        AuroraBackground {
            // Every destination owns its bars, so nothing jumps while two screens are visible.
            NavHost(
                nav, startDestination = "home", modifier = Modifier.fillMaxSize(),
                enterTransition = { if (betweenTabs()) tabEnter else slideIntoContainer(SlideDirection.Start, slide) { it / 4 } + fadeIn(fadeInSpec) },
                exitTransition = { if (betweenTabs()) tabExit else slideOutOfContainer(SlideDirection.Start, slide) { it / 4 } + fadeOut(fadeOutSpec) },
                popEnterTransition = { if (betweenTabs()) tabEnter else slideIntoContainer(SlideDirection.End, slide) { it / 4 } + fadeIn(fadeInSpec) },
                popExitTransition = { if (betweenTabs()) tabExit else slideOutOfContainer(SlideDirection.End, slide) { it / 4 } + fadeOut(fadeOutSpec) },
            ) {
                composable("home") { TabPage {
                    HomeScreen(vm { HomeViewModel(repo) }, onContinue = { nav.navigate("study") }, onReviews = { goTab("reviews") },
                        onOpenExam = { nav.navigate("examRun/$it") }, onExam = { goTab("exam") }, onTopic = { nav.navigate("study?topic=$it") }, onAbout = { nav.navigate("about") })
                } }
                composable("topics") { TabPage { TopicsScreen(vm { TopicsViewModel(repo) }, onTopic = { nav.navigate("study?topic=$it") }) } }
                composable("study?topic={topic}", arguments = listOf(navArgument("topic") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                    val topic = e.arguments?.getString("topic")
                    DetailPage(if (topic == null) "Nauka" else "Dział $topic", edgeToEdge = true) { StudyScreen(vm("study-$topic") { StudyViewModel(repo, "study", topic) }, onFinished = { nav.popBackStack() }) }
                }
                composable("reviews") { TabPage { StudyScreen(vm("reviews") { StudyViewModel(repo, "reviews", null) }, onFinished = { goTab("home") }) } }
                composable("exam") { TabPage { ExamSetupScreen(vm { ExamSetupViewModel(repo) }, onOpenExam = { nav.navigate("examRun/$it") }) } }
                composable("examRun/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    val id = e.arguments!!.getLong("id")
                    DetailPage("Egzamin próbny") {
                        ExamScreen(vm("exam-$id") { ExamViewModel(repo, id) }, onFinished = { nav.navigate("examResult/$id") { popUpTo("exam") } })
                    }
                }
                composable("examResult/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    val id = e.arguments!!.getLong("id")
                    DetailPage("Wynik egzaminu") {
                        ExamResultScreen(vm("result-$id") { ExamResultViewModel(repo, id) }, onReview = { nav.navigate("examReview/$id/$it") }, onDone = { nav.popBackStack() })
                    }
                }
                composable("examReview/{id}/{pos}", arguments = listOf(navArgument("id") { type = NavType.LongType }, navArgument("pos") { type = NavType.IntType })) { e ->
                    val id = e.arguments!!.getLong("id")
                    val parent = remember(e) { nav.getBackStackEntry("examResult/{id}") }
                    val resultVm: ExamResultViewModel = viewModel(parent, key = "result-$id", factory = viewModelFactory { initializer { ExamResultViewModel(repo, id) } })
                    DetailPage("Omówienie pytania") { ExamReviewScreen(resultVm, e.arguments!!.getInt("pos")) }
                }
                composable("about") { DetailPage("O aplikacji") { AboutScreen(vm { AboutViewModel(repo) }) } }
            }
            AnimatedVisibility(
                visible = isTab, modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(slide) { it } + fadeIn(fadeInSpec), exit = slideOutVertically(slide) { it } + fadeOut(fadeOutSpec),
            ) {
                FloatingBar(selected = tabs.indexOfFirst { it.route == route }.coerceAtLeast(0), onSelect = { goTab(tabs[it].route) },
                    modifier = Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } })
            }
        }
    }
}

/** Floating pill bar: the gradient indicator slides to the chosen tab. */
@Composable
private fun FloatingBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val pos by animateFloatAsState(selected.toFloat(), spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "tab")
    // Four labels share one row, so their font scale is capped; TalkBack still reads the full names.
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.15f))) {
        val scrim = MaterialTheme.colorScheme.background
        Box(modifier.fillMaxWidth().background(Brush.verticalGradient(0f to scrim.copy(alpha = 0f), 0.55f to scrim.copy(alpha = 0.92f), 1f to scrim)).navigationBarsPadding().padding(horizontal = Spacing.l, vertical = Spacing.m), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 12.dp, modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
                Row(
                    Modifier.selectableGroup().padding(6.dp).drawBehind {
                        val w = size.width / tabs.size
                        drawRoundRect(Brush.linearGradient(listOf(Accent.Violet.start, Accent.Violet.end)), Offset(w * pos, 0f), Size(w, size.height), CornerRadius(size.height / 2))
                    },
                ) {
                    tabs.forEachIndexed { i, t ->
                        val on = i == selected
                        val tint by animateColorAsState(if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, tween(Motion.FAST), label = "tint")
                        Column(
                            Modifier.weight(1f).clip(CircleShape).selectable(on, role = Role.Tab, onClick = { onSelect(i) }).heightIn(min = 56.dp).padding(vertical = Spacing.s),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(if (on) t.selectedIcon else t.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                            Text(t.label, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

private val slide = tween<IntOffset>(Motion.MEDIUM, easing = Motion.emphasized)
private val fadeInSpec = tween<Float>(Motion.MEDIUM - 80, delayMillis = 60)
private val fadeOutSpec = tween<Float>(Motion.FAST / 2)
private val tabEnter = fadeIn(fadeInSpec) + scaleIn(tween(Motion.MEDIUM, easing = Motion.emphasized), initialScale = 0.97f)
private val tabExit = fadeOut(fadeOutSpec)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs() =
    listOf(initialState, targetState).all { e -> tabs.any { it.route == e.destination.route } }
