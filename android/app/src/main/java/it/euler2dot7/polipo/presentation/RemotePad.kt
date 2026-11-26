// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.presentation

import it.euler2dot7.polipo.domain.game.Choices

/** The keys of a TV remote that the game understands (Android key codes are mapped to these in the ui layer). */
enum class RemoteKey { UP, DOWN, LEFT, RIGHT, OK, RED, GREEN, YELLOW, BLUE, CH_UP, CH_DOWN, REPLAY }

/** The moves of a child in a game (GamePresenter is one). */
interface GameMoves {
    val busy: Boolean
    fun onRung(i: Int)
    fun onUpDown(up: Boolean)
    fun onConfirm()
    fun onName(index: Int)
    fun onRepeat()
}

/**
 * The remote, without moving focus around: every answer is one key.
 *
 * Always: the coloured keys choose the coloured bubbles, blue (or replay) repeats, CH ▲▼ say up/down.
 * In the simple mode also: ▲▼ answer "up/down", climb the ladder (OK chooses the rung), or move the octopus
 * (OK says "it is here"); ◀ OK ▶ choose the bubble on the left, in the middle, on the right.
 * In the normal mode ▲▼◀▶ and OK move the focus as usual.
 */
class RemotePad(private val moves: GameMoves, private val ring: (Int) -> Unit) {
    var simple = false
    var choices: Choices = Choices.None
    var cursor = 0
        private set

    /** The octopus has moved: the remote stands where it is. */
    fun follow(rung: Int) { cursor = rung.coerceIn(0, 7); ring(cursor) }

    /** True when the key was used (or kept from the system on purpose). */
    fun press(key: RemoteKey): Boolean {
        when (key) {
            RemoteKey.REPLAY, RemoteKey.BLUE -> { moves.onRepeat(); return true }
            RemoteKey.RED, RemoteKey.GREEN, RemoteKey.YELLOW -> {
                val names = choices as? Choices.Names ?: return true
                val k = key.ordinal - RemoteKey.RED.ordinal
                if (k < names.names.size) moves.onName(k)
                return true
            }
            RemoteKey.CH_UP, RemoteKey.CH_DOWN -> return arrows(key == RemoteKey.CH_UP)
            else -> {}
        }
        if (!simple) return false
        return when (key) {
            RemoteKey.UP, RemoteKey.DOWN -> arrows(key == RemoteKey.UP)
            RemoteKey.LEFT, RemoteKey.RIGHT, RemoteKey.OK -> { side(key); true }
            else -> false
        }
    }

    /** A number key 1..8: the step of the scale, so the rung (0..7). Only when the answer is on the ladder. */
    fun number(rung: Int): Boolean {
        if (rung !in 0..7) return false
        when (choices) {
            Choices.None -> { follow(rung); moves.onRung(rung) }
            Choices.Confirm -> if (!moves.busy) { follow(rung); moves.onRung(rung) }
            else -> {}
        }
        return true
    }

    private fun arrows(up: Boolean): Boolean {
        val step = if (up) 1 else -1
        when (choices) {
            Choices.UpDown -> moves.onUpDown(up)
            Choices.Confirm -> if (!moves.busy && cursor + step in 0..7) { cursor += step; ring(cursor); moves.onRung(cursor) }
            Choices.None -> if (cursor + step in 0..7) { cursor += step; ring(cursor) }
            is Choices.Names -> {}
        }
        return true
    }

    private fun side(key: RemoteKey) {
        when (val c = choices) {
            Choices.None -> if (key == RemoteKey.OK) moves.onRung(cursor)
            Choices.Confirm -> if (key == RemoteKey.OK) moves.onConfirm()
            Choices.UpDown -> {}
            is Choices.Names -> {
                val n = c.names.size
                val k = when (key) { RemoteKey.LEFT -> 0; RemoteKey.RIGHT -> n - 1; else -> if (n == 3) 1 else -1 }
                if (k >= 0) moves.onName(k)
            }
        }
    }
}
