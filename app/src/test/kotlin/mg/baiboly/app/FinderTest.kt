package mg.baiboly.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import mg.baiboly.core.finder.MatchTier
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

        // French description, Louis Segond: words alone
        rule.runOnUiThread { vm.searchTranslation = "lsg1910" }
        val fr = find("Zachée est monté sur un sycomore pour voir Jésus")
        assertTrue(fr.take(3).any { it.result.passage.book == 42 && it.result.passage.chapter == 19 }, fr.take(3).map { it.result.passage.shortLabel("fr") }.toString())
        assertTrue(vm.finderWordsOnly, "French is searched by words only")
        assertTrue(fr.none { it.result.tier == MatchTier.Direct }, "words alone never claim a direct match")

        // something that is not in the Bible must not come back as a direct match
        rule.runOnUiThread { vm.searchTranslation = "bsb" }
        val none = find("God helps those who help themselves")
        assertTrue(none.none { it.result.tier == MatchTier.Direct }, none.take(3).map { it.result.passage.shortLabel("en") + " " + it.result.tier }.toString())
    }
}
