// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.presentation

import it.euler2dot7.polipo.domain.model.Recording
import it.euler2dot7.polipo.domain.model.Song
import it.euler2dot7.polipo.domain.model.SongEvent
import it.euler2dot7.polipo.domain.port.AudioPort
import it.euler2dot7.polipo.domain.port.Scheduler

/**
 * Plays a song: at normal speed the recording from class (voice and piano) where it has the song, otherwise the
 * piano note by note. Every moment is timed from the beginning, so the notes do not drift.
 */
class SongPlayer(private val audio: AudioPort, private val scheduler: Scheduler) {
    private var generation = 0

    /** `sung`: the recording if it can (normal speed only: it cannot go slower). */
    fun play(song: Song, beatMs: Long, onEvent: (SongEvent) -> Unit, sung: Boolean = false, onDone: () -> Unit) {
        val stretch = if (sung) Recording.cut(song) else null
        if (stretch == null) { piano(song, beatMs, onEvent, onDone); return }
        val mine = ++generation
        audio.sing(Recording.CLIP, stretch.from, stretch.to) { ok ->
            if (mine != generation) return@sing
            if (!ok) { piano(song, beatMs, onEvent, onDone); return@sing }      // no sound file: the piano sings it
            val began = scheduler.now()
            var k = 0
            fun step() {
                if (mine != generation) return
                if (k >= song.events.size) { onDone(); return }
                onEvent(song.events[k++])
                val next = if (k < song.events.size) stretch.at[k] else stretch.to
                scheduler.postDelayed(maxOf(0L, began + ((next - stretch.from) * 1000).toLong() - scheduler.now())) { step() }
            }
            scheduler.postDelayed(((stretch.at[0] - stretch.from) * 1000).toLong()) { step() }
        }
    }

    private fun piano(song: Song, beatMs: Long, onEvent: (SongEvent) -> Unit, onDone: () -> Unit) {
        val mine = ++generation
        val began = scheduler.now() + LEAD_MS
        var k = 0
        fun step() {
            if (mine != generation) return
            if (k >= song.events.size) { onDone(); return }
            val now = song.events[k++]
            audio.play(now.midis)
            onEvent(now)
            val next = if (k < song.events.size) song.events[k].atBeats else song.lengthBeats
            scheduler.postDelayed(maxOf(0L, began + (next * beatMs).toLong() - scheduler.now())) { step() }
        }
        scheduler.postDelayed(LEAD_MS) { step() }
    }

    fun stop() { generation++ }

    private companion object { const val LEAD_MS = 150L }
}

/** Plays the song moment by moment on a ladder: the octopus dances, and where the song names its notes they light. */
fun LadderDisplay.follow(event: SongEvent, bubble: BubbleDisplay) {
    light(event.namedRung)
    bubble.bubble(if (event.namedRung >= 0) event.scale.nameOf(event.namedRung).label else null)
    when {
        event.namedRung >= 0 -> moveOctopus(event.namedRung)
        event.perch >= 0 -> moveOctopus(event.perch)
    }
}
