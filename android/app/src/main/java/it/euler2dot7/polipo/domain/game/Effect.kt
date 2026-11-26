// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.game

import it.euler2dot7.polipo.domain.model.NoteName
import it.euler2dot7.polipo.domain.model.Song

enum class Mood { CALM, GLAD, SAD, DANCE }

/** What stands beside the ladder for the child to touch. */
sealed interface Choices {
    data object None : Choices
    /** Two arrows: up (0) and down (1). */
    data object UpDown : Choices
    /** One button with the octopus: "it is here". */
    data object Confirm : Choices
    data class Names(val names: List<NoteName>) : Choices
}

/**
 * What the game wants done, in order (Command). The session only says what happens; the presentation layer
 * plays it out, with the time it takes. Every effect is instant except [Wait], [Say] and [Sing].
 */
sealed interface Effect {
    data class Play(val midis: List<Int>) : Effect
    data class Wait(val ms: Long) : Effect
    /** The voice says the clips one after another; the next effect waits for the end. */
    data class Say(val clips: List<String>) : Effect
    /** The piano plays the song; the octopus dances on the rungs and the named notes light. */
    data class Sing(val song: Song) : Effect

    data class MoveOctopus(val rung: Int) : Effect
    data class Inked(val on: Boolean) : Effect
    data object InkShake : Effect
    data class Mood(val mood: it.euler2dot7.polipo.domain.game.Mood) : Effect
    /** This rung alone stays lit; -1 puts them all out. */
    data class Light(val rung: Int) : Effect
    /** A short bounce (right) or shake (wrong) of a rung. */
    data class Flash(val rung: Int, val right: Boolean) : Effect
    /** A halo blinks on this rung; -1 takes it away. */
    data class Hint(val rung: Int) : Effect

    data class Bubble(val text: String?) : Effect
    data class ShowChoices(val choices: Choices) : Effect
    data class MarkChoice(val index: Int, val right: Boolean) : Effect
    data class HintChoice(val index: Int) : Effect

    data class Stars(val got: Int, val goal: Int, val fresh: Boolean) : Effect
    data class Confetti(val count: Int) : Effect
    data object GoHome : Effect
}
