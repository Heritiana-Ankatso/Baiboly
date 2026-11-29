package mg.baiboly.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import mg.baiboly.core.ref.Passage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The floating "Back to my place" button is gone (the service strip already returns to the list
 * passage). Returning to it still works: [AppViewModel.backToMyPlace], and the first swipe away from it.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class BackToMyPlaceTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val vm: AppViewModel get() = ViewModelProvider(rule.activity)[AppViewModel::class.java]

    private fun settle(until: () -> Boolean = { true }) {
        for (i in 0 until 300) {
            if (vm.ready && until()) break
            ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeByFrame(); Thread.sleep(20)
        }
        rule.waitForIdle()
    }

    private fun buttonShown() = rule.onAllNodesWithTag("back-to-place").fetchSemanticsNodes().isNotEmpty()

    @Test fun noFloatingButtonInAnyMode() {
        settle { vm.chapter != null }
        val item = Passage(60, 2, 4, 7) // 1 Pet 2:4-7, the list passage of a service
        vm.addToList(listOf(item))
        settle { vm.location.focus == item }
        for (m in listOf(AppMode.Church, AppMode.Study)) {
            vm.changeMode(m)
            vm.openPassage(Passage(45, 1, 28, 28))
            settle { vm.chapter?.book == 45 }
            assertTrue(vm.isAway)
            assertFalse(buttonShown(), "no floating button in $m")
        }
        vm.backToMyPlace()
        settle { vm.location.focus == item }
        assertFalse(vm.isAway)
    }
}
