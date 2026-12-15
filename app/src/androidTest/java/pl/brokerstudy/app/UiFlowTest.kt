package pl.brokerstudy.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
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

    @Before fun setUp() {
        ctx.deleteDatabase("ui_questions.db")
        qdb = QuestionDatabase.create(ctx, "ui_questions.db")
        pdb = Room.inMemoryDatabaseBuilder(ctx, ProgressDatabase::class.java).build()
        val repo = Repository(qdb.dao(), pdb.dao())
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
        rule.onNodeWithTag("nextButton").performScrollTo().performClick()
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
}
