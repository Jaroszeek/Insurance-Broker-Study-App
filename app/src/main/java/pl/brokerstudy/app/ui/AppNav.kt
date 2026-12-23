package pl.brokerstudy.app.ui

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
    Tab("about", "O aplikacji", Icons.Outlined.Info, Icons.Rounded.Info),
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
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(bottom = barHeight), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 720.dp)) { content() }
        }

    @Composable
    fun DetailPage(title: String, content: @Composable () -> Unit) = Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Wstecz") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad -> Box(Modifier.padding(pad)) { content() } }

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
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
                        onOpenExam = { nav.navigate("examRun/$it") }, onExam = { goTab("exam") })
                } }
                composable("topics") { TabPage { TopicsScreen(vm { TopicsViewModel(repo) }, onTopic = { nav.navigate("study?topic=$it") }) } }
                composable("study?topic={topic}", arguments = listOf(navArgument("topic") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                    val topic = e.arguments?.getString("topic")
                    DetailPage(if (topic == null) "Nauka" else "Dział $topic") { StudyScreen(vm("study-$topic") { StudyViewModel(repo, "study", topic) }, onFinished = { nav.popBackStack() }) }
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
                composable("about") { TabPage { AboutScreen(vm { AboutViewModel(repo) }) } }
            }
            AnimatedVisibility(
                visible = isTab, modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(slide) { it } + fadeIn(fadeInSpec), exit = slideOutVertically(slide) { it } + fadeOut(fadeOutSpec),
            ) {
                // Five labels share one row, so their font scale is capped; icons and TalkBack names stay complete.
                CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.1f))) { Column(Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } }) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        tabs.forEach { t ->
                            val on = route == t.route
                            NavigationBarItem(
                                selected = on, onClick = { goTab(t.route) }, icon = { Icon(if (on) t.selectedIcon else t.icon, contentDescription = null) }, label = { Text(t.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                    }
                } }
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
