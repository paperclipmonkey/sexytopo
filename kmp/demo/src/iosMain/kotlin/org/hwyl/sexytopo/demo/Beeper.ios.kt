package org.hwyl.sexytopo.demo

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionMixWithOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.create
import kotlin.math.PI
import kotlin.math.sin

/**
 * Short rising beeps, like a DistoX's or a BRIC4's when a leg comes in, so a station being
 * marked is heard as well as felt: underground the phone is often at arm's length, in a pouch,
 * and not being looked at.
 *
 * The tones are made here rather than loaded, a few tens of milliseconds of sine wave each, and
 * played over whatever else is playing rather than stopping it. They sound with the ringer off,
 * since a surveyor who silenced the phone for the trip still wants to know the scan heard them.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal object Beeper {

    private const val SAMPLE_RATE = 22_050
    private const val BEEP_SECONDS = 0.08
    private const val GAP_SECONDS = 0.06
    private const val VOLUME = 0.6

    /** Each beep higher than the last: rising says "done", falling would say "undone". */
    private val PITCHES = doubleArrayOf(1_400.0, 1_870.0, 2_350.0)

    private val sounds = mutableMapOf<Int, NSData>()

    /** Kept, or the player is freed before it has finished. */
    private var playing: AVAudioPlayer? = null

    fun play(count: Int) {
        runCatching {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, AVAudioSessionCategoryOptionMixWithOthers, null)
            session.setActive(true, null)
            val data = sounds.getOrPut(count) { wav(count) }
            val player = AVAudioPlayer(data, null)
            player.volume = 1.0f
            player.play()
            playing = player
        }
    }

    /** [count] beeps as a 16-bit mono WAV file. */
    private fun wav(count: Int): NSData {
        val beep = (BEEP_SECONDS * SAMPLE_RATE).toInt()
        val gap = (GAP_SECONDS * SAMPLE_RATE).toInt()
        val samples = ShortArray(count * (beep + gap))
        for (b in 0 until count) {
            val pitch = PITCHES[minOf(b, PITCHES.lastIndex)]
            for (i in 0 until beep) {
                // Faded in and out over a few milliseconds, or each beep starts and ends in a click.
                val edge = minOf(i, beep - i, FADE_SAMPLES).toDouble() / FADE_SAMPLES
                val value = sin(2 * PI * pitch * i / SAMPLE_RATE) * VOLUME * edge
                samples[b * (beep + gap) + i] = (value * Short.MAX_VALUE).toInt().toShort()
            }
        }
        val bytes = ByteArray(HEADER_BYTES + samples.size * 2)
        fun text(at: Int, s: String) = s.encodeToByteArray().copyInto(bytes, at)
        fun int(at: Int, value: Int, size: Int) {
            for (i in 0 until size) bytes[at + i] = (value ushr (8 * i)).toByte()
        }
        text(0, "RIFF")
        int(4, bytes.size - 8, 4)
        text(8, "WAVE")
        text(12, "fmt ")
        int(16, 16, 4)
        int(20, 1, 2) // PCM
        int(22, 1, 2) // mono
        int(24, SAMPLE_RATE, 4)
        int(28, SAMPLE_RATE * 2, 4)
        int(32, 2, 2)
        int(34, 16, 2)
        text(36, "data")
        int(40, samples.size * 2, 4)
        for ((i, sample) in samples.withIndex()) int(HEADER_BYTES + i * 2, sample.toInt(), 2)
        return bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
    }

    private const val HEADER_BYTES = 44
    private const val FADE_SAMPLES = 110
}
