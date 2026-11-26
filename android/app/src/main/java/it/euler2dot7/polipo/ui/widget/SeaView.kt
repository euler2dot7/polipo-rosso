// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import it.euler2dot7.polipo.ui.Palette
import it.euler2dot7.polipo.ui.paint.starPath
import it.euler2dot7.polipo.ui.paint.vertical
import it.euler2dot7.polipo.ui.seconds
import kotlin.math.sin
import kotlin.random.Random

/**
 * The sea behind every screen: light from above, bubbles, fish, a jellyfish, seaweed and coral, the sand with a
 * starfish and a crab walking. Drawn, not painted from pictures, so the app stays small.
 */
class SeaView(context: Context) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val rect = RectF()
    private val star = starPath()
    private val random = Random(7)
    private val bubbles = List(18) { floatArrayOf(random.nextFloat(), 6f + random.nextFloat() * 18f, 9f + random.nextFloat() * 12f, random.nextFloat()) }
    private val grains = List(70) { floatArrayOf(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    private var water: android.graphics.Shader? = null

    init { setWillNotDraw(false); isFocusable = false; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        water = vertical(0f, h.toFloat(), Palette.SEA_TOP, Palette.SEA_MID, Palette.SEA_LOW, Palette.SEA_DEEP)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val t = seconds()
        val u = h / 100f                                            // a unit: a hundredth of the height
        fill.shader = water; c.drawRect(0f, 0f, w, h, fill); fill.shader = null

        // light from above
        fill.color = Color.argb(46, 255, 255, 255)
        for (k in 0..4) {
            val x = w * (0.08f + k * 0.22f) + sin(t * 0.4f + k) * w * 0.02f
            path.reset(); path.moveTo(x, 0f); path.lineTo(x + w * 0.07f, 0f); path.lineTo(x - w * 0.06f, h * 0.75f); path.lineTo(x - w * 0.16f, h * 0.75f); path.close()
            c.drawPath(path, fill)
        }
        jellyfish(c, w * 0.83f + sin(t * 0.3f) * w * 0.03f, h * (0.26f + 0.04f * sin(t * 0.8f)), u * 7f, t)
        fish(c, ((t * 0.032f) % 1.3f - 0.15f) * w, h * 0.22f, u * 5f, Color.parseColor("#FFC145"), Color.parseColor("#FF9F1C"), false, t)
        fish(c, (1.15f - (t * 0.024f + 0.5f) % 1.3f) * w, h * 0.6f, u * 4.2f, Color.parseColor("#A48BFF"), Color.parseColor("#7A5CFF"), true, t)
        fish(c, ((t * 0.045f + 0.3f) % 1.3f - 0.15f) * w, h * 0.44f, u * 3f, Color.parseColor("#7CE0B8"), Color.parseColor("#2FB98A"), false, t)

        // seaweed and coral at the sides
        weeds(c, w * 0.03f, h, u, t, 0f)
        weeds(c, w * 0.9f, h, u, t, 2f)
        coral(c, w * 0.16f, h * 0.93f, u * 1.1f, Color.parseColor("#FF7AA8"))
        coral(c, w * 0.8f, h * 0.94f, u * 0.9f, Color.parseColor("#FF9F6B"))

        // the sand
        fill.shader = vertical(h * 0.86f, h, Color.parseColor("#FFE9AE"), Color.parseColor("#F3CF87"))
        rect.set(-w * 0.15f, h * 0.88f, w * 1.15f, h * 1.25f); c.drawOval(rect, fill); fill.shader = null
        fill.color = Color.parseColor("#E5BF79")
        grains.forEach { (gx, gy, gr) -> c.drawCircle(gx * w, h * (0.92f + gy * 0.08f), 1.2f + gr * 2f, fill) }
        c.save(); c.translate(w * 0.7f, h * 0.955f); c.rotate(-14f); c.scale(u * 2.6f, u * 2.6f)
        fill.color = Color.parseColor("#FF8A5C"); c.drawPath(star, fill); c.restore()
        crab(c, w * (0.35f + 0.12f * sin(t * 0.35f)), h * 0.95f, u * 3f, t)

        // bubbles last, in front of everything
        bubbles.forEach { (bx, size, period, offset) ->
            val p = ((t / period) + offset) % 1f
            val x = bx * w + sin(p * 9f) * 14f
            val y = h * (1.05f - p * 1.15f)
            line.color = Color.argb(190, 255, 255, 255); line.strokeWidth = 2f
            c.drawCircle(x, y, size, line)
            fill.color = Color.argb(50, 255, 255, 255); c.drawCircle(x, y, size, fill)
            fill.color = Color.argb(210, 255, 255, 255); c.drawCircle(x - size * 0.35f, y - size * 0.35f, size * 0.22f, fill)
        }
        postInvalidateOnAnimation()
    }

    private fun weeds(c: Canvas, x: Float, h: Float, u: Float, t: Float, phase: Float) {
        line.strokeWidth = u * 1.6f
        val colours = intArrayOf(Color.parseColor("#3FB56C"), Color.parseColor("#2F9D5A"), Color.parseColor("#62CC84"))
        for (k in 0..2) {
            val bx = x + k * u * 3.5f
            val sway = sin(t * (0.9f + k * 0.2f) + phase + k) * u * 2.5f
            line.color = colours[k]
            path.reset(); path.moveTo(bx, h)
            path.cubicTo(bx - u * 3f, h - u * 12f, bx + u * 3f + sway, h - u * 22f, bx + sway * 1.6f, h - u * (28f + k * 4f))
            c.drawPath(path, line)
        }
    }

    private fun coral(c: Canvas, x: Float, y: Float, s: Float, colour: Int) {
        line.color = colour; line.strokeWidth = s * 2.4f
        val branches = arrayOf(floatArrayOf(0f, -10f, -4f, -14f), floatArrayOf(0f, -8f, 5f, -13f), floatArrayOf(-4f, -14f, -7f, -18f), floatArrayOf(5f, -13f, 6f, -18f))
        c.drawLine(x, y, x, y - s * 8f, line)
        branches.forEach { (x0, y0, x1, y1) -> c.drawLine(x + x0 * s, y + y0 * s, x + x1 * s, y + y1 * s, line) }
        fill.color = colour
        c.drawCircle(x - 7f * s, y - 18f * s, s * 1.6f, fill); c.drawCircle(x + 6f * s, y - 18f * s, s * 1.6f, fill)
    }

    private fun fish(c: Canvas, x: Float, y: Float, s: Float, body: Int, fin: Int, back: Boolean, t: Float) {
        c.save(); c.translate(x, y); if (back) c.scale(-1f, 1f)
        val wag = sin(t * 9f) * s * 0.25f
        fill.color = fin
        path.reset(); path.moveTo(-s * 0.9f, 0f); path.lineTo(-s * 1.7f, -s * 0.6f + wag); path.lineTo(-s * 1.7f, s * 0.6f + wag); path.close(); c.drawPath(path, fill)
        fill.color = body; rect.set(-s, -s * 0.6f, s, s * 0.6f); c.drawOval(rect, fill)
        line.color = Color.WHITE; line.strokeWidth = s * 0.14f
        c.drawLine(-s * 0.1f, -s * 0.5f, -s * 0.1f, s * 0.5f, line)
        fill.color = Color.WHITE; c.drawCircle(s * 0.55f, -s * 0.12f, s * 0.2f, fill)
        fill.color = Color.parseColor("#2B1A12"); c.drawCircle(s * 0.6f, -s * 0.12f, s * 0.11f, fill)
        c.restore()
    }

    private fun jellyfish(c: Canvas, x: Float, y: Float, s: Float, t: Float) {
        val squeeze = 1f + 0.08f * sin(t * 2.4f)
        line.color = Color.argb(150, 255, 160, 210); line.strokeWidth = s * 0.12f
        for (k in -2..2) {
            path.reset(); path.moveTo(x + k * s * 0.3f, y)
            path.quadTo(x + k * s * 0.3f + sin(t * 2f + k) * s * 0.3f, y + s * 0.8f, x + k * s * 0.35f, y + s * 1.5f)
            c.drawPath(path, line)
        }
        fill.color = Color.argb(200, 255, 170, 215)
        rect.set(x - s * squeeze, y - s * 0.9f / squeeze, x + s * squeeze, y + s * 0.4f); c.drawArc(rect, 180f, 180f, true, fill)
        fill.color = Color.argb(140, 255, 255, 255); c.drawCircle(x - s * 0.4f, y - s * 0.45f, s * 0.15f, fill)
        fill.color = Color.parseColor("#7A2B55"); c.drawCircle(x - s * 0.25f, y - s * 0.15f, s * 0.07f, fill); c.drawCircle(x + s * 0.25f, y - s * 0.15f, s * 0.07f, fill)
    }

    private fun crab(c: Canvas, x: Float, y: Float, s: Float, t: Float) {
        val step = sin(t * 8f) * s * 0.1f
        line.color = Color.parseColor("#D9483B"); line.strokeWidth = s * 0.14f
        for (k in -1..1 step 2) for (n in 0..2) c.drawLine(x + k * s * 0.5f, y, x + k * s * (0.9f + n * 0.15f), y + s * 0.4f + if (n % 2 == 0) step else -step, line)
        fill.color = Color.parseColor("#F06A55"); rect.set(x - s * 0.8f, y - s * 0.45f, x + s * 0.8f, y + s * 0.35f); c.drawOval(rect, fill)
        c.drawCircle(x - s * 1.05f, y - s * 0.55f, s * 0.28f, fill); c.drawCircle(x + s * 1.05f, y - s * 0.55f, s * 0.28f, fill)
        line.strokeWidth = s * 0.1f; c.drawLine(x - s * 0.25f, y - s * 0.4f, x - s * 0.3f, y - s * 0.75f, line); c.drawLine(x + s * 0.25f, y - s * 0.4f, x + s * 0.3f, y - s * 0.75f, line)
        fill.color = Color.WHITE; c.drawCircle(x - s * 0.3f, y - s * 0.8f, s * 0.14f, fill); c.drawCircle(x + s * 0.3f, y - s * 0.8f, s * 0.14f, fill)
        fill.color = Color.parseColor("#2B1A12"); c.drawCircle(x - s * 0.3f, y - s * 0.8f, s * 0.07f, fill); c.drawCircle(x + s * 0.3f, y - s * 0.8f, s * 0.07f, fill)
    }
}
