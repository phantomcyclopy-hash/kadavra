package com.kadrava.audio

import com.kadrava.audio.cindy.ChannelRack
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.Sf2Bank
import com.kadrava.audio.cindy.Sf2Instrument
import com.kadrava.audio.project.ConsoleBank
import com.kadrava.audio.project.SoundLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt

/** 0.63.0: the Kadavra Console Bank — the SoundFont shipped with the app, its families, its install, exclusive classes. */
class ConsoleBankTest {
    private val asset: File = listOf(File("src/main/assets/${ConsoleBank.ASSET}"), File("app/src/main/assets/${ConsoleBank.ASSET}")).first { it.exists() }
    private val bank by lazy { Sf2Bank.load(asset) }

    private fun play(bankNo: Int, program: Int, key: Int, seconds: Double, rate: Int = 48000, off: Double = seconds): FloatArray {
        val p = bank.preset(bankNo, program)!!
        val ins = Sf2Instrument(bank, p, rate)
        val n = (seconds * rate).toInt(); val out = FloatArray(n * 2); val buf = FloatArray(512 * 2)
        ins.noteOn(key, 0.8f)
        var i = 0
        while (i < n) {
            if (i >= (off * rate).toInt() && i - 512 < (off * rate).toInt()) ins.noteOff(key)
            val k = minOf(512, n - i); ins.render(buf, k, i.toLong(), true)
            System.arraycopy(buf, 0, out, i * 2, k * 2); i += k
        }
        return out
    }

    private fun rms(x: FloatArray, from: Int = 0, to: Int = x.size): Double {
        var s = 0.0; for (i in from until to) s += x[i] * x[i].toDouble(); return sqrt(s / (to - from).coerceAtLeast(1))
    }

    @Test fun theBankHasEveryGeneralMidiProgramItsOwnVoicesAndThreeKits() {
        assertEquals("Kadavra Console Bank", bank.name)
        for (p in 0..127) assertTrue("program $p", bank.preset(0, p) != null)
        assertTrue("bank 1: bossa nova and aero voices", bank.presets.count { it.bank == 1 } >= 10)
        for (k in 0..2) assertTrue("kit $k", bank.preset(128, k) != null)
        assertTrue("Brushes plays the Bossa kit", bank.preset(128, 40) != null)
        // the console's size: a phone keeps it whole in its files without trouble (Bank 2, 0.82.0: 46 MB; Bank 3, 0.96.0: 54 MB)
        assertTrue("size ${asset.length()}", asset.length() in 4_000_000L..60_000_000L)
    }

    @Test fun everyMelodicProgramCoversTheWholeKeyboardWithSoundZones() {
        val found = arrayOfNulls<com.kadrava.audio.cindy.Sf2Zone>(16)
        for (p in bank.presets.filter { it.bank != 128 }) {
            // every velocity finds a layer (0.82.0: layered presets split the range)
            for (k in 0..127) for (v in intArrayOf(1, 30, 60, 84, 85, 100, 127)) assertTrue("${p.label} key $k vel $v", p.zonesFor(k, v, found) >= 1)
            for (z in p.zones) {
                assertTrue("${p.label} sample", z.end > z.start && z.end <= bank.sampleCount)
                assertTrue("${p.label} loop", z.loopStart in z.start..z.end && z.loopEnd in z.loopStart..z.end)
                assertTrue("${p.label} rate ${z.sampleRate}", z.sampleRate in setOf(16000, 22050, 32000))
            }
        }
    }

    @Test fun everyPresetSoundsCleanAndReleases() {
        for (p in bank.presets) {
            val key = if (p.bank == 128) 38 else 60
            val swell = p.bank == 0 && p.program == 119   // the reverse cymbal swells: held, judged over the whole note
            val x = play(p.bank, p.program, key, 1.6, off = if (swell) 1.6 else 0.6)
            assertTrue("${p.label}: finite", x.all { it.isFinite() })
            val on = rms(x, 0, 2 * 28800)
            assertTrue("${p.label}: sounds ($on)", (if (swell) rms(x) else on) > 0.003)
            assertTrue("${p.label}: no overload", x.maxOf { abs(it) } < 2f)
            // a held sound released at 0.6 s has faded well before 1.6 s; a one-shot may ring a little longer
            if (p.bank != 128 && p.program !in setOf(14, 47, 119, 122, 126)) {
                val tail = rms(x, 2 * (1.5 * 48000).toInt(), x.size)
                assertTrue("${p.label}: released ($tail vs $on)", tail < on * 0.5)
            }
        }
    }

