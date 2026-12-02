package com.kadrava.audio

import com.kadrava.audio.cindy.InstrumentImport
import com.kadrava.audio.cindy.SampleEdit
import com.kadrava.audio.cindy.Sf2Bank
import com.kadrava.audio.cindy.Sf2Instrument
import com.kadrava.audio.cindy.Sf2Writer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

/** 0.61.0: SF3, SFZ and DecentSampler instruments become SoundFonts the SoundFont module plays. */
class InstrumentFormatsTest {
    private val dir = Files.createTempDirectory("kadavra-formats").toFile()
    private val sr = 44100

    private fun sine(hz: Double, n: Int = sr / 2) = ShortArray(n) { (12000 * Math.sin(2 * Math.PI * hz * it / sr)).toInt().toShort() }

    @Test fun theWriterMakesASoundFontTheReaderPlays() {
        val w = Sf2Writer(File(dir, "t.raw"))
        val a = w.addSample("A", sine(440.0), sr, 69, 1000, 20000)
        val b = w.addSample("B", sine(220.0), sr, 57)
        w.addPreset("Two", listOf(
            Sf2Writer.Zone(a, 60, 80, 0, 100, root = 69, tuneCents = 150, pan = -0.5, volumeDb = -6.0, loopMode = 1, attack = 0.01, decay = 0.5, sustain = 0.5, release = 0.3),
            Sf2Writer.Zone(b, 0, 59, root = 57, startOffset = 100, endOffset = -1000),
        ))
        w.addPreset("Other", listOf(Sf2Writer.Zone(b)), program = 5, bank = 1)
        val f = File(dir, "t.sf2"); w.write(f, "Test bank")
        val bank = Sf2Bank.load(f)
        assertEquals("Test bank", bank.name)
        assertEquals(listOf("Two", "Other"), bank.presets.map { it.name })
        val two = bank.preset(0, 0)!!
        val z = two.zones.first { it.keyLo == 60 }
        assertEquals(80, z.keyHi); assertEquals(100, z.velHi); assertEquals(69, z.rootKey); assertEquals(150, z.tuneCents); assertEquals(1, z.loopMode)
        assertEquals(-0.5f, z.pan, 0.01f); assertEquals(0.5f, z.gain, 0.01f); assertEquals(0.5f, z.sustain, 0.01f)
        assertEquals(0.01, z.attack, 0.001); assertEquals(0.3, z.release, 0.01)
        assertEquals(z.start + 1000, z.loopStart); assertEquals(z.start + 20000, z.loopEnd)
        val zb = two.zones.first { it.keyHi == 59 }
        assertEquals(sr / 2 - 100 - 1000, zb.end - zb.start)
        // its samples as written
        assertEquals(sine(440.0)[123] / 32768f, bank.sample(z.start + 123), 1e-6f)
        // and it sounds
        val ins = Sf2Instrument(bank, two, sr)
        ins.noteOn(69, 0.7f)                 // velocity 88: inside the zone's 0–100
        val out = FloatArray(4000); ins.render(out, 2000, 0, true)
        assertTrue(out.any { abs(it) > 0.05f })
    }

