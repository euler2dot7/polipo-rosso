// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import it.euler2dot7.polipo.domain.game.Choices
import it.euler2dot7.polipo.domain.game.Effect
import it.euler2dot7.polipo.domain.game.GameSession
import it.euler2dot7.polipo.domain.game.Question
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.domain.model.SongComposer
import it.euler2dot7.polipo.presentation.EffectRunner
import it.euler2dot7.polipo.presentation.GamePresenter
import it.euler2dot7.polipo.presentation.SongPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PresentationTest {
    private val clock = FakeScheduler()
    private val audio = FakeAudio(clock)
    private val view = RecordingView()
    private fun runner() = EffectRunner(view, audio, clock, SongPlayer(audio, clock), beatMs = 100)

    @Test fun `effects wait for each other`() {
        val r = runner()
        r.run(listOf(Effect.Light(1), Effect.Wait(500), Effect.Light(2), Effect.Say(listOf("guarda")), Effect.Light(3)))
        assertEquals(listOf("light 1"), view.calls)
        assertTrue(r.busy)
        clock.advance(499); assertEquals(1, view.calls.size)
        clock.advance(1); assertEquals(listOf("light 1", "light 2"), view.calls)
        clock.advance(300); assertEquals("light 3", view.calls.last())
        assertFalse(r.busy)
    }

    @Test fun `cancel stops everything, and late callbacks do nothing`() {
        val r = runner()
        r.run(listOf(Effect.Say(listOf("polipo")), Effect.Light(5)))
        r.cancel()
        clock.advance(5000)
        assertFalse(view.calls.contains("light 5"))
        assertFalse(r.busy)
        assertEquals(1, audio.stopped)
    }

    @Test fun `the song plays every note in time and lights the named ones`() {
        val song = SongComposer.compose(listOf(Scale.DO))
        val r = runner()
        r.run(listOf(Effect.Sing(song), Effect.Light(9)))
        clock.advance(150 + (song.lengthBeats * 100).toLong() + 10)
        assertEquals(74, audio.played.size)
        assertTrue(view.calls.contains("bubble Si"))
        assertEquals("light 9", view.calls.last())
        assertTrue(view.calls.containsAll(listOf("music false", "mood DANCE")))
    }

    @Test fun `a whole sitting through the presenter, with the moves of a child taken only when not busy`() {
        val session = GameSession(Scale.DO, MemoryStore(0), Random(11))
        val p = GamePresenter(session, runner())
        p.start()
        assertTrue(p.busy)
        p.onUpDown(true)                                          // too early: dropped
        var guard = 0
        while (!view.home) {
            check(guard++ < 2000) { "stuck: busy=${p.busy} q=${session.question} pending=${clock.pending} level=${session.levelIndex} last=${view.calls.takeLast(6)}" }
            clock.advance(250)
            if (view.home || p.busy) continue
            when (val q = session.question) {
                is Question.UpDown -> { assertEquals(Choices.UpDown, view.choices); p.onUpDown(q.up) }
                is Question.Where -> p.onRung(q.target)
                is Question.Seek -> { p.onRung(q.target); p.onConfirm() }
                else -> error("not in the first three levels: $q level=${session.levelIndex} said=${audio.said.takeLast(5)} calls=${view.calls.takeLast(12)}")
            }
        }
        assertTrue(view.calls.contains("stars 6/6"))
        assertTrue(audio.said.containsAll(listOf("su_giu", "dove", "cerca", "canzone", "party")))
    }
}
