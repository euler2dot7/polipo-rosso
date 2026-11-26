// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.presentation

import it.euler2dot7.polipo.domain.game.Effect
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.domain.port.AudioPort
import it.euler2dot7.polipo.domain.port.Scheduler

/**
 * Plays the effects of the session out, one after another, on the view, the piano and the voice.
 * While something is still to come the game is [busy] and the child's moves are not taken.
 */
class EffectRunner(
    private val view: GameView,
    private val audio: AudioPort,
    private val scheduler: Scheduler,
    private val songs: SongPlayer,
    private val beatMs: Long = 590,
) {
    private val queue = ArrayDeque<Effect>()
    private var waiting = false
    private var generation = 0

    val busy: Boolean get() = waiting || queue.isNotEmpty()

    fun run(effects: List<Effect>) {
        queue.addAll(effects)
        if (!waiting) pump()
    }

    fun cancel() {
        generation++
        queue.clear(); waiting = false
        songs.stop(); audio.stopAll(); scheduler.cancelAll()
    }

    private fun pump() {
        while (!waiting && queue.isNotEmpty()) apply(queue.removeFirst())
    }

    /** Waits for something that takes time; the queue goes on when it is over, unless it was cancelled meanwhile. */
    private fun block(start: (done: () -> Unit) -> Unit) {
        waiting = true
        val mine = generation
        var over = false
        start {
            if (mine == generation && !over) { over = true; waiting = false; pump() }
        }
    }

    private fun apply(e: Effect) {
        when (e) {
            is Effect.Play -> audio.play(e.midis)
            is Effect.Wait -> block { done -> scheduler.postDelayed(e.ms, done) }
            is Effect.Say -> block { done -> audio.say(e.clips, done) }
            is Effect.Sing -> block { done ->
                view.showChoicesHidden()
                songs.play(e.song, beatMs, { view.follow(it, view) }, sung = true) {
                    view.light(-1); view.mood(Mood.CALM); view.moveOctopus(0); view.bubble(null); view.showMusic(false)
                    done()
                }
            }
            is Effect.MoveOctopus -> view.moveOctopus(e.rung)
            is Effect.Inked -> view.setInked(e.on)
            Effect.InkShake -> view.inkShake()
            is Effect.Mood -> view.mood(e.mood)
            is Effect.Light -> view.light(e.rung)
            is Effect.Flash -> view.flash(e.rung, e.right)
            is Effect.Hint -> view.hint(e.rung)
            is Effect.Bubble -> view.bubble(e.text)
            is Effect.ShowChoices -> view.showChoices(e.choices)
            is Effect.MarkChoice -> view.markChoice(e.index, e.right)
            is Effect.HintChoice -> view.hintChoice(e.index)
            is Effect.Stars -> view.stars(e.got, e.goal, e.fresh)
            is Effect.Confetti -> view.confetti(e.count)
            Effect.GoHome -> view.goHome()
        }
    }

    private fun GameView.showChoicesHidden() {
        hint(-1); light(-1); setInked(false); showMusic(true); mood(Mood.DANCE)
    }
}
