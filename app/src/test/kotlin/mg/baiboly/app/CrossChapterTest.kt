package mg.baiboly.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import mg.baiboly.core.ref.Passage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Requested: a passage may run across chapters (Isaiah 8: 23 – 9: 6 had to be split in two). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class CrossChapterTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun settle(vm: AppViewModel, until: () -> Boolean = { true }) {
        for (i in 0 until 300) {
            if (vm.ready && until()) break
            ShadowLooper.idleMainLooper()
            rule.mainClock.advanceTimeByFrame()
            Thread.sleep(20)
        }
        rule.waitForIdle()
    }

    private val isaiah = Passage(23, 8, 23, 6, 9)

    @Test fun aListItemOpensAllItsChaptersAndKeepsTheFocusWhileReadingOn() {
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        settle(vm) { vm.chapter != null }
        vm.addToList(listOf(isaiah))
        settle(vm) { vm.spanBlocks.size == 2 }
        assertEquals(listOf(8, 9), vm.spanBlocks.map { it.text.chapter })
        assertEquals(isaiah, vm.location.focus)
        assertEquals(8, vm.chapter?.chapter)

        // the reader scrolls into the second chapter: it is the one being read, the passage is still the focus
        vm.scrolledInto(23, 9)
        assertEquals(9, vm.chapter?.chapter)
        assertEquals(isaiah, vm.location.focus)
        assertEquals(listOf(8, 9), vm.spanBlocks.map { it.text.chapter })
        assertTrue(!vm.isAway, "the second chapter of the passage is still 'my place'")
    }

    @Test fun showOnlyThePassageIsOneSwitchInTheListMenu() {
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        settle(vm) { vm.chapter != null }
        vm.changePassageOnly(true)
        assertTrue(vm.passageOnly)
        vm.changePassageOnly(false)
        assertTrue(!vm.passageOnly)
    }
}
