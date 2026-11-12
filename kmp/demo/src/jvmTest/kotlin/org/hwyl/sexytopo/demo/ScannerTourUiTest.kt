package org.hwyl.sexytopo.demo

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.hwyl.sexytopo.shared.demo.ExampleSurvey
import org.hwyl.sexytopo.shared.io.store.InMemoryFileStore
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The scanner tour: shown before the scanner the first time, then only what changed, and the
 * whole of it on request.
 */
@OptIn(ExperimentalTestApi::class)
class ScannerTourUiTest {

    private val store = InMemoryFileStore()

    private fun state(): DemoState =
        DemoState(
            exampleSurvey = ExampleSurvey.create(),
            initialProjection = Projection2D.PLAN,
            initialSystemDark = false,
            initialTool = null,
            initialMode = SurveyMode.LIVE,
            initialScreen = Screen.SKETCH,
            library = SurveyLibrary(store),
        )

    @Test
    fun onlyPagesSinceTheLastLookAreNew() {
        val pages = listOf(
            ScannerTour.Page("old", "", ScannerTour.Picture.WALLS, since = 1),
            ScannerTour.Page("changed", "", ScannerTour.Picture.EDGES, since = 2),
        )
        assertEquals(listOf("old", "changed"), ScannerTour.newSince(0, pages).map { it.title })
        assertEquals(listOf("changed"), ScannerTour.newSince(1, pages).map { it.title })
        assertTrue(ScannerTour.newSince(2, pages).isEmpty())
        assertTrue(ScannerTour.newSince(ScannerTour.CURRENT).isEmpty())
    }

    @Test
    fun theFirstTimeTheWholeTourComesBeforeTheScanner() = runComposeUiTest {
        val state = state()
        var opened = 0
        state.beforeScanning { opened++ }
        assertEquals(0, opened, "not before the tour")
        setContent {
            state.tour?.let { ScannerTourDialog(it.pages, it.whatsNew, state::scannerTourDone, animate = false) }
        }

        // Every page, each with its picture.
        for ((i, page) in ScannerTour.PAGES.withIndex()) {
            onNodeWithTag("scanner-tour-title").assertTextEquals(page.title)
            onNodeWithTag("scanner-tour-picture-${page.picture.name.lowercase()}").assertExists()
            onNodeWithText(Strings.tourPageOf(i + 1, ScannerTour.PAGES.size)).assertExists()
            onNodeWithTag(if (i == ScannerTour.PAGES.lastIndex) "scanner-tour-done" else "scanner-tour-next").performClick()
        }

        assertEquals(1, opened, "the scanner opens after it")
        assertNull(state.tour)
        assertEquals(ScannerTour.CURRENT, state.preferences.scannerTourSeen)
        assertEquals(ScannerTour.CURRENT, AppPreferencesStore.load(store).scannerTourSeen, "remembered")

        // Seen: the scanner opens straight away.
        state.beforeScanning { opened++ }
        assertEquals(2, opened)
        assertNull(state.tour)
    }

    @Test
    fun skippingCountsAsSeenAndBackGoesBack() = runComposeUiTest {
        val state = state()
        var opened = false
        state.beforeScanning { opened = true }
        setContent {
            state.tour?.let { ScannerTourDialog(it.pages, it.whatsNew, state::scannerTourDone, animate = false) }
        }
        onNodeWithTag("scanner-tour-next").performClick()
        onNodeWithTag("scanner-tour-title").assertTextEquals(ScannerTour.PAGES[1].title)
        onNodeWithTag("scanner-tour-back").performClick()
        onNodeWithTag("scanner-tour-title").assertTextEquals(ScannerTour.PAGES[0].title)

        onNodeWithTag("scanner-tour-skip").performClick()

        assertTrue(opened)
        assertEquals(ScannerTour.CURRENT, state.preferences.scannerTourSeen)
    }

    @Test
    fun whatChangedIsSaidToBeNew() = runComposeUiTest {
        val changed = listOf(ScannerTour.Page("Something new", "body", ScannerTour.Picture.EDGES, since = 2))
        var done = false
        setContent { ScannerTourContent(changed, whatsNew = true, onDone = { done = true }, animate = false) }

        onNodeWithText(Strings.tourWhatsNew).assertExists()
        onNodeWithTag("scanner-tour-skip").assertDoesNotExist()
        onNodeWithTag("scanner-tour-done").performClick()
        assertTrue(done)
    }

    @Test
    fun theWholeTourIsInWallScansAndOpensNoScanner() = runComposeUiTest {
        val state = state()
        state.updatePreferences(state.preferences.copy(scannerTourSeen = ScannerTour.CURRENT))
        setContent {
            WallScanPanel(state)
            state.tour?.let { ScannerTourDialog(it.pages, it.whatsNew, state::scannerTourDone, animate = false) }
        }

        onNodeWithTag("wall-scan-tour").performClick()

        onNodeWithTag("scanner-tour").assertExists()
        assertEquals(ScannerTour.PAGES.size, state.tour?.pages?.size)
        assertFalse(state.tour!!.whatsNew)
        onNodeWithTag("scanner-tour-skip").performClick()
        assertNull(state.tour)
    }
}
