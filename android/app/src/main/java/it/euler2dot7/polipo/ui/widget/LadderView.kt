// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.domain.model.Colour
import it.euler2dot7.polipo.domain.model.Ladder
import it.euler2dot7.polipo.presentation.LadderDisplay
import it.euler2dot7.polipo.ui.Fonts
import it.euler2dot7.polipo.ui.Palette
import it.euler2dot7.polipo.ui.paint.InkPainter
import it.euler2dot7.polipo.ui.paint.OctopusPainter
import it.euler2dot7.polipo.ui.seconds
import kotlin.math.abs
import kotlin.math.sin

/**
 * The note ladder: grey rails, thin rungs a tone or a semitone apart, I yellow,
 * IV pink and V blue, the numbers on the left; the octopus (or its cloud of ink) on the right.
 * Touch a rung, or on a TV move along it with the arrows of the remote and press OK.
 */
class LadderView(context: Context) : View(context), LadderDisplay {
    var onRung: (Int) -> Unit = {}

    private val octopus = OctopusPainter()
    private val ink = InkPainter(Fonts.round(context))
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val numeral = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.serif; textSize = 40f; textAlign = Paint.Align.CENTER }
    private val rail = LinearGradient(0f, 0f, RAIL_W, 0f, intArrayOf(Color.parseColor("#8D8D8D"), Color.parseColor("#D4D4D4"), Color.parseColor("#9A9A9A")), floatArrayOf(0f, .35f, 1f), Shader.TileMode.REPEAT)
    private val focusDash = DashPathEffect(floatArrayOf(14f, 10f), 0f)
    private val rect = RectF()
    private val bounce = OvershootInterpolator(1.6f)

    private var lit = -1
    private var hint = -1
    private var inked = false
    private var focusRung = 0
    private val flashAt = FloatArray(Ladder.RUNGS) { -10f }
    private val flashRight = BooleanArray(Ladder.RUNGS)
    private var fromY = rungY(0); private var toY = rungY(0); private var movedAt = -10f

    init {
        isFocusable = true; isFocusableInTouchMode = false; isClickable = true
        contentDescription = "Scaletta"
    }

    // ------------------------------------------------------------ LadderDisplay
    override fun moveOctopus(rung: Int) { fromY = octopusY(); toY = rungY(rung); movedAt = seconds() }
    override fun setInked(on: Boolean) { inked = on }
    override fun inkShake() = ink.shake()
    override fun mood(mood: Mood) { octopus.mood = mood }
    override fun light(rung: Int) { lit = rung }
    override fun flash(rung: Int, right: Boolean) { if (rung in 0 until Ladder.RUNGS) { flashAt[rung] = seconds(); flashRight[rung] = right } }
    override fun hint(rung: Int) { hint = rung }

    // ------------------------------------------------------------ size: as tall as it may be, as wide as the sheet allows
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val h = MeasureSpec.getSize(heightSpec)
        val w = MeasureSpec.getSize(widthSpec)
        val byHeight = (h * DESIGN_W / DESIGN_H).toInt()
        if (byHeight <= w || MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED) setMeasuredDimension(byHeight, h)
        else setMeasuredDimension(w, (w * DESIGN_H / DESIGN_W).toInt())
    }

    private val scale get() = minOf(width / DESIGN_W, height / DESIGN_H)

    override fun onDraw(c: Canvas) {
        val k = scale
        c.save()
        c.translate((width - DESIGN_W * k) / 2f, (height - DESIGN_H * k) / 2f)
        c.scale(k, k)
        // the sheet
        fill.color = Palette.SHADOW; rect.set(10f, 18f, DESIGN_W - 6f, DESIGN_H - 2f); c.drawRoundRect(rect, 34f, 34f, fill)
        fill.color = Color.argb(236, 255, 255, 255); rect.set(6f, 8f, DESIGN_W - 10f, DESIGN_H - 10f); c.drawRoundRect(rect, 34f, 34f, fill)
        // the rails
        for (x in floatArrayOf(RAIL_L, RAIL_R)) {
            fill.shader = null; fill.color = Color.argb(40, 0, 0, 0); c.drawRect(x + 5f, 30f, x + 5f + RAIL_W, 632f, fill)
            c.save(); c.translate(x, 0f); fill.shader = rail; c.drawRect(0f, 26f, RAIL_W, 628f, fill); c.restore()
            fill.shader = null
        }
        for (i in 0 until Ladder.RUNGS) rung(c, i)
        // the octopus, or its cloud
        val y = octopusY()
        if (inked) ink.draw(c, OCTOPUS_X, y - 4f, 100f) else octopus.draw(c, OCTOPUS_X, y - 8f, 92f)
        c.restore()
        postInvalidateOnAnimation()
    }

    private fun rung(c: Canvas, i: Int) {
        val y = rungY(i)
        val colour = Ladder.colourOf(i)?.let(::colourOf)
        val x0 = RAIL_L + RAIL_W; val x1 = RAIL_R
        // the numbers, on a grey oval for the arpeggio (I, III, V, VIII)
        if (i in ARPEGGIO) { fill.color = Color.parseColor("#D8D8D8"); rect.set(10f, y - 26f, 94f, y + 26f); c.drawOval(rect, fill) }
        numeral.color = colour ?: Palette.INK
        c.drawText(Ladder.ROMAN[i], 52f, y + 14f, numeral)

        c.save()
        val t = seconds() - flashAt[i]
        if (t in 0f..0.6f) {
            if (flashRight[i]) { val s = 1f + 0.16f * sin(t / 0.6f * Math.PI).toFloat(); c.scale(s, s, (x0 + x1) / 2f, y) }
            else c.translate(sin(t * 50f) * 11f * (1f - t / 0.6f), 0f)
        }
        if (i == lit) {                                             // a lit rung glows
            c.scale(1.07f, 1.07f, (x0 + x1) / 2f, y)
            for (g in 4 downTo 1) { fill.color = Color.argb(34, 255, 140, 0); rect.set(x0 - 6f - g * 5f, y - 8f - g * 5f, x1 + 6f + g * 5f, y + 8f + g * 5f); c.drawRoundRect(rect, 16f, 16f, fill) }
        }
        if (colour != null) {
            fill.color = colour; rect.set(x0 - 6f, y - 7f, x1 + 6f, y + 7f); c.drawRoundRect(rect, 5f, 5f, fill)
        } else {
            fill.color = if (i == lit) Color.WHITE else Color.parseColor("#BDBDBD"); c.drawRect(x0, y - 6f, x1, y + 3f, fill)
            fill.color = Color.parseColor("#2B2B2B"); c.drawRect(x0, y + 3f, x1, y + 7f, fill)
        }
        if (i == lit || i == hint) {
            val beat = if (i == hint) 0.5f + 0.5f * sin(seconds() * 7f) else 1f
            line.color = Palette.ORANGE; line.strokeWidth = 5f + 6f * beat; line.alpha = (130 + 125 * beat).toInt(); line.pathEffect = null
            rect.set(x0 - 12f, y - 17f, x1 + 12f, y + 17f); c.drawRoundRect(rect, 14f, 14f, line)
            line.alpha = 255
        }
        if (i == focusRung && showRing && isFocused && !isInTouchMode) {     // where the remote of a TV stands
            line.color = Color.parseColor("#1F7FB5"); line.strokeWidth = 5f; line.pathEffect = focusDash
            rect.set(x0 - 20f, y - 24f, x1 + 20f, y + 24f); c.drawRoundRect(rect, 18f, 18f, line)
            line.pathEffect = null
        }
        c.restore()
    }

    private fun colourOf(c: Colour) = when (c) { Colour.YELLOW -> Palette.YELLOW; Colour.PINK -> Palette.PINK; Colour.BLUE -> Palette.BLUE }

    private fun octopusY(): Float {
        val p = ((seconds() - movedAt) / 0.32f).coerceIn(0f, 1f)
        return fromY + (toY - fromY) * bounce.getInterpolation(p)
    }

    // ------------------------------------------------------------ touch and remote
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return e.actionMasked == MotionEvent.ACTION_UP && performClick()
        val k = scale
        val x = (e.x - (width - DESIGN_W * k) / 2f) / k
        val y = (e.y - (height - DESIGN_H * k) / 2f) / k
        val best = (0 until Ladder.RUNGS).minByOrNull { abs(y - rungY(it)) }!!
        if (abs(y - rungY(best)) <= HIT / 2 && x > RAIL_L - 30f && x < RAIL_R + RAIL_W + 30f) onRung(best)
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (focusRung < 7) { focusRung++; return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> if (focusRung > 0) { focusRung--; return true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> { onRung(focusRung); return true }
            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_8 -> { focusRung = keyCode - KeyEvent.KEYCODE_1; onRung(focusRung); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    /** False while the answer is not on the ladder (the simple remote mode keeps the focus here anyway). */
    var showRing = true
        set(v) { field = v; invalidate() }

    /** Where the remote of a TV stands on the ladder. */
    fun focusOn(rung: Int) { focusRung = rung.coerceIn(0, 7) }

    companion object {
        const val DESIGN_W = 450f
        const val DESIGN_H = 650f
        private const val RAIL_L = 150f
        private const val RAIL_R = 318f
        private const val RAIL_W = 20f
        private const val HIT = 44f
        private const val OCTOPUS_X = 395f
        private val ARPEGGIO = setOf(0, 2, 4, 7)
        fun rungY(i: Int): Float = 596f - Ladder.SEMIS[i] * 46f
    }
}
