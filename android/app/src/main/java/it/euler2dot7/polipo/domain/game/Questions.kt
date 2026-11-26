// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.domain.game

import it.euler2dot7.polipo.domain.model.Ladder
import it.euler2dot7.polipo.domain.model.NoteName
import it.euler2dot7.polipo.domain.model.Scale
import kotlin.random.Random

/** What the game asks. `target` is the rung of the answer, where there is one. */
sealed interface Question {
    val target: Int?

    data class UpDown(val from: Int, val to: Int) : Question {
        val up: Boolean get() = to > from
        override val target: Int? get() = null
    }
    data class Where(override val target: Int) : Question
    data class Seek(override val target: Int) : Question
    data class Find(override val target: Int) : Question
    data class NameIt(override val target: Int, val offered: List<NoteName>) : Question
    data class Echo(val way: List<Int>) : Question {
        override val target: Int? get() = null
    }
}

/** What a question maker may look at: the level, the scale, what came before. */
data class AskContext(
    val level: Level,
    val scale: Scale,
    val random: Random,
    val last: Int?,
    /** Right answers so far in an up-or-down level: the notes come nearer. */
    val near: Int,
    /** Stars so far in this level: the echo grows longer. */
    val clean: Int,
    val choices: Int,
    /** The rungs asked already in this level: every note comes once before any comes again. */
    val used: Set<Int> = emptySet(),
)

/** Strategy: one maker for each kind of level; a new kind of level is a new maker, the session does not change. */
fun interface QuestionMaker {
    fun make(c: AskContext): Question
}

object QuestionMakers {
    /**
     * A rung of the level that does not carry the name of the one before, drawn in turns: the notes of the level
     * all come once before any comes again, so a level makes the child hear all of them.
     */
    fun fresh(c: AskContext): Int {
        val key = { r: Int -> noteKey(c.level, c.scale, r) }
        val notLast = c.level.rungs.filter { c.last == null || key(it) != key(c.last) }
        val usedKeys = c.used.map(key).toSet()
        return notLast.filter { key(it) !in usedKeys }.ifEmpty { notLast }.random(c.random)
    }

    /**
     * What makes two questions the same: in the levels of the names the name (the Do above is a Do too),
     * in the levels for the ear the rung (the Do above is another sound to find).
     */
    fun noteKey(level: Level, scale: Scale, rung: Int): Any =
        if (level.kind == LevelKind.FIND || level.kind == LevelKind.NAME) scale.nameOf(rung) else rung

    /** Far apart at first (a fifth or more), nearer after every right answer, then next to each other. */
    val upDown = QuestionMaker { c ->
        val r = c.random
        val span = when (c.near) { 0 -> 4 + r.nextInt(4); 1 -> 2 + r.nextInt(2); else -> 1 }
        var from: Int
        do { from = r.nextInt(Ladder.RUNGS) } while (from - span < 0 && from + span > 7)
        val to = when {
            from + span > 7 -> from - span
            from - span < 0 -> from + span
            else -> from + if (r.nextBoolean()) span else -span
        }
        Question.UpDown(from, to)
    }
    val where = QuestionMaker { Question.Where(fresh(it)) }
    val seek = QuestionMaker { Question.Seek(fresh(it)) }
    val find = QuestionMaker { Question.Find(fresh(it)) }
    val nameIt = QuestionMaker { c ->
        val target = fresh(c)
        val right = c.scale.nameOf(target)
        val others = c.level.rungs.map(c.scale::nameOf).distinct().filter { it != right }.shuffled(c.random)
        Question.NameIt(target, (others.take(c.choices - 1) + right).shuffled(c.random))
    }
    /** Two notes, then three after the first star; always by step, from a rung that is shown. */
    val echo = QuestionMaker { c ->
        val way = mutableListOf(c.random.nextInt(Ladder.RUNGS))
        while (way.size < if (c.clean >= 1) 3 else 2) {
            val next = way.last() + if (c.random.nextBoolean()) 1 else -1
            if (next in 0..7) way += next
        }
        Question.Echo(way)
    }

    fun standard(): Map<LevelKind, QuestionMaker> = mapOf(
        LevelKind.UP_DOWN to upDown, LevelKind.WHERE to where, LevelKind.SEEK to seek,
        LevelKind.FIND to find, LevelKind.NAME to nameIt, LevelKind.ECHO to echo,
    )
}
