package com.kadrava.audio.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

/**
 * 0.67.0: Kadavra's boot sound ("Kadavra Console", 1.7 s), played once when the app opens — not when the screen turns or
 * the activity is made again. Off in the Manual's settings ([com.kadrava.audio.project.AppPrefs.bootSound]).
 * The asset is copied to the cache once (a file the player reads at its own pace), off the main thread.
 */
object BootSound {
    private const val ASSET = com.kadrava.audio.project.BootSoundSpec.ASSET

    fun play(context: Context) {
        val app = context.applicationContext
        Thread({
            try {
                val f = File(app.cacheDir, "kadavra-boot.wav")
                val size = app.assets.open(ASSET).use { it.available().toLong() }
                if (!f.isFile || f.length() != size) app.assets.open(ASSET).use { i -> f.outputStream().use { i.copyTo(it) } }
                val p = MediaPlayer()
                p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                p.setOnCompletionListener { it.release() }
                p.setOnErrorListener { mp, _, _ -> mp.release(); true }
                p.setDataSource(f.absolutePath)
                p.prepare()
                p.start()
            } catch (_: Exception) {
                // no sound is no harm: the app opens all the same
            }
        }, "kadavra-boot").start()
    }
}
