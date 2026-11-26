// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.ui.Fonts
import it.euler2dot7.polipo.ui.Palette
import it.euler2dot7.polipo.ui.dp
import it.euler2dot7.polipo.ui.paint.OctopusPainter
import it.euler2dot7.polipo.ui.paint.starPath
import it.euler2dot7.polipo.ui.seconds
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** The pictures a round button can carry. */
/** The four coloured keys of a TV remote. */
val KEY_RED = Color.parseColor("#E53935")
val KEY_GREEN = Color.parseColor("#43A047")
val KEY_YELLOW = Color.parseColor("#FDD835")
val KEY_BLUE = Color.parseColor("#1E88E5")

enum class Icon { UP, DOWN, SPEAKER, PLAY, STOP, HOME, OCTOPUS, REMOTE }

/**
 * A round button: a soap bubble, a yellow button or a white one, with a word or a picture.
 * It grows and gets a ring when the remote of a TV is on it, sinks when pressed, and can say right, wrong, or "here!".
 */
class BubbleButton(
    context: Context,
    private val style: Style,
    private val text: String? = null,
    private val icon: Icon? = null,
    /** A star with a number (the right answers a level asks for), read at every frame. */
    private val starCount: (() -> Int)? = null,
) : View(context) {
    enum class Style { BUBBLE, YELLOW, WHITE }

    var breathing = false
    /** The colour of the remote key that presses this button (a coloured ring and dot), or null. */
    var keyColour: Int? = null
        set(v) { field = v; invalidate() }
    /** Crossed out: the remote mode is off. */
    var crossed = false
        set(v) { field = v; invalidate() }
    private var mark: Boolean? = null
    private var markAt = -10f
    private var hinted = false
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.round(context); textAlign = Paint.Align.CENTER; color = Palette.INK }
    private val path = Path()
    private val octopus by lazy { OctopusPainter() }

    init {
        isFocusable = true; isClickable = true
        contentDescription = text ?: icon?.name?.lowercase()
        isSoundEffectsEnabled = false
    }

    fun mark(right: Boolean) { mark = right; markAt = seconds(); if (right) octopusMood(Mood.GLAD) }
    fun hint(on: Boolean) { hinted = on }
    private fun octopusMood(m: Mood) { if (icon == Icon.OCTOPUS) octopus.mood = m }

    override fun onDraw(c: Canvas) {
        val t = seconds()
        val r0 = min(width, height) / 2f * 0.76f                  // room for the focus ring and the bounce
        var r = r0
        if (breathing) r *= 1f + 0.04f * sin(t * 2.6f + id)
        if (isFocused && !isInTouchMode) r = r0 * 1.1f
        val cx = width / 2f
        var cy = height / 2f - r0 * 0.04f
        if (isPressed) cy += r0 * 0.06f
        if (mark == false) {                                        // wrong: a shake, then faded
            val p = t - markAt
            if (p < 0.45f) c.translate(sin(p * 50f) * r0 * 0.12f * (1f - p / 0.45f), 0f)
            alpha = 0.4f
        } else alpha = 1f
        if (mark == true) { val p = t - markAt; if (p < 0.5f) r *= 1f + 0.14f * sin(p / 0.5f * Math.PI).toFloat() }

        // shadow, then the body
        fill.shader = null; fill.color = Palette.SHADOW
        if (!isPressed) c.drawCircle(cx, cy + r0 * 0.1f, r, fill)
        when {
            mark == true || style == Style.YELLOW -> { fill.color = Palette.YELLOW; c.drawCircle(cx, cy, r, fill) }
            style == Style.WHITE -> { fill.color = Palette.CARD; c.drawCircle(cx, cy, r, fill) }
            else -> {
                fill.shader = RadialGradient(cx - r * 0.35f, cy - r * 0.4f, r * 1.4f,
                    intArrayOf(Color.WHITE, Color.parseColor("#E2F9FF"), Color.parseColor("#A5E6FB")), floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
                c.drawCircle(cx, cy, r, fill); fill.shader = null
                fill.color = Color.argb(220, 255, 255, 255); c.drawCircle(cx - r * 0.42f, cy - r * 0.42f, r * 0.13f, fill)
            }
        }
        line.color = Color.WHITE; line.strokeWidth = r0 * 0.07f; c.drawCircle(cx, cy, r, line)
        if (hinted || (isFocused && !isInTouchMode)) {
            val beat = if (hinted) 0.5f + 0.5f * sin(t * 7f) else 1f
            line.color = if (hinted) Palette.ORANGE else Color.parseColor("#1F7FB5")
            line.strokeWidth = r0 * (0.06f + 0.05f * beat); c.drawCircle(cx, cy, r + r0 * 0.14f, line)
        }
        keyColour?.let { k ->
            line.color = k; line.strokeWidth = r0 * 0.12f; c.drawCircle(cx, cy, r - r0 * 0.06f, line)
            fill.color = Color.WHITE; c.drawCircle(cx + r * 0.68f, cy - r * 0.68f, r * 0.26f, fill)
            fill.color = k; c.drawCircle(cx + r * 0.68f, cy - r * 0.68f, r * 0.2f, fill)
        }
        content(c, cx, cy, r)
        if (crossed) { line.color = Palette.RED; line.strokeWidth = r0 * 0.1f; line.strokeCap = Paint.Cap.ROUND; c.drawLine(cx - r * 0.55f, cy + r * 0.55f, cx + r * 0.55f, cy - r * 0.55f, line) }
        postInvalidateOnAnimation()
    }

    private val star by lazy { starPath() }

    private fun content(c: Canvas, cx: Float, cy: Float, r: Float) {
        starCount?.invoke()?.let { n ->
            fill.color = Color.parseColor("#FFB400")
            c.save(); c.translate(cx, cy + r * 0.02f); c.scale(r * 0.78f, r * 0.78f); c.drawPath(star, fill); c.restore()
            label.textSize = r * 0.62f
            c.drawText("$n", cx, cy + label.textSize * 0.42f, label)
            return
        }
        if (text != null) {
            label.textSize = r * if (text.length > 3) 0.5f else 0.62f
            c.drawText(text, cx, cy + label.textSize * 0.36f, label)
            return
        }
        fill.color = Palette.INK
        val s = r * 0.42f
        path.reset()
        when (icon) {
            Icon.UP, Icon.DOWN -> {
                c.save(); if (icon == Icon.DOWN) c.rotate(180f, cx, cy)
                path.moveTo(cx, cy - s); path.lineTo(cx + s, cy + s * 0.05f); path.lineTo(cx + s * 0.42f, cy + s * 0.05f)
                path.lineTo(cx + s * 0.42f, cy + s); path.lineTo(cx - s * 0.42f, cy + s); path.lineTo(cx - s * 0.42f, cy + s * 0.05f); path.lineTo(cx - s, cy + s * 0.05f); path.close()
                c.drawPath(path, fill); c.restore()
            }
            Icon.PLAY -> { path.moveTo(cx - s * 0.6f, cy - s); path.lineTo(cx + s, cy); path.lineTo(cx - s * 0.6f, cy + s); path.close(); c.drawPath(path, fill) }
            Icon.STOP -> c.drawRect(cx - s * 0.75f, cy - s * 0.75f, cx + s * 0.75f, cy + s * 0.75f, fill)
            Icon.SPEAKER -> {
                path.moveTo(cx - s, cy - s * 0.35f); path.lineTo(cx - s * 0.45f, cy - s * 0.35f); path.lineTo(cx + s * 0.15f, cy - s * 0.9f)
                path.lineTo(cx + s * 0.15f, cy + s * 0.9f); path.lineTo(cx - s * 0.45f, cy + s * 0.35f); path.lineTo(cx - s, cy + s * 0.35f); path.close(); c.drawPath(path, fill)
                line.color = Palette.INK; line.strokeWidth = s * 0.16f; line.strokeCap = Paint.Cap.ROUND
                val box = RectF(cx - s * 0.3f, cy - s * 0.6f, cx + s * 0.7f, cy + s * 0.6f); c.drawArc(box, -50f, 100f, false, line)
                box.set(cx - s * 0.5f, cy - s * 1f, cx + s * 1.1f, cy + s * 1f); c.drawArc(box, -50f, 100f, false, line)
            }
            Icon.HOME -> {
                path.moveTo(cx, cy - s); path.lineTo(cx + s, cy); path.lineTo(cx + s * 0.7f, cy); path.lineTo(cx + s * 0.7f, cy + s * 0.85f)
                path.lineTo(cx - s * 0.7f, cy + s * 0.85f); path.lineTo(cx - s * 0.7f, cy); path.lineTo(cx - s, cy); path.close()
                fill.color = Palette.RED; c.drawPath(path, fill)
                fill.color = Palette.CARD; c.drawRect(cx - s * 0.22f, cy + s * 0.3f, cx + s * 0.22f, cy + s * 0.85f, fill)
            }
            Icon.OCTOPUS -> octopus.draw(c, cx, cy - r * 0.05f, r * 1.45f)
            Icon.REMOTE -> {                                         // a small remote with its round pad and four coloured keys
                val box = RectF(cx - s * 0.5f, cy - s * 1.15f, cx + s * 0.5f, cy + s * 1.15f)
                c.drawRoundRect(box, s * 0.3f, s * 0.3f, fill)
                fill.color = Palette.CARD; c.drawCircle(cx, cy - s * 0.45f, s * 0.3f, fill)
                fill.color = Palette.INK; c.drawCircle(cx, cy - s * 0.45f, s * 0.12f, fill)
                intArrayOf(KEY_RED, KEY_GREEN, KEY_YELLOW, KEY_BLUE).forEachIndexed { k, col ->
                    fill.color = col; c.drawCircle(cx - s * 0.3f + k * s * 0.2f, cy + s * 0.35f, s * 0.08f, fill)
                }
                fill.color = Palette.INK
            }
            null -> {}
        }
    }
}

