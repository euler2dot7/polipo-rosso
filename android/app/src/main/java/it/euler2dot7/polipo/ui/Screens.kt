// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import it.euler2dot7.polipo.container
import it.euler2dot7.polipo.domain.game.Choices
import it.euler2dot7.polipo.domain.game.Mood
import it.euler2dot7.polipo.domain.game.Path
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.presentation.GamePresenter
import it.euler2dot7.polipo.presentation.GameView
import it.euler2dot7.polipo.presentation.RemoteKey
import it.euler2dot7.polipo.presentation.RemotePad
import it.euler2dot7.polipo.presentation.SongPresenter
import it.euler2dot7.polipo.presentation.SongView
import it.euler2dot7.polipo.ui.widget.BubbleButton
import it.euler2dot7.polipo.ui.widget.ConfettiView
import it.euler2dot7.polipo.ui.widget.Icon
import it.euler2dot7.polipo.ui.widget.KEY_BLUE
import it.euler2dot7.polipo.ui.widget.KEY_GREEN
import it.euler2dot7.polipo.ui.widget.KEY_RED
import it.euler2dot7.polipo.ui.widget.KEY_YELLOW
import it.euler2dot7.polipo.ui.widget.LadderView
import it.euler2dot7.polipo.ui.widget.MusicNotesView
import it.euler2dot7.polipo.ui.widget.OctopusView
import it.euler2dot7.polipo.ui.widget.SeaView
import it.euler2dot7.polipo.ui.widget.ShellView
import it.euler2dot7.polipo.ui.widget.SpeechBubbleView
import it.euler2dot7.polipo.ui.widget.StarsView

// ---------------------------------------------------------------- small helpers for layouts built in code

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

private fun Context.column(gravity: Int = Gravity.CENTER) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; this.gravity = gravity }
private fun Context.row(gravity: Int = Gravity.CENTER) = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; this.gravity = gravity }
private fun LinearLayout.add(v: View, w: Int, h: Int, weight: Float = 0f, margin: Int = 0): View {
    addView(v, LinearLayout.LayoutParams(w, h, weight).apply { setMargins(margin, margin, margin, margin) }); return v
}

/**
 * How much smaller than on a tablet: 1 on tablets and TVs (which have sizes of their own), down to about 0.6 on a phone
 * on its side, so that the same screens fit a short height.
 */
val Context.fit: Float get() = if (isTv) 1f else (resources.configuration.screenHeightDp / 660f).coerceIn(0.55f, 1f)
fun Context.u(v: Int): Int = dp((v * fit).toInt())
fun Context.u(v: Float): Float = dp(v * fit)

/** A TV has no touch screen: the layouts keep a margin for overscan, and the remote needs a first focus. */
val Context.isTv: Boolean get() = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) || !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)

/** A word on a pill, for the grown-ups' choices (scale, speed). Selected is dark; the remote's focus is an orange ring. */
fun Context.chip(text: String, onClick: () -> Unit) = TextView(this).apply {
    this.text = text
    typeface = Fonts.round(context)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * fit)
    setPadding(u(18), u(6), u(18), u(6))
    gravity = Gravity.CENTER
    isFocusable = true; isClickable = true
    fun pill(colour: Int, ring: Int = Color.TRANSPARENT) = GradientDrawable().apply { cornerRadius = u(40f); setColor(colour); setStroke(u(4), ring) }
    background = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused, android.R.attr.state_selected), pill(Palette.INK, Palette.ORANGE))
        addState(intArrayOf(android.R.attr.state_focused), pill(Palette.CREAM, Palette.ORANGE))
        addState(intArrayOf(android.R.attr.state_selected), pill(Palette.INK))
        addState(intArrayOf(), pill(Palette.CREAM))
    }
    setTextColor(android.content.res.ColorStateList(arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf()), intArrayOf(Color.WHITE, Palette.INK)))
    setOnClickListener { onClick() }
}

