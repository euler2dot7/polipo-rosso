// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.model

/** The note ladder: eight rungs, a tone or a semitone apart. */
object Ladder {
    const val RUNGS = 8
    val SEMIS = intArrayOf(0, 2, 4, 5, 7, 9, 11, 12)
    val ALL = (0 until RUNGS).toList()
    val ROMAN = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")

    /** The rung of a pitch `semis` above the first degree, in any octave; -1 when it is not on the ladder. */
    fun rungOf(semis: Int): Int = if (semis == 12) 7 else SEMIS.indexOf(Math.floorMod(semis, 12)).let { if (it == 7) -1 else it }

    /** The colours of the degrees: I yellow, IV pink, V blue (the VIII is a first again, drawn grey on the sheet). */
    fun colourOf(rung: Int): Colour? = when (rung) { 0 -> Colour.YELLOW; 3 -> Colour.PINK; 4 -> Colour.BLUE; else -> null }
}

enum class Colour { YELLOW, PINK, BLUE }

/** The name of a note: a step of Do Re Mi Fa Sol La Si, sharp or not. */
data class NoteName(val step: Int, val sharp: Boolean = false) {
    val label: String get() = STEPS[step] + if (sharp) "♯" else ""
    /** The voice clip that says it. */
    val clip: String get() = "n$step" + if (sharp) "s" else ""

    companion object {
        val STEPS = listOf("Do", "Re", "Mi", "Fa", "Sol", "La", "Si")
        internal val NATURAL = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    }
}

/** The scale of the day: its first note and where it sounds (MIDI). Re carries Fa♯ and Do♯. */
enum class Scale(val step: Int, val tonicMidi: Int) {
    DO(0, 60),
    RE(1, 62);

    val label: String get() = NoteName.STEPS[step]

    fun midiOf(rung: Int): Int = tonicMidi + Ladder.SEMIS[rung]

    fun nameOf(rung: Int): NoteName {
        val step = (step + rung) % 7
        val pitch = Math.floorMod(midiOf(rung), 12)
        return NoteName(step, pitch == (NoteName.NATURAL[step] + 1) % 12)
    }
}
