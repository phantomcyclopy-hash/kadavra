package com.kadrava.audio

import com.kadrava.audio.cindy.ArpMode
import com.kadrava.audio.cindy.ArpSettings
import com.kadrava.audio.cindy.ChannelRack
import com.kadrava.audio.cindy.ChannelRack.Action
import com.kadrava.audio.cindy.ChannelRack.BoxKind
import com.kadrava.audio.cindy.ChannelRack.Section
import com.kadrava.audio.cindy.SChannel
import com.kadrava.audio.cindy.SMaster
import com.kadrava.audio.cindy.SSong
import com.kadrava.audio.cindy.SongEdits
import com.kadrava.audio.cindy.TrackerChannel
import com.kadrava.audio.cindy.TrackerInstrument
import com.kadrava.audio.session.InsertKind
import com.kadrava.audio.session.InsertSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.47.0 (F9.7): a Sapphire channel's screen — boxes in signal order, an empty start, and what "+ Add" offers. */
class ChannelRackTest {
    private val two = listOf(TrackerInstrument("Basic voice"), TrackerInstrument("Piano"))

    @Test fun boxesFollowTheSignalAndOnlyWhatIsThere() {
        val full = SSong(instruments = two, channels = listOf(
            SChannel(instrument = 1, arp = ArpSettings(mode = ArpMode.UP), fx = listOf(InsertSlot(1, InsertKind.WAGNER), InsertSlot(2, InsertKind.LIMITER))),
            SChannel(),                                       // per note, no arpeggiator, no effects: empty
            SChannel(fx = listOf(InsertSlot(1, InsertKind.CHARON))),
        ), master = SMaster(fx = listOf(InsertSlot(1, InsertKind.COMPRESSOR))))
        assertEquals(listOf(BoxKind.INSTRUMENT to 1, BoxKind.ARP to 0, BoxKind.FX to 0, BoxKind.FX to 1), ChannelRack.boxes(full, 0).map { it.kind to it.index })
        assertTrue(ChannelRack.isEmpty(full, 1))
        assertEquals(listOf("FX:0"), ChannelRack.boxes(full, 2).map { it.key })
        assertEquals(listOf("FX:0"), ChannelRack.masterBoxes(full).map { it.key })
        assertEquals(emptyList<ChannelRack.Box>(), ChannelRack.boxes(full, 9))
        // an instrument index that no longer exists is no box
        assertTrue(ChannelRack.isEmpty(full.copy(channels = listOf(SChannel(instrument = 5))), 0))
        // a new channel added from the studio is empty
        val base = SSong()
        val added = SongEdits.addChannel(base, instrument = -1)
        assertEquals(base.channels.size + 1, added.channels.size)
        assertTrue(ChannelRack.isEmpty(added, base.channels.size))
    }

    @Test fun addOffersEverythingInSectionsInSignalOrder() {
        val s = SSong(instruments = two, channels = listOf(SChannel(instrument = 1)))
        val cat = ChannelRack.catalog(s, 0)
        assertEquals(listOf(Section.INSTRUMENT, Section.NOTE, Section.EQ, Section.LEVEL, Section.SPACE), cat.map { it.first })
        val ins = cat.first { it.first == Section.INSTRUMENT }.second
        assertEquals(listOf(Action.SAW, Action.LAYERS, Action.SAMPLER, Action.SOUNDFONT, Action.MODULAR, Action.EXISTING, Action.EXISTING), ins.map { it.action })
        assertTrue(ins.first { it.action == Action.SAW }.description.contains("replaces"))
        assertEquals(listOf(false, true), ins.filter { it.action == Action.EXISTING }.map { it.current })
        assertEquals("02 Piano", ins.last().label)
        // every audio effect, each once, in its section
        val fx = cat.flatMap { it.second }.filter { it.action == Action.FX }
        assertEquals(InsertKind.entries.map { it.ordinal }.toSet(), fx.map { it.arg }.toSet())
        for (k in InsertKind.entries) assertEquals(ChannelRack.sectionOf(k), fx.first { it.arg == k.ordinal }.section)
        // the master takes only effects
        assertEquals(listOf(Section.EQ, Section.LEVEL, Section.SPACE), ChannelRack.catalog(s, -1).map { it.first })
    }

