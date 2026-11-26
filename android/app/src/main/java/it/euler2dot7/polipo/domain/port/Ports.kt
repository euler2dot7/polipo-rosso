// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.port

import it.euler2dot7.polipo.domain.model.Scale

/** Where the path has got to. */
interface LevelStore {
    var level: Int
}

/** How many right answers end a level: 2 (short) or 4 (long). */
interface PracticeStore {
    var answers: Int
}

/** The scale of the day. */
/** The simple way of playing with a TV remote: one key, one answer. */
interface RemoteStore {
    var simpleRemote: Boolean
}

/** The scale of the day. */
interface ScaleStore {
    var scale: Scale
}

/** The piano and the voice. */
interface AudioPort {
    /** Sounds the notes together; what was sounding before fades away. */
    fun play(midis: List<Int>)
    /** Says the clips one after another, then calls `done` (also when a clip is missing). */
    fun say(clips: List<String>, done: () -> Unit)
    fun stopAll()
    /**
     * Plays the recording of the song from `from` to `to` (seconds); `started(ok)` is called as it begins, or with
     * false when it cannot sound.
     */
    fun sing(clip: String, from: Double, to: Double, started: (Boolean) -> Unit) = started(false)
}

/** Time, for the presentation layer to play the effects out; tests use a clock of their own. */
interface Scheduler {
    fun now(): Long
    fun postDelayed(ms: Long, task: () -> Unit)
    fun cancelAll()
}
