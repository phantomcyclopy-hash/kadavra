package com.kadavra.guide

import com.kadavra.engine.EngineCatalog

/**
 * F9.4 (0.49.0): the user manual, made from what the app itself knows — every module's role, its pages (main or advanced)
 * and every control's description — so it never falls behind the app. Shown in the app (?) and kept as docs/MANUAL.md.
 */
object Manual {
    /** The manual of one module, in Markdown (empty when the module has no guide). */
    fun module(id: String): String {
        val e = EngineCatalog.all.firstOrNull { it.id == id } ?: return ""
        val g = ModuleGuides.of(id) ?: return ""
        val sb = StringBuilder()
        sb.append("## ").append(e.name).append("\n\n")
        sb.append(g.role.ifBlank { e.description.replaceFirstChar { it.uppercase() } + "." }).append("\n\n")
        for ((name, p) in g.pages) {
            sb.append("### ").append(name).append(if (p.tier == Tier.ADVANCED) " (advanced)" else "").append("\n\n")
            sb.append(p.summary).append("\n\n")
        }
        val controls = g.paramLabels.sorted().mapNotNull { l -> g.param(l)?.let { l to it } }
        if (controls.isNotEmpty()) {
            sb.append("### Controls\n\n")
            for ((l, d) in controls) sb.append("- **").append(l).append("**: ").append(d).append("\n")
            sb.append("\n")
        }
        return sb.toString()
    }

    /** The whole manual. */
    fun all(version: String): String {
        val sb = StringBuilder()
        sb.append(TITLE.replace("{v}", version)).append("\n\n")
        sb.append("Made from the app's own descriptions of its modules, pages and controls. In the app: ? in a module's panel.\n\n")
        sb.append(INTRO).append("\n\n")
        for (e in EngineCatalog.all.filter { it.implemented }) module(e.id).takeIf { it.isNotEmpty() }?.let { sb.append(it) }
        return sb.toString()
    }

    /** 1.5.4: the whole manual in a language ("en", "pt", "fr"…); blocks with no translation stay in English. */
    fun all(version: String, lang: String): String =
        if (lang == "en") all(version) else localize(all("{v}"), lang).replace("{v}", version)

    /** 1.5.4: one module's manual in a language. */
    fun module(id: String, lang: String): String = if (lang == "en") module(id) else localize(module(id), lang)

    private const val TITLE = "# Kadavra — manual (v{v})"

    /**
     * 1.5.4: the manual's blocks — a heading, a list item (with the lines that continue it) or a paragraph — each on one
     * line; "" where the text had a blank line. Translations are kept per block, keyed by [key].
     */
    fun blocks(md: String): List<String> {
        val out = ArrayList<String>()
        var cur: StringBuilder? = null
        fun flush() { cur?.let { out.add(it.toString()) }; cur = null }
        for (raw in md.lines()) {
            val l = raw.trimEnd()
            when {
                l.isBlank() -> { flush(); if (out.lastOrNull() != "") out.add("") }
                l.startsWith("#") || l.startsWith("- ") -> { flush(); cur = StringBuilder(l.trim()) }
                cur != null -> cur!!.append(' ').append(l.trim())
                else -> cur = StringBuilder(l.trim())
            }
            if (l.startsWith("#")) flush()
        }
        flush()
        return out
    }

    /** The key of a block: the CRC-32 of its English text, as eight hex digits. */
    fun key(block: String): String {
        val c = java.util.zip.CRC32(); c.update(block.toByteArray(Charsets.UTF_8))
        return "%08x".format(c.value)
    }

    private val tables = HashMap<String, Map<String, String>>()
    private fun table(lang: String): Map<String, String> = synchronized(tables) {
        tables.getOrPut(lang) {
            WordTables.text("manual-$lang").lineSequence().mapNotNull { l ->
                val i = l.indexOf('|'); if (i == 8) l.substring(0, 8) to l.substring(9) else null
            }.toMap()
        }
    }

    /** How many of [md]'s blocks [lang] translates, and how many there are. */
    fun coverage(md: String, lang: String): Pair<Int, Int> {
        val t = table(lang); val b = blocks(md).filter { it.isNotEmpty() }
        return b.count { key(it) in t } to b.size
    }

    /** [md] with every block [lang] translates replaced by its translation. */
    fun localize(md: String, lang: String): String {
        val t = table(lang)
        return blocks(md).joinToString("\n") { b -> if (b.isEmpty()) "" else t[key(b)] ?: b }
    }