/** The keys of a TV remote (Xiaomi and the like) the game listens to; null for the others. */
fun remoteKey(code: Int): RemoteKey? = when (code) {
    KeyEvent.KEYCODE_DPAD_UP -> RemoteKey.UP
    KeyEvent.KEYCODE_DPAD_DOWN -> RemoteKey.DOWN
    KeyEvent.KEYCODE_DPAD_LEFT -> RemoteKey.LEFT
    KeyEvent.KEYCODE_DPAD_RIGHT -> RemoteKey.RIGHT
    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> RemoteKey.OK
    KeyEvent.KEYCODE_PROG_RED -> RemoteKey.RED
    KeyEvent.KEYCODE_PROG_GREEN -> RemoteKey.GREEN
    KeyEvent.KEYCODE_PROG_YELLOW -> RemoteKey.YELLOW
    KeyEvent.KEYCODE_PROG_BLUE -> RemoteKey.BLUE
    KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP -> RemoteKey.CH_UP
    KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> RemoteKey.CH_DOWN
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_INFO -> RemoteKey.REPLAY
    else -> null
}

private fun Context.title(text: String, sp: Float) = TextView(this).apply {
    this.text = text
    typeface = Fonts.round(context)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * fit)
    setTextColor(Color.WHITE)
    setShadowLayer(u(6f), 0f, u(3f), Color.parseColor("#1F7FB5"))
    gravity = Gravity.CENTER
}

/** Every screen: the sea, the content with a margin (more on a TV), and confetti on top. */
abstract class SeaActivity : Activity() {
    protected lateinit var confetti: ConfettiView

    protected fun setSea(content: View) {
        val root = FrameLayout(this)
        root.addView(SeaView(this), FrameLayout.LayoutParams(MATCH, MATCH))
        val margin = if (isTv) u(40) else u(14)
        root.addView(content, FrameLayout.LayoutParams(MATCH, MATCH).apply { setMargins(margin, u(if (isTv) 24 else 10), margin, u(if (isTv) 24 else 10)) })
        // the sea goes under a phone's camera hole; the buttons stay clear of it
        if (android.os.Build.VERSION.SDK_INT >= 28) root.setOnApplyWindowInsetsListener { _, insets ->
            val cut = insets.displayCutout
            (content.layoutParams as FrameLayout.LayoutParams).setMargins(margin + (cut?.safeInsetLeft ?: 0), u(if (isTv) 24 else 10) + (cut?.safeInsetTop ?: 0),
                margin + (cut?.safeInsetRight ?: 0), u(if (isTv) 24 else 10) + (cut?.safeInsetBottom ?: 0))
            content.requestLayout()
            insets
        }
        confetti = ConfettiView(this)
        root.addView(confetti, FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(root)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) immersive() }
}

// ---------------------------------------------------------------- the first screen

