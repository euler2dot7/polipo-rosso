// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import it.euler2dot7.polipo.domain.model.Recording
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.domain.model.SongComposer
import it.euler2dot7.polipo.domain.model.SongPart
import it.euler2dot7.polipo.domain.port.AudioPort
import it.euler2dot7.polipo.presentation.SongPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The same tests as the recording tests of the web version. */
class RecordingTest {
    /** Audio that can sing the recording (or not, when `ok` is false). */
    private class SingingAudio(private val ok: Boolean = true) : AudioPort {
        val played = mutableListOf<List<Int>>()
        var sung = 0
        override fun play(midis: List<Int>) { played += midis }
        override fun say(clips: List<String>, done: () -> Unit) = done()
        override fun stopAll() {}
        override fun sing(clip: String, from: Double, to: Double, started: (Boolean) -> Unit) { sung++; started(ok) }
    }

    @Test fun `at normal speed the song is the recording, and the octopus follows its notes`() {
        val clock = FakeScheduler(); val audio = SingingAudio()
        val song = SongComposer.compose(listOf(Scale.DO))
        val stretch = Recording.cut(song)!!
        assertEquals(song.events.size, stretch.at.size)
        assertTrue("the notes go forward in time", stretch.at.zipWithNext().all { (a, b) -> b > a })
        var seen = 0; var done = false
        SongPlayer(audio, clock).play(song, 590, { seen++ }, sung = true) { done = true }
        assertEquals(1, audio.sung)
        assertEquals("no piano over the recording", 0, audio.played.size)
        clock.advance(((stretch.to - stretch.from) * 1000).toLong() + 10)
        assertEquals(song.events.size, seen)
        assertTrue(done)
    }

    @Test fun `the pieces are cut from the recording, the scale and arpeggio alone are played on the piano`() {
        assertNotNull(Recording.cut(SongComposer.compose(listOf(Scale.RE), listOf(SongPart.VERSE_1))))
        assertNotNull(Recording.cut(SongComposer.compose(listOf(Scale.DO), listOf(SongPart.CADENCE))))
        assertNotNull(Recording.cut(SongComposer.compose(listOf(Scale.DO, Scale.RE))))
        assertNull(Recording.cut(SongComposer.compose(listOf(Scale.DO), listOf(SongPart.SCALE))))
        assertNull(Recording.cut(SongComposer.compose(listOf(Scale.DO), listOf(SongPart.ARPEGGIO))))
    }

    @Test fun `without the recording, or slow, the piano sings`() {
        val clock = FakeScheduler(); val audio = SingingAudio(ok = false)
        SongPlayer(audio, clock).play(SongComposer.compose(listOf(Scale.DO), listOf(SongPart.VERSE_1)), 100, {}, sung = true) {}
        clock.advance(5000)
        assertTrue(audio.played.isNotEmpty())
        val slow = SingingAudio()
        SongPlayer(slow, clock).play(SongComposer.compose(listOf(Scale.DO), listOf(SongPart.VERSE_1)), 820, {}, sung = false) {}
        assertEquals(0, slow.sung)
    }
}