    private val INTRO = """
## Getting around

- **Tracks** sit along the top: add one (+), choose its kind — Kadavra (audio and its modules), Lambda (noise, drones,
  pictures), Sapphire (composition). The selected track's session decides which modules the panel offers.
- **The arpeggiator** (1.18.0): in a channel, **+ Add** → Arpeggiator. On top, what it plays over two bars; **Start from…** has ready ones, **Surprise me** makes one by chance. **NOTES**: the order, the rate, the octaves, the length, when it starts again. **STEPS**: a pattern of up to 32 steps — tap one to choose it, again to silence it, draw across them for velocities; each has its note, octave, semitones, roll, chance and length, or ties to the one before. **RHYTHM**: hits spread evenly over steps, chance, swing, rolls. **PITCH**: climbing at each cycle, a second voice, the song's scale. **FEEL**: velocities, accents, strum, loose time. The keyboard plays it live while keys are held; **≡ → Print it into notes** writes it.
- **Big songs** (1.18.0): channels and effects are prepared in the background; when a sound or an effect does not fit in the phone's memory it is left out and said. If Android closes the app, the next start says why.
- **The needle and the keyboard** (1.17.2): touch or drag the Tracker's bar numbers to put the needle where the song should play from; in landscape the channel's keyboard folds to its bar (⌨ Keys) and also comes with an effect open; a song plays to its end even with markers left on Kadavra's timeline.
- **Keys and velocity** (1.17.1): the piano roll's keys at the left are played — a key sounds while held, a slide plays the keys it crosses; a note drawn keeps the velocity of the last note placed, tapped or changed, as it keeps its length.
- **Modules** are chosen with ‹ › at the top. Everything is in sight (1.17): the page tabs wrap into lines, and a page
  shows all its groups, one under the other, a thin line between them. The panel scrolls when it is taller than the screen. No tips cover the screen (0.75): when in doubt, the **?** — at the top of each module,
  and in Sapphire's top row — opens this manual. A double tap on a slider puts it back to its default, and while one is dragged its value floats above it (with "fine" when the
  finger moved away from the slider for finer steps).
- **The waveform** (0.77) is where audio is edited. **Tap**: the playhead goes there. **Drag** with one finger: pan;
  two fingers: zoom. **Long press a region**: it is selected — drag its **edges** to trim it, its round **fade handles**
  (top corners) to set its fades, or **long press and drag** its body to move it; edges snap to other edges, the
  playhead and the markers. **Long press and drag** anywhere else: a time selection, whose **edges** can be dragged too.
  Dragging an edge or a fade with the finger moved above or below the row is finer (and does not snap). The keys above
  the waveform follow what is selected — a region (split, duplicate, reverse, gain, delete…), a time selection (fade in,
  fade out, silence, crop, trim, copy, cut, paste, delete, loop, normalise; all of Twilight is its own module) — and **⋯**
  shows every key. Undo ↶ and Redo ↷ are always there; scrubbing is switched in the ⚙.
- **In Sapphire** (0.78) **Undo** ↶ and **Redo** ↷ are always in the top row: in the Tracker, the piano roll, a channel,
  the master. A channel's screen has a **keyboard** at the bottom (**⌨ Keys** opens or folds it; remembered): several fingers play chords, a finger sliding across
  plays each key it passes; − and + change the octave, Vel how hard it plays. It plays through the channel's instrument,
  effects and the master, so a change is heard at once. In the piano roll, one selected note has its own length dot; with
  several, one dot at the selection's lower right shows their common length (or "mixed") and changes them all; the ring
  at its upper right stretches them in proportion.
- **Playing** (0.81): the key beside the transport says how playback reads — **→ Forward** keeps going past the end
  until you stop, **↺ Loop** goes back to where play started when the content (or the end marker) ends. ⟳ still loops
  between the markers.
- **The Tracker's heads** (0.81) have **S** (solo: only soloed channels sound) and **M** (mute) — since 0.86 two round
  keys of light frosted glass, lit in their colour when on; across, the scope fills the head's lower half. A channel's
  screen has S beside M. In the piano roll, a drag anywhere in a selection's box moves every selected note.
- **The master's column** (0.84) is the Tracker's first — at the left (down) or the top (across), as wide as a channel:
  its name and its scope; tap its head for its screen. It is not a channel, so it cannot be moved or removed, and
  channels dragged onto it land first after it.
- **The master's automation, in blocks** (0.85): the master's own column holds the blocks of its volume — the mix
  (0.86). A tap on an empty place of it: + Block here (four beats, at the level there), or + Automation row for the
  tempo or its effects, in rows (AUTO M) beside it, as a channel's. Tap a block to select it, again to draw it; drag it
  along; hold it for Edit, Length, Delete. Blocks of a row cannot overlap; outside them the curve holds. A song with
  master curves from before gets one block per curve, over its points (the same sound).
- **A new song starts with no channels** (0.87): the Tracker's **+** adds what the song needs, one at a time — a block
  (on a new instrument channel, at the playhead), audio (a new audio channel), an empty channel, a mix block on the
  master, or a master automation row. Heads show a brief name: the channel's own, or its number and what it plays.
- **The master works as a channel** (0.87): a tap on an empty place of it gives the same small menu — + Block (the mix
  in its column; the row's in a row), + Automation (the tempo, its effects), Paste; a hold and a move marks its blocks
  with the channels' (moved, copied, deleted together); a selected block has a length dot at its end.
- **The view** (0.87): More… → View: follows the needle (only while the song plays; a finger on the grid pauses it for
  a moment) or stays where you leave it. A tap on a block, a selection or an edit never moves it, in the Tracker or in
  the piano roll. Names near the edge run on under its dissolving side instead of breaking into a column of letters.
- **A channel's column is all its blocks'** (0.85): the narrow volume strip at its right is gone. A channel's volume is
  automated as anything else: + Automation → Mix → Volume, in its own row.
- **Add forward / Add backward** (0.85): a channel's menu (hold its head, or its screen's ≡) adds an empty channel right
  after it (to its right, or under it across) or right before it.
- **A note's options** (0.85): Copy, Delete, Snap, More… show when a note is held, or for a group of two or more notes —
  not when a note is drawn or tapped. They float clear of the group's stretch ring and length dot.
- **Marking blocks** (0.84): hold on the Tracker's grid and move the finger: the blocks it passes over are marked
  together (a block already selected joins them) and a light box surrounds them. A drag anywhere in that box moves them
  all, in time and across channels (automation blocks keep their row). Their pills (0.86): **Copy** (as they are
  placed), **Delete**, **Done**; an empty place's quick menu then has **Paste**: the first block there, the lowest channel
  that one, the others where they sat. A tap on an empty place lets them go; a tap on a block selects it alone. Held
  still and lifted, a block still opens its menu, an empty place its quick menu.
- **Drawing while playing** (0.84): while the song plays, notes drawn or moved in the piano roll are silent (they sound
  when the needle reaches them); stopped, one guide note sounds at a time as a note is dragged up or down. **↺ Loop**
  goes back as soon as the last block ends; started in the silence after it, that silence is played out once first.
- **Sapphire channels** start empty. Tap a channel's head in the Tracker for its screen and **+ Add** modules: instruments
  (Kadavra Console, oscillator, FM synth, plucked string, sampler, SoundFont, drum machine, modular patch), the
  arpeggiator, effects. Every module joins
  the sound at its place, top to bottom, and nothing is replaced: an effect works on what comes before it, so in
  oscillator → Wagner → oscillator the second oscillator is dry. Drag a box to reorder; its ≡ copies (paste on any
  channel with + Add), duplicates or removes it.
- **Kadavra Console** (0.63): + Add → Kadavra Console — the app's own sound bank, round and soft, at a console's
  32 kHz: the 128 General MIDI instruments by family (piano, chromatic percussion, organ, guitar, bass, strings,
  ensemble, brass, reed, pipe, synth lead, pad and effects, ethnic, percussive, sound effects), the Kadavra voices
  (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky
  Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) and three kits on the General MIDI drum map
  (Console, Bossa with brushes, cross-stick and surdo, Aero with water drops and glass). It plays as a SoundFont module
  (envelope, tone, level). It is in the bank's SoundFont list too. Credits: piano, Salamander Grand Piano V3 by
  Alexander Holm (CC-BY 3.0); strings, brass, woodwinds and upright piano, VSCO 2 Community Edition by Versilian Studios
  (CC0); mallets, harp, harpsichord, sax, kalimba and percussion, VCSL (CC0); the rest synthesized by Kadavra.
- **Console Bank 2** (0.82): the instruments answer the touch. The piano has four recorded dynamics, the struck and
  plucked instruments a softer, darker strike, the recordings their soft and loud takes: play softly and the sound
  changes, not only its level. Strings, brass and woodwinds are recordings now. Telephone rings while held; the old
  one is Console Chirp. At full velocity every other instrument sounds as before, and songs made with the first bank
  keep it.
- **Automation channels** (0.64): in the Tracker, + Automation (a tap on an empty place) adds an automation channel
  beside the channel, as wide as a channel, for one of its parameters; its head says AUTO and what it moves, and a
  translucent line marks the parameter's default value. Its blocks show their curve; Edit opens it to draw: with
  **✎ Draw** on, a finger drawn across makes the curve, point joined to point by straight lines (a zigzag that follows
  the finger, never steps; what it passes over is replaced), two fingers move and zoom; **✋ Move** scrolls with one
  finger as before. A tap adds a point, a drag moves one, a hold changes its shape (step, line, curves); the default
  value shows as a translucent line across.
  Since 0.83, an automated delay or reverb setting is worked out beside the playback, not inside it, so a moving
  lane does not risk a click; a render still applies it in place, the same every time.
- **The Tracker across** (0.66; in General since 1.2.0): General (the ⚙ on the bar) → TRACKER **⇅ Down** / **⇆ Across** — time left to
  right, the channels in rows, their heads on the left, bar numbers on top, automation channels as rows under their
  channel; notes and curves rise upwards. Everything works the same, turned; the choice is remembered.
- **Boot sound** (0.67–0.75): when the app opens, once it has loaded, Kadavra's sound plays and the logo comes alive in
  under a second — its plump, shining dots come from all around on the sound's hit, each alive on its own, circle in
  around the top left faster and faster, then gather into the logo with a light recoil, their shine fading,
  where the logo is born; the screen behind sharpens from a blur. Timed by the sound itself (not when the screen
  turns). The Manual's **Boot sound** key turns it off or on. The logo's dots are faintly pearly, with no shadow (0.74).
- **The bank of sounds**: SoundFonts and samples you import stay in the app for every song (+ Add → SoundFont or
  Sampler lists them, with Import). A SoundFont module shows its preset large (‹ ›, Presets… with a search) and has its
  own envelope, tone and level; "Keep in bank" keeps a module with its settings. A song copies what it uses.
- **Other instrument formats** (0.61): Import… in the SoundFont list takes a .sf2, an **.sf3** (its compressed samples
  decoded) or a **.zip** (or .dslibrary) of **SFZ** or **DecentSampler** instruments with their samples — each becomes a
  preset of one SoundFont in the bank: key and velocity zones, root keys, tuning, volume, pan, loops and the volume
  envelope are kept (not filters, modulation, release triggers or keyswitches; of round robins, the first).
- **The sampler**: + Add → Sampler takes a sample from the bank, any audio file (WAV, MP3, FLAC, OGG…) or a track at the
  playhead. On SAMPLE, drag S and E to keep a moment of it, L to loop it; Normalize, Find note (ROOT in tune), Reverse,
  fades, Slices (at the transients or equal, one per key), once or held, its own pitch or the keys'.
- **The drum machine**: + Add → Drum machine. PADS: 16 pads (tap one to hear and edit it), each a synthesized drum
  (kick, snare, clap, hats, toms, rim, cowbell, cymbal, clave, zap, noise, water drop, shaker) or a sample (bank, a track, any audio file),
  with tune, decay, level and pan; PAD: tone, snap, drive, choke group (the closed hat cuts the open one), reverse, a
  sample's start and end; KIT: Boom, Punch, Synthwave, Bossa (felt kick, cross-stick, brush, shaker, surdo, agogô,
  triangle, pandeiro; a little swing), Aero (round kick, snap, water drops, bubble, glass, chime, shimmer), Crushed, Lo-fi, Trap, Techno. STEPS: a grid of the pads over the channel's block (+ 1 bar
  makes one): tap a step on or off, hold it to edit it — velocity, chance, ratchet (the hit repeated inside the step,
  its pitch and velocity rolling), grid (1/8, 1/16, 1/32, triplets), swing, fill a pad (every step, off-beats, beats…).
  The steps are ordinary notes: the Tracker and the piano roll show them too. A step can play its pad **backwards**
  (REVERSE; the keys an octave and a third above the pads, 52–67, play them backwards).
- **Breaks**: KIT → Slice a break… — a loop (from the bank, a track at the playhead, or any audio file) cut at its hits or
  into 8 or 16 equal slices onto the pads (they cut each other), tuned so it lasts 1, 2 or 4 bars at the song's tempo, and
  its own order written into a new block, ready to be rearranged, rolled and reversed.
- **Stutter** (+ Add → Breaks & dirt): a beat repeat — every beat, 2 beats, bar…, from WHERE for HOW LONG, a slice of
  GRID (1/4 to 1/64, triplets) is caught and repeated, each repeat FADEd and PITCHed further, backwards if asked, with a
  CHANCE decided the same way every time. **Crusher**: drive into a shape (soft, hard, fold, rectify), sample rate, bits,
  tone, output. Both work on tracks, buses and the master too, on the song's beat.
- **Synthwave** (0.62): + Add → **FM synth** (two operators: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — electric
  pianos, bells, basses), oscillators with up to 7 unison voices (a supersaw); effects **Chorus** (modes I, II, I+II or
  free) and **Pump** (the level ducks on every beat, 1/8, 1/2 or bar and comes back along a curve: sidechain pumping in
  time with the song).
- **Deeper modules, no presets** (0.65): sounds are built, not picked — + Add offers modules only.
  **Plucked string** (Karplus–Strong): BRIGHTNESS (felt to pick), RING (seconds to fade at middle C; low notes ring
  longer), POSITION (near the bridge thin, the middle round); with the envelope, filter, LFOs and modulation of any
  module — guitars, harps, kotos, basses, plucked bells. Every oscillator, FM and plucked module has a **FORMANT** filter
  mode (three vowel resonances: the cutoff slider becomes VOWEL, u o a e i, and moves with the filter envelope, LFOs and
  modulation — talking basses, choirs, vowel sweeps) and **DRIVE** (saturation after the filter).
- **Everything in sight** (1.17.0): a module's pages and groups are all shown (no Show more); envelopes and LFOs are drawn as they sound, each beside its controls, every stage's time written under it.
- **Steadier on the phone** (1.16.4): the audio threads tell Android how long each block may take, so the system keeps them fast enough (Android 12 and newer); the diagnostic shows whether it did, and which kind of build it measured.
- **Organism** (1.16.3): a modulation source that senses what it hears as Lambda's Biology does — energy, brightness or activity — against what it has heard lately, so it follows the mix; MOOD sets how slowly, and it breathes a little on its own.
- **A picture as a score** (1.16.2): tap an empty place of a channel → Picture… → Steps (lit cells as sixteenth-note steps of a major scale, the bottom lowest) or Chords (its colours as a chord a bar): a new block of notes, to play with any instrument and edit like any other.
- **Takes** (1.16.1): the song page's TAKE gives another performance of the same song — the notes' chances, the arpeggios and every modulator's randomness drawn anew; back to 0 is the song as it was made.
- **Bake** (1.16.0): in an effect's MOD tab, Bake writes what moves a control into an automation row over the whole song — the same values the modulation gives while playing — and takes the modulation away, so it can be drawn on by hand; only what needs no sound can be baked. Every control a modulation can move can now be automated too.
- **Ready before it is played** (1.15.1): a few seconds after the app opens, every effect and instrument is played once in silence on copies, so the phone has compiled their code before you use them — no stutter the first time; the benchmark shows each case's slowest block after its first second.
- **Per-note pressure and timbre** (1.15.0): two route sources of the layer synth, each note's own — pressure (MPE, aftertouch) and timbre (MPE's CC 74, sliding along the key) — so pressing or sliding moves only that note's filter, level or shape.
- **Faster distortion and modular synth** (1.14.1): oversampled distortion, the instruments' pitches and CINDY's modulated filter take far less processor — the same sound, sample for sample.
- **Faster instruments** (1.14.0): the layer synth's sources each run as their own compiled routine — the same sound, a fraction of the processor; the benchmark in Settings → Diagnostics now measures the effects and instruments added since 1.7 too.
- **Velazquez as an instrument** (1.13.5): + Add → Velazquez reads a picture into a wavetable — each vertical strip a cycle, its light at a height the harmonic there (low at the bottom), a black strip silent — and plays it from left to right and back under the keys; in the wavetable editor, Picture… fills a table's frames the same way.
- **Guglielmo as an instrument** (1.13.4): + Add → Guglielmo plays its noise and drone from the keys — each note its own resonant bank on its partials (MODES, RESONANCE, STRETCH, COLOR) and its own wall of detuned oscillators (WALL, SPREAD), its own chaos bending the bank (CHAOS, SPEED); the SHAPE motion moves the resonance.
- **Mouton as an insert** (1.13.3): Mouton's stretch looks far ahead and cannot run live; + Add → Mouton is its live form — FREEZE holds every band of what comes in (its level and its own pitch) without end, SMEAR lets the bands trail and swell, SCATTER washes their phases out into the stretched sound of the Extreme mode, WIDTH sets the two sides apart, WINDOW trades sharpness in time for in pitch, BLEND mixes it with the channel.
- **Safo as an insert** (1.13.2): + Add → Safo puts a granular cloud on any channel — grains of the last 4 s that came in, set back by BACK, scattered by SPRAY, pitched by PITCH ± SPREAD, some backwards (REVERSE), panned at random; FEEDBACK makes grains of grains, FREEZE holds the last 4 s, BLEND mixes the cloud with the channel.
- **Charon's dynamic bands** (1.13.1): DYNAMIC lets a bell, shelf or tilt band move its boost with its own level — down to tame what gets loud (esses, boom), up to lift what plays — once the band goes over THRESH, all of it 12 dB over.
- **Wagner's colour** (1.13.0): SHIMMER feeds the tail back pitched by INTERVAL, so it climbs as it fades; GATE cuts the tail a set time after the sound falls under GATE AT; LOW CUT and HIGH CUT shape the tail alone.
- **Heisenberg spectral** (1.12.3): SPECTRAL delays every band of frequencies on its own. TILT sends the lows or the highs back last (in the middle, all together), SCATTER moves each band's time a little at random; FEEDBACK feeds every band, FREEZE holds them. Up to 2 s.
- **Heisenberg grains** (1.12.2): GRAINS turns the repeats into grains of the delayed sound — GRAIN SIZE, DENSITY, SPRAY (how far around the delay time), GRAIN PITCH (with feedback, every repeat climbs again) and REVERSE (the chance a grain plays backwards). With FREEZE, the grains read what the delay holds.
- **Heisenberg multiband** (1.12.1): MULTIBAND splits the distortion into lows, middle and highs at SPLIT LOW and SPLIT HIGH, each band with its own drive (DRIVE LOW, DRIVE MID, DRIVE HIGH): a dirty middle over a clean bass, or a crunchy low end under clear highs.
- **Heisenberg's loop** (1.12.0): FREQ SHIFT moves every repeat by a number of Hz (not semitones), so the repeats spiral up or down and turn metallic; DIFFUSION smears them, from clean echoes to a wash; with more than one tap, PATTERN places them evenly, rushing, dragging or swung.
- **Waveguides: blown reed and bowed string** (1.11.4): physical models that sound while the key is held — a tube blown through a reed (clarinet-like) or a string bowed. BREATH or BOW WEIGHT (the SHAPE motion moves it), NOISE (breath or rosin), TONE (how bright the ends reflect) and, for the string, POSITION (nearer the bridge is brighter). They play in tune over the keyboard.
- **Modal** (1.11.3): a struck body ringing in its own modes. BODY: bar, marimba, bell, plate, drum, glass or string. RING sets how long it rings, DAMPING how much sooner the higher modes die (the SHAPE motion moves it), HARDNESS the mallet (felt to metal; harder strikes are brighter), POSITION where it is struck (the middle leaves out the modes with a node there). A second strike adds to what still rings.
- **FM 4-op** (1.11.2): four sine operators connected by one of eight algorithms (ALGORITHM shows how), operator 4 feeding back into itself (FEEDBACK). OPERATOR steps through them; each has its RATIO, LEVEL (a carrier's loudness, a modulator's depth), DETUNE and envelope (ATTACK, DECAY, SUSTAIN). The SHAPE motion moves every depth together. High notes stay clean: what would pass the top of the spectrum is left out.
- **Additive** (1.11.1): an instrument or layer of up to 32 sine partials. TILT sets how fast their levels fall (0 all equal, 1 a saw, 2 a triangle; the SHAPE motion moves it), ODD / EVEN keeps the odd or the even ones, STRETCH spaces them wider as they rise (bells, pianos), HIGHS FADE lets the higher ones die first. The loudness stays the same as the tilt changes, and nothing passes what the pitch allows.
- **Phase distortion and wavefolder** (1.11.0): two more synth sources, as instruments or layers. **Phase distortion** bends a cosine's phase into a saw, a pulse or a resonant peak (WAVE), as far as SHAPE says; **the wavefolder** folds a sine back on itself (FOLD), off centre with SYMMETRY. The SHAPE motion moves either (its envelope gives the bright attack). Both keep their harmonics under what the pitch allows, so high notes stay clean.
- **Curve source** (1.10.3): a curve read from an image (column by column) or a video (frame by frame) moves any control. Pick what it reads — brightness, motion, saturation, hue, red, green, blue, detail or height (where the light sits) — and its range: as measured, or stretched to fill; the route's depth, offset and curve map it onto the control. It plays once a cycle: a video's own length to start with, any rate, or in time with the song.
- **Field instrument** (1.10.2): + Add → Field plays a seed's field as a wavetable — cycles read round a circle in the field at moments of its time — its position sweeping slowly, so the field streams under the keys; every synth control applies. Field… on any wavetable layer takes its frames from a new seed's field.
- **Field source** (1.10.1): Lambda's Field moves any control — the seed's field read along its path once a cycle, free or in time with the song. Seed gives a new field, FAMILY its kind (the seed's own or one of Lambda's six); the same seed always moves the same way.
- **Equation, Chaos and Automaton** (1.10.0): three more sources for any modulation. **Equation**: a formula you type, of t (seconds), p (its phase 0..1, free or in time), b (the song's beats), x (the level of what it hears, 0..1) and r (a random value each cycle), with + − × / % ^, parentheses, sin cos tan abs sqrt exp log floor ceil frac tanh sign tri min max pow atan2 step clamp, pi and e; the result is kept within −1..1, and a formula that cannot be read turns red and is not taken. **Chaos**: a path that never repeats (Lorenz's system); CHAOS sets how wild it is, and at 0 it settles. **Automaton**: a row of 16 cells grown by a rule (0–255) once per cycle; its middle cells give a stepped value; Rules lists the rules that keep growing.
- **MPE, pitch bend and aftertouch** (1.9.2): a MIDI keyboard's pitch wheel (±2 semitones) and aftertouch reach the synth the keys play; from an MPE controller each note has its own bend (48 semitones) and pressure (pressing harder swells it).
- **Duophonic and paraphonic** (1.9.1): an oscillator's VOICE → MODE offers *duophonic* (two voices; a note taken by a third comes back when that key is let go) and *paraphonic* (a note played while others are held joins their envelope where it is, without its own attack).
- **The synth hears the channel's modulators** (1.9.0): in an oscillator's MOD section a route's source can be *modulator 1* to *modulator 4* — the channel's Modulators box. One channel LFO gives every voice the same vibrato or filter sweep; another channel's level or attacks can close a filter on each hit.
- **The master's modulators; rings** (1.8.2): the master has + Add → *Modulator* too — shared by its effects ("LFO 1 · master") and lowering its VOLUME, hearing the whole mix or a channel. While a song plays, every moved control (∿) shows a ring on its slider: where the modulation has it now.
- **A channel's modulators** (1.8.1): + Add → *Modulator* gives the channel a **Modulators** box. Each modulator (an LFO, Random, Drift, or a sound's Level, Transients or Brightness) can lower the channel's **VOLUME** (a tremolo, a duck) and move its **PAN**; the channel's effects find it first in their MOD tab's + Modulation ("LFO 1 · channel"), so one modulator can move several controls in step.
- **Modulation across channels** (1.8.0): a Level, Transients or Brightness source in a MOD tab has *Hears* — its own sound, or another channel's: one channel's level, attacks or brightness move another channel's effect. Charon (each band's FREQ, BOOST, Q, and the OUTPUT) and Wagner (RT60, DAMP, DIFFUSION, MOD, WIDTH, MIX, EARLY) can be moved too; a moved control shows ∿.
- **Modulation** (1.7.0): an effect's **MOD** tab (Heisenberg, Chorus, Crusher, Tape delay, Pump). *+ Modulation* asks what moves it — an LFO, Random, Drift, or the Level, Transients or Brightness of the sound coming in — and which control; DEPTH sets how far (negative: the other way). An LFO, Random or Drift runs at its RATE or, with SYNC, in time with the song. Several modulations on one control add up; Remove gives the control back to its setting.
- **The view and the needle** (1.6.1): the Tracker and the piano roll stay where you leave them, even while playing. To keep the needle in view while playing, turn on ⚙ → Tracker → *Tracker: follow the needle* or *Piano roll: follow the needle* (or the roll's **Follow** key); each is remembered.
- **Rights and the Tracker** (1.6.0): ⚙ → **About** shows © 2026 Numinal (all rights reserved) and the fonts and sounds by others with their licences. Sapphire's Tracker runs **left to right** by default (⚙ → Tracker → Direction: ⇆ Left/Right first, ⇅ Up/Down).
- **The app's ID** (1.5.9): com.kadavra — on a phone with an earlier Kadavra it installs as a new app; export your projects from the old one and import them here.
- **Everything translated** (1.5.8): what each module you can add does, the messages and the history's steps, in every language; the dB numbers beside the waveform lined up.
- **Android 16** (1.5.7): Kadavra now targets Android 16, as Google Play asks; nothing changes in how it is used.
- **Themes and touch** (1.5.6): ⚙ → Screen → **Theme** — Kadavra, Negative, White, Celeste, Dorfic (the last three keep
  the colours of the dots and the meters); every tap lights the key it touches; **Animations** off: everything changes at
  once.
- **Display** (1.5.5): ⚙ → Screen → **Rotation** (Automatic: turns with the phone; Upright; Sideways) and **Theme**
  (Black, Dark grey, Light). ⚙ → **Safe area**: room kept clear at the top, bottom and sides, the camera's hole, the
  **Size** of the whole app and its **Corners**, squarer or rounder.
- **Eleven languages** (1.5.4): Gear → Language — English, Português, Español, Français, Русский, 中文, 日本語, 한국어,
  हिन्दी, বাংলা, العربية, اردو. The whole screen and this manual change with it. In the mixers the channels fade softly
  under the row above.
- **The gear by pages** (1.5.3): the studio's own settings first, then Screen, Language (English, Português, Español,
  日本語), Sound and Diagnostics. A key with several values opens a small list of them.
- **Steady playback** (1.5.2): the output starts with the buffer this phone needs and remembers it, so plays and
  resumes do not click; the master's limiter turns peaks down before they arrive, so nothing clips; the meters fall
  to nothing at a stop. A phone that still clicks: gear → **Steady output**.
- **Edge to edge** (1.5.1): sideways the window takes the whole screen and its rows of keys never slide (on a narrow
  screen they are drawn a little smaller). In Kadavra and Lambda each place has its own time and there is no M. In
  Sapphire's channel the keyboard shows while an instrument or the arpeggiator is open.
- **The window, tidied** (1.5.0): sideways the status sits beside the logo and the mixer runs the full height at the
  right. Kadavra's Import turns into Eject once the track has its audio. In Sapphire a channel opens with one compact
  row (menu, name, its scope, close) — its volume and pan are in the mixer; the master's row is at the mixer's top. With
  the Tracker left to right the grid's key is in its corner. The master has a limiter: loud mixes are turned down
  instead of clipping.
- **The landscape window** (1.4.0): sideways the app is one window — the mixer on its side at the right, a channel's
  keyboard at the bottom; ⚙ → Islands for the old columns. ⚙ → Language: Português, Español. Slides: the dot is where the
  glide arrives (sideways and up or down); two fingers sideways: the vibrato's attack.
- **Slides** (1.3.0): in the piano roll, Slide on a note, then ∿ to shape it — drag it, its dot, pinch for vibrato;
  hold a second note to connect. Two quick taps delete a note (General → NOTES). Full screen: ⚙ → Status bar.
- **One module at a time** (1.2.0): in a Sapphire channel tap a module's name to open it over the whole studio; the ˅ in its
  head (1.3.0) brings the rest back. LFO 1 is under ENVELOPE, LFO 2 under FILTER, each picture beside its controls (1.17): an envelope's stages as wide as their times ask, on a compressed scale so a short one still shows, each time written under it, the sustain dashed (it lasts as long as the key). Tap a note for its keys; hold empty space to mark where to
  paste. Automation draws with ✎ on. **Landscape** is in the ⚙.
- **Studios on their own** (1.1.0): each studio plays and exports by itself. **⚙** in every studio: export, scrubbing,
  the app's settings and diagnostics. **Process** puts its result in place; **Preview** plays it. **What to do** is behind
  the ?. In Sapphire an open channel's keyboard is at the bottom, in the mixer's place.
- **Kadavra 1.0** (1.0.0): the first complete version — everything above, together.
- **Effects** (0.99.5): **Dynamic EQ** (+ Add → EQ), **Tape delay** and **Convolver** (+ Add → Space), and Wagner's
  rooms Studio, Spring and Vast. The convolver is the heaviest effect: on a slower phone keep its LENGTH short.
- **More sounds** (0.99.4): twelve new instrument presets (‹ › on a layered instrument), drum kits Lo-fi, Trap and
  Techno, and VARIATION on a SoundFont (each note slightly different, for repeated notes that sound played).
- **Mixing tools** (0.99.3): **Multiband**, **De-esser** and **Transient** in + Add → Level. A **Compressor** or **Gate**
  on a channel can listen to another channel: tap **Key: self** on its box to choose (the kick ducking the bass). In the
  piano roll, ⋯ → **More edits…**: quantize (full or half way), swing, humanize, crescendo, velocities, reverse, invert,
  strum.
- **Keyboard and TalkBack** (0.99.2): with TalkBack, every key of a channel's keyboard is named as your finger finds it;
  a double tap plays it.
- **Low latency** (0.99.1): what you play is heard sooner — the output's buffer is as small as the phone allows. If
  playback clicks on your phone, turn on **Steady output** (Manual's keys): a bigger buffer, a little more delay.
- **Songs as .kdv files** (0.99): Sapphire → **Projects** keeps each song as a .kdv in **Documents/Kadavra/Projects**
  (allow it once): folders, save, open, rename, colour, move, duplicate, delete; **Import** songs or a folder of them;
  **Export** some or all, with the audio inside or without. Opening one finds its sounds in the app, your sample folders
  or the phone. **Sample folders** (General → Sample bank…): any folders of the phone with sounds, as many as you like.
- **Microphone and loop** (0.98): the **microphone** icon beside record records into the selected place; the **signal**
  icon in the bar lets you hear it. **Loop** comes back to the start when the last bar ends.
- **Field video** (0.97, Lambda): Export… → **Field video** makes an MP4 of the Field — the field moving, the point its
  sound reads, and that sound.
- **Console Bank 3** (0.96): the Kadavra Console has six more families of its own — **Experimental**, **Breakcore**,
  **Hyperpop**, **Dreamcore**, **Console era**, **Nostalgia** — and the **Breakcore**, **Hyperpop**, **Chip** and
  **Lo-fi** kits. Songs made before keep the bank they were made with.
- **Export sheet, master balance** (0.95): Kadavra's and Lambda's **Export…** asks WHAT, WHERE (the phone, Sapphire, a
  sample bank), RANGE and QUALITY, then **Export now**. In M, **M PAN** balances the studio's mix (Sapphire: MASTER PAN
  in its mixer). General → **CHANNEL HEADS**: Gain, Pan, Volume shown in the Tracker's heads.
- **Wavetable** and **Granular** (0.94): + Add → **Wavetable** — up to eight frames, each a cycle drawn with a finger
  or its harmonics' bars (additive); **POSITION** morphs between them (MOD → pulse width moves it); Shape…, Smooth,
  Drawn ↔ Harmonics, + Frame. + Add → **Granular** — a sample in grains: GRAIN POS (the line on the waveform), GRAIN
  SIZE, DENSITY, SPRAY, SCAN (0 freezes it), PITCH RAND, WIDTH; MOD → sample start moves the grains' place.
- **Field** and **Biology** (0.93, Lambda): Field turns a seed into a mathematical field, shown in its panel and heard
  with a **harmonic** or an **ensemble** voice — **free** (it glides for its length) or **to the tempo** (BARS, and a
  STEP that reads and strikes it on the grid). Biology grows a sound organism over the selected track: grains,
  resonant creatures and echoes that listen to it, from a strength AT START to one AT END along a CURVE.
- **Projects** (0.92): Sapphire's songs live in folders on the phone (Kadavra/Projects): **Save** (into its folder; it
  also saves itself a few seconds after each change), **Save as new…**, **Open**, **Rename** (the folder too), **Colour**,
  **+ New song**. Audio clips can be up to twenty minutes: past two they are read from the storage as they play.
- **Sapphire's mixer** (0.91): up to 64 channels at the bottom while Sapphire is open — each lit with its level, **M**
  and **S**; seven at once, the others sliding under the master. Hold a strip: **Mute all** or **Reset**. The column on
  the right is the selected channel's volume (or the master's, with M chosen); **Gain · Pan · Volume** opens its sliders.
  The studios are switched by the keys under the header (KADAVRA, SAPPHIRE, LAMBDA).
- **Three studios** (0.90): the header is fixed — Kadavra, Sapphire, Lambda — and a tap opens one where it was left.
  Each has its own seven places: the mixer's **1–7** (a tap opens a place; empty ones are darker) and **M**, the
  studio's mix with its own master. Kadavra and Lambda's **Export…** sends this audio, the mix or every audio to the
  phone, to Sapphire (a new audio channel) or to a sample bank. Sapphire keeps the projects.
- **General** (0.89): the ⚙ by the Tracker — the song's tempo, metre, rows per beat and scale; **Export…** (the song's mix,
  each channel, or MIDI; the bars; to a folder of the phone, to Kadavra, or to a sample bank; WAV 16, 24 or 32-bit
  float), **Import…**, **Sample banks…**. New channels come from the **+** after the last channel and the **+** on the line
  after the selected one. A block, a group or a note dragged to an edge carries the view along.
- **Sample banks** (0.89): folders of sounds on the phone, in a Kadavra folder chosen once. Each has a name (its folder's:
  renaming one renames the folder) and a colour. An audio channel's + Audio: **Import audio** (straight in), **Import to
  sample bank**, **Import from sample bank** (New brings a file in and keeps it there).
- **Motion** (0.88; its section left in 1.1.0 — the sounds keep their motions, MOD moves parameters): an oscillator, FM or plucked layer's **MOTION** section has a tab per parameter — VOL, CUT, RES,
  PITCH, PAN, PW, RESO — each with an **Envelope** (delay, attack, hold, decay, sustain, release, amount in the
  parameter's units) and an **LFO** (shape — sine, triangle, saw, square, random, drift, ramp — speed or tempo, delay,
  attack, amount, global: all notes on one LFO, or each its own). The graph draws it moving; a • marks tabs that move.
  SOURCE → **+ Wave** puts up to three more waves under the layer (shape, interval, fine, level), all under its
  envelopes and filter. FILTER → **RESONATOR**: a comb tuned to the note (ratio, semitones, ring, damp). The sound's
  head has **+ Layer** for a layer of its own scheme.
- **Audio channels**: + Channel → Audio channel (or + Add on an empty channel → Audio channel). Its clips are audio, no
  notes: **● Rec** records the microphone from the playhead while the song plays (use headphones), or bring audio from the
  bank, a Kadavra track, or any file (Import…); in the Tracker, an empty place of the channel offers + Audio there. A clip
  moves and resizes like a block. On the channel's screen: GAIN, PITCH, MODE — **tape** (its own speed; pitch moves it) or
  **warp** (stretched to the clip: it follows the tempo and the grid, pitch apart; FIT to 1–16 bars), LENGTH as it lasts,
  START in the file, fades, REVERSE, LOOP. Effects and automation as on any channel.
- **Ratchets on any note**: RATCHET, ROLL PITCH and ROLL VELOCITY are on the NOTE page (and the drum grid's step).
- **What to do** (behind the ?) lists things to do ("stretch a sound", "clean noise", "make a drone", "write a song") and
  opens the studio and module that do them.
- **Process** renders the module over the track (or a range) and puts the result in place (Undo takes it back);
  **Preview** plays a short part.
- **Import/Export**: WAV, FLAC or Opus; sample rate, dither, mono, tags and mastering under **Options**; every rendered
  export is measured and read back.
- **Each place on its own**: in Kadavra and Lambda each place is heard and seen on its own time (1.5.1: no M); the
  meters are under **Meters**.
- **Privacy**: Kadavra has no internet access and collects nothing; projects and recordings stay on the phone.
""".trimIndent()
}
