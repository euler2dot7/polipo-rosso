// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import it.euler2dot7.polipo.domain.game.Choices
import it.euler2dot7.polipo.domain.model.NoteName
import it.euler2dot7.polipo.presentation.GameMoves
import it.euler2dot7.polipo.presentation.RemoteKey
import it.euler2dot7.polipo.presentation.RemotePad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemotePadTest {
    private class Moves : GameMoves {
        val calls = mutableListOf<String>()
        override var busy = false
        override fun onRung(i: Int) { calls += "rung $i" }
        override fun onUpDown(up: Boolean) { calls += if (up) "up" else "down" }
        override fun onConfirm() { calls += "confirm" }
        override fun onName(index: Int) { calls += "name $index" }
        override fun onRepeat() { calls += "repeat" }
    }

    private val moves = Moves()
    private val rings = mutableListOf<Int>()
    private val pad = RemotePad(moves) { rings += it }
    private val three = Choices.Names((0..2).map { NoteName(it) })

    @Test fun `coloured keys, CH and replay work in both modes`() {
        pad.choices = three
        assertTrue(pad.press(RemoteKey.GREEN)); assertTrue(pad.press(RemoteKey.BLUE))
        pad.choices = Choices.UpDown
        assertTrue(pad.press(RemoteKey.CH_DOWN))
        assertEquals(listOf("name 1", "repeat", "down"), moves.calls)
    }

    @Test fun `normal mode leaves arrows and OK to the focus`() {
        pad.choices = Choices.UpDown
        assertFalse(pad.press(RemoteKey.UP)); assertFalse(pad.press(RemoteKey.OK))
        assertTrue(moves.calls.isEmpty())
    }

    @Test fun `simple mode - up and down answer, left OK right pick the bubbles`() {
        pad.simple = true
        pad.choices = Choices.UpDown
        pad.press(RemoteKey.UP); pad.press(RemoteKey.DOWN); pad.press(RemoteKey.OK)
        pad.choices = three
        pad.press(RemoteKey.LEFT); pad.press(RemoteKey.OK); pad.press(RemoteKey.RIGHT)
        pad.choices = Choices.Names((0..1).map { NoteName(it) })
        pad.press(RemoteKey.OK); pad.press(RemoteKey.RIGHT); pad.press(RemoteKey.YELLOW)
        assertEquals(listOf("up", "down", "name 0", "name 1", "name 2", "name 1"), moves.calls)
    }

    @Test fun `simple mode - climb the ladder and choose with OK, never off the ladder`() {
        pad.simple = true
        pad.choices = Choices.None
        pad.follow(0)
        pad.press(RemoteKey.DOWN); pad.press(RemoteKey.UP); pad.press(RemoteKey.UP); pad.press(RemoteKey.OK)
        assertEquals(listOf("rung 2"), moves.calls)
        assertEquals(listOf(0, 1, 2), rings)
        pad.follow(7); pad.press(RemoteKey.UP)
        assertEquals(7, pad.cursor)
    }

    @Test fun `simple mode - seeking moves the octopus at every step, OK says it is here`() {
        pad.simple = true
        pad.choices = Choices.Confirm
        pad.follow(0)
        pad.press(RemoteKey.UP); pad.press(RemoteKey.UP)
        moves.busy = true; pad.press(RemoteKey.UP); moves.busy = false     // busy: no step, the cursor stays
        pad.press(RemoteKey.DOWN); pad.press(RemoteKey.OK)
        assertEquals(listOf("rung 1", "rung 2", "rung 1", "confirm"), moves.calls)
    }

    @Test fun `number keys are the steps of the scale, only when the answer is on the ladder`() {
        pad.choices = Choices.None
        assertTrue(pad.number(4)); assertFalse(pad.number(8))
        pad.choices = Choices.Confirm
        pad.number(7)
        pad.choices = Choices.UpDown
        pad.number(2)
        assertEquals(listOf("rung 4", "rung 7"), moves.calls)
        assertEquals(7, pad.cursor)
    }
}