/** The speech bubble beside the ladder: a name, or "?". It pops when it changes. */
class SpeechBubbleView(context: Context) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.round(context); textAlign = Paint.Align.CENTER; color = Palette.INK }
    private val rect = RectF()
    private val path = Path()
    private var text: String? = null
    private var changedAt = -10f

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES }

    fun say(value: String?) {
        if (value != text) changedAt = seconds()
        text = value
        contentDescription = value
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val word = text ?: return
        val p = (seconds() - changedAt) / 0.3f
        val pop = if (p in 0f..1f) 1f + 0.12f * sin(p * Math.PI).toFloat() else 1f
        val h = height * 0.86f
        label.textSize = h * 0.72f
        val w = maxOf(label.measureText(word) + h * 0.7f, h * 1.6f)
        val cx = width / 2f; val cy = height / 2f
        c.save(); c.scale(pop, pop, cx, cy)
        fill.color = Palette.SHADOW; rect.set(cx - w / 2, cy - h / 2 + h * 0.08f, cx + w / 2, cy + h / 2 + h * 0.08f); c.drawRoundRect(rect, h / 2, h / 2, fill)
        fill.color = Palette.CARD; rect.offset(0f, -h * 0.08f); c.drawRoundRect(rect, h / 2, h / 2, fill)
        path.reset(); path.moveTo(cx - w / 2 + h * 0.1f, cy - h * 0.18f); path.lineTo(cx - w / 2 - h * 0.22f, cy); path.lineTo(cx - w / 2 + h * 0.1f, cy + h * 0.18f); path.close()
        c.drawPath(path, fill)
        c.drawText(word, cx, cy + label.textSize * 0.34f, label)
        c.restore()
        if (p < 1f) postInvalidateOnAnimation()
    }
}

