// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import it.euler2dot7.polipo.domain.game.Choices
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.domain.port.AudioPort
import it.euler2dot7.polipo.domain.port.LevelStore
import it.euler2dot7.polipo.domain.port.Scheduler
import it.euler2dot7.polipo.presentation.GameView

class MemoryStore(override var level: Int = 0) : LevelStore

/** A clock that moves only when the test says so. */
class FakeScheduler : Scheduler {
    private var clock = 0L
    private val tasks = mutableListOf<Pair<Long, () -> Unit>>()
    override fun now() = clock
    override fun postDelayed(ms: Long, task: () -> Unit) { tasks += (clock + ms) to task }
    override fun cancelAll() = tasks.clear()
    val pending: Int get() = tasks.size

    /** Runs every task due in the next `ms`, in time order (tasks may post more tasks). */
    fun advance(ms: Long) {
        val end = clock + ms
        while (true) {
            val next = tasks.filter { it.first <= end }.minByOrNull { it.first } ?: break
            tasks.remove(next)
            clock = maxOf(clock, next.first)
            next.second()
        }
        clock = end
    }
}

/** The voice takes 300 ms a clip; every note is written down. */
class FakeAudio(private val scheduler: FakeScheduler) : AudioPort {
    val played = mutableListOf<List<Int>>()
    val said = mutableListOf<String>()
    var stopped = 0
    override fun play(midis: List<Int>) { played += midis }
    override fun say(clips: List<String>, done: () -> Unit) { said += clips; scheduler.postDelayed(300L * clips.size) { done() } }
    override fun stopAll() { stopped++ }
}

class RecordingView : GameView {
    val calls = mutableListOf<String>()
    var choices: Choices = Choices.None
    var home = false
    var cloud = false
    var octopus = 0
    override fun moveOctopus(rung: Int) { octopus = rung; calls += "move $rung" }
    override fun setInked(on: Boolean) { cloud = on }
    override fun inkShake() { calls += "shake" }
    override fun mood(mood: Mood) { calls += "mood $mood" }
    override fun light(rung: Int) { calls += "light $rung" }
    override fun flash(rung: Int, right: Boolean) { calls += "flash $rung $right" }
    override fun hint(rung: Int) { if (rung >= 0) calls += "hint $rung" }
    override fun bubble(text: String?) { if (text != null) calls += "bubble $text" }
    override fun showChoices(choices: Choices) { this.choices = choices }
    override fun markChoice(index: Int, right: Boolean) { calls += "mark $index $right" }
    override fun hintChoice(index: Int) { calls += "hintChoice $index" }
    override fun stars(got: Int, goal: Int, fresh: Boolean) { calls += "stars $got/$goal" }
    override fun confetti(count: Int) {}
    override fun showMusic(on: Boolean) { calls += "music $on" }
    override fun goHome() { home = true }
}
