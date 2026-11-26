// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import it.euler2dot7.polipo.domain.model.Ladder
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.domain.model.SongComposer
import it.euler2dot7.polipo.domain.model.SongPart
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicTest {
    private fun names(s: Scale) = Ladder.ALL.map { s.nameOf(it).label }

    @Test fun `the scale of Do has no sharps`() =
        assertEquals(listOf("Do", "Re", "Mi", "Fa", "Sol", "La", "Si", "Do"), names(Scale.DO))

    @Test fun `the scale of Re carries Fa sharp and Do sharp`() {
        assertEquals(listOf("Re", "Mi", "Fa♯", "Sol", "La", "Si", "Do♯", "Re"), names(Scale.RE))
        assertEquals("n3s", Scale.RE.nameOf(2).clip)
        assertEquals("n0s", Scale.RE.nameOf(6).clip)
        assertEquals(listOf(62, 64, 66, 67, 69, 71, 73, 74), Ladder.ALL.map(Scale.RE::midiOf))
    }

    @Test fun `rungs of the song`() {
        assertEquals(7, Ladder.rungOf(12))
        assertEquals(4, Ladder.rungOf(-5))                       // the Sol of the cadence, sung below
        assertEquals(-1, Ladder.rungOf(1))
        assertEquals(6, Ladder.rungOf(-1))
    }

    @Test fun `the whole song in Do and in Re, as transcribed from the video`() {
        val song = SongComposer.compose(listOf(Scale.DO, Scale.RE))
        assertEquals(149, song.events.size)                      // 74 notes in each scale and the chord between
        assertEquals(130.0, song.lengthBeats, 1e-9)
        val parts = SongPart.WHOLE.map { it.notes.size }
        assertEquals(listOf(21, 24, 14, 7, 3, 5), parts)
        // the verse names nothing, the intervals name every note, the cadence has its bass
        assertEquals(-1, song.events[0].namedRung)
        assertEquals(listOf(0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 0, 6, 0, 7), song.events.subList(45, 59).map { it.namedRung })
        assertEquals(listOf(48, 60), song.events[69].midis)
        // in Re the first note of the verse is Fa sharp
        assertEquals(66, song.events[75].midis.single())
    }
}