class HomeActivity : SeaActivity() {
    private val shells = mutableListOf<ShellView>()
    private lateinit var scaleChips: List<TextView>
    private lateinit var play: BubbleButton
    private lateinit var answers: BubbleButton
    private lateinit var remote: BubbleButton

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val store = container.store
        val left = column().apply { add(OctopusView(context), MATCH, 0, 1f) }
        val right = column().apply {
            add(title("Livelli", 22f), WRAP, WRAP)
            val strip = row()
            Path.LEVELS.indices.forEach { k ->
                val shell = ShellView(context, k + 1)
                shell.setOnClickListener { store.level = k; refresh(); play.requestFocus() }
                shells += shell
                strip.add(shell, u(if (isTv) 60 else 66), u(if (isTv) 60 else 66), margin = u(2))
            }
            add(strip, WRAP, WRAP)
            play = BubbleButton(context, BubbleButton.Style.YELLOW, icon = Icon.PLAY).apply {
                breathing = true
                contentDescription = "Gioca"
                setOnClickListener { startActivity(Intent(context, GameActivity::class.java)) }
            }
            add(play, u(if (isTv) 140 else 180), u(if (isTv) 140 else 180), margin = u(if (isTv) 2 else 8))
            add(title("La scala", 20f), WRAP, WRAP)
            val scales = row()
            scaleChips = Scale.entries.map { s -> chip(s.label) { store.scale = s; container.audio.play(listOf(s.tonicMidi)); refresh() } }
            scaleChips.forEach { scales.add(it, WRAP, WRAP, margin = u(6)) }
            add(scales, WRAP, WRAP)
            add(chip("🎵  La canzone") { startActivity(Intent(context, SongActivity::class.java)) }, WRAP, WRAP, margin = u(8))
        }
        answers = BubbleButton(this, BubbleButton.Style.WHITE, starCount = { container.store.answers }).apply {
            setOnClickListener { container.store.answers = if (container.store.answers == 2) 4 else 2; refresh() }
        }
        remote = BubbleButton(this, BubbleButton.Style.WHITE, icon = Icon.REMOTE).apply {
            setOnClickListener {
                container.store.simpleRemote = !container.store.simpleRemote; refresh()
                android.widget.Toast.makeText(context, if (container.store.simpleRemote) "Telecomando facile: sì" else "Telecomando facile: no", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        val content = column().apply {
            add(row(Gravity.CENTER_VERTICAL).apply {
                // the remote button only where there is a remote; a phone or a tablet keeps the room empty
                if (isTv) add(remote, u(84), u(84)) else add(View(context), u(84), 1)
                add(title("Il polipo rosso", if (isTv) 38f else 48f), 0, WRAP, 1f)
                add(answers, u(84), u(84))
            }, MATCH, WRAP)
            add(row().apply { add(left, 0, MATCH, 1f); add(right, 0, MATCH, 1f) }, MATCH, 0, 1f)
        }
        setSea(content)
        container.audio                                           // the piano starts loading now
    }

    override fun onResume() {
        super.onResume()
        refresh()
        play.requestFocus()
    }

    /** Numbers 1 to 7 choose the level, red and green the scale (Do, Re): no need to walk with the arrows. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val level = code - KeyEvent.KEYCODE_1
        val scale = when (code) { KeyEvent.KEYCODE_PROG_RED -> Scale.DO; KeyEvent.KEYCODE_PROG_GREEN -> Scale.RE; else -> null }
        if (level !in Path.LEVELS.indices && scale == null) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (scale != null) { container.store.scale = scale; container.audio.play(listOf(scale.tonicMidi)) } else container.store.level = level
            refresh(); play.requestFocus()
        }
        return true
    }

    private var lastBack = 0L

    /**
     * The Back key of a remote is easy for a child to hit by accident: on a TV the first press only says so,
     * and a second one soon after leaves the app (as in the other apps of the course).
     */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!isTv) { @Suppress("DEPRECATION") super.onBackPressed(); return }
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastBack < EXIT_WINDOW_MS) { finish(); return }
        lastBack = now
        android.widget.Toast.makeText(this, "Premi ancora Indietro per uscire", android.widget.Toast.LENGTH_SHORT).show()
    }

    private companion object { const val EXIT_WINDOW_MS = 2500L }

    private fun refresh() {
        val store = container.store
        shells.forEachIndexed { k, s -> s.state = when { k == store.level -> ShellView.State.HERE; k < store.level -> ShellView.State.DONE; else -> ShellView.State.TODO } }
        scaleChips.forEachIndexed { k, c -> c.isSelected = Scale.entries[k] == store.scale }
        remote.crossed = !store.simpleRemote
        remote.keyColour = if (store.simpleRemote) KEY_GREEN else null
        remote.contentDescription = if (store.simpleRemote) "Telecomando facile: sì" else "Telecomando facile: no"
        answers.contentDescription = "${store.answers} risposte per livello"
        answers.invalidate()
    }
}

// ---------------------------------------------------------------- the game

class GameActivity : SeaActivity(), GameView {
    private lateinit var presenter: GamePresenter
    private lateinit var ladder: LadderView
    private lateinit var bubble: SpeechBubbleView
    private lateinit var choices: LinearLayout
    private lateinit var music: MusicNotesView
    private lateinit var again: BubbleButton
    private lateinit var starsView: StarsView
    private var buttons = listOf<BubbleButton>()
    private lateinit var pad: RemotePad
    private val eaten = mutableSetOf<Int>()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        ladder = LadderView(this)
        bubble = SpeechBubbleView(this)
        choices = row()
        music = MusicNotesView(this).apply { visibility = View.GONE }
        starsView = StarsView(this)
        again = BubbleButton(this, BubbleButton.Style.WHITE, icon = Icon.SPEAKER).apply { contentDescription = "Ancora"; setOnClickListener { presenter.onRepeat() } }
        val home = BubbleButton(this, BubbleButton.Style.WHITE, icon = Icon.HOME).apply { contentDescription = "Casa"; setOnClickListener { goHome() } }