/** The stars of the sitting, on a white strip; a new one pops. */
class StarsView(context: Context) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val star = starPath()
    private val rect = RectF()
    private var got = 0
    private var goal = 0
    private var newAt = -10f

    fun set(got: Int, goal: Int, fresh: Boolean) { this.got = got; this.goal = goal; if (fresh) newAt = seconds(); contentDescription = "$got / $goal"; invalidate() }

    override fun onDraw(c: Canvas) {
        if (goal == 0) return
        val h = height.toFloat()
        val r = minOf(h * 0.3f, (width - h * 0.5f) / goal / 2.5f)         // twelve stars must fit too
        val gap = r * 2.5f
        val w = goal * gap + h * 0.5f
        val x0 = width - w
        fill.color = Palette.SHADOW; rect.set(x0, h * 0.12f, width.toFloat(), h); c.drawRoundRect(rect, h / 2, h / 2, fill)
        fill.color = Color.argb(235, 255, 255, 255); rect.offset(0f, -h * 0.08f); c.drawRoundRect(rect, h / 2, h / 2, fill)
        for (k in 0 until goal) {
            val p = (seconds() - newAt) / 0.6f
            val pop = if (k == got - 1 && p in 0f..1f) 1f + 0.8f * sin(p * Math.PI).toFloat() else 1f
            fill.color = if (k < got) Color.parseColor("#FFB400") else Color.parseColor("#D9D2C4")
            c.save(); c.translate(x0 + h * 0.25f + gap * (k + 0.5f), h * 0.52f); c.scale(r * pop, r * pop); c.drawPath(star, fill); c.restore()
        }
        if ((seconds() - newAt) < 0.6f) postInvalidateOnAnimation()
    }
}

/** Confetti and notes falling over the screen. It never takes a touch. */
class ConfettiView(context: Context) : View(context) {
    private class Bit(val x: Float, val delay: Float, val time: Float, val colour: Int, val size: Float, val kind: Int, val spin: Float)
    private val bits = mutableListOf<Pair<Float, Bit>>()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val note = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val random = Random.Default
    private val colours = intArrayOf(Palette.YELLOW, Palette.PINK, Palette.BLUE, Color.WHITE, Palette.RED)

