// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo

import android.app.Activity
import android.app.Application
import it.euler2dot7.polipo.data.AndroidAudio
import it.euler2dot7.polipo.data.HandlerScheduler
import it.euler2dot7.polipo.data.PrefsStore
import it.euler2dot7.polipo.domain.game.GameSession
import it.euler2dot7.polipo.domain.game.Rules
import it.euler2dot7.polipo.presentation.EffectRunner
import it.euler2dot7.polipo.presentation.GamePresenter
import it.euler2dot7.polipo.presentation.GameView
import it.euler2dot7.polipo.presentation.SongPlayer
import it.euler2dot7.polipo.presentation.SongPresenter
import it.euler2dot7.polipo.presentation.SongView

/** The composition root: the only place that knows which class stands behind each port. */
class AppContainer(app: Application) {
    val store = PrefsStore(app)
    val audio by lazy { AndroidAudio(app) }

    fun gamePresenter(view: GameView): GamePresenter {
        val scheduler = HandlerScheduler()
        val session = GameSession(store.scale, store, rules = Rules.forAnswers(store.answers))
        return GamePresenter(session, EffectRunner(view, audio, scheduler, SongPlayer(audio, scheduler)))
    }

    fun songPresenter(view: SongView) = SongPresenter(view, audio, SongPlayer(audio, HandlerScheduler()))
}

class PolipoApp : Application() {
    lateinit var container: AppContainer; private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Activity.container: AppContainer get() = (application as PolipoApp).container
