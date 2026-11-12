package org.hwyl.sexytopo.shared.scan

import java.io.File
import kotlin.test.Test

/**
 * Each raw recording in SEXYTOPO_SURVEY_DIR as a timeline of what happened: marks, stickers, pen,
 * tracking changes, jumps and what the camera could see. Skipped without it.
 */
class RawLogLook {
    @Test
    fun timelines() {
        val dir = System.getenv("SEXYTOPO_SURVEY_DIR") ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures", "raw-timelines.txt")
        out.parentFile.mkdirs()
        val text = StringBuilder()
        val raws = File(dir).listFiles { f -> f.name.endsWith(".raw") }!!
            .sortedBy { it.name.substringAfter("scan-").substringBefore('.').toIntOrNull() ?: 0 }
        for (raw in raws) {
            val (header, records) = RawScanLog.decode(raw.readBytes())
            val start = records.firstOrNull()?.seconds ?: 0.0
            text.append("=== ${raw.name}  ${header.json.take(300)}\n")
            var tracking: RawScanLog.Tracking? = null
            var lowLight = 0
            var seeing = 0
            var frames = 0
            for (r in records) {
                val t = "%7.1f".format(r.seconds - start)
                when (r) {
                    is RawScanLog.Frame -> {
                        frames++
                        if (r.tracking != tracking) {
                            text.append("$t  tracking ${r.tracking}\n")
                            tracking = r.tracking
                        }
                    }
                    is RawScanLog.Pose -> if (r.tracking != tracking) {
                        text.append("$t  tracking ${r.tracking} (pose)\n")
                        tracking = r.tracking
                    }
                    is RawScanLog.Event -> when (r.kind) {
                        RawScanLog.EventKind.SEEING -> {
                            seeing++
                            val (features, lux) = r.text.split(',').map { it.toFloatOrNull() ?: 0f } + listOf(0f, 0f)
                            if (lux < 40f || features < 20f) lowLight++
                        }
                        RawScanLog.EventKind.PEN_DOWN, RawScanLog.EventKind.PEN_UP, RawScanLog.EventKind.PAINT_DOWN, RawScanLog.EventKind.PAINT_UP -> Unit
                        else -> text.append("$t  ${r.kind} ${r.text}\n")
                    }
                }
            }
            val end = records.lastOrNull()?.seconds ?: start
            text.append("  ${"%.0f".format(end - start)} s, $frames frames, blind or dark in $lowLight of $seeing samples\n\n")
        }
        out.writeText(text.toString())
        println("wrote ${out.path}")
    }
}