    @Test fun searchAndWhatCannotBeAdded() {
        val s = SSong(instruments = two, channels = listOf(SChannel(instrument = 0, arp = ArpSettings(mode = ArpMode.DOWN),
            fx = List(TrackerChannel.MAX_FX) { InsertSlot(it + 1, InsertKind.GATE, params = listOf(com.kadrava.audio.session.PValue("x", 1.0))) })))
        assertEquals(listOf("Wagner"), ChannelRack.catalog(s, 0, "reverb").flatMap { it.second }.map { it.label })
        assertEquals(listOf("SoundFont"), ChannelRack.catalog(s, 0, "SF2").flatMap { it.second }.map { it.label })
        assertEquals(listOf("Compressor", "Gate", "Limiter"), ChannelRack.catalog(s, 0, "level").flatMap { it.second }.map { it.label })
        assertEquals(listOf("Charon EQ"), ChannelRack.catalog(s, 0, "eq bands").flatMap { it.second }.map { it.label })
        assertTrue(ChannelRack.catalog(s, 0, "zzz").isEmpty())
        // effects full; the arpeggiator already there
        val all = ChannelRack.catalog(s, 0).flatMap { it.second }
        assertTrue(all.filter { it.action == Action.FX }.all { !it.enabled && it.note.contains("${TrackerChannel.MAX_FX}") })
        val arp = all.single { it.action == Action.ARP }
        assertFalse(arp.enabled); assertTrue(arp.current)
        // a bypassed, untouched effect slot can be reused, so adding stays possible
        val reusable = s.copy(channels = listOf(s.channels[0].copy(fx = s.channels[0].fx.mapIndexed { k, x -> if (k == 1) InsertSlot(2, InsertKind.GATE, bypass = true) else x })))
        assertTrue(ChannelRack.catalog(reusable, 0).flatMap { it.second }.filter { it.action == Action.FX }.all { it.enabled })
        // a song with 99 instruments: no new one
        val many = SSong(instruments = List(ChannelRack.MAX_INSTRUMENTS) { TrackerInstrument("i$it") }, channels = listOf(SChannel()))
        val news = ChannelRack.catalog(many, 0).first().second.filter { it.action != Action.EXISTING }
        assertTrue(news.all { !it.enabled && it.note.contains("99") })
        assertEquals(SongEdits.addInstrument(many, TrackerInstrument("x")).second, -1)
    }

    /** 0.51.0: a dragged effect lands where the finger shows, also among boxes of very different heights. */
    @Test fun aDraggedEffectLandsWhereItIsLetGo() {
        val h = listOf(100f, 400f, 60f, 200f)              // tops 0, 106, 512, 578 with a gap of 6
        val gap = 6f
        assertEquals(0, ChannelRack.landing(h, 0, 0f, gap))           // not moved
        assertEquals(0, ChannelRack.landing(h, 0, 200f, gap))         // centre 250: not yet past box 1's centre (306)
        assertEquals(1, ChannelRack.landing(h, 0, 260f, gap))         // centre 310: past it
        assertEquals(3, ChannelRack.landing(h, 0, 2000f, gap))        // to the end
        assertEquals(0, ChannelRack.landing(h, 3, -700f, gap))        // to the top
        assertEquals(2, ChannelRack.landing(h, 3, -300f, gap))        // centre 378: below boxes 0 and 1 (50, 306), above box 2 (542)
        assertEquals(3, ChannelRack.landing(h, 3, -100f, gap))        // centre 578: still below box 2's: stays last
        assertEquals(1, ChannelRack.landing(h, 2, -300f, gap))        // the small one, centre 242: below box 0 (50), above the tall box 1 (306)
        assertEquals(5, ChannelRack.landing(h, 5, 10f, gap))          // a box that is not there stays
    }
}
