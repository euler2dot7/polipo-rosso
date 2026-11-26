// SPDX-License-Identifier: GPL-3.0-or-later
package it.euler2dot7.polipo.data

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import it.euler2dot7.polipo.domain.port.AudioPort
import java.io.IOException

/**
 * The piano (FluidR3_GM samples, one mp3 for each key, in a SoundPool) and the voice (one mp3 for each sentence,
 * played one after another). Nothing goes on the network.
 */
class AndroidAudio(context: Context) : AudioPort {
    private val assets = context.applicationContext.assets
    private val main = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val pool = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attributes).build()
    private val samples = HashMap<Int, Int>()
    private val files = mutableListOf<AssetFileDescriptor>()
    private var sounding = listOf<Int>()

    private var voiceTurn = 0
    private var voice: MediaPlayer? = null

    init {
        for (midi in LOWEST..HIGHEST) {
            try {
                val fd = assets.openFd("piano/m$midi.mp3")
                files += fd
                samples[midi] = pool.load(fd, 1)
            } catch (e: IOException) { /* a missing key stays silent */ }
        }
    }

    override fun play(midis: List<Int>) {
        fadeOut()
        sounding = midis.mapNotNull { m -> samples[m]?.let { pool.play(it, VOLUME, VOLUME, 1, 0, 1f) } }
    }

    private fun fadeOut() {
        val old = sounding
        sounding = emptyList()
        if (old.isEmpty()) return
        var volume = VOLUME
        val step = object : Runnable {
            override fun run() {
                volume -= 0.12f
                if (volume <= 0f) { old.forEach(pool::stop); return }
                old.forEach { pool.setVolume(it, volume, volume) }
                main.postDelayed(this, 30)
            }
        }
        main.post(step)
    }

    override fun say(clips: List<String>, done: () -> Unit) {
        hush()
        val mine = voiceTurn
        var k = 0
        fun next() {
            if (mine != voiceTurn) return
            voice?.release(); voice = null
            if (k >= clips.size) { done(); return }
            val clip = clips[k++]
            try {
                assets.openFd("voce/$clip.mp3").use { fd ->
                    val player = MediaPlayer()
                    player.setAudioAttributes(attributes)
                    player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    player.setOnCompletionListener { main.post { next() } }
                    player.setOnErrorListener { _, _, _ -> main.post { next() }; true }
                    player.prepare()
                    voice = player
                    player.start()
                }
            } catch (e: Exception) {
                main.post { next() }                              // a missing clip is skipped
            }
        }
        next()
    }

    override fun sing(clip: String, from: Double, to: Double, started: (Boolean) -> Unit) {
        hush()
        val mine = voiceTurn
        try {
            assets.openFd(clip).use { fd ->
                val player = MediaPlayer()
                player.setAudioAttributes(attributes)
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                player.prepare()
                player.setOnSeekCompleteListener {
                    if (mine != voiceTurn) return@setOnSeekCompleteListener
                    player.setOnSeekCompleteListener(null)
                    player.start()
                    started(true)
                    fadeAt(player, mine, ((to - from) * 1000).toLong())
                }
                voice = player
                player.seekTo((from * 1000).toInt())
            }
        } catch (e: Exception) {
            main.post { if (mine == voiceTurn) started(false) }
        }
    }

    /** At the end of the stretch the recording fades out in a quarter of a second and stops. */
    private fun fadeAt(player: MediaPlayer, mine: Int, lengthMs: Long) {
        var volume = 1f
        val step = object : Runnable {
            override fun run() {
                if (mine != voiceTurn) return
                volume -= 0.2f
                if (volume <= 0f) { hush(); return }
                runCatching { player.setVolume(volume, volume) }
                main.postDelayed(this, 50)
            }
        }
        main.postDelayed(step, maxOf(0L, lengthMs - 250))
    }

    private fun hush() {
        voiceTurn++
        voice?.let { runCatching { it.stop() }; it.release() }
        voice = null
    }

    override fun stopAll() { hush(); fadeOut() }

    private companion object {
        const val LOWEST = 43
        const val HIGHEST = 84
        const val VOLUME = 0.9f
    }
}
