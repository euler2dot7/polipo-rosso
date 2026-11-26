// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.ui.paint

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.ui.Palette
import it.euler2dot7.polipo.ui.seconds
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The red octopus, drawn in a unit box around (0, 0): about 110 wide and 100 tall, the head above, the arms below.
 * Its arms wave, it blinks, and its face follows the mood.
 */
class OctopusPainter {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()
    private val oval = RectF()
    private val head = RadialGradient(-12f, -24f, 46f, Color.parseColor("#FF8A80"), Palette.RED, Shader.TileMode.CLAMP)
    private var gladAt = -10f
    private var sadAt = -10f

    var mood = Mood.CALM
        set(v) { if (v == Mood.GLAD) gladAt = seconds(); if (v == Mood.SAD) sadAt = seconds(); field = v }

    /** Draws the octopus with its centre at (x, y), `size` pixels for the unit box of 100. */
    fun draw(c: Canvas, x: Float, y: Float, size: Float) {
        val t = seconds()
        val s = size / 100f
        c.save()
        c.translate(x, y)
        c.scale(s, s)
        // how it moves: a little bob always; a hop when glad; a sway when it dances; a shiver when sad
        val hop = (t - gladAt).let { if (it in 0f..0.55f) sin(it / 0.55f * PI).toFloat() else 0f }
        c.translate(0f, -16f * hop + 2.5f * sin(t * 2.2f))
        val k = 1f + 0.12f * hop
        c.scale(k, k, 0f, 40f)
        if (mood == Mood.DANCE) c.rotate(13f * sin(t * PI.toFloat() / 0.59f), 0f, 40f)
        val sad = (t - sadAt).let { if (it in 0f..0.45f) sin(it * 70f) * 4f else 0f }
        c.translate(sad, 0f)

        arms(c, t)
        // the head
        fill.shader = head
        oval.set(-33f, -38f, 33f, 24f)
        c.drawOval(oval, fill)
        fill.shader = null
        line.color = Palette.RED_DARK; line.strokeWidth = 3f
        c.drawOval(oval, line)
        fill.color = Color.argb(70, 255, 255, 255)                // spots and shine
        c.drawCircle(18f, -24f, 4.5f, fill); c.drawCircle(25f, -12f, 2.8f, fill); c.drawCircle(-24f, -2f, 3f, fill)
        fill.color = Color.argb(110, 255, 255, 255)
        c.save(); c.rotate(-22f, -12f, -24f); oval.set(-22f, -29f, -2f, -19f); c.drawOval(oval, fill); c.restore()
        fill.color = Color.parseColor("#FFAB9C")
        c.drawCircle(-22f, 6f, 6f, fill); c.drawCircle(22f, 6f, 6f, fill)
        face(c, t)
        c.restore()
    }

