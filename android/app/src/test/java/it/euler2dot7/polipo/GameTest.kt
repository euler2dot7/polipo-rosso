// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import it.euler2dot7.polipo.domain.game.AskContext
import it.euler2dot7.polipo.domain.game.Effect
import it.euler2dot7.polipo.domain.game.GameSession
import it.euler2dot7.polipo.domain.game.Level
import it.euler2dot7.polipo.domain.game.LevelKind
import it.euler2dot7.polipo.domain.game.Path
import it.euler2dot7.polipo.domain.game.Question
import it.euler2dot7.polipo.domain.game.QuestionMaker
import it.euler2dot7.polipo.domain.game.QuestionMakers
import it.euler2dot7.polipo.domain.game.Rules
import it.euler2dot7.polipo.domain.model.Ladder
import it.euler2dot7.polipo.domain.model.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/** A child who always answers right (or wrong first, `wrongFirst` times a question). */
class Bot(private val session: GameSession, private val wrongFirst: Int = 0) {
    val effects = mutableListOf<Effect>()

    fun play(): List<Effect> {
        effects += session.start()
        var guard = 0
        while (effects.none { it == Effect.GoHome }) {
            check(guard++ < 500) { "the sitting never ends" }
            val q = session.question ?: error("no question and no end")
            repeat(wrongFirst) { effects += wrong(q) }
            effects += right(q)
        }
        return effects
    }

    private fun right(q: Question): List<Effect> = when (q) {
        is Question.UpDown -> session.onUpDown(q.up)
        is Question.Where, is Question.Find -> session.onRung(q.target!!)
        is Question.Seek -> { session.onRung(q.target); session.onConfirm() }
        is Question.NameIt -> session.onName(q.offered.indexOfFirst { it == Scale.DO.nameOf(q.target) || it == Scale.RE.nameOf(q.target) })
        is Question.Echo -> q.way.drop(session.echoAt).flatMap { session.onRung(it) }
    }

    private fun wrong(q: Question): List<Effect> = when (q) {
        is Question.UpDown -> session.onUpDown(!q.up)
        is Question.Where -> session.onRung((q.target + 1) % 3)
        is Question.Find -> session.onRung(if (q.target == 6) 5 else 6)
        is Question.Seek -> { session.onRung((q.target + 1) % 5); session.onConfirm() }
        is Question.NameIt -> session.onName(q.offered.indexOfFirst { it != Scale.DO.nameOf(q.target) && it != Scale.RE.nameOf(q.target) })
        is Question.Echo -> session.onRung(if (q.way[0] == 0) 7 else 0)
    }
}

class GameTest {
    private fun context(kind: LevelKind, near: Int = 0, clean: Int = 0, seed: Int = 1, last: Int? = null) =
        AskContext(Path.LEVELS.first { it.kind == kind }, Scale.DO, Random(seed), last, near, clean, 3)

    @Test fun `up or down begins far apart and comes nearer`() {
        repeat(200) { seed ->
            val far = QuestionMakers.upDown.make(context(LevelKind.UP_DOWN, near = 0, seed = seed)) as Question.UpDown
            val close = QuestionMakers.upDown.make(context(LevelKind.UP_DOWN, near = 2, seed = seed)) as Question.UpDown
            assertTrue(abs(far.to - far.from) >= 4)
            assertEquals(1, abs(close.to - close.from))
            assertTrue(far.from in 0..7 && far.to in 0..7 && close.to in 0..7)
        }
    }

    @Test fun `the echo goes by step, two notes then three`() {
        repeat(200) { seed ->
            val two = QuestionMakers.echo.make(context(LevelKind.ECHO, clean = 0, seed = seed)) as Question.Echo
            val three = QuestionMakers.echo.make(context(LevelKind.ECHO, clean = 1, seed = seed)) as Question.Echo
            assertEquals(2, two.way.size); assertEquals(3, three.way.size)
            three.way.zipWithNext().forEach { (a, b) -> assertEquals(1, abs(a - b)) }
            assertTrue(three.way.all { it in 0..7 })
        }
    }

    @Test fun `which note is it offers three different names with the right one`() {
        repeat(100) { seed ->
            val q = QuestionMakers.nameIt.make(context(LevelKind.NAME, seed = seed)) as Question.NameIt
            assertEquals(3, q.offered.distinct().size)
            assertTrue(Scale.DO.nameOf(q.target) in q.offered)
        }
    }

    @Test fun `a note is never asked twice in a row`() {
        var last: Int? = null
        repeat(300) { seed ->
            val t = QuestionMakers.fresh(context(LevelKind.WHERE, seed = seed, last = last))
            if (last != null) assertTrue(Scale.DO.nameOf(t) != Scale.DO.nameOf(last!!))
            assertTrue(t in listOf(0, 2, 4))
            last = t
        }
    }

