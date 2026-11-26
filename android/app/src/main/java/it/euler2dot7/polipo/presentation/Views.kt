// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.presentation

import it.euler2dot7.polipo.domain.game.Choices
import it.euler2dot7.polipo.domain.game.Mood

/** The ladder with the octopus on it (shared by the game and the song). */
interface LadderDisplay {
    fun moveOctopus(rung: Int)
    fun setInked(on: Boolean)
    fun inkShake()
    fun mood(mood: Mood)
    fun light(rung: Int)
    fun flash(rung: Int, right: Boolean)
    fun hint(rung: Int)
}

/** The speech bubble beside the ladder. */
interface BubbleDisplay {
    fun bubble(text: String?)
}

/** What a game screen shows besides the ladder. */
interface GameView : LadderDisplay, BubbleDisplay {
    fun showChoices(choices: Choices)
    fun markChoice(index: Int, right: Boolean)
    fun hintChoice(index: Int)
    fun stars(got: Int, goal: Int, fresh: Boolean)
    fun confetti(count: Int)
    /** While the song plays the choices make room for dancing notes. */
    fun showMusic(on: Boolean)
    fun goHome()
}

/** What the song screen shows besides the ladder. */
interface SongView : LadderDisplay, BubbleDisplay {
    fun part(label: String)
    fun playing(on: Boolean)
}
