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
        // the console's size: a phone keeps it whole in its files without trouble
        assertTrue("size ${asset.length()}", asset.length() in 4_000_000L..24_000_000L)
    }

    @Test fun everyMelodicProgramCoversTheWholeKeyboardWithSoundZones() {
        val found = arrayOfNulls<com.kadrava.audio.cindy.Sf2Zone>(16)
        for (p in bank.presets.filter { it.bank != 128 }) {
            for (k in 0..127) assertTrue("${p.label} key $k", p.zonesFor(k, 100, found) >= 1)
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
     * F10.E (0.80.0): the inventory (`tools/consolebank/inventory_console1.json`, made by `inventory.py`) describes the
     * bank shipped — the Console Original's fingerprint, which its quality criteria are checked against. A new bank file
     * needs a new inventory.
     */
    @Test fun theInventoryDescribesTheShippedBank() {
        val inv = listOf(File("../tools/consolebank/inventory_console1.json"), File("tools/consolebank/inventory_console1.json")).firstOrNull { it.exists() } ?: return
        val text = inv.readText()
        fun num(key: String) = Regex("\"$key\": ([0-9.]+)").find(text)!!.groupValues[1]
        assertEquals(bank.presets.size, num("presets").toInt())
        assertEquals(asset.length() / 1e6, num("mb").toDouble(), 0.01)
        assertTrue(text.contains("\"file\": \"kadavra-console.sf2\""))
    }
}