    private fun arms(c: Canvas, t: Float) {
        val bases = floatArrayOf(-26f, -16f, -6f, 6f, 16f, 26f)
        line.strokeWidth = 10f
        bases.forEachIndexed { k, bx ->
            val out = if (bx < 0) -1f else 1f
            val phase = k * 1.1f
            path.reset()
            var px = 0f; var py = 0f
            for (n in 0..10) {
                val s = n / 10f
                val wave = sin(s * PI.toFloat() * 1.6f + phase + t * 3.2f) * 7f * s
                px = bx * (1f + s * 0.6f) + out * s * s * 14f + wave
                py = 14f + s * 40f
                if (n == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            line.color = if (k % 2 == 0) Palette.RED else Color.parseColor("#E2443F")
            c.drawPath(path, line)
            // the curl at the tip
            fill.color = line.color
            c.drawCircle(px, py, 5f, fill)
            fill.color = Color.parseColor("#FFC9BF")              // suckers
            c.drawCircle(bx * 1.15f + out * 1.5f, 30f, 1.8f, fill)
            c.drawCircle(bx * 1.3f + out * 4f, 40f, 1.5f, fill)
        }
    }

    private fun face(c: Canvas, t: Float) {
        val blink = (t % 4.6f) > 4.45f
        val happy = mood == Mood.DANCE
        line.color = Color.parseColor("#2B1A12"); line.strokeWidth = 3f
        for (ex in floatArrayOf(-12f, 12f)) {
            if (blink || happy) {                                   // closed: a line, or a happy arch
                path.reset()
                if (happy) { path.moveTo(ex - 7f, -5f); path.quadTo(ex, -14f, ex + 7f, -5f) } else { path.moveTo(ex - 7f, -7f); path.lineTo(ex + 7f, -7f) }
                c.drawPath(path, line)
            } else {
                fill.color = Color.WHITE
                c.drawCircle(ex, -7f, 10f, fill)
                line.color = Palette.RED_DARK; line.strokeWidth = 1.5f
                c.drawCircle(ex, -7f, 10f, line)
                line.color = Color.parseColor("#2B1A12"); line.strokeWidth = 3f
                fill.color = Color.parseColor("#2B1A12")
                val look = sin(t * 0.7f) * 1.6f
                c.drawCircle(ex + 1.5f + look, -6f, 5.5f, fill)
                fill.color = Color.WHITE
                c.drawCircle(ex + 3.5f + look, -8.5f, 2f, fill)
            }
        }
        line.color = Color.parseColor("#7A1C19"); line.strokeWidth = 3f
        path.reset()
        when (mood) {
            Mood.SAD -> { path.moveTo(-7f, 14f); path.quadTo(0f, 7f, 7f, 14f); c.drawPath(path, line)
                fill.color = Color.parseColor("#7FD3F2"); c.drawCircle(-17f, 3f + (t * 20f) % 8f, 2.5f, fill) }
            Mood.GLAD -> { path.moveTo(-9f, 7f); path.quadTo(0f, 22f, 9f, 7f); path.close()
                fill.color = Color.parseColor("#B8433A"); c.drawPath(path, fill)
                fill.color = Color.parseColor("#FF8C8C"); c.drawCircle(0f, 13f, 3.2f, fill) }
            else -> { path.moveTo(-8f, 8f); path.quadTo(0f, 17f, 8f, 8f); c.drawPath(path, line) }
        }
    }
}

/** The cloud of ink the octopus hides in, with a question mark. It breathes, and shakes when the octopus is not there. */
class InkPainter(typeface: Typeface) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 36f; this.typeface = typeface }
    private var shakeAt = -10f
    fun shake() { shakeAt = seconds() }

    fun draw(c: Canvas, x: Float, y: Float, size: Float) {
        val t = seconds()
        val s = size / 100f * (1f + 0.05f * sin(t * 3.4f))
        val shake = (t - shakeAt).let { if (it in 0f..0.45f) sin(it * 60f) * 9f * (1f - it / 0.45f) else 0f }
        c.save(); c.translate(x + shake * s, y); c.scale(s, s)
        fill.color = Color.parseColor("#3A2D5C")
        BLOBS.forEach { (bx, by, r) -> c.drawCircle(bx, by, r, fill) }
        fill.color = Color.parseColor("#5B4B88")
        c.drawCircle(-15f, -14f, 6f, fill); c.drawCircle(19f, 7f, 7f, fill); c.drawCircle(-23f, 12f, 5f, fill)
        fill.color = Color.argb(150, 58, 45, 92)                  // drops of ink drifting up
        for (k in 0..2) { val p = (t * 0.6f + k / 3f) % 1f; c.drawCircle(-18f + k * 18f, -30f - p * 30f, 5f * (1f - p), fill) }
        c.drawText("?", 0f, 14f, text)
        c.restore()
    }

    private companion object {
        val BLOBS = listOf(Triple(0f, 2f, 27f), Triple(-21f, 9f, 17f), Triple(21f, 10f, 18f), Triple(-11f, -15f, 16f), Triple(14f, -13f, 15f))
    }
}

/** A five-pointed star of radius 1, to draw scaled. */
fun starPath(): Path = Path().apply {
    for (k in 0 until 10) {
        val r = if (k % 2 == 0) 1f else 0.45f
        val a = -PI / 2 + k * PI / 5
        val x = (cos(a) * r).toFloat(); val y = (sin(a) * r).toFloat()
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** A vertical gradient from top to bottom, for backgrounds. */
fun vertical(top: Float, bottom: Float, vararg colours: Int): LinearGradient =
    LinearGradient(0f, top, 0f, bottom, colours, null, Shader.TileMode.CLAMP)
