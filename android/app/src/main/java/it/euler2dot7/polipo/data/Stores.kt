// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import it.euler2dot7.polipo.domain.model.Scale
import it.euler2dot7.polipo.domain.port.LevelStore
import it.euler2dot7.polipo.domain.port.PracticeStore
import it.euler2dot7.polipo.domain.port.RemoteStore
import it.euler2dot7.polipo.domain.port.ScaleStore
import it.euler2dot7.polipo.domain.port.Scheduler

/** The level and the scale of the day, kept on the device only. */
class PrefsStore(context: Context) : LevelStore, ScaleStore, PracticeStore, RemoteStore {
    private val prefs = context.applicationContext.getSharedPreferences("polipo", Context.MODE_PRIVATE)

    override var level: Int
        get() = prefs.getInt("level", 0)
        set(v) { prefs.edit().putInt("level", v).apply() }

    override var answers: Int
        get() = if (prefs.getInt("answers", 2) == 4) 4 else 2
        set(v) { prefs.edit().putInt("answers", v).apply() }

    override var simpleRemote: Boolean
        get() = prefs.getBoolean("simpleRemote", false)
        set(v) { prefs.edit().putBoolean("simpleRemote", v).apply() }

    override var scale: Scale
        get() = Scale.entries.getOrElse(prefs.getInt("scale", 0)) { Scale.DO }
        set(v) { prefs.edit().putInt("scale", v.ordinal).apply() }
}

/** Time on the main thread. */
class HandlerScheduler : Scheduler {
    private val handler = Handler(Looper.getMainLooper())
    override fun now(): Long = SystemClock.uptimeMillis()
    override fun postDelayed(ms: Long, task: () -> Unit) { handler.postDelayed(task, ms) }
    override fun cancelAll() = handler.removeCallbacksAndMessages(null)
}