    @Test fun `a sitting is three levels, two stars each, and the store remembers`() {
        val store = MemoryStore(0)
        val effects = Bot(GameSession(Scale.DO, store, Random(3))).play()
        assertEquals(3, store.level)
        assertEquals(Effect.Stars(6, 6, true), effects.filterIsInstance<Effect.Stars>().last())
        assertEquals(3, effects.filterIsInstance<Effect.Sing>().size)
        assertEquals(Effect.GoHome, effects.last())
        // in the levels for the ear the octopus hides and no name is shown: the bubble says only "?"
        assertTrue(effects.contains(Effect.Inked(true)))
        assertTrue(effects.filterIsInstance<Effect.Bubble>().all { it.text == null || it.text == "?" })
        assertTrue(effects.contains(Effect.Bubble("?")))
    }

    @Test fun `the whole path, in Re, names with sharps, then the whole song, then back to the beginning`() {
        val store = MemoryStore(3)
        val second = Bot(GameSession(Scale.RE, store, Random(5))).play()
        assertEquals(6, store.level)
        assertTrue(second.filterIsInstance<Effect.Say>().flatMap { it.clips }.any { it == "n3s" || it == "n0s" })
        val third = Bot(GameSession(Scale.RE, store, Random(5))).play()
        assertEquals(0, store.level)
        assertEquals(74, third.filterIsInstance<Effect.Sing>().single().song.events.size)
    }

    @Test fun `from the second mistake the game helps, and a late answer gives no star`() {
        val store = MemoryStore(1)                               // where is the octopus?
        val effects = Bot(GameSession(Scale.DO, store, Random(2)), wrongFirst = 2).play()
        assertTrue(effects.any { it is Effect.Hint && it.rung >= 0 })
        assertTrue(effects.contains(Effect.InkShake))
        assertTrue(effects.filterIsInstance<Effect.Stars>().all { it.got == 0 })
        assertEquals(4, store.level)                             // four questions at most: the level ends anyway
    }

    @Test fun `in up or down the right arrow blinks after two mistakes`() {
        val effects = Bot(GameSession(Scale.DO, MemoryStore(0), Random(9)), wrongFirst = 2).play()
        assertTrue(effects.any { it is Effect.HintChoice })
    }

    @Test fun `seeking costs nothing, trying rungs is never a mistake`() {
        val store = MemoryStore(2)
        val session = GameSession(Scale.DO, store, Random(4))
        session.start()
        val q = session.question as Question.Seek
        Ladder.ALL.filter { it != q.target }.forEach { assertFalse(session.onRung(it).any { e -> e is Effect.Flash && !e.right }) }
        session.onRung(q.target)
        assertTrue(session.onConfirm().any { it is Effect.Stars })
    }

    @Test fun `a custom level kind is played by its own maker`() {
        val levels = listOf(Level(LevelKind.WHERE, listOf(7), null, null))
        val session = GameSession(Scale.DO, MemoryStore(), Random(1), levels, Rules(starsPerLevel = 1),
            QuestionMakers.standard() + (LevelKind.WHERE to QuestionMaker { Question.Where(7) }))
        session.start()
        assertEquals(Question.Where(7), session.question)
    }
}

class PracticeTest {
    private fun targets(levelIndex: Int, answers: Int, seed: Int): List<Pair<Int, Question>> {
        val session = GameSession(Scale.DO, MemoryStore(levelIndex), Random(seed), rules = Rules.forAnswers(answers))
        val out = mutableListOf<Pair<Int, Question>>()
        session.start()
        while (session.levelIndex == levelIndex) {               // a child who answers late: no stars, all questions
            val q = session.question ?: break
            out += session.levelIndex to q
            when (q) {
                is Question.Where -> { session.onRung((q.target + 1) % 8); session.onRung((q.target + 1) % 8); session.onRung(q.target) }
                is Question.Find -> { session.onRung(if (q.target == 6) 5 else 6); session.onRung(q.target) }
                else -> error("only levels 2 and 4 here")
            }
        }
        return out
    }

    @Test fun `four answers ask up to eight questions, two up to four`() {
        assertEquals(8, targets(1, 4, 1).size)
        assertEquals(4, targets(1, 2, 1).size)
    }

    @Test fun `long levels hear the whole arpeggio, every rung before any comes again`() {
        repeat(30) { seed ->
            val asked = targets(1, 4, seed).map { it.second.target!! }
            assertEquals(setOf(0, 2, 4, 7), asked.take(4).toSet())
            assertEquals(setOf(0, 2, 4, 7), asked.drop(4).toSet())
        }
    }

    @Test fun `short levels keep the three notes of the arpeggio`() {
        repeat(30) { seed -> assertEquals(setOf(0, 2, 4), targets(1, 2, seed).take(3).map { it.second.target!! }.toSet()) }
    }

    @Test fun `names come in turns too`() {
        repeat(30) { seed ->
            val asked = targets(3, 4, seed).map { Scale.DO.nameOf(it.second.target!!) }
            assertEquals(3, asked.take(3).toSet().size)
        }
    }

    @Test fun `a long sitting has twelve stars`() {
        val effects = Bot(GameSession(Scale.DO, MemoryStore(0), Random(3), rules = Rules.forAnswers(4))).play()
        assertEquals(Effect.Stars(12, 12, true), effects.filterIsInstance<Effect.Stars>().last())
    }
}
