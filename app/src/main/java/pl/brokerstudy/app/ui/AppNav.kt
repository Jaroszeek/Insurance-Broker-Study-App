package pl.brokerstudy.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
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

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Start", Icons.Filled.Home),
    Tab("topics", "Działy", Icons.Filled.Category),
    Tab("exam", "Egzamin", Icons.Filled.Quiz),
    Tab("reviews", "Powtórki", Icons.Filled.Replay),
    Tab("about", "O aplikacji", Icons.Filled.Info),
)

private val titles = mapOf(
    "study" to "Nauka", "examRun/{id}" to "Egzamin próbny", "examResult/{id}" to "Wynik egzaminu", "examReview/{id}/{pos}" to "Omówienie pytania",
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
    Scaffold(
        topBar = {
            if (!isTab) {
                TopAppBar(
                    title = { Text(titles[route.substringBefore("?")] ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") } },
                )
            }
        },
        bottomBar = {
            if (isTab) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(selected = route == t.route, onClick = { goTab(t.route) }, icon = { Icon(t.icon, contentDescription = null) }, label = { Text(t.label, maxLines = 1) })
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") {
                HomeScreen(vm { HomeViewModel(repo) }, onContinue = { nav.navigate("study") }, onReviews = { goTab("reviews") },
                    onOpenExam = { nav.navigate("examRun/$it") }, onExam = { goTab("exam") })
            }
            composable("topics") { TopicsScreen(vm { TopicsViewModel(repo) }, onTopic = { nav.navigate("study?topic=$it") }) }
            composable("study?topic={topic}", arguments = listOf(navArgument("topic") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                val topic = e.arguments?.getString("topic")
                StudyScreen(vm("study-$topic") { StudyViewModel(repo, "study", topic) }, onFinished = { nav.popBackStack() })
            }
            composable("reviews") { StudyScreen(vm("reviews") { StudyViewModel(repo, "reviews", null) }, onFinished = { goTab("home") }) }
            composable("exam") { ExamSetupScreen(vm { ExamSetupViewModel(repo) }, onOpenExam = { nav.navigate("examRun/$it") }) }
            composable("examRun/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments!!.getLong("id")
                ExamScreen(vm("exam-$id") { ExamViewModel(repo, id) }, onFinished = {
                    nav.navigate("examResult/$id") { popUpTo("exam") }
                })
            }
            composable("examResult/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments!!.getLong("id")
                ExamResultScreen(vm("result-$id") { ExamResultViewModel(repo, id) }, onReview = { nav.navigate("examReview/$id/$it") }, onDone = { nav.popBackStack() })
            }
            composable("examReview/{id}/{pos}", arguments = listOf(navArgument("id") { type = NavType.LongType }, navArgument("pos") { type = NavType.IntType })) { e ->
                val id = e.arguments!!.getLong("id")
                val parent = remember(e) { nav.getBackStackEntry("examResult/{id}") }
                val resultVm: ExamResultViewModel = viewModel(parent, key = "result-$id", factory = viewModelFactory { initializer { ExamResultViewModel(repo, id) } })
                ExamReviewScreen(resultVm, e.arguments!!.getInt("pos"))
            }
            composable("about") { AboutScreen(vm { AboutViewModel(repo) }) }
        }
    }
}
