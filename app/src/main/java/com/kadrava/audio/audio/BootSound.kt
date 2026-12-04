package com.kadrava.audio.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.kadrava.audio.project.BootSoundSpec
import java.io.File

/**
 * 0.67.0: Kadavra's boot sound ("Kadavra Console", 1.7 s). 0.68.0: made ready while the app loads ([prepare], off the
 * main thread), started by the boot overlay once the app has loaded, its wave drawn as it plays. Off in the Manual
 * ([com.kadrava.audio.project.AppPrefs.bootSound]).
 */
object BootSound {
    /** The player, ready to start, and the sound's shape. */
    class Ready(private val player: MediaPlayer, val wave: BootSoundSpec.Wave) {
        fun start() { try { player.start() } catch (_: Exception) { release() } }
        fun release() { try { player.release() } catch (_: Exception) {} }
    }

    /** Copies the asset to the cache (once), reads its wave and prepares a player. Null when it cannot. Not on the main thread. */
    fun prepare(context: Context): Ready? = try {
        val app = context.applicationContext
        val bytes = app.assets.open(BootSoundSpec.ASSET).use { it.readBytes() }
        val wave = BootSoundSpec.wave(bytes) ?: throw IllegalStateException("not a wave")
        val f = File(app.cacheDir, "kadavra-boot.wav")
        if (!f.isFile || f.length() != bytes.size.toLong()) f.writeBytes(bytes)
        val p = MediaPlayer()
        p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        p.setOnCompletionListener { it.release() }
        p.setOnErrorListener { mp, _, _ -> mp.release(); true }
        p.setDataSource(f.absolutePath)
        p.prepare()
        Ready(p, wave)
    } catch (_: Exception) {
        null   // no sound is no harm: the app opens all the same
    }
}
