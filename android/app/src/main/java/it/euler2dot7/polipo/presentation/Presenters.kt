// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.presentation

import it.euler2dot7.polipo.domain.game.Effect
import it.euler2dot7.polipo.domain.game.GameSession
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.domain.model.SongComposer
import it.euler2dot7.polipo.domain.port.AudioPort

/** The game screen: the child's moves go to the session, its effects to the runner. Moves while busy are dropped. */
class GamePresenter(private val session: GameSession, private val runner: EffectRunner) : GameMoves {
    override val busy: Boolean get() = runner.busy

    fun start() = runner.run(session.start())
    override fun onRung(i: Int) = take { session.onRung(i) }
    override fun onUpDown(up: Boolean) = take { session.onUpDown(up) }
    override fun onConfirm() = take { session.onConfirm() }
    override fun onName(index: Int) = take { session.onName(index) }
    override fun onRepeat() = take { session.repeat() }
    fun stop() = runner.cancel()

    private inline fun take(move: () -> List<Effect>) { if (!runner.busy) runner.run(move()) }
}

/** The song screen: the whole song in Do, in Re, or in Do and then in Re as in class. */
class SongPresenter(
    private val view: SongView,
    private val audio: AudioPort,
    private val player: SongPlayer,
) {
    enum class Route(val label: String, val scales: List<Scale>) {
        DO("Do", listOf(Scale.DO)), RE("Re", listOf(Scale.RE)), BOTH("Do e Re", listOf(Scale.DO, Scale.RE))
    }
    enum class Speed(val label: String, val beatMs: Long, val sung: Boolean) { SLOW("Lento", 820, false), NORMAL("Normale", 590, true) }

    var route = Route.BOTH
    var speed = Speed.NORMAL
    var playing = false; private set

    /** When the song is not playing, the ladder is a ladder: a rung sounds and says its name. */
    fun onRung(i: Int) {
        if (playing) return
        val scale = route.scales.first()
        audio.play(listOf(scale.midiOf(i)))
        view.light(i); view.moveOctopus(i); view.bubble(scale.nameOf(i).label)
    }

    fun toggle() = if (playing) stop() else play()

    fun play() {
        playing = true
        view.playing(true); view.mood(Mood.DANCE)
        player.play(SongComposer.compose(route.scales), speed.beatMs, {
            view.part(it.label)
            view.follow(it, view)
        }, speed.sung) { stop() }
    }

    fun stop() {
        playing = false
        player.stop(); audio.stopAll()
        view.playing(false); view.light(-1); view.moveOctopus(0); view.bubble(null); view.part(""); view.mood(Mood.CALM)
    }
}