        val top = row(Gravity.CENTER_VERTICAL).apply {
            add(home, u(64), u(64))
            add(View(context), 0, 1, 1f)
            add(starsView, u(420), u(52))
        }
        val panel = column().apply {
            add(bubble, MATCH, u(130), margin = u(6))
            add(choices, WRAP, u(150))
            add(music, MATCH, u(150))
            add(again, u(76), u(76), margin = u(8))
        }
        val stage = row().apply {
            add(ladder, WRAP, MATCH)
            add(panel, 0, MATCH, 1f)
        }
        setSea(column().apply {
            add(top, MATCH, WRAP)
            add(stage, MATCH, 0, 1f)
        })
        ladder.onRung = { presenter.onRung(it) }
        presenter = container.gamePresenter(this)
        pad = RemotePad(presenter) { ladder.focusOn(it) }.apply { simple = container.store.simpleRemote }
        if (isTv || pad.simple) again.keyColour = KEY_BLUE
        presenter.start()
        ladder.requestFocus()
    }

    override fun onStop() {
        super.onStop()
        presenter.stop()
        finish()                                                  // a game is short: away from it, it ends
    }

    // ------------------------------------------------------------ GameView
    override fun moveOctopus(rung: Int) { ladder.moveOctopus(rung); if (::pad.isInitialized) pad.follow(rung) else ladder.focusOn(rung) }
    override fun setInked(on: Boolean) = ladder.setInked(on)
    override fun inkShake() = ladder.inkShake()
    override fun mood(mood: Mood) = ladder.mood(mood)
    override fun light(rung: Int) = ladder.light(rung)
    override fun flash(rung: Int, right: Boolean) = ladder.flash(rung, right)
    override fun hint(rung: Int) = ladder.hint(rung)
    override fun bubble(text: String?) = bubble.say(text)
    override fun stars(got: Int, goal: Int, fresh: Boolean) = starsView.set(got, goal, fresh)
    override fun confetti(count: Int) = confetti.burst(count)
    override fun goHome() = finish()

    override fun showMusic(on: Boolean) {
        music.visibility = if (on) View.VISIBLE else View.GONE
        choices.visibility = if (on) View.GONE else View.VISIBLE
        again.visibility = if (on) View.INVISIBLE else View.VISIBLE
        if (on) bubble.say(null)
    }

    override fun showChoices(choices: Choices) {
        this.choices.removeAllViews()
        val size = u(if (isTv) 128 else 140)
        buttons = when (choices) {
            Choices.None -> emptyList()
            Choices.UpDown -> listOf(
                BubbleButton(this, BubbleButton.Style.YELLOW, icon = Icon.UP).apply { contentDescription = "Su"; setOnClickListener { presenter.onUpDown(true) } },
                BubbleButton(this, BubbleButton.Style.WHITE, icon = Icon.DOWN).apply { contentDescription = "Giù"; setOnClickListener { presenter.onUpDown(false) } })
            Choices.Confirm -> listOf(BubbleButton(this, BubbleButton.Style.WHITE, icon = Icon.OCTOPUS).apply { contentDescription = "È qui"; setOnClickListener { presenter.onConfirm() } })
            is Choices.Names -> choices.names.mapIndexed { k, n ->
                BubbleButton(this, BubbleButton.Style.BUBBLE, text = n.label).apply { breathing = true; id = k + 1; setOnClickListener { presenter.onName(k) } }
            }
        }
        buttons.forEach { this.choices.add(it, size, size, margin = u(8)) }
        pad.choices = choices
        if (choices is Choices.Names && (isTv || pad.simple)) buttons.forEachIndexed { k, b -> b.keyColour = listOf(KEY_RED, KEY_GREEN, KEY_YELLOW)[k] }
        if (pad.simple) {
            // one key, one answer: the focus stays on the ladder, its ring only when the answer is there
            buttons.forEach { it.isFocusable = false }
            ladder.showRing = choices is Choices.None || choices is Choices.Confirm
            ladder.requestFocus()
            return
        }
        // on a TV the remote goes where the answer is given: the choices, or the ladder
        if (buttons.isNotEmpty() && choices !is Choices.Confirm) buttons[0].requestFocus() else ladder.requestFocus()
    }

    override fun markChoice(index: Int, right: Boolean) { buttons.getOrNull(index)?.mark(right) }
    override fun hintChoice(index: Int) { buttons.getOrNull(index)?.hint(true) }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // the remote: coloured keys, CH and replay always; in the simple mode the arrows and OK too (see RemotePad)
        val digit = event.keyCode - KeyEvent.KEYCODE_1
        if (digit in 0..7) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) pad.number(digit)
            return true
        }
        val key = remoteKey(event.keyCode) ?: return super.dispatchKeyEvent(event)
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount > 0) return event.keyCode in eaten || super.dispatchKeyEvent(event)
                if (pad.press(key)) { eaten += event.keyCode; return true }
            }
            KeyEvent.ACTION_UP -> if (eaten.remove(event.keyCode)) return true
        }
        return super.dispatchKeyEvent(event)
    }
}