    init { isFocusable = false; isClickable = false; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    fun burst(count: Int) {
        val now = seconds()
        repeat(count) {
            bits += now to Bit(random.nextFloat(), random.nextFloat() * 0.4f, 1.4f + random.nextFloat() * 1.3f,
                colours[it % colours.size], context.dp(10f) + random.nextFloat() * context.dp(12f), it % 4, random.nextFloat() * 700f)
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val now = seconds()
        bits.removeAll { (born, b) -> now - born > b.delay + b.time }
        bits.forEach { (born, b) ->
            val p = ((now - born - b.delay) / b.time).coerceIn(0f, 1f)
            if (now - born < b.delay) return@forEach
            val x = b.x * width; val y = -b.size + p * (height * 1.1f)
            c.save(); c.rotate(p * b.spin, x, y)
            fill.color = b.colour
            when (b.kind) {
                0 -> { note.color = if (b.colour == Color.WHITE) Palette.INK else b.colour; note.textSize = b.size * 2.2f; c.drawText("♪", x, y, note) }
                1 -> c.drawCircle(x, y, b.size / 2, fill)
                else -> c.drawRect(x - b.size / 2, y - b.size / 2, x + b.size / 2, y + b.size / 2, fill)
            }
            c.restore()
        }
        if (bits.isNotEmpty()) postInvalidateOnAnimation()
    }
}

/** Notes dancing while the piano plays. */
class MusicNotesView(context: Context) : View(context) {
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Fonts.round(context) }
    override fun onDraw(c: Canvas) {
        val t = seconds()
        label.textSize = height * 0.7f
        listOf("♪", "♫", "♪").forEachIndexed { k, n ->
            label.color = if (k == 1) Palette.YELLOW else Color.WHITE
            val x = width * (0.25f + k * 0.25f); val y = height * 0.75f - sin(t * 5.3f + k * 2f) * height * 0.12f
            label.setShadowLayer(0f, 0f, height * 0.04f, Color.parseColor("#1F7FB5"))
            c.drawText(n, x, y, label)
        }
        postInvalidateOnAnimation()
    }
}

/** The octopus alone, big and floating: the hero of the first screen. */
class OctopusView(context: Context) : View(context) {
    private val octopus = OctopusPainter()
    var mood: Mood
        get() = octopus.mood
        set(v) { octopus.mood = v }
    init { contentDescription = "Polipo"; isClickable = true; isSoundEffectsEnabled = false; setOnClickListener { mood = Mood.GLAD } }
    override fun onDraw(c: Canvas) {
        val s = min(width / 1.4f, height / 1.25f)                 // the arms reach out of the unit box
        octopus.draw(c, width / 2f, height * 0.42f + sin(seconds() * 1.8f) * height * 0.04f, s)
        postInvalidateOnAnimation()
    }
}

/** A shell with the number of a level: yellow for where the path has got, rosy for the levels walked. */
class ShellView(context: Context, private val number: Int) : View(context) {
    var state = State.TODO
        set(v) { field = v; invalidate() }
    enum class State { TODO, DONE, HERE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.round(context); textAlign = Paint.Align.CENTER; color = Palette.INK }
    private val shell = Path().apply {
        moveTo(30f, 53f); lineTo(22f, 51f); cubicTo(4f, 45f, -1f, 23f, 11f, 10f); cubicTo(21f, -1f, 39f, -1f, 49f, 10f)
        cubicTo(61f, 23f, 56f, 45f, 38f, 51f); close()
    }
    private val ribs = Path().apply { for (x in floatArrayOf(13f, 24f, 36f, 47f)) { moveTo(30f, 49f); lineTo(x, if (x == 13f || x == 47f) 17f else 8f) } }

    init { isFocusable = true; isClickable = true; contentDescription = "Livello $number" }

    override fun onDraw(c: Canvas) {
        val focused = isFocused && !isInTouchMode
        val grow = when { state == State.HERE -> 1.15f; focused -> 1.12f; else -> 1f } * (if (isPressed) 0.94f else 1f)
        val s = min(width / 60f, height / 56f) * 0.85f * grow
        c.save(); c.translate(width / 2f - 30f * s, height / 2f - 28f * s); c.scale(s, s)
        fill.color = Palette.SHADOW; c.save(); c.translate(0f, 4f); c.drawPath(shell, fill); c.restore()
        fill.color = when (state) { State.HERE -> Palette.YELLOW; State.DONE -> Color.parseColor("#FFC3AD"); State.TODO -> Color.parseColor("#FFF3EA") }
        c.drawPath(shell, fill)
        line.color = if (state == State.HERE) Color.parseColor("#FF8A00") else Color.parseColor("#E7A892")
        line.strokeWidth = if (state == State.HERE) 4f else 2.5f; c.drawPath(shell, line)
        line.strokeWidth = 2f; line.alpha = 170; c.drawPath(ribs, line); line.alpha = 255
        if (focused) { line.color = Color.parseColor("#1F7FB5"); line.strokeWidth = 4f; c.drawCircle(30f, 28f, 34f, line) }
        label.textSize = 24f; c.drawText("$number", 30f, 36f, label)
        c.restore()
    }
}
