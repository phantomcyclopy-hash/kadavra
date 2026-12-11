package com.kadrava.audio.app

import android.net.Uri
import com.kadrava.audio.cindy.SAudio
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongClock
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.project.SoundLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * 0.60.0: Sapphire's **audio channels** (`vm.audioCh`): channels whose clips are audio — recorded into them at the playhead
 * or imported (any file the phone decodes, the bank, a Kadavra track) — with no piano roll; effects and automation as any
 * channel. A clip plays as tape (its pitch moves its speed) or warped (stretched to its length: it follows the tempo and the
 * grid, its pitch apart), looped, reversed, faded, trimmed.
 */
class AudioChannelController(internal val h: SessionHost) {
    private val sp get() = h.sapphire
    private fun say(m: String) = h.setMessage(m)

    /** The channel being recorded into (−1 none), where in the song it started, and the raw file. */
    val recording = MutableStateFlow(-1)
    private var recStart = 0L
    private var recRaw: File? = null
    private var recRate = 48000

    /** The screen asks for the microphone permission when this turns true (then calls [startPending]). */
    val micAsk = MutableStateFlow(false)
    private var pendingCh = -1

    /** A new audio channel at the end, its screen opened. */
    fun addChannel() {
        val s = sp.song() ?: return
        if (s.channels.size >= SSong.MAX_CHANNELS) { say("at most ${SSong.MAX_CHANNELS} channels"); return }
        val n = s.channels.count { it.audio } + 1
        sp.edit("new audio channel") { x ->
            val y = SongEdits.addChannel(x)
            SongEdits.updateChannel(y, y.channels.size - 1) { it.copy(audio = true, instrument = SChannel.NONE, name = "Audio $n") }
        }
        sp.song()?.let { sp.openChannel(it.channels.size - 1) }
    }

    /** An empty channel made an audio channel (its effects kept). */
    fun makeAudio(ch: Int) = sp.edit("audio channel") { x -> SongEdits.updateChannel(x, ch) { it.copy(audio = true, instrument = SChannel.NONE, name = it.name.ifBlank { "Audio ${ch + 1}" }) } }

    /** Song ticks → song frames, as the player times them. */
    private fun framer(s: SSong): (Long) -> Long {
        val fpb = h._ui.value.session.tempo.framesPerBeat
        val follows = s.bpm <= 0 && s.tempo.isEmpty
        val clock = SongClock.of(s, h.sessionRate, fpb)
        return { t -> if (follows) Math.round(t * fpb / s.ppq) else clock.framesAt(t) }
    }

    /** Where the song is now, in ticks (the playhead). */
    fun tickNow(): Long {
        val s = sp.song() ?: return 0L
        sp.player()?.currentTick?.let { if (it >= 0) return it }
        val frame = h.mixer.currentPosition()
        val fpb = h._ui.value.session.tempo.framesPerBeat
        return if (s.bpm <= 0 && s.tempo.isEmpty) (frame * s.ppq / fpb).toLong() else SongClock.of(s, h.sessionRate, fpb).tickAt(frame)
    }

    /** Ticks [seconds] last from [at] in [s]. */
    private fun ticksFor(s: SSong, at: Long, seconds: Double): Long {
        val f = framer(s)
        val f0 = f(at)
        val want = f0 + (seconds * h.sessionRate).roundToLong()
        var lo = at; var hi = at + s.ppq * 4
        while (f(hi) < want) hi += hi - at + s.ppq
        while (hi - lo > 1) { val m = (lo + hi) / 2; if (f(m) < want) lo = m else hi = m }
        return maxOf(1L, hi - at)
    }

    /** Sample [file] (in the project) as a clip on channel [ch] at [at] ticks, as long as it lasts, selected. */
    fun place(ch: Int, file: String, at: Long) {
        h.launchSafe {
            val d = withContext(Dispatchers.IO) { h.sample(file) } ?: run { say("not loaded: $file"); return@launchSafe }
            val s = sp.song() ?: return@launchSafe
            val len = ticksFor(s, at, d.length.toDouble() / d.rate)
            var made = -1
            sp.edit("audio clip") { x ->
                val (y, ci) = SongEdits.addBlock(x, ch, maxOf(0L, at), len)
                made = ci
                if (ci < 0) y else SongEdits.updateClip(y, ci) { it.copy(audio = SAudio(file)) }.let { z ->
                    SongEdits.withPattern(z, z.clips[ci].pattern) { p -> p.copy(name = file.removeSuffix(".wav").take(16)) }
                }
            }
            if (made >= 0) sp.selectBlock(made)
            say(String.format(java.util.Locale.US, "%s: %.1f s on channel %d", file, d.length.toDouble() / d.rate, ch + 1))
        }
    }

