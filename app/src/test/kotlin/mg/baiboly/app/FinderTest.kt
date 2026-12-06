package mg.baiboly.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import mg.baiboly.core.finder.Clarifier
import mg.baiboly.core.finder.ClarifyChoice
import mg.baiboly.core.finder.MatchTier
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Find a passage, on the real index and the real texts (debug builds carry every pack): a description in English is found by
 * meaning and words, one in French by words alone; the text shown is the Bible's, and the feature is off until it is switched on.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class FinderTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val vm: AppViewModel get() = ViewModelProvider(rule.activity)[AppViewModel::class.java]

    private fun settle(until: () -> Boolean = { true }) {
        for (i in 0 until 600) {
            if (vm.ready && until()) break
            ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeByFrame(); Thread.sleep(20)
        }
        rule.waitForIdle()
    }

    private fun find(q: String): List<AppViewModel.FinderHit> {
        rule.runOnUiThread { vm.findPassage(q) }
        settle { vm.finderState == AppViewModel.FinderState.Done || vm.finderState == AppViewModel.FinderState.Failed }
        assertEquals(AppViewModel.FinderState.Done, vm.finderState, "finder state")
        return vm.finderResults
    }

    @Test fun offByDefaultThenFindsByMeaningAndByWords() {
        settle { vm.chapter != null }
        assumeTrue("this build offers no finder pack", vm.finderPack != null)
        assertFalse(vm.finderEnabled); assertFalse(vm.finderActive)
        rule.runOnUiThread { vm.changeFinder(true) }
        settle { vm.finderActive }
        assertTrue(vm.finderActive)

        // English description, Berean Standard Bible: Zacchaeus (Luke 19:1-10) among the first three
        rule.runOnUiThread { vm.searchTranslation = "bsb" }
        val en = find("Where is the story about a man who climbed a tree to see Jesus?")
        assertTrue(en.take(3).any { it.result.passage.book == 42 && it.result.passage.chapter == 19 }, en.take(3).map { it.result.passage.shortLabel("en") }.toString())
        assertTrue(en.take(3).any { it.result.tier == MatchTier.Direct }, "a direct match is named")
        assertFalse(vm.finderWordsOnly)
        assertTrue(en.all { it.text.isNotBlank() }, "every result carries Bible text read from the database")

        // English description while the Malagasy 1865 is selected: the words are matched in an English Bible, never
        // in the Malagasy text (English "to" is Malagasy "tò", which put Jeremiah 44 first), and the Malagasy is shown
        rule.runOnUiThread { vm.searchTranslation = "mg1865" }
        val mg = find("The man who climbed a tree to see Jesus.")
        assertTrue(mg.first().result.passage.let { it.book == 42 && it.chapter == 19 }, mg.take(3).map { it.result.passage.shortLabel("mg") + " " + it.result.tier }.toString())
        assertEquals(MatchTier.Direct, mg.first().result.tier)
        assertTrue(mg.none { it.result.passage.book == 24 }, "no Jeremiah from Malagasy words matched by English ones")
        assertTrue(mg.first().text.contains("Zakaiosy"), "the Malagasy text is shown: ${mg.first().text}")
        assertTrue(mg.all { h -> h.result.sharedWords.none { it == "to" } }, "no English stop word counted as shared")

        // a story retold in everyday words: the text says "head got caught in the oak", not "hair stuck on a tree"
        val absalom = find("That guy whose hair got stuck on a tree")
        assertTrue(absalom.take(3).any { it.result.passage.let { p -> p.book == 10 && p.chapter == 18 } },
            absalom.take(3).map { it.result.passage.shortLabel("mg") + " " + it.result.tier }.toString())
        assertTrue(absalom.all { h -> h.result.sharedWords.none { it == "oak" || it == "caught" } }, "added words are not shown as words in common")

        // names people give passages, from the section headings (the text never says "prodigal" or "good Samaritan")
        for ((q, book, chapter) in listOf(Triple("The prodigal son", 42, 15), Triple("The good Samaritan", 42, 10))) {
            val r = find(q)
            assertTrue(r.first().result.passage.let { it.book == book && it.chapter == chapter }, "$q: " + r.take(3).map { it.result.passage.shortLabel("mg") }.toString())
        }
        // Jezebel: the text says "window" and "threw her down"; "in the Old Testament" keeps the search there
        val jezebel = find("The woman who go thrown down from her balcony, in the Old Testament")
        assertTrue(jezebel.take(3).any { it.result.passage.let { p -> p.book == 12 && p.chapter == 9 } }, jezebel.take(3).map { it.result.passage.shortLabel("mg") }.toString())
        assertTrue(jezebel.all { it.result.passage.book <= 39 }, "Old Testament only")

        // French description, Louis Segond: meaning (multilingual-e5-small) and the words of a French Bible
        rule.runOnUiThread { vm.searchTranslation = "lsg1910" }
        val fr = find("Zachée est monté sur un sycomore pour voir Jésus")
        assertTrue(fr.take(3).any { it.result.passage.book == 42 && it.result.passage.chapter == 19 }, fr.take(3).map { it.result.passage.shortLabel("fr") }.toString())
        assertFalse(vm.finderWordsOnly, "French is read by meaning too")

        // a French retelling while the Malagasy 1865 is read: Daniel in the lions' den, in Malagasy
        rule.runOnUiThread { vm.searchTranslation = "mg1865" }
        val lions = find("Un homme jeté aux lions pour la nuit qui en sort sans une égratignure")
        assertTrue(lions.take(3).any { it.result.passage.book == 27 && it.result.passage.chapter == 6 }, lions.take(3).map { it.result.passage.shortLabel("mg") }.toString())
        assertTrue(lions.first().text.isNotBlank())

        // a Malagasy description: the words of the Malagasy Bible alone (the meaning model does not read Malagasy well)
        val mgq = find("Ilay lehilahy nananika aviavy mba hahita an'i Jesosy")
        assertTrue(vm.finderWordsOnly, "Malagasy is searched by words")
        assertTrue(mgq.take(3).any { it.result.passage.book == 42 && it.result.passage.chapter == 19 }, mgq.take(3).map { it.result.passage.shortLabel("mg") }.toString())
        assertTrue(mgq.none { it.result.tier == MatchTier.Direct }, "words alone never claim a direct match")

        // something that is not in the Bible must not come back as a direct match
        rule.runOnUiThread { vm.searchTranslation = "bsb" }
        val none = find("God helps those who help themselves")
        assertTrue(none.none { it.result.tier == MatchTier.Direct }, none.take(3).map { it.result.passage.shortLabel("en") + " " + it.result.tier }.toString())
    }

    @Test fun oneQuestionWhenTheCandidatesDisagreeAndTheAnswerOnlyReorders() {
        settle { vm.chapter != null }
        assumeTrue("this build offers no finder pack", vm.finderPack != null)
        rule.runOnUiThread { vm.changeFinder(true); vm.searchTranslation = "bsb" }
        settle { vm.finderActive }
        try {

            // a clear story: a direct match, so nothing is asked
            find("Where is the story about a man who climbed a tree to see Jesus?")
            assertTrue(vm.finderResults.any { it.result.tier == MatchTier.Direct })
            assertNull(vm.finderQuestion, "no question when a direct match exists")

            // Hannah's prayer: no direct match, and the candidates are of several kinds (1 Samuel is the expected one; the
            // conversion of Saul, used before, is now found as a direct match)
            val before = find("A woman weeps and prays at the sanctuary for a child.")
            val q = vm.finderQuestion
            assertTrue(before.none { it.result.tier == MatchTier.Direct })
            assertNotNull(q, "candidates of different kinds: one question")
            assertTrue(ClarifyChoice.Story in q.options && q.options.size in 2..3)
            assertFalse(vm.finderAnswered)
            val acts = { l: List<AppViewModel.FinderHit> -> l.indexOfFirst { it.result.passage.book == 9 } }
            assertTrue(acts(before) >= 0, "1 Samuel is among the candidates")

            // the card is on the Search page; tapping "A story or event" answers it, moves the stories up, removes nothing
            rule.runOnUiThread { vm.screen = Screen.Search; vm.finderMode = true }
            settle()
            rule.onNodeWithTag("finder-question", useUnmergedTree = true).assertExists()
            rule.onNodeWithTag("finder-ask:All", useUnmergedTree = true).assertExists()
            rule.onNodeWithTag("finder-ask:Story", useUnmergedTree = true).performClick()
            settle()
            assertEquals(ClarifyChoice.Story, vm.finderChoice)
            assertTrue(vm.finderAnswered)
            assertEquals(before.map { it.result.passage }.toSet(), vm.finderResults.map { it.result.passage }.toSet())
            assertTrue(acts(vm.finderResults) <= acts(before), "the story moves up, not down")

            // a wrong answer costs a few places, never a result
            rule.runOnUiThread { vm.answerFinder(ClarifyChoice.Poem) }
            settle()
            assertEquals(before.size, vm.finderResults.size)
            assertTrue(acts(vm.finderResults) <= acts(before) + Clarifier.BOOST)

            // "not sure / show all": the finder's own order again
            rule.runOnUiThread { vm.answerFinder(null) }
            settle()
            assertEquals(before.map { it.result.passage }, vm.finderResults.map { it.result.passage })
            assertTrue(vm.finderAnswered && vm.finderChoice == null)

            // a new search starts afresh
            find("Where is the story about a man who climbed a tree to see Jesus?")
            assertFalse(vm.finderAnswered)
        } finally {
            rule.runOnUiThread { vm.changeFinder(false) }   // the setting persists between tests: leave it off
        }
    }
}
