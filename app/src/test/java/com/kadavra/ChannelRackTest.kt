package com.kadavra

import com.kadavra.cindy.ArpMode
import com.kadavra.cindy.ArpSettings
import com.kadavra.cindy.ChannelRack
import com.kadavra.cindy.ChannelRack.Action
import com.kadavra.cindy.ChannelRack.BoxKind
import com.kadavra.cindy.ChannelRack.Section
import com.kadavra.cindy.SChannel
import com.kadavra.cindy.SMaster
import com.kadavra.cindy.SSong
import com.kadavra.cindy.SongEdits
import com.kadavra.cindy.TrackerChannel
import com.kadavra.cindy.TrackerInstrument
import com.kadavra.session.InsertKind
import com.kadavra.session.InsertSlot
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
            SChannel(),                                       // per note (an older channel), no arpeggiator, no effects: empty
            SChannel(fx = listOf(InsertSlot(1, InsertKind.CHARON))),
        ), master = SMaster(fx = listOf(InsertSlot(1, InsertKind.COMPRESSOR))))
        // 0.52.0: the arpeggiator first (it shapes the notes), then the chain in the order of the sound, with its places
        assertEquals(listOf(Triple(BoxKind.ARP, 0, -1), Triple(BoxKind.INSTRUMENT, 1, 0), Triple(BoxKind.FX, 0, 1), Triple(BoxKind.FX, 1, 2)),
            ChannelRack.boxes(full, 0).map { Triple(it.kind, it.index, it.pos) })
        assertTrue(ChannelRack.isEmpty(full, 1))
        assertEquals(listOf("FX:0"), ChannelRack.boxes(full, 2).map { it.key })
        assertEquals(listOf("FX:0"), ChannelRack.masterBoxes(full).map { it.key })
        assertEquals(emptyList<ChannelRack.Box>(), ChannelRack.boxes(full, 9))
        // an instrument index that no longer exists is no box
        assertTrue(ChannelRack.isEmpty(full.copy(channels = listOf(SChannel(instrument = 5))), 0))
        // a new channel added from the studio, and every channel of a new song, is empty
        val base = SSong()
        val added = SongEdits.addChannel(base, instrument = SChannel.NONE)
        assertEquals(base.channels.size + 1, added.channels.size)
        assertTrue(ChannelRack.isEmpty(added, base.channels.size))
        // 0.87.0: a new song has no channels; one added to it is empty
        val fresh0 = SongEdits.freshSong(com.kadavra.cindy.CindyExamples.basic)
        assertTrue(fresh0.channels.isEmpty())
        val fresh = SongEdits.addChannel(fresh0, instrument = SChannel.NONE)
        assertTrue(fresh.channels.indices.all { ChannelRack.isEmpty(fresh, it) })
        // osc + Wagner + osc: three boxes in that order
        var s = fresh
        s = SongEdits.addInstrumentModule(s, 0, TrackerInstrument("A")).first
        s = SongEdits.addFxModule(s, 0, InsertSlot(1, InsertKind.WAGNER))
        s = SongEdits.addInstrumentModule(s, 0, TrackerInstrument("B")).first
        assertEquals(listOf(BoxKind.INSTRUMENT, BoxKind.FX, BoxKind.INSTRUMENT), ChannelRack.boxes(s, 0).map { it.kind })
        assertEquals(listOf(0, 1, 2), ChannelRack.boxes(s, 0).map { it.pos })
    }

    @Test fun addOffersEverythingInSectionsInSignalOrder() {
        val s = SSong(instruments = two, channels = listOf(SChannel(instrument = 1)))
        val cat = ChannelRack.catalog(s, 0)
        // 0.59.0: Breaks & dirt (stutter, crusher) after the space effects
        // 0.62.0: Movement (chorus, pump)
        // 0.65.0: no preset sounds — modules only
        // 1.8.1: the channel's modulators, last
        assertEquals(listOf(Section.INSTRUMENT, Section.NOTE, Section.EQ, Section.LEVEL, Section.SPACE, Section.BREAKS, Section.COLOR, Section.MODULATION), cat.map { it.first })
        val ins = cat.first { it.first == Section.INSTRUMENT }.second
        // 0.52.0: new modules only — no layers, nothing "already in the song", nothing replaced
        // 0.58.0: the drum machine joins the instruments; 0.63.0: the Console Bank comes first
        // 0.65.0: the plucked string after FM; 0.94.0: the wavetable and the granulator after it
        assertEquals(listOf(Action.CONSOLE, Action.SAW, Action.FM, Action.FM4, Action.PLUCK, Action.MODAL, Action.REED, Action.BOW, Action.DRONE, Action.TABLE, Action.FIELD, Action.PICTURE, Action.PD, Action.FOLD, Action.ADD, Action.GRAIN, Action.SAMPLER, Action.SOUNDFONT, Action.DRUMS, Action.MODULAR), ins.map { it.action })
        assertTrue(cat.flatMap { it.second }.none { it.description.contains("replace") || it.label.startsWith("+") })
        assertTrue("no preset sounds offered", cat.flatMap { it.second }.none { it.description.startsWith("one module") || it.description.contains("modules, one per sound") })
        // something copied is offered first
        val withCopy = ChannelRack.catalog(s, 0, copied = "Wagner")
        assertEquals(Section.COPIED, withCopy.first().first)
        assertEquals(Action.PASTE, withCopy.first().second.single().action)
        // every audio effect, each once, in its section
        val fx = cat.flatMap { it.second }.filter { it.action == Action.FX }
        assertEquals(InsertKind.entries.map { it.ordinal }.toSet(), fx.map { it.arg }.toSet())
        for (k in InsertKind.entries) assertEquals(ChannelRack.sectionOf(k), fx.first { it.arg == k.ordinal }.section)
        // the master takes only effects
        // 1.8.2: the master has modulators too
        assertEquals(listOf(Section.EQ, Section.LEVEL, Section.SPACE, Section.BREAKS, Section.COLOR, Section.MODULATION), ChannelRack.catalog(s, -1).map { it.first })
    }

    @Test fun searchAndWhatCannotBeAdded() {
        val s = SSong(instruments = two, channels = listOf(SChannel(instrument = 0, arp = ArpSettings(mode = ArpMode.DOWN),
            fx = List(TrackerChannel.MAX_FX) { InsertSlot(it + 1, InsertKind.GATE, params = listOf(com.kadavra.session.PValue("x", 1.0))) })))
        assertEquals(listOf("Wagner", "Convolver"), ChannelRack.catalog(s, 0, "reverb").flatMap { it.second }.map { it.label })
        assertEquals(listOf("SoundFont"), ChannelRack.catalog(s, 0, "SF2").flatMap { it.second }.map { it.label })
        // 1.8.1: the modulator reads a sound's level: it is found too
        assertEquals(listOf("Dynamic EQ", "Compressor", "Gate", "Limiter", "Multiband", "De-esser", "Transient", "Modulator"), ChannelRack.catalog(s, 0, "level").flatMap { it.second }.map { it.label })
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
        // a channel holds four instrument modules at most
        var four = SongEdits.freshSong(com.kadavra.cindy.CindyExamples.basic)
        repeat(SChannel.MAX_INSTRUMENTS) { four = SongEdits.addInstrumentModule(four, 0, TrackerInstrument("i$it")).first }
        val news = ChannelRack.catalog(four, 0).flatMap { it.second }.filter { it.section == Section.INSTRUMENT }
        assertTrue(news.all { !it.enabled })
        assertTrue(news.filter { it.section == Section.INSTRUMENT }.all { it.note.contains("${SChannel.MAX_INSTRUMENTS}") })
        assertEquals(-1, SongEdits.addInstrumentModule(four, 0, TrackerInstrument("x")).second)
        // a song with 99 instruments in its store: no new one either
        val many = SSong(instruments = List(ChannelRack.MAX_INSTRUMENTS) { TrackerInstrument("i$it") }, channels = listOf(SChannel()))
        assertTrue(ChannelRack.catalog(many, 0).first().second.all { !it.enabled })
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
