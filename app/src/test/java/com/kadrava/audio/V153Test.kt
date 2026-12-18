package com.kadrava.audio

import com.kadrava.audio.dsp.SampleFormat
import com.kadrava.audio.guide.Words
import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.session.StreamedPcmSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.3: the loop no longer starves the streamer; Japanese; every module setting translated; lists instead of cycles. */
class V153Test {
    private fun src(rel: String): String =
        listOf(java.io.File("src/main/java/com/kadrava/audio/$rel"), java.io.File("app/src/main/java/com/kadrava/audio/$rel")).first { it.exists() }.readText()

    private fun file(frames: Int): java.io.File {
        val f = java.io.File.createTempFile("kv153", ".pcm"); f.deleteOnExit()
        val bb = java.nio.ByteBuffer.allocate(frames * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        repeat(frames) { bb.putShort(((it % 300) + 1).toShort()) }
        f.writeBytes(bb.array()); return f
    }

    @Test fun theLoopStartNoLongerTakesThePlayPositionsSlots() {
        // 12 slots of 1000 frames; the loop start (window 1) at 0, the play position (window 0) right where its chunks fall on the
        // loop start's slots (12 000): until 1.5.2 the two took the slots from each other on every round and the audio read silence
        val s = StreamedPcmSource(file(60_000), 44100, 1, SampleFormat.PCM16, chunkFrames = 1000, slots = 12)
        var loads = 0L
        for (pos in 0L until 40_000L step 500L) {
            s.want(0, pos, pos + 3000); s.want(1, 0, 2000)
            repeat(4) { s.feedOnce() }
            assertTrue("the play position is ready at $pos", s.isReady(pos, pos + 3000))
            assertTrue("the loop start stays ready at $pos", s.isReady(0, 2000))
            val out = FloatArray(500)
            s.read(pos, 500, out)
            assertTrue("no silence read at $pos", out.all { it != 0f })
            loads = s.loads.get()
        }
        assertEquals("no misses", 0L, s.misses.get())
        assertTrue("no thrashing ($loads loads)", loads < 60)
    }

    @Test fun japaneseIsOffered() {
        assertTrue(Words.NAMES.any { it.first == "ja" && it.second == "日本語" })
        assertEquals("タスク", Words.t("ja", "Jobs"))
        assertEquals("アタック", Words.t("ja", "ATTACK"))
        assertEquals("モード", Words.t("ja", "MODE"))
        assertEquals("ゲイン · パン · ボリューム", Words.t("ja", "Gain · Pan · Volume"))
    }

    @Test fun theModulesSettingsAreTranslated() {
        assertEquals("MODO", Words.t("pt", "MODE"))
        assertEquals("JANELA", Words.t("pt", "WINDOW"))
        assertEquals("SEMENTE", Words.t("pt", "SEED"))
        assertEquals("VENTANA", Words.t("es", "WINDOW"))
        assertEquals("Extremo", Words.t("pt", "Extreme"))
        assertEquals("Ligado", Words.t("pt", "On"))
        // every label and value of every module's settings, in every language — names, notes and acronyms apart
        val words = java.util.TreeSet<String>()
        fun add(ps: List<ParamSpec>) { for (p in ps) { words.add(p.label); words.add(p.offText); p.choices?.let { words.addAll(it) } } }
        for (m in com.kadrava.audio.param.ParamRegistry.all) add(m.specs)
        for (o in com.kadrava.audio.twilight.TwilightOps.all) { add(o.specs); words.add(o.label) }
        for (d in com.kadrava.audio.cindy.CindyModules.all) { add(d.params); words.add(d.label) }
        val kept = setOf("Blackman-Harris", "Hénon", "Lorenz", "Rössler", "field", "BPM → BPM")
        fun asIs(w: String): Boolean {
            val letters = w.filter { it.isLetter() }
            return w in kept || letters.length <= 4 && letters.none { it.isLowerCase() } || Regex("^[0-9/x .TzH]+$").matches(w) || Regex("^[A-Z][<>][A-Z]$").matches(w)
        }
        val missing = words.filter { w -> w.any { it.isLetter() } && !asIs(w) && listOf("pt", "es", "ja").all { Words.t(it, w) == w } }
        assertTrue("untranslated: $missing", missing.isEmpty())
    }

    @Test fun noKeyGoesRoundAnyMore() {
        val es = src("ui/EngineSpecs.kt")
        assertTrue("a module's choice opens a list", es.contains("vm.pick(s.label, (s.min.toInt()..s.max.toInt()).map { s.format(it.toDouble()) }"))
        for ((f, gone) in listOf(
            "ui/TwilightPanel.kt" to "tv.cycleMask()", "ui/TwilightPanel.kt" to "tv.cycleView()", "ui/TwilightPanel.kt" to "nextOp(page, ids)",
            "ui/CindyPanel.kt" to "c::cycleMode", "ui/PreviewKeyboard.kt" to "(velIdx + 1) % VELOCITIES.size",
            "ui/RoutingSheet.kt" to "vm.routing.cycleKey(", "ui/RoutingSheet.kt" to "vm.routing.cycleOutput()", "ui/RoutingSheet.kt" to "vm.routing.cycleMode(",
            "ui/SapphireEditors.kt" to "{ sp.cyclePointShape(u.point) }", "ui/MetersSheet.kt" to "% sizes.size", "ui/SapphireView.kt" to "(u.step + 1) % 9",
            "ui/SapphirePanel.kt" to "sp.cycleFx(", "ui/StudioPanels.kt" to "vm.regions::cycleFadeIn", "ui/StudioPanels.kt" to "vm.regions::cycleStep",
            "ui/StudioPanels.kt" to "vm.tempo::cycleSessionRate", "ui/EngineSpecs.kt" to "(ui.velShow + 1) %", "ui/EngineSpecs.kt" to "{ vm.modules.mergeNextSel() }",
        )) assertFalse("$f still goes round: $gone", src(f).contains(gone))
        assertTrue("a small list", src("ui/WorkstationScreen.kt").contains("PICKER_MAX_W"))
    }

    @Test fun theGearByPages() {
        val g = src("ui/GearPages.kt")
        for (p in listOf("\"Screen\"", "\"Language\"", "\"Sound\"", "\"Diagnostics\"")) assertTrue(p, g.contains("GearPage($p"))
        assertFalse("no APP row any more", src("ui/GuideSheets.kt").contains("SettingsBand(\"APP\")") || src("ui/SapphireGeneral.kt").contains("Band(\"APP\")"))
        val sg = src("ui/SapphireGeneral.kt")
        for (p in listOf("\"Song\"", "\"Tracker\"", "\"Files\"")) assertTrue(p, sg.contains("GearPage($p"))
    }

    @Test fun aWindowUnderAnotherIsBlurred() {
        val ws = src("ui/WorkstationScreen.kt")
        assertTrue(ws.contains("private fun UnderLayer(") && ws.contains("UnderLayer(pickerUp || i < hostSheets.size - 1)"))
        assertTrue("the ? at the end of Sapphire's top row", ws.contains("if (sapphireHere) AeroButton(\"Manual: Sapphire, its Tracker and every module\""))
    }
}