    @Test fun sfzIsReadWithItsDefinesGroupsNotesAndLoops() {
        val text = """
            // a piano
            #define ${'$'}VOL -3
            <control> default_path=samples/
            <global> ampeg_release=0.5 volume=${'$'}VOL
            <group> lovel=0 hivel=90 loop_mode=loop_continuous
            <region> sample=Piano C4 soft.wav lokey=c4 hikey=e4 pitch_keycenter=c4 loop_start=100 loop_end=999
            <region> sample=Piano F#4.wav key=f#4 tune=-12 pan=50 /* comment */ transpose=1
            <group> trigger=release
            <region> sample=rel.wav key=60
            <group>
            <region> sample=rr2.wav key=62 seq_position=2
            <region> sample=one.wav key=a3 loop_mode=one_shot ampeg_attack=0.02 ampeg_sustain=50 offset=10 end=499
        """.trimIndent()
        val s = InstrumentImport.parseSfz(text, "Piano")
        assertEquals(3, s.zones.size)
        val a = s.zones[0]
        assertEquals("samples/Piano C4 soft.wav", a.sample)
        assertEquals(60, a.keyLo); assertEquals(64, a.keyHi); assertEquals(60, a.root); assertEquals(90, a.velHi)
        assertEquals(1, a.loopMode); assertEquals(100L, a.loopStart); assertEquals(1000L, a.loopEnd)
        assertEquals(-3.0, a.volumeDb, 0.0); assertEquals(0.5, a.release, 0.0)
        val b = s.zones[1]
        assertEquals(66, b.keyLo); assertEquals(66, b.keyHi); assertEquals(66, b.root); assertEquals(88, b.tuneCents); assertEquals(0.5, b.pan, 0.0)
        val c = s.zones[2]
        assertEquals(57, c.keyLo); assertEquals(0, c.loopMode); assertEquals(0.02, c.attack, 0.0); assertEquals(0.5, c.sustain, 0.0)
        assertEquals(10L, c.start); assertEquals(500L, c.end)
        assertEquals(60, InstrumentImport.note("c4")); assertEquals(61, InstrumentImport.note("db4")); assertEquals(0, InstrumentImport.note("c-1"))
        assertNull(InstrumentImport.note("x9"))
    }

    @Test fun decentSamplerGroupsPassTheirSettingsToTheirSamples() {
        val xml = """<?xml version="1.0"?>
            <DecentSampler>
              <!-- strings -->
              <groups attack="0.2" release="1.5">
                <group volume="-6dB" tuning="0.5">
                  <sample path="Samples/A3.wav" rootNote="57" loNote="50" hiNote="59" loopEnabled="true" loopStart="1000" loopEnd="20000"/>
                  <sample path="Samples/A4.wav" rootNote="69" loNote="60" hiNote="72" volume="0.5" pan="-100"/>
                </group>
                <group trigger="release"><sample path="rel.wav" rootNote="60"/></group>
              </groups>
            </DecentSampler>"""
        val s = InstrumentImport.parseDspreset(xml, "Strings")
        assertEquals(2, s.zones.size)
        val a = s.zones[0]
        assertEquals("Samples/A3.wav", a.sample); assertEquals(50, a.keyLo); assertEquals(59, a.keyHi); assertEquals(57, a.root)
        assertEquals(-6.0, a.volumeDb, 0.01); assertEquals(50, a.tuneCents); assertEquals(0.2, a.attack, 0.0); assertEquals(1.5, a.release, 0.0)
        assertEquals(1, a.loopMode); assertEquals(1000L, a.loopStart); assertEquals(20000L, a.loopEnd)
        val b = s.zones[1]
        assertEquals(-6.02, b.volumeDb, 0.01); assertEquals(-1.0, b.pan, 0.0); assertNull(b.loopMode)
    }

    private fun wavBytes(x: ShortArray, stereo: Boolean = false): ByteArray {
        val f = File(dir, "w-${System.nanoTime()}.wav")
        val fl = if (stereo) FloatArray(x.size * 2) { x[it / 2] / 32768f * (if (it % 2 == 0) 1f else 0.5f) } else FloatArray(x.size) { x[it] / 32768f }
        SampleEdit.writeWav16(f, sr, if (stereo) 2 else 1, fl)
        return f.readBytes()
    }