    @Test fun aClosedHiHatSilencesTheOpenOne() {
        val p = bank.preset(128, 0)!!
        val rate = 48000; val buf = FloatArray(512 * 2)
        fun run(close: Boolean): Double {
            val ins = Sf2Instrument(bank, p, rate)
            ins.noteOn(46, 0.9f)
            var tail = 0.0; var i = 0
            while (i < rate) {
                if (close && i == 4608) ins.noteOn(42, 0.01f)   // barely audible: what is left is the open hat
                ins.render(buf, 512, i.toLong(), true)
                if (i >= rate * 3 / 4) for (v in buf) tail += v * v.toDouble()
                i += 512
            }
            return tail
        }
        val ringing = run(false); val choked = run(true)
        assertTrue("open hat rings ($ringing)", ringing > 1e-4)
        assertTrue("closed hat chokes it ($choked vs $ringing)", choked < ringing * 0.01)
    }

    @Test fun theFamiliesHoldEveryPresetOnce() {
        val all = ConsoleBank.FAMILIES.indices.flatMap { f -> ConsoleBank.inFamily(bank.presets, f).map { it.first } }
        assertEquals(bank.presets.indices.toList(), all.sorted())
        assertTrue(ConsoleBank.inFamily(bank.presets, ConsoleBank.FAMILIES.lastIndex).any { it.second.contains("Bossa") })
        assertEquals("1. Grand Piano", ConsoleBank.inFamily(bank.presets, 0).first().second)
    }

    @Test fun installCopiesOnceAndNeverKeepsAHalfCopy() {
        val dir = createTempDir("lib")
        try {
            val lib = SoundLibrary(dir)
            var opened = 0
            val f = ConsoleBank.install(lib, asset.length()) { opened++; asset.inputStream() }
            assertEquals(asset.length(), f.length()); assertEquals(ConsoleBank.FILE, f.name)
            ConsoleBank.install(lib, asset.length()) { opened++; asset.inputStream() }
            assertEquals("kept, not copied again", 1, opened)
            // a copy cut short (a smaller file) is replaced
            f.writeBytes(ByteArray(10))
            ConsoleBank.install(lib, asset.length()) { opened++; asset.inputStream() }
            assertEquals(2, opened); assertEquals(asset.length(), f.length())
            assertTrue("listed in the bank", lib.list(SoundLibrary.Kind.SOUNDFONT).any { it.name == ConsoleBank.FILE })
        } finally { dir.deleteRecursively() }
    }

    @Test fun theCatalogueOffersTheConsoleFirst() {
        val song = SSong(channels = listOf(SChannel()))
        val inst = ChannelRack.catalog(song, 0).first { it.first == ChannelRack.Section.INSTRUMENT }.second
        assertEquals(ChannelRack.Action.CONSOLE, inst.first().action)
        assertTrue(ChannelRack.catalog(song, 0, "bossa").flatMap { it.second }.any { it.action == ChannelRack.Action.CONSOLE })
    }

    /**
     * F10.E (0.80.0): the inventory (made by `inventory.py`) describes the bank shipped, which its quality criteria are
     * checked against. A new bank file needs a new inventory: 0.82.0 ships Bank 2, `inventory_console2.json`
     * (`inventory_console1.json` stays as Bank 1's fingerprint).
     */
    @Test fun theInventoryDescribesTheShippedBank() {
        assertEquals(3, ConsoleBank.VERSION)
        assertEquals("Kadavra_Console_3.sf2", ConsoleBank.FILE)
        val inv = listOf(File("../tools/consolebank/inventory_console3.json"), File("tools/consolebank/inventory_console3.json")).firstOrNull { it.exists() } ?: return
        val text = inv.readText()
        fun num(key: String) = Regex("\"$key\": ([0-9.]+)").find(text)!!.groupValues[1]
        assertEquals(bank.presets.size, num("presets").toInt())
        assertEquals(asset.length() / 1e6, num("mb").toDouble(), 0.01)
        assertTrue(text.contains("\"file\": \"kadavra-console.sf2\""))
    }

    private fun firstSample(bankNo: Int, program: Int, key: Int, vel: Int): Int {
        val found = arrayOfNulls<com.kadrava.audio.cindy.Sf2Zone>(16)
        val n = bank.preset(bankNo, program)!!.zonesFor(key, vel, found)
        return (0 until n).minOf { found[it]!!.start }
    }

    /** How much of a sound is in its fast changes: the first difference's level against the sound's (brightness). */
    private fun edge(x: FloatArray, from: Int, to: Int): Double {
        var d = 0.0; var s = 0.0
        for (i in from + 2 until to step 2) { val a = x[i] - x[i - 2]; d += a * a.toDouble(); s += x[i] * x[i].toDouble() }
        return sqrt(d / (s + 1e-12))
    }

