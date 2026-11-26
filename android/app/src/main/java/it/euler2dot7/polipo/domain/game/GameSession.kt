// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.game

import it.euler2dot7.polipo.domain.game.Effect.*
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.domain.model.SongComposer
import it.euler2dot7.polipo.domain.port.LevelStore
import kotlin.random.Random
import it.euler2dot7.polipo.domain.game.Mood as Face

/**
 * A sitting of the game of the red octopus. Pure: every move of the child gives back the effects to play out,
 * in order, and the session never waits or sounds by itself (so it is tested without Android and without time).
 *
 * A right answer at once is a star; a level ends with [Rules.starsPerLevel] stars or after [Rules.mostQuestions]
 * questions; from the [Rules.hintFromMistake]th mistake the game helps. After every level a piece of the song;
 * after the last one, all of it. A sitting is [Rules.levelsPerSitting] levels, and the store remembers the level.
 */
class GameSession(
    private val scale: Scale,
    private val store: LevelStore,
    private val random: Random = Random.Default,
    val levels: List<Level> = Path.LEVELS,
    private val rules: Rules = Rules(),
    private val makers: Map<LevelKind, QuestionMaker> = QuestionMakers.standard(),
) {
    var levelIndex: Int = store.level.coerceIn(levels.indices); private set
    /** The level being played, with the rungs of its length. */
    val level: Level get() = levels[levelIndex].let { if (rules.long) it.copy(rungs = it.longRungs) else it }
    var question: Question? = null; private set
    /** How far the child has walked the way of the echo. */
    var echoAt = 0; private set
    var stars = 0; private set
    val goal: Int get() = rules.starsPerLevel * minOf(rules.levelsPerSitting, levels.size - startedAt)

    private var startedAt = levelIndex
    private var sitting = 0
    private var clean = 0
    private var asked = 0
    private var mistakes = 0
    private var near = 0
    private var last: Int? = null
    private var chosen = -1
    private val used = mutableSetOf<Int>()

    private val praise = listOf("praise1", "praise2", "praise3", "praise4")
    private fun play(rung: Int) = Play(listOf(scale.midiOf(rung)))
    private fun name(rung: Int) = scale.nameOf(rung)
    private fun hear(vararg rungs: Int) = rungs.flatMap { listOf(play(it), Wait(rules.noteMs)) }

    fun start(): List<Effect> {
        sitting = 0; stars = 0; startedAt = levelIndex
        return listOf(Stars(0, goal, false)) + beginLevel()
    }

    private fun beginLevel(): List<Effect> {
        clean = 0; asked = 0; last = null; near = 0; used.clear()
        val out = mutableListOf<Effect>(Inked(false), MoveOctopus(0), Mood(Face.CALM), ShowChoices(Choices.None), Bubble(null))
        level.introClip?.let { out += Say(listOf(it)) }
        if (level.kind == LevelKind.FIND) out += teach()
        return out + ask()
    }

    /** Before a level of names the octopus climbs its rungs and the voice names each one. */
    private fun teach(): List<Effect> {
        val out = mutableListOf<Effect>(Say(listOf("guarda")))
        level.rungs.forEach { r ->
            out += listOf(play(r), Light(r), MoveOctopus(r), Bubble(name(r).label), Wait(180), Say(listOf(name(r).clip)), Wait(rules.stepMs - 600))
        }
        return out + listOf(Light(-1), MoveOctopus(0), Bubble(null), Wait(450))
    }

    private fun ask(): List<Effect> {
        asked++; mistakes = 0; chosen = -1; echoAt = 0
        val lvl = level
        val key = { r: Int -> QuestionMakers.noteKey(lvl, scale, r) }
        if (lvl.rungs.map(key).toSet().all { k -> used.any { key(it) == k } }) used.clear()             // a new turn
        val q = makers.getValue(lvl.kind).make(AskContext(lvl, scale, random, last, near, clean, rules.choices, used.toSet()))
        question = q
        q.target?.let { last = it; used += it }
        val out = mutableListOf<Effect>(Hint(-1), Light(-1), Mood(Face.CALM), Bubble(null))
        when (q) {
            is Question.UpDown -> out += listOf(ShowChoices(Choices.UpDown), Inked(true), MoveOctopus(0)) + hear(q.from, q.to)
            // by ear the bubble says only "?": the answer is on the ladder, and no name is given away
            is Question.Where -> out += listOf(ShowChoices(Choices.None), Inked(true), MoveOctopus(0)) + hear(0, q.target) + Bubble("?")
            is Question.Seek -> out += listOf(ShowChoices(Choices.Confirm), Inked(true), MoveOctopus(0)) + hear(0, q.target) + Bubble("?")
            is Question.Find -> out += listOf(ShowChoices(Choices.None), Inked(false), Bubble(name(q.target).label), Say(listOf(name(q.target).clip)))
            is Question.NameIt -> out += listOf(
                Inked(false), MoveOctopus(q.target), Light(q.target), play(q.target), Bubble("?"),
                ShowChoices(Choices.Names(q.offered)), Wait(500), Say(listOf("che_nota")))
            is Question.Echo -> out += listOf<Effect>(ShowChoices(Choices.None)) + present(q, false)
        }
        return out
    }

    /** The way of the echo: the first note is shown, the others are for the ear (or shown too, after the mistakes). */
    private fun present(q: Question.Echo, show: Boolean): List<Effect> {
        echoAt = 0
        val out = mutableListOf<Effect>(Hint(-1), Inked(false), Mood(Face.CALM))
        q.way.forEachIndexed { k, r ->
            out += play(r)
            out += if (k == 0 || show) listOf(MoveOctopus(r), Light(r)) else listOf(Light(-1), Inked(true))
            out += Wait(rules.noteMs)
        }
        return out + listOf(Light(-1), MoveOctopus(q.way[0]), Inked(true), Hint(q.way[0]), Bubble("?"))
    }

    fun repeat(): List<Effect> = when (val q = question) {
        is Question.UpDown -> hear(q.from, q.to)
        is Question.Where -> hear(0, q.target)
        is Question.Seek -> hear(0, q.target)
        is Question.Find -> listOf(Bubble(name(q.target).label), Say(listOf(name(q.target).clip)))
        is Question.NameIt -> listOf(play(q.target), Flash(q.target, true))
        is Question.Echo -> present(q, mistakes >= rules.hintFromMistake)
        null -> emptyList()
    }

    /** A finger on a rung. The rung always sounds. */
    fun onRung(i: Int): List<Effect> {
        val q = question ?: return emptyList()
        val sound = play(i)
        return when (q) {
            is Question.UpDown, is Question.NameIt -> listOf(sound)
            is Question.Seek -> { chosen = i; listOf(sound, Light(i), MoveOctopus(i)) }       // only trying
            is Question.Echo -> {
                if (i == q.way[echoAt]) {
                    echoAt++
                    val step = listOf(sound, Hint(-1), Inked(false), MoveOctopus(i), Light(i), Flash(i, true))
                    if (echoAt == q.way.size) step + Mood(Face.GLAD) + reward(emptyList()) else step
                } else {
                    mistakes++
                    listOf(sound, Flash(i, false), Wait(900)) + present(q, mistakes >= rules.hintFromMistake)
                }
            }
            is Question.Where, is Question.Find -> {
                val target = q.target!!
                val right = if (q is Question.Find) i in level.rungs && name(i) == name(target) else i == target   // the Do above is a Do too
                if (right) listOf(sound, Inked(false), Flash(i, true), Light(i), MoveOctopus(i), Mood(Face.GLAD)) + reward(emptyList())
                else {
                    mistakes++
                    val again = if (q is Question.Find) listOf(Bubble(name(target).label), Say(listOf(name(target).clip))) else hear(0, target)
                    listOf(sound, Flash(i, false), if (q is Question.Find) Mood(Face.SAD) else InkShake, Wait(850), Mood(Face.CALM)) +
                        (if (mistakes >= rules.hintFromMistake) listOf(Hint(target)) else emptyList()) + again
                }
            }
        }
    }

    /** Up (true) or down (false). */
    fun onUpDown(up: Boolean): List<Effect> {
        val q = question as? Question.UpDown ?: return emptyList()
        if (up == q.up) {
            near++
            return listOf(MarkChoice(if (up) 0 else 1, true), MoveOctopus(q.from), Inked(false), play(q.from), Light(q.from), Wait(rules.noteMs),
                MoveOctopus(q.to), play(q.to), Light(q.to), Mood(Face.GLAD)) + reward(emptyList())
        }
        mistakes++
        return listOf(MarkChoice(if (up) 0 else 1, false), Wait(800)) +
            (if (mistakes >= rules.hintFromMistake) listOf(HintChoice(if (q.up) 0 else 1)) else emptyList()) + hear(q.from, q.to)
    }

    /** "It is here", on the rung the child has stopped on. A wrong guess costs only the star. */
    fun onConfirm(): List<Effect> {
        val q = question as? Question.Seek ?: return emptyList()
        if (chosen < 0) return hear(0, q.target)
        if (chosen == q.target) return listOf(Inked(false), play(q.target), Flash(q.target, true), Mood(Face.GLAD)) + reward(emptyList())
        mistakes++
        return listOf(InkShake, Wait(800)) + (if (mistakes >= rules.hintFromMistake) listOf(Hint(q.target)) else emptyList()) + hear(0, q.target)
    }

    /** One of the bubbles with a name. */
    fun onName(index: Int): List<Effect> {
        val q = question as? Question.NameIt ?: return emptyList()
        val right = name(q.target)
        if (q.offered[index] == right) {
            return listOf(MarkChoice(index, true), Bubble(right.label), play(q.target), Flash(q.target, true), Mood(Face.GLAD)) + reward(listOf(right.clip))
        }
        mistakes++
        return listOf(MarkChoice(index, false), Mood(Face.SAD), Wait(750), Mood(Face.CALM), play(q.target))
    }

    /** A right answer: a star when it came at once, praise, then the next question or the end of the level. */
    private fun reward(clips: List<String>): List<Effect> {
        question = null
        val out = mutableListOf<Effect>()
        val atOnce = mistakes == 0
        if (atOnce) { clean++; stars++; out += Stars(stars, goal, true) }
        out += listOf(Confetti(if (atOnce) 18 else 6), Wait(750), Say(clips + praise.random(random)), Wait(400))
        if (clean < rules.starsPerLevel && asked < rules.mostQuestions) return out + ask()

        val song = level.song
        levelIndex++; sitting++
        val over = levelIndex >= levels.size                     // the path is walked: next time it begins again
        if (over) levelIndex = 0
        store.level = levelIndex
        out += Say(listOf("canzone"))
        val rest = listOf(Confetti(90), Say(listOf("party")), Wait(600), GoHome)
        return when {
            over -> out + Confetti(60) + Sing(SongComposer.compose(listOf(scale))) + rest
            sitting >= rules.levelsPerSitting -> out + Sing(SongComposer.compose(listOf(scale), song!!)) + rest
            else -> out + Sing(SongComposer.compose(listOf(scale), song!!)) + Say(listOf("avanti")) + beginLevel()
        }
    }
}
