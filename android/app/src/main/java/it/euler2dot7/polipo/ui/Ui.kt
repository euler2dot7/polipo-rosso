// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

/** The colours of the game: the three of the degrees, the sea and the red of the octopus. */
object Palette {
    val YELLOW = Color.parseColor("#FFD93D")
    val YELLOW_DARK = Color.parseColor("#D9A900")
    val PINK = Color.parseColor("#FF8CC6")
    val BLUE = Color.parseColor("#4DA3FF")
    val INK = Color.parseColor("#4A2C12")
    val CARD = Color.parseColor("#FFFDF7")
    val CREAM = Color.parseColor("#F3E7D0")
    val ORANGE = Color.parseColor("#FF6A00")
    val RED = Color.parseColor("#F2554F")
    val RED_DARK = Color.parseColor("#C7332F")
    val SEA_TOP = Color.parseColor("#C9F3FF")
    val SEA_MID = Color.parseColor("#7FD3F2")
    val SEA_LOW = Color.parseColor("#3FA6DC")
    val SEA_DEEP = Color.parseColor("#2A86C4")
    val SHADOW = Color.argb(60, 20, 80, 120)
}

/** Seconds since boot, the clock of every animation. */
fun seconds(): Float = SystemClock.uptimeMillis() / 1000f

fun Context.dp(v: Float): Float = v * resources.displayMetrics.density
fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + .5f).toInt()

object Fonts {
    private var baloo: Typeface? = null
    /** Baloo 2 (SIL OFL), the round font of the web version, in its heaviest weight. */
    fun round(context: Context): Typeface = baloo ?: run {
        val base = runCatching { Typeface.createFromAsset(context.assets, "Baloo2.ttf") }.getOrDefault(Typeface.DEFAULT_BOLD)
        val heavy = if (Build.VERSION.SDK_INT >= 28) Typeface.create(base, 800, false) else Typeface.create(base, Typeface.BOLD)
        heavy.also { baloo = it }
    }
    val serif: Typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
}

/** The whole screen for the game: no bars (tablets) and no overscan surprises (TVs get a margin in the layouts). */
@Suppress("DEPRECATION")
fun Activity.immersive() {
    if (Build.VERSION.SDK_INT >= 30) {
        window.insetsController?.let {
            it.hide(WindowInsets.Type.systemBars())
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    } else {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
    }
}

/** A short burst, 0 → 1 → 0, over `ms` from `start` (seconds); 0 outside it. */
fun pulse(start: Float, ms: Float): Float {
    val p = (seconds() - start) * 1000f / ms
    return if (p < 0f || p > 1f) 0f else kotlin.math.sin(p * Math.PI).toFloat()
}
