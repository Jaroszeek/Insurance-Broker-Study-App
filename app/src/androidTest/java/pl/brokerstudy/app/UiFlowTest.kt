package pl.brokerstudy.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.brokerstudy.app.data.ProgressDatabase
import pl.brokerstudy.app.data.QuestionDatabase
import pl.brokerstudy.app.data.Repository
import pl.brokerstudy.app.ui.AppNav
import pl.brokerstudy.app.ui.theme.BrokerTheme

@RunWith(AndroidJUnit4::class)
class UiFlowTest {
    @get:Rule val rule = createComposeRule()
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var qdb: QuestionDatabase
    private lateinit var pdb: ProgressDatabase

    private lateinit var repo: Repository

    @Before fun setUp() {
        ctx.deleteDatabase("ui_questions.db")
        qdb = QuestionDatabase.create(ctx, "ui_questions.db")
        pdb = Room.inMemoryDatabaseBuilder(ctx, ProgressDatabase::class.java).build()
        repo = Repository(qdb.dao(), pdb.dao())
        rule.setContent { BrokerTheme { AppNav(repo) } }
    }

    @After fun tearDown() { qdb.close(); pdb.close() }

    private fun waitFor(tag: String) = rule.waitUntil(10_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    @Test fun studyShowsResultAndExplanationImmediately() {
        rule.onNodeWithTag("continue").performClick()
        waitFor("questionText")
        rule.onAllNodes(hasTestTag("option_o1")).onFirst().performScrollTo().performClick()
        waitFor("resultText")
        rule.onNodeWithTag("resultText").assertIsDisplayed()
        rule.onNodeWithText("W skrócie").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Dlaczego nie pozostałe").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("nextButton").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("resultText").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Pytanie 2", substring = true).assertIsDisplayed()
    }

    @Test fun mockExamFlagNavigateAndFinish() {
        rule.onNodeWithText("Egzamin").performClick()
        waitFor("startRandom")
        rule.onNodeWithTag("startRandom").performClick()
        waitFor("timer")
        rule.onNodeWithText("Pytanie 1 z 100").assertIsDisplayed()
        rule.onNodeWithTag("option_o2").performScrollTo().performClick()
        rule.onNodeWithTag("flag").performClick()
        rule.onNodeWithText("Oznaczone do powrotu").assertIsDisplayed()
        rule.onNodeWithTag("next").performClick()
        rule.onNodeWithText("Pytanie 2 z 100").assertIsDisplayed()
        rule.onNodeWithText("Odpowiedzi: 1/100").assertIsDisplayed()
        rule.onNodeWithTag("overview").performClick()
        rule.onNodeWithContentDescription("Pytanie 1, z odpowiedzią, oznaczone").assertExists()
        rule.onNodeWithTag("finishFromOverview").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithTag("confirmFinish").assertIsDisplayed().performClick()
        waitFor("examResult")
        rule.onNodeWithText("Niezdany", substring = true).assertIsDisplayed()
        rule.waitForIdle()
        rule.onNodeWithText("Wynik według działów").performScrollTo().assertIsDisplayed()
    }

    /** 80 correct answers: the running exam is offered on the start screen and finishes as passed. */
    @Test fun passedExamIsCelebrated() {
        runBlocking {
            val id = repo.startRandomExam()
            repo.exam(id)!!.items.take(80).forEach { repo.select(id, it.position, it.scoring) }
        }
        rule.onNodeWithText("Działy").performClick()
        rule.onNodeWithText("Start").performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Wróć do egzaminu", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Wróć do egzaminu", substring = true).performScrollTo().performClick()
        waitFor("timer")
        rule.onNodeWithTag("overview").performClick()
        waitFor("finishFromOverview")
        rule.onNodeWithTag("finishFromOverview").performClick()
        waitFor("confirmFinish")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("confirmFinish").performClick()
        // Step until the result appears, then about 0.9 s into the confetti.
        var steps = 0
        while (rule.onAllNodesWithTag("examResult").fetchSemanticsNodes().isEmpty() && steps++ < 200) { rule.mainClock.advanceTimeBy(16); Thread.sleep(20) }
        repeat(56) { rule.mainClock.advanceTimeBy(16) }
        Thread.sleep(300)
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        ctx.openFileOutput("passed.png", 0).use { shot.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
        rule.mainClock.autoAdvance = true
        waitFor("examResult")
        rule.onNodeWithText("Zdany: 80/100", substring = true).assertIsDisplayed()
    }
}