    @Test fun aZipOfSfzAndDecentSamplerInstrumentsBecomesOneBank() {
        val zip = File(dir, "lib.zip")
        ZipOutputStream(zip.outputStream()).use { z ->
            fun put(name: String, b: ByteArray) { z.putNextEntry(ZipEntry(name)); z.write(b); z.closeEntry() }
            put("Lib/Keys.sfz", "<region> sample=wav\\c4.wav key=60\n<region> sample=wav/missing.wav key=62\n".toByteArray())
            put("Lib/wav/C4.WAV", wavBytes(sine(261.6)))
            put("Lib/Pad.dspreset", """<DecentSampler><groups><group><sample path="pad.wav" rootNote="60"/></group></groups></DecentSampler>""".toByteArray())
            put("Lib/pad.wav", wavBytes(sine(130.8), stereo = true))
        }
        val out = File(dir, "lib.sf2")
        val msg = InstrumentImport.zipToSf2(zip, out, "Lib", dir) { _, _ -> null }
        assertTrue(msg, msg.startsWith("2 instruments, 2 zones") && msg.contains("1 sample missing"))
        val bank = Sf2Bank.load(out)
        assertEquals(listOf("Keys", "Pad"), bank.presets.map { it.name })
        val keys = bank.presets[0]
        assertEquals(1, keys.zones.size); assertEquals(60, keys.zones[0].keyLo)
        // the stereo sample: two zones, panned apart
        val pad = bank.presets[1]
        assertEquals(listOf(-1f, 1f), pad.zones.map { it.pan }.sorted())
        val ins = Sf2Instrument(bank, pad, sr); ins.noteOn(60, 1f)
        val o = FloatArray(4000); ins.render(o, 2000, 0, true)
        assertTrue("left louder than right (the right side is half)", (0 until 2000).sumOf { abs(o[2 * it]).toDouble() } > (0 until 2000).sumOf { abs(o[2 * it + 1]).toDouble() } * 1.5)
        assertEquals(InstrumentImport.Kind.ZIP, InstrumentImport.kindOf(zip))
        assertEquals(InstrumentImport.Kind.SF2, InstrumentImport.kindOf(out))
    }

    @Test fun anSf3IsDecodedIntoAnSf2() {
        // an SF2 with one sample, turned into an "SF3": its sample marked compressed (here: the same 16-bit bytes, which the
        // stand-in decoder reads back), its start and end in bytes, its loop counted from its start
        val pcm = sine(330.0, 3000)
        val w = Sf2Writer(File(dir, "s.raw"))
        val i = w.addSample("S", pcm, sr, 64, 500, 2500)
        w.addPreset("Tone", listOf(Sf2Writer.Zone(i, root = 64, loopMode = 1)))
        val f2 = File(dir, "s.sf2"); w.write(f2, "S")
        val bytes = f2.readBytes()
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val shdr = String(bytes, Charsets.ISO_8859_1).indexOf("shdr") + 8
        val start = b.getInt(shdr + 20); val end = b.getInt(shdr + 24); val ls = b.getInt(shdr + 28); val le = b.getInt(shdr + 32)
        b.putInt(shdr + 20, start * 2); b.putInt(shdr + 24, end * 2); b.putInt(shdr + 28, ls - start); b.putInt(shdr + 32, le - start)
        b.putShort(shdr + 44, (b.getShort(shdr + 44).toInt() or 0x10).toShort())
        val f3 = File(dir, "s.sf3"); f3.writeBytes(bytes)
        assertEquals(InstrumentImport.Kind.SF3, InstrumentImport.kindOf(f3))
        val fake = InstrumentImport.Decoder { data, ext ->
            assertEquals("ogg", ext)
            val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
            InstrumentImport.Pcm(22050, 1, ShortArray(data.size / 2) { bb.getShort(2 * it) })
        }
        val out = File(dir, "s-out.sf2")
        InstrumentImport.sf3ToSf2(f3, out, fake, dir)
        assertEquals(InstrumentImport.Kind.SF2, InstrumentImport.kindOf(out))
        val bank = Sf2Bank.load(out)
        val z = bank.presets[0].zones[0]
        assertEquals(3000, z.end - z.start); assertEquals(z.start + 500, z.loopStart); assertEquals(z.start + 2500, z.loopEnd)
        assertEquals("the decoder's rate", 22050, z.sampleRate)
        assertEquals(pcm[777] / 32768f, bank.sample(z.start + 777), 1e-6f)
    }
}