    fun fromBank(ch: Int, name: String, at: Long) {
        h.launchSafe {
            try {
                val n = withContext(Dispatchers.IO) { sp.fromBank(SoundLibrary.Kind.SAMPLE, name).also { h.sample(it) ?: throw IllegalArgumentException("unreadable sample") } }
                place(ch, n, at)
            } catch (e: Exception) { say("not loaded: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    fun fromTrack(ch: Int, trackId: Int, at: Long) = sp.sampleFromTrack(trackId, into = { n -> place(ch, n, at) })

    /** 0.89.0: [keep] false — brought in directly, kept in this song only (not in the app's bank). */
    fun import(ch: Int, uri: Uri, at: Long, keep: Boolean = false) = sp.importAudio(uri, into = { n -> place(ch, n, at) }, keep = keep, long = true)

    // ------------------------------------------------------------------ recording into a channel

    /** Records the microphone into channel [ch] from the playhead (the song plays meanwhile); asks for the microphone first. */
    fun record(ch: Int) {
        if (recording.value >= 0) { stop(); return }
        if (!h.recording.micGranted()) { pendingCh = ch; micAsk.value = true; return }
        start(ch)
    }

    /** After the permission was granted. */
    fun startPending() { val c = pendingCh; pendingCh = -1; if (c >= 0) start(c) }

    private fun start(ch: Int) {
        if (h._ui.value.rec is com.kadrava.audio.ui.RecState.On) { say("a track is recording: stop it first"); return }
        val err = h.recording.ensureInput()
        if (err != null) { say(err); return }
        val inp = h.input ?: run { say("microphone could not be initialized"); return }
        val raw = File(h.cacheRoot, "chrec-${System.nanoTime()}.pcm")
        try { inp.startFile(java.io.FileOutputStream(raw).buffered(1 shl 16), null) } catch (e: Exception) { raw.delete(); say("cannot record: ${e.message}"); return }
        recRaw = raw; recRate = inp.sampleRate; recStart = tickNow()
        recording.value = ch
        if (!h._ui.value.playing && h.durationFrames() > 0) h.transport.play()
        say("recording into channel ${ch + 1}")
    }

    /** Stops: the take becomes a WAV in the project (and the bank) and a clip where it started. */
    fun stop() {
        val ch = recording.value
        if (ch < 0) return
        val inp = h.input
        val raw = recRaw
        recording.value = -1; recRaw = null
        if (inp == null || raw == null) return
        val res = inp.stopFile()
        h.recording.closeInputIfIdle()
        if (res.frames <= 0) { raw.delete(); say(res.error?.let { "recording failed: $it" } ?: "nothing was recorded"); return }
        val at = recStart
        h.launchSafe {
            try {
                val name = withContext(Dispatchers.IO) {
                    val dir = h.project.sampleDir; dir.mkdirs()
                    val out = SoundLibrary.free(dir, SoundLibrary.safeName("Take ch${ch + 1}", ".wav"))
                    out.outputStream().buffered().use { o ->
                        o.write(com.kadrava.audio.dsp.WavFormat.pcm16Header(recRate, 1, res.frames))
                        raw.inputStream().buffered().use { it.copyTo(o) }
                    }
                    try { h.soundLibrary.add(SoundLibrary.Kind.SAMPLE, out) } catch (_: Exception) {}
                    out.name
                }
                h.samples.remove(name)
                place(ch, name, at)
            } catch (e: Exception) { say("the take could not be kept: ${e.message ?: e.javaClass.simpleName}")
            } finally { raw.delete() }
        }
    }

    // ------------------------------------------------------------------ a clip's settings

    /** Clip [ci]'s audio changed by [f]. */
    fun clip(label: String, ci: Int, f: (SAudio) -> SAudio) =
        sp.edit(label) { x -> SongEdits.updateClip(x, ci) { c -> c.audio?.let { a -> c.copy(audio = f(a)) } ?: c } }

    /** Seconds the clip covers of its file (tape: its length times its speed; warp: its span or to the end). */
    fun covered(s: SSong, ci: Int): Double {
        val c = s.clips.getOrNull(ci) ?: return 0.0
        val a = c.audio ?: return 0.0
        val d = h.sample(a.file) ?: return 0.0
        val f = framer(s)
        val clipS = (f(c.start + s.clipLength(c)) - f(c.start)).toDouble() / h.sessionRate
        val rest = d.length.toDouble() / d.rate - a.offset
        return if (a.warp) (if (a.span > 0) a.span else rest) else minOf(rest, clipS * 2.0.pow(a.pitch / 12))
    }

    /** Warp on: what the clip covers now becomes its span (it sounds as long, now stretched with the tempo); off: tape. */
    fun setWarp(ci: Int, on: Boolean) {
        val s = sp.song() ?: return
        val span = covered(s, ci)
        clip(if (on) "warp" else "tape", ci) { a -> if (on) a.copy(warp = true, span = span) else a.copy(warp = false) }
    }

    /** The clip warped to fill [bars] bars (its span kept): a loop or a riser on the grid. */
    fun fitBars(ci: Int, bars: Int) {
        val s = sp.song() ?: return
        val span = covered(s, ci)
        val len = sp.barTicks(s) * bars.coerceIn(1, 64)
        sp.edit("fit to $bars bar${if (bars > 1) "s" else ""}") { x -> SongEdits.updateClip(x, ci) { c -> c.audio?.let { a -> c.copy(length = len, audio = a.copy(warp = true, span = span)) } ?: c } }
    }

    /** The clip as long as its audio lasts (tape at its pitch's speed, or warp: its span at the original speed). */
    fun naturalLength(ci: Int) {
        val s = sp.song() ?: return
        val c = s.clips.getOrNull(ci) ?: return
        val a = c.audio ?: return
        val d = h.sample(a.file) ?: return
        val rest = d.length.toDouble() / d.rate - a.offset
        val secs = if (a.warp) (if (a.span > 0) a.span else rest) else rest / 2.0.pow(a.pitch / 12)
        val len = ticksFor(s, c.start, secs)
        sp.edit("natural length") { x -> SongEdits.updateClip(x, ci) { it.copy(length = len) } }
    }

    /** The clips of channel [ch], by start. */
    fun clips(s: SSong, ch: Int): List<Int> = s.clips.indices.filter { s.clips[it].ch == ch && s.clips[it].isAudio }.sortedBy { s.clips[it].start }

    /** The file's length in seconds (for the trims), or 0. */
    fun fileSeconds(name: String): Double = h.sample(name)?.let { it.length.toDouble() / it.rate } ?: 0.0
}
