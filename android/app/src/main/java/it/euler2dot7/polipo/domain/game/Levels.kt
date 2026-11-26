// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.game

import it.euler2dot7.polipo.domain.model.Ladder
import it.euler2dot7.polipo.domain.model.SongPart

/**
 * The kinds of level. The ear comes first and the names after, as in the thesis
 * «Giochiamo a leggere la musica?» (the body and the ear, then the ladder, then the names).
 */
enum class LevelKind {
    /** Two notes: did the octopus go up or down? */
    UP_DOWN,
    /** Do, then another note: touch the rung of the second one. */
    WHERE,
    /** Do, then another note: try the rungs, and say "here" on the octopus. No mistake, only looking. */
    SEEK,
    /** The voice names a note: touch its rung. */
    FIND,
    /** A rung lights: choose its name among bubbles. */
    NAME,
    /** Two notes, then three, by step: walk the same way on the rungs. */
    ECHO;

    /** In the levels for the ear no name is shown and the octopus hides in a cloud of ink. */
    val byEar: Boolean get() = this == UP_DOWN || this == WHERE || this == SEEK || this == ECHO
}

/**
 * A level: its kind, the rungs in play, the piece of the song after it (null: all of it), the sentence that explains it,
 * and the rungs in play when the levels are long (more questions, so more to hear).
 */
data class Level(val kind: LevelKind, val rungs: List<Int>, val song: List<SongPart>?, val introClip: String?, val longRungs: List<Int> = rungs)

object Path {
    private val TO_SOL = listOf(0, 1, 2, 3, 4)
    val LEVELS = listOf(
        Level(LevelKind.UP_DOWN, Ladder.ALL, listOf(SongPart.VERSE_1), "su_giu"),
        // long: the whole arpeggio of the «tuffo» (I, III, V, VIII), sung in every lesson from the first year
        Level(LevelKind.WHERE, listOf(0, 2, 4), listOf(SongPart.ARPEGGIO), "dove", listOf(0, 2, 4, 7)),
        Level(LevelKind.SEEK, TO_SOL, listOf(SongPart.INTERVALS), "cerca"),
        Level(LevelKind.FIND, listOf(0, 1, 2), listOf(SongPart.VERSE_2), "polipo"),
        Level(LevelKind.FIND, TO_SOL, listOf(SongPart.SCALE), null),
        Level(LevelKind.NAME, Ladder.ALL, listOf(SongPart.CADENCE), null),
        Level(LevelKind.ECHO, Ladder.ALL, null, "eco"),
    )
}

/** How long things last and how much is asked: a level and a sitting are short. */
data class Rules(
    val starsPerLevel: Int = 2,
    val mostQuestions: Int = 4,
    /** Long levels: the rungs of [Level.longRungs]. */
    val long: Boolean = false,
    val levelsPerSitting: Int = 3,
    val hintFromMistake: Int = 2,
    val choices: Int = 3,
    val noteMs: Long = 780,
    val stepMs: Long = 950,
) {
    companion object {
        /** Two right answers a level (up to four questions), or four (up to eight). */
        fun forAnswers(answers: Int) = Rules(starsPerLevel = answers, mostQuestions = answers * 2, long = answers > 2)
    }
}
