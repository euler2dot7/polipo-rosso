// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.model

/** A note of the song: semitones above the first degree, and how many beats it lasts. */
data class SongNote(val semis: Int, val beats: Double)

private fun notes(vararg v: Double): List<SongNote> = v.toList().chunked(2) { (s, b) -> SongNote(s.toInt(), b) }

/**
 * «Polipo rosso» as the teacher sings it in class: the verse, then the intervals from Do, the scale coming down,
 * the arpeggio and the cadence. Where the song names its notes the part is `named`.
 */
enum class SongPart(val label: String, val named: Boolean, val bass: Boolean, val notes: List<SongNote>) {
    VERSE_1("La canzone", false, false, notes(
        4.0, 1.0, 2.0, .5, 4.0, .5, 0.0, 1.0, 7.0, 1.0,                      // Polipo rosso,
        4.0, .5, 7.0, .5, 5.0, .5, 4.0, .5, 2.0, 2.0,                        // oggi che farai?
        5.0, 1.0, 2.0, .5, 5.0, .5, 4.0, .5, 5.0, .5, 7.0, 1.0,              // Con i tuoi tentacoli
        5.0, .5, 4.0, .5, 2.0, .5, 0.0, .5, 2.0, 2.0)),                      // ti arrampicherai.
    VERSE_2("La canzone", false, false, notes(
        9.0, .5, 7.0, .5, 5.0, .5, 4.0, .5, 2.0, .5, 4.0, .5, 5.0, .5, 2.0, .5,
        4.0, .5, 2.0, .5, 0.0, 3.0,
        2.0, .5, 4.0, .5, 5.0, .5, 2.0, .5, 7.0, .5, 4.0, .5, 0.0, .5, 4.0, .5,   // per sperimentare gli intervalli
        -3.0, .5, 0.0, .5, -1.0, .5, 2.0, .5, 0.0, 2.0)),
    INTERVALS("Gli intervalli", true, false, listOf(0, 2, 0, 4, 0, 5, 0, 7, 0, 9, 0, 11, 0, 12).map { SongNote(it, 1.0) }),
    DOWN("La scala", true, false, notes(11.0, .5, 9.0, .5, 7.0, .5, 5.0, .5, 4.0, .5, 2.0, .5, 0.0, 1.0)),
    ARP("L'arpeggio", true, false, notes(4.0, 1.0, 7.0, 1.0, 4.0, 1.0)),            // the Do of the cadence ends it
    CADENCE("La cadenza", true, true, notes(0.0, 2.0, 5.0, 2.0, 0.0, 2.0, -5.0, 2.0, 0.0, 3.0)),
    // the scale and the arpeggio as they stand alone, from Do to Do, when a piece is played by itself
    SCALE("La scala", true, false, notes(12.0, 1.0, 11.0, .5, 9.0, .5, 7.0, .5, 5.0, .5, 4.0, .5, 2.0, .5, 0.0, 2.0)),
    ARPEGGIO("L'arpeggio", true, false, notes(0.0, 1.0, 4.0, 1.0, 7.0, 1.0, 4.0, 1.0, 0.0, 2.0));

    companion object {
        val WHOLE = listOf(VERSE_1, VERSE_2, INTERVALS, DOWN, ARP, CADENCE)
    }
}

/**
 * A moment of the song: when it sounds (beats), the notes, the rung it names (-1 where the song names nothing)
 * and the rung the tune stands on (-1 below the ladder), for the octopus to dance on.
 */
data class SongEvent(
    val atBeats: Double,
    val scale: Scale,
    val label: String,
    val midis: List<Int>,
    val namedRung: Int,
    val perch: Int,
    /** Which note of the song it is, to find it in the recording. */
    val ref: String = "",
)

data class Song(val events: List<SongEvent>, val lengthBeats: Double)

object SongComposer {
    private val DOMINANT = listOf(-5, -1, 2, 5)                      // the chord that leads into the next scale

    fun compose(scales: List<Scale>, parts: List<SongPart> = SongPart.WHOLE): Song {
        val out = mutableListOf<SongEvent>()
        var at = 0.0
        scales.forEachIndexed { pass, scale ->
            val tonic = scale.tonicMidi
            if (pass > 0) {
                out += SongEvent(at, scale, "", DOMINANT.map { tonic + it }, -1, -1, "${scale.name}:DOMINANT")
                at += 2
            }
            parts.forEach { part ->
                part.notes.forEachIndexed { i, n ->
                    val rung = Ladder.rungOf(n.semis)
                    val midi = tonic + n.semis
                    out += SongEvent(
                        at, scale, part.label,
                        if (part.bass) listOf(midi - 12, midi) else listOf(midi),
                        if (part.named) rung else -1,
                        if (n.semis >= 0) rung else -1,
                        "${scale.name}:${part.name}:$i",
                    )
                    at += n.beats
                }
            }
        }
        return Song(out, at)
    }
}