// ---------------------------------------------------------------- the song

class SongActivity : SeaActivity(), SongView {
    private lateinit var presenter: SongPresenter
    private lateinit var ladder: LadderView
    private lateinit var bubble: SpeechBubbleView
    private lateinit var partLabel: TextView
    private lateinit var playButton: FrameLayout
    private lateinit var routeChips: List<TextView>
    private lateinit var speedChips: List<TextView>

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        ladder = LadderView(this)
        bubble = SpeechBubbleView(this)
        partLabel = title("", 26f)
        playButton = FrameLayout(this)
        presenter = container.songPresenter(this)
        val home = BubbleButton(this, BubbleButton.Style.WHITE, icon = Icon.HOME).apply { contentDescription = "Casa"; setOnClickListener { finish() } }
        routeChips = SongPresenter.Route.entries.map { r -> chip(r.label) { presenter.stop(); presenter.route = r; refresh() } }
        speedChips = SongPresenter.Speed.entries.map { s -> chip(s.label) { presenter.stop(); presenter.speed = s; refresh() } }
        val panel = column().apply {
            add(partLabel, MATCH, WRAP)
            add(bubble, MATCH, u(130), margin = u(6))
            add(playButton, u(170), u(170), margin = u(8))
            add(row().apply { routeChips.forEach { add(it, WRAP, WRAP, margin = u(5)) } }, WRAP, WRAP)
            add(row().apply { speedChips.forEach { add(it, WRAP, WRAP, margin = u(5)) } }, WRAP, WRAP)
        }
        setSea(column().apply {
            add(row(Gravity.CENTER_VERTICAL).apply { add(home, u(64), u(64)); add(title("Polipo rosso", 34f), 0, WRAP, 1f); add(View(context), u(64), 1) }, MATCH, WRAP)
            add(row().apply { add(ladder, WRAP, MATCH); add(panel, 0, MATCH, 1f) }, MATCH, 0, 1f)
        })
        ladder.onRung = { presenter.onRung(it) }
        refresh()
        playing(false)
    }

    private fun refresh() {
        routeChips.forEachIndexed { k, c -> c.isSelected = SongPresenter.Route.entries[k] == presenter.route }
        speedChips.forEachIndexed { k, c -> c.isSelected = SongPresenter.Speed.entries[k] == presenter.speed }
    }

    override fun onStop() { super.onStop(); presenter.stop() }

    override fun playing(on: Boolean) {
        playButton.removeAllViews()
        val b = BubbleButton(this, BubbleButton.Style.YELLOW, icon = if (on) Icon.STOP else Icon.PLAY).apply {
            breathing = !on; contentDescription = if (on) "Ferma" else "Suona"; setOnClickListener { presenter.toggle() }
        }
        playButton.addView(b, FrameLayout.LayoutParams(MATCH, MATCH))
        b.requestFocus()
    }

    override fun part(label: String) { partLabel.text = label }
    override fun moveOctopus(rung: Int) = ladder.moveOctopus(rung)
    override fun setInked(on: Boolean) = ladder.setInked(on)
    override fun inkShake() = ladder.inkShake()
    override fun mood(mood: Mood) = ladder.mood(mood)
    override fun light(rung: Int) = ladder.light(rung)
    override fun flash(rung: Int, right: Boolean) = ladder.flash(rung, right)
    override fun hint(rung: Int) = ladder.hint(rung)
    override fun bubble(text: String?) = bubble.say(text)
}