    private fun playAt(bankNo: Int, program: Int, key: Int, vel: Float, seconds: Double, rate: Int = 48000): FloatArray {
        val ins = Sf2Instrument(bank, bank.preset(bankNo, program)!!, rate)
        val n = (seconds * rate).toInt(); val out = FloatArray(n * 2); val buf = FloatArray(512 * 2)
        ins.noteOn(key, vel)
        var i = 0
        while (i < n) { val k = minOf(512, n - i); ins.render(buf, k, i.toLong(), true); System.arraycopy(buf, 0, out, i * 2, k * 2); i += k }
        return out
    }

    /** 0.82.0, Bank 2: the piano has four recorded dynamics; a soft touch plays a softer, darker recording, not a quieter copy. */
    @Test fun thePianoAnswersTheTouchWithFourRecordedLayers() {
        val starts = intArrayOf(20, 60, 90, 120).map { firstSample(0, 0, 60, it) }
        assertEquals("four layers: $starts", 4, starts.toSet().size)
        val soft = playAt(0, 0, 60, 20 / 127f, 0.5); val loud = playAt(0, 0, 60, 1f, 0.5)
        val w = 2 * 24000
        assertTrue("softer", rms(soft, 0, w) < rms(loud, 0, w) * 0.5)
        assertTrue("darker (${edge(soft, 0, w)} vs ${edge(loud, 0, w)})", edge(soft, 0, w) < edge(loud, 0, w))
        // the struck and plucked engines have a soft strike too; full velocity plays what Bank 1 played
        for (p in intArrayOf(4, 7, 24, 33, 104)) assertTrue("program $p", firstSample(0, p, 60, 40) != firstSample(0, p, 60, 127))
    }

    /** 0.82.0: strings, brass and woodwinds are recordings (VSCO 2 CE), each with two dynamics; the soft one is darker. */
    @Test fun theOrchestraIsRecordedWithTwoDynamics() {
        for (p in intArrayOf(40, 41, 42, 43, 44, 45, 48, 56, 57, 58, 59, 60, 61, 68, 70, 71)) {
            val key = if (p in setOf(43, 58)) 40 else if (p in setOf(42, 57, 70)) 50 else 64
            assertTrue("program $p layers", firstSample(0, p, key, 40) != firstSample(0, p, key, 127))
        }
        val soft = playAt(0, 48, 60, 40 / 127f, 1.0); val loud = playAt(0, 48, 60, 1f, 1.0)
        assertTrue("strings: the soft dynamic darker", edge(soft, 2 * 12000, 2 * 48000) < edge(loud, 2 * 12000, 2 * 48000))
    }

    /** 0.82.0: Telephone rings like a bell telephone and keeps ringing while held; the old warble is Console Chirp (1:124). */
    @Test fun theTelephoneRingsWhileHeld() {
        for (b in intArrayOf(0, 1)) {
            val x = playAt(b, 124, 72, 0.8f, 3.0)
            val early = rms(x, 2 * 4800, 2 * 48000); val late = rms(x, 2 * 96000, 2 * 144000)
            assertTrue("$b:124 still ringing at 2–3 s ($late vs $early)", late > early * 0.6)
        }
        assertEquals("Telephone", bank.preset(0, 124)!!.name)
        assertEquals("Console Chirp", bank.preset(1, 124)!!.name)
        assertEquals("Upright Piano", bank.preset(1, 0)!!.name)
        assertEquals("Spiccato Strings", bank.preset(1, 40)!!.name)
    }

    /** 0.96.0, Bank 3: six families of the bank's own (banks 2–7) and four more kits, every Bank 2 preset kept. */
    @Test fun bankThreeAddsSixFamiliesAndFourKits() {
        val names = listOf("Experimental", "Breakcore", "Hyperpop", "Dreamcore", "Console era", "Nostalgia")
        for ((k, fam) in names.withIndex()) {
            val f = ConsoleBank.FAMILIES.indexOf(fam)
            assertTrue(fam, f >= 0)
            val ps = ConsoleBank.inFamily(bank.presets, f)
            assertTrue("$fam has its presets (${ps.size})", ps.size >= 8)
            assertTrue(ps.all { bank.presets[it.first].bank == 2 + k })
        }
        for (k in 3..6) assertTrue("kit $k", bank.preset(128, k) != null)
        assertTrue(ConsoleBank.inFamily(bank.presets, ConsoleBank.FAMILIES.indexOf("Console era")).any { it.second == "Pulse 12%" })
        // a pulse is a pulse: its level sits near either end most of the time
        val x = play(6, 0, 60, 0.5)
        val mid = 2 * 4800; val pk = (mid until x.size step 2).maxOf { abs(x[it]) }
        val near = (mid until x.size step 2).count { abs(abs(x[it]) - pk) < pk * 0.35 || abs(x[it]) < pk * 0.35 }
        assertTrue("square-ish ($near of ${(x.size - mid) / 2})", near > (x.size - mid) / 2 * 0.6)
    }
}
