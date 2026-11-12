package org.hwyl.sexytopo.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** Every tour picture at three moments of its loop, to SEXYTOPO_PICTURES. Skipped without it. */
@OptIn(ExperimentalTestApi::class)
class ScannerTourLook {
    @Test
    fun pictures() = runComposeUiTest {
        val out = System.getenv("SEXYTOPO_PICTURES") ?: return@runComposeUiTest
        var group by androidx.compose.runtime.mutableIntStateOf(0)
        setContent {
            Column(Modifier.testTag("all").background(Color.Black)) {
                for (picture in ScannerTour.Picture.entries.chunked(4)[group]) {
                    Row {
                        for (t in listOf(0.3f, 0.6f, 1f)) {
                            TourPictureAt(picture, t, Modifier.padding(4.dp).size(320.dp, 160.dp).background(Color(0xFF111214)))
                        }
                    }
                }
            }
        }
        File(out).mkdirs()
        ImageIO.write(onNodeWithTag("all").captureToImage().toAwtImage(), "png", File(out, "scanner-tour-1.png"))
        group = 1
        waitForIdle()
        ImageIO.write(onNodeWithTag("all").captureToImage().toAwtImage(), "png", File(out, "scanner-tour-2.png"))
    }
}
