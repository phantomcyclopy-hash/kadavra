# Kadavra — manual (v1.18.0)

Made from the app's own descriptions of its modules, pages and controls. In the app: ? in a module's panel.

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

## Mouton

Spectral time stretch: Extreme (smooth clouds, up to 100x) or Vocoder (attacks kept, freeze, smear, pitch).

### STRETCH

The mode, how much longer the sound becomes, and (Extreme) its window and seed or (Vocoder) pitch.

### VOCODER

The vocoder's analysis (FFT size, overlap, window), smear and the spectral freeze.

### SLICES (advanced)

Cuts the input into slices and reorders them before this module processes it (a pre-stage).

### Controls

- **ATTACKS**: Vocoder: attacks are kept as they are instead of being smeared by the stretch.
- **FACTOR**: How many slices the input is cut into before processing (2 to 512); they are reordered at random (seeded).
- **FFT**: Vocoder analysis size: larger = finer pitch, smoother pads; smaller = sharper timing. Auto: by the rate.
- **FREEZE**: Vocoder: holds the sound at FREEZE AT for this long (0 = no freeze); the rest plays as stretched.
- **FREEZE AT**: Where the spectral freeze holds: 0 = the start, 1 = the end of the material.
- **MODE**: Extreme: Paulstretch (smooth clouds, any length). Vocoder: a phase vocoder that keeps attacks, freeze, smear and pitch.
- **OVERLAP**: Vocoder overlap: 8× is smoother on long stretches, 4× is lighter.
- **PITCH**: Vocoder: shifts the pitch in semitones keeping the duration.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **SHAPE**: Vocoder window: Hann (default) or Blackman-Harris (cleaner separation of close partials).
- **SLICES**: Turns the slice pre-stage on or off. Off: the module processes the input as it is.
- **SMEAR**: Vocoder: smears the spectrum over time; higher = more washed, ghostly.
- **STRETCH**: Length factor, 1x to 100x. 8x turns 10 s into 80 s. Pitch stays the same; attacks dissolve into texture.
- **VARIATION**: How much the slice lengths differ: 0 = equal slices, 1 = lengths vary by up to ±90%.
- **WINDOW**: Analysis window, 0.05 to 1 s. Short windows keep more rhythm but sound grainy; long windows give smooth, blurred drones.

## Safo

Advanced granular synthesis: thousands of tiny grains read from a track or the microphone, offline (Process) or live (Live).

### GRANULATION

The grains themselves: their size, how many per second, how scattered in time, space and pitch.

### WAVEFORM

Where in the source the grains are read: the loop region, its playback speed, the reading mode and the output length.

### ENV (advanced)

The shape of each grain's envelope: how it fades in and out.

### FX (advanced)

Effects after the grains: Magic effects, reverb and freeze.

### SHAPE (advanced)

Each grain: its own filter, a random level, positions snapped to places, the chance it plays.

### MOD (advanced)

An LFO and an envelope over the length, each moving position, pitch, size, density, pan or filter.

### LAYER

A second source mixed in (another track), and Safo's presets: choose, save, delete.

### PERFORM

Big controls to play live: a pad (across: where it reads, up: pitch) and FREEZE.

### INPUT (advanced)

Live from the microphone: how long the granulated window is and how far behind the newest audio it ends.

### Controls

- **AMOUNT**: How much of the Magic effect is applied, 0 to 1.
- **BACK**: Microphone: how far behind the newest audio the window ends, 0 to 600 s; older than 1 min needs a recording.
- **CHANCE**: The chance each grain plays: lower = sparser, broken textures.
- **CUT SPREAD**: Each grain's filter frequency moved at random by up to this many octaves: a sparkling, varied cloud.
- **CUTOFF**: The grains' filter frequency.
- **DECAY**: Exponential fade across each grain: 0 = none, 1 = strong (percussive grains).
- **DELETE**: Deletes one of your presets.
- **DENSITY**: Grains started per second, 1 to 500 Hz. Low values give separate clicks or notes, high values a continuous cloud.
- **DEVIATION**: Random delay of each grain's start (0 to 1 of the time between grains): 0 = regular pulse, 1 = scattered.
- **END**: End of the loop region in the source (time).
- **ENV**: Inner envelope of each grain: Hann (smooth), triangle, Gauss (soft and narrow) or rectangle (hard edges, clicks).
- **ENV CYCLES**: How many times the envelope repeats inside one grain: more cycles = a tremolo inside the grain.
- **ENV DEPTH**: How much (and which way) the envelope moves its target (0 = off).
- **ENV PHASE**: Where the grain envelope starts within its cycle (0 to 1).
- **ENV SHAPE**: The envelope's shape: rising, falling, or rising then falling.
- **ENV TO**: What the envelope over the whole length moves (it repeats live).
- **FILTER**: Each grain through its own filter: low-pass (darker), high-pass (thinner) or band-pass (a pitched band).
- **FOCUS**: PROB mode: how strongly grains concentrate on the loudest parts (positions drawn in proportion to level^(3 x FOCUS)).
- **FREEZE**: Live: holds the current reverb and material while it plays.
- **FREEZE AT**: Offline: freezes the reverb at this share of the result, then lets it ring ('off' = never).
- **GLISS**: Pitch glide across each grain, in semitones from its start to its end.
- **GRAINS**: Rhythmic pattern: play this many grains, then skip SILENCE grains.
- **GRAINSIZE**: Length of each grain, 5 ms to 1 s. Short grains buzz and blur the pitch; long grains keep the source recognisable.
- **JITTER**: Fast random pitch wobble per grain, up to ± this many semitones.
- **LAYER**: A second source for Process/Preview: another track with audio, mixed in by LAYER MIX.
- **LAYER MIX**: A second source (LAYER: another track) mixed in, with its own seed (Process/Preview).
- **LAYER PITCH**: The second source's pitch, added to PITCH.
- **LENGTH**: Length of the offline result in seconds (Process and Preview).
- **LFO DEPTH**: How much the LFO moves its target (0 = off). Applied as each grain starts: never a click.
- **LFO RATE**: How fast the LFO moves.
- **LFO TO**: What the LFO moves: read position, pitch, grain size, density, pan or the grain filter.
- **LFO WAVE**: The LFO's wave: sine, triangle or a random level per cycle.
- **LOOP**: Cloud mode: what happens at the loop edges: wrap to the start, ping-pong, or ping-pong with grains read backwards on the way back.
- **LVL SPREAD**: Each grain's level lowered at random by up to this much: uneven, natural clouds.
- **MAGIC**: An effect on the grains: chorus, tremolo, Haas widening, phased delay or vibrato.
- **PANNING**: Random left/right position per grain: 0 = centred, 1 = fully spread.
- **PITCH**: Transposition of every grain in semitones, by resampling.
- **PRESET**: Starting points (cloud, shimmer, rain, stutter, frozen pad…) and the presets you saved; the loop and length stay.
- **QUANTISE**: Read positions snapped to this many places of the loop (0 = anywhere): rhythmic, repeating grains.
- **RAMP**: Skews the grain envelope: negative = quick attack and long fade, positive = slow swell and quick end.
- **RESO**: The grains' filter resonance.
- **REVERB**: Amount of reverb on the grain cloud, 0 to 1.
- **REVERSE**: Probability that a grain is read backwards, 0 to 1.
- **RND READ**: Random offset of where each grain reads, as a share of the loop: 0 = follows the playhead, 1 = anywhere in the loop.
- **S&H**: Sample & hold: random values (read offset, pan, pitch) are drawn again only every N grains (1 = every grain).
- **SAVE**: Saves Safo's settings as a preset of this session (new, or replacing one of yours).
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **SILENCE**: Rhythmic pattern: grains skipped after each group of GRAINS. 0 = no gaps.
- **SMOOTH**: Low-pass filter on the output (Hz); 'off' at 20 kHz. Softens harsh or clicky grain clouds.
- **SOURCE**: Where grains read: CLOUD moves through the loop at SPEED; PROB favours loud parts (FOCUS); FIELD drifts, moving read and pitch (TURB).
- **SPEED**: Cloud mode: how fast the read position moves through the loop (1 = original speed, 0 = frozen, negative = backwards).
- **SPREAD**: Fixed random pitch offset per grain, up to ± this many semitones (a chord-like cloud).
- **START**: Start of the loop region in the source (time).
- **TURB**: FIELD mode: speed and turbulence of the point that drives read position and pitch.
- **WINDOW**: Microphone: length of the audio the grains read, 2 to 120 s. Past one minute it needs a recording running.

## Charon

Parametric equaliser: eight bands (bells, shelves, pass filters, notch, tilt) drawn as a curve, with an analyser, M/S and L/R.

### BAND

The open band: on, type, frequency, gain, Q, slope, side and solo. Drag its point on the curve.

### EQ

The whole equaliser: stereo mode, output, A/B comparison, presets, the analyser, reset.

### SLICES (advanced)

Cuts the input into slices and reorders them before this module processes it (a pre-stage).

### Controls

- **A/B**: Switches between two settings, A and B, to compare them; the one not heard is kept.
- **ANALYSER**: The spectrum behind the curve: the track at the playhead before Charon, after it, both, or off.
- **BELL**: Bell (peak): raises or lowers a region around its frequency.
- **BOOST**: Band 1's boost (+) or cut (−), ±24 dB: bells, shelves and tilt. The pass filters and the notch have none.
- **BP**: Band-pass: keeps only a region around its frequency.
- **COPY**: Copies the setting heard to the other one (A to B, or B to A).
- **DELETE**: Deletes one of your presets.
- **DYNAMIC**: Band 1's boost follows its own level: how far it moves when the band is loud (− pulls it down, + lifts it).
- **FACTOR**: How many slices the input is cut into before processing (2 to 512); they are reordered at random (seeded).
- **FREQ**: Band 1's frequency, 20 Hz to 20 kHz: the centre of a bell, notch or band-pass; the corner of a shelf or pass filter.
- **HI**: High shelf: raises or lowers everything above its frequency.
- **HP**: High-pass: removes what is below its frequency (12 to 48 dB per octave).
- **LO**: Low shelf: raises or lowers everything below its frequency.
- **LP**: Low-pass: removes what is above its frequency (12 to 48 dB per octave).
- **MODE**: Stereo: every band on both channels. Left/Right: bands per channel. Mid/Side: bands on the centre (L+R) or the sides (L−R).
- **NOTCH**: Notch: removes a narrow region (hum, a whistle, a resonance).
- **ON**: Band 1 on or off; off, it does nothing (its settings are kept).
- **OUTPUT**: Level after the bands, ±24 dB: to match the loudness before and after (A/B by ear, not by volume).
- **PK**: Bell (peak): raises or lowers a region around its frequency.
- **PRESET**: Starting points (vocal, low cut, air, hum notch, M/S …) and the presets you saved.
- **Q**: Band 1's width, 0.1 to 18: low = broad and gentle, high = narrow (bells, notch); for pass filters above 0.71 a resonant peak.
- **RESET**: Every band back to its default (flat), Stereo mode, output 0 dB.
- **SAVE**: Saves the setting heard as a preset of this session (new, or replacing one of yours).
- **SIDE**: In Left/Right or Mid/Side mode: band 1 works on both sides, only on left (or mid), or only on right (or side).
- **SLICES**: Turns the slice pre-stage on or off. Off: the module processes the input as it is.
- **SLOPE**: Band 1's steepness as a high- or low-pass: 12, 24, 36 or 48 dB per octave.
- **SOLO**: Hear one band alone (its region as a band-pass, or the pass filter itself), to find what to cut. Process ignores it.
- **THRESH**: How loud band 1 must be before its dynamics start; all of them 12 dB over.
- **TILT**: Tilt: brighter or darker, turning the whole spectrum about its frequency.
- **TYPE**: Band 1's shape: bell, low or high shelf, high- or low-pass, band-pass, notch, or tilt (tilts the whole spectrum about its frequency).
- **VARIATION**: How much the slice lengths differ: 0 = equal slices, 1 = lengths vary by up to ±90%.

## Wagner

Reverb: rooms (room, hall, plate, chamber, cathedral, ambience) or convolution with an impulse response WAV.

### SPACE

The mode, the room, its decay, size, pre-delay, diffusion, modulation, width and mix.

### COLOUR

Early reflections, low and high decay, damping, ducking, freeze and reverse.

### IR

Convolution: import an impulse response WAV, trim, normalise or reverse it.

### SLICES (advanced)

Cuts the input into slices and reorders them before this module processes it (a pre-stage).

### Controls

- **DAMP**: High-frequency absorption, 0 to 0.95: higher = darker, softer walls.
- **DIFFUSE**: Diffusion of the early sound, 0 to 1: low = distinct echoes, high = smooth wash.
- **DUCK**: Lowers the reverb while the dry sound is loud and lets it bloom in the gaps: clearer words and attacks.
- **EARLY**: Early reflections against the late reverb: 0 = only the tail, 1 = only the first reflections (closeness, the room's walls).
- **FACTOR**: How many slices the input is cut into before processing (2 to 512); they are reordered at random (seeded).
- **FREEZE**: Holds the reverb as it is, without end; what comes in no longer enters. A pad from any moment.
- **GATE**: Cuts the tail this long after the sound falls under the gate's threshold.
- **GATE AT**: How quiet the sound must fall for the gate to start counting.
- **HIGH CUT**: Takes the highs out of the tail: a darker, further reverb.
- **HIGH DECAY**: How long the highs ring compared with the decay time: below ×1 the tail darkens as it fades (above 3 kHz), like real rooms.
- **IMPORT**: Chooses a WAV as the impulse response (copied into the project); the mode turns to Convolution.
- **INTERVAL**: How far each pass of the shimmer climbs: an octave, a fifth, or down.
- **IR LENGTH**: Uses only this much of the impulse response (off = all of it, up to 20 s): a shorter tail.
- **IR REVERSE**: Plays the impulse response backwards: the space swells up instead of dying away.
- **IR START**: Skips the start of the impulse response (silence before it, or the direct sound).
- **LOW CUT**: Takes the lows out of the tail: a cleaner reverb under the bass.
- **LOW DECAY**: How long the lows ring compared with the decay time: ×2 = twice as long below 200 Hz (warm), ×0.5 = half (tight).
- **MIX**: Dry/wet balance, 0 to 1.
- **MOD**: Slow modulation of the delay lines, 0 to 1: removes metallic ringing, adds a chorus-like shimmer.
- **MODE**: Algorithmic (the rooms) or Convolution: the sound of a real space or device from an impulse response WAV.
- **NORMALISE**: Brings the impulse response to a standard energy, so its loudness does not depend on how it was recorded.
- **PRE-DLY**: Gap before the reverb starts, 0 to 250 ms (separates the dry sound from the room).
- **REVERSE**: Reverse reverb (Process only): the tail swells up into each sound instead of following it.
- **ROOM**: The room: its delays and early reflections. Choosing one also sets the decay, size, pre-delay and the rest it suggests.
- **RT60**: Decay time: seconds for the reverb to fall by 60 dB, 0.1 to 30 s.
- **SHIMMER**: Feeds the tail back pitched up: every pass climbs again as it fades.
- **SIZE**: Room size, 0.3 to 3: scales the delay lengths (bigger = more spacious and slower echo density).
- **SLICES**: Turns the slice pre-stage on or off. Off: the module processes the input as it is.
- **TAIL**: Extra time added after the input so the reverb can ring out, 0 to 30 s.
- **VARIATION**: How much the slice lengths differ: 0 = equal slices, 1 = lengths vary by up to ±90%.
- **WIDTH**: Stereo width of the reverb, 0 (mono) to 1.

## Heisenberg

Delay and distortion in one: echoes that can be filtered and pitch-shifted on every repeat, plus saturation, wave folding and bit crushing.

### DELAY

The echoes: time (free or synced to the tempo), feedback per side, mix, ping-pong, taps.

### LOOP

What happens to each repeat: filters, pitch, saturation, wobble; freeze; the tail.

### DIST

Distortion: shape, drive, mix, level, the bit crusher, and 2x/4x oversampling.

### SLICES (advanced)

Cuts the input into slices and reorders them before this module processes it (a pre-stage).

### Controls

- **BITS**: Bit crusher resolution, 1 to 16 bits (fewer = harsher).
- **BPM**: The tempo synced delays follow (the session's, set when it runs).
- **DENSITY**: How many grains a second.
- **DIFFUSION**: Smears each repeat: from clean echoes to a wash near a reverb.
- **DRIVE**: How hard the signal is pushed into the curve, 0 to 1.
- **DRIVE HIGH**: How hard the high band is driven.
- **DRIVE LOW**: How hard the low band is driven.
- **DRIVE MID**: How hard the middle band is driven.
- **FACTOR**: How many slices the input is cut into before processing (2 to 512); they are reordered at random (seeded).
- **FB DRIVE**: Saturation inside the loop: each repeat a little dirtier and rounder.
- **FB HIGH**: High-pass filter in the echo loop (20 Hz to 2 kHz, 'off' at 20 Hz): each repeat gets thinner.
- **FB LOW**: Low-pass filter in the echo loop (200 Hz to 20 kHz, 'off' at 20 kHz): each repeat gets darker.
- **FEEDBACK**: How much of each echo returns: 0 = a single echo, 0.95 = very long trails.
- **FEEDBACK R**: The right side's feedback when LINK is off: repeats that last longer on one side.
- **FEEL**: With SYNC: straight, dotted (×1.5) or triplet (×2/3).
- **FREEZE**: Holds what is in the delay and repeats it without end; the input stops going in.
- **FREQ SHIFT**: Moves every repeat by this many Hz, not semitones: the repeats spiral up or down and turn metallic.
- **GRAIN PITCH**: The grains' pitch, in semitones; with feedback, it climbs on every repeat.
- **GRAIN SIZE**: How long each grain is.
- **GRAINS**: The repeats in grains: short pieces of the delayed sound, scattered, pitched, backwards.
- **LEVEL**: Output level after the distortion, -24 to +12 dB.
- **LINK**: On: both sides repeat with FEEDBACK. Off: the right side has its own amount (FEEDBACK R).
- **MIX**: Dry/wet balance of the echoes, 0 to 1.
- **MOD DEPTH**: Wobbles the delay time by up to this much: chorus-like, tape-like repeats.
- **MOD RATE**: How fast MOD DEPTH wobbles the time.
- **MULTIBAND**: Distorts the lows, the middle and the highs apart, each with its own drive.
- **ORDER**: Whether the distortion comes before (pre) or after (post) the delay.
- **PATTERN**: Where the taps fall: evenly, rushing closer together, dragging further apart, or swung.
- **PING**: Ping-pong: echoes alternate between left and right.
- **QUALITY**: Runs the distortion at 2× or 4× the rate: HARD and FOLD stop making harsh aliases. A little more CPU.
- **RATE**: Bit crusher sample hold, 1 to 64 (higher = lower effective sample rate).
- **REVERSE**: The chance that a grain plays backwards.
- **SCATTER**: Moves every band's time a little at random: the repeats shimmer and smear.
- **SHAPE**: Distortion curve: soft clip, hard clip, asymmetric, wave fold or bit crush. No oversampling yet: hard, fold and crush alias.
- **SHIFT**: Pitch shift applied again on every repeat, -12 to +12 semitones (rising or falling spirals).
- **SLICES**: Turns the slice pre-stage on or off. Off: the module processes the input as it is.
- **SPECTRAL**: Delays each band of frequencies on its own: the repeats come apart into their colours.
- **SPLIT HIGH**: Where the middle ends and the high band begins.
- **SPLIT LOW**: Where the low band ends and the middle begins.
- **SPRAY**: How far around the delay time the grains are taken.
- **SYNC**: The delay as a note value at the session's tempo (1/4 = one beat). Free: TIME in ms.
- **TAIL**: Extra time added after the input so the echoes can ring out, 0 to 10 s.
- **TAPS**: 1 to 4 echoes spread evenly over the time, alternating sides, the later ones louder: rhythmic patterns.
- **TILT**: Which bands come back last: the lows to one side, the highs to the other, all together in the middle.
- **TIME**: Time between echoes, 1 to 2000 ms.
- **VARIATION**: How much the slice lengths differ: 0 = equal slices, 1 = lengths vary by up to ±90%.

## Guglielmo

Noise and drone generator (needs no audio): a resonant filter bank, a wall of micro-oscillators, chaos and feedback.

### BANK

The resonant bank: noise rings at the partials of a root note.

### WALL

A wall of slightly detuned oscillators around the harmonics.

### CHAOS (advanced)

A chaotic movement of the pitches (Lorenz, Rössler, Hénon, logistic), random walks, a feedback loop.

### STRIKE

Struck strings, bells or metal bars over the drone: what strikes, how often, how long they ring.

### OUT

Length, stereo width, level, fades and seed of the result.

### Controls

- **BRIGHT**: Brighter: the higher partials last longer and sound louder.
- **CHAOS**: How much the Lorenz attractor bends the pitches, 0 to 1 (up to about ±3 semitones).
- **COLOR**: Colour of that noise, 0 = white (bright) to 1 = brown (dark).
- **COLOUR**: The noise's colour: white (flat), pink (−3 dB/oct), brown (−6), blue (+3), violet (+6); Blend = COLOR's mix as before.
- **COUNT**: Number of micro-oscillators in the wall, 0 to 128.
- **EXCITER**: What strikes them: a pluck (sharp), a noise burst (breathy) or a mallet (soft).
- **FADE**: Fade in and out, in seconds.
- **FEEDBACK**: A saturating cross-feedback loop, 0 to 1: adds howl and grit.
- **HITS**: About how many strikes a second (randomly spaced).
- **LENGTH**: Length of the result in seconds.
- **LEVEL**: Level of the wall of micro-oscillators, 0 to 1.
- **MODES**: How many partials of the root ring, 1 to 16.
- **NOISE**: Level of the noise that excites the bank, 0 to 1.
- **Q**: Resonance of the bank, 5 to 1000: higher = purer, more whistling tones.
- **RATE**: Speed of the chaotic movement, 0.01 to 10 (1 = natural speed).
- **RAW NOISE**: The coloured noise straight to the output (not only through the resonant bank).
- **RING**: How long each strike rings, in seconds (to −60 dB).
- **ROOT**: Fundamental of the drone, 20 to 2000 Hz.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **SPREAD**: Detuning of the wall's oscillators, up to this many cents (beating, thickness).
- **STRETCH**: Inharmonicity, 0 to 1: 0 = pure harmonics, higher = bell-like, stretched partials.
- **STRIKE**: Struck resonators over the drone: a plucked string, a bell or a metal bar, at ROOT and its harmonics.
- **STRIKE LVL**: The strikes' level.
- **SYSTEM**: The chaotic system that bends the bank: Lorenz, Rössler (slow spirals), Hénon or the logistic map (jumpier).
- **WALK**: Each partial drifts in a slow random walk (Brownian), up to ±2 semitones: a living, unstable drone.
- **WIDTH**: Stereo width, 0 to 1.

## Velazquez

Turns a picture into sound (needs no audio). Four modes read light, colour and contrast as pitch, loudness, rhythm and space.

### IMAGE

How the picture is read: the mode, the direction, the length, the lightness response and the seed.

### MAP (advanced)

Which feature of the picture drives loudness, pan, events and colour weight; how finely it is read.

### GRAIN

GRAIN mode: the grain cloud shaped by the picture.

### STEP

STEP mode: the picture as a step sequencer.

### HARMONY

HARMONY mode: the colours of a travelling window as a chord.

### PITCH (advanced)

The pitch axis: lowest and highest frequency, rows, axis type, root and octaves.

### SOUND (advanced)

Stereo width, harmonics, level and fades.

### Controls

- **AXIS**: LOG: equal musical steps between rows. LIN: equal steps in Hz.
- **BPM**: Tempo of the steps.
- **COLOUR FROM**: What sets GRAIN's grain length, STEP's note length and HARMONY's weight: saturation as before.
- **DENSITY**: Grain budget per second for a well-lit column.
- **DETUNE**: Detune between the two oscillators of each note, in cents (a chorus).
- **EDGES**: How much local contrast (edges, texture) adds grains, 0 to 4.
- **EVENTS FROM**: GRAIN: what adds grains besides the level: edges as before, or another feature.
- **FADE**: Fade in and out, in seconds.
- **GAMMA**: Lightness response, 0.25 to 4: above 1 only the brightest parts sound, below 1 mid-tones come up.
- **GATE**: Lightness a cell needs to play a note, 0 to 1.
- **GLIDE**: How smoothly the chord changes, in seconds.
- **GRAIN**: Base grain length (ms); vivid colours make shorter grains, greys longer ones.
- **HIGH**: Highest pitch (top row), in Hz.
- **HUMAN**: Random timing offset of each note, up to 10 ms.
- **INVERT**: Dark becomes loud and light becomes silent.
- **JITTER**: Random detune of each grain, in cents.
- **LENGTH**: Length of the result, 1 to 300 s; the picture is stretched over it (STEP repeats its pattern).
- **LEVEL**: Output level in dB.
- **LEVEL FROM**: Which feature of the picture makes the loudness (and STEP's notes): lightness as before, or colour, edges…
- **LOW**: Lowest pitch (bottom row), in Hz.
- **MODE**: SPECTRAL: picture as a spectrogram. GRAIN: grain cloud. STEP: step sequencer. HARMONY: colours as a chord.
- **OCTAVES**: Range of STEP and HARMONY in octaves, 1 to 6.
- **PAN FROM**: What places each sound left–right: the mode's default (colour; STEP: pitch), lightness, warmth (red−blue)…
- **PER BEAT**: Steps per beat: 4 = sixteenth notes.
- **RESOLUTION**: How many time columns are read from the picture: fewer = smoother and coarser; auto = by the mode.
- **ROOT**: Root note of STEP and HARMONY, in Hz.
- **ROWS**: How many pitch rows the picture is divided into, 4 to 128.
- **SCALE**: The notes the rows map to: chromatic, major, minor, pentatonic or whole tone.
- **SCAN**: Reading direction of time: left to right, right to left, top to bottom or bottom to top.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **STEPS**: How many columns (steps) the picture is cut into, 2 to 64.
- **SWING**: Delays every second step by this share of a step.
- **TIMBRE**: Adds 2nd and 3rd harmonics to the pure sines, 0 to 1.
- **VOICES**: How many notes of the chord sound at once, 1 to 12.
- **WIDTH**: How far the colours spread the sound in stereo, 0 (mono) to 1.
- **WINDOW**: Width of the window that travels across the picture, as a share of its width.

## Field

A seed's mathematical field, heard and seen (needs no audio): free and gliding, or to the tempo, on the grid.

### FIELD

The seed, the kind of field, the voice that reads it and the level.

### TIME

Free (a length in seconds) or to the tempo: bars, steps, tempo and metre.

### Controls

- **BARS**: To the tempo: how many bars it lasts, 1 to 256.
- **BEATS**: To the tempo: beats a bar, 1 to 32; 0 = the project's metre.
- **BPM**: To the tempo: beats a minute, 20 to 400; project = the project's tempo.
- **FAMILY**: The kind of field: the seed's own, or fractal, spiral, grid, interference, chaotic, hybrid.
- **LENGTH**: Free: its length, 1 to 600 s; seed's = the seed's own (30 to 180 s).
- **LEVEL**: Output level of the result, in dB.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **STEP**: To the tempo: smooth, or read and struck once a quarter, eighth, eighth triplet or sixteenth.
- **TIME**: Free: it lasts LENGTH and glides. Tempo: it lasts BARS at the tempo and falls on the grid.
- **VOICE**: Harmonic: one voice and its harmonics. Ensemble: fundamental, partials, sub and grain noise. Or the seed's.

## Biology

Grows a sound organism over the selected track: grains, resonant creatures and an echo cloud that listen to it.

### GROWTH

How much organism, how much of the original under it, and the seed.

### COURSE

Its strength at the start and at the end of the audio, and the curve between.

### Controls

- **AT END**: Its strength at the end of the audio, 0 to 1.
- **AT START**: The organism's strength at the start of the audio, 0 to 1.
- **CURVE**: How it moves from one strength to the other: below 1 early, above 1 late.
- **DENSITY**: How much of the organism grows: grains, creatures and echoes, 0 to 1.
- **ORIGINAL**: How much of the original audio stays under the organism, 0 to 1.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.

## Slicer

Cuts the selected track into slices (equal, attacks, silences, tempo grid or by hand), edits and rearranges them. The track is not changed.

### CUT

Where the cuts fall, divisions, and how the slices are reordered and reversed.

### SLICE

One slice at a time (tap it on the wave): level, mute, flip, delete, repeat; export all slices as files.

### JOINS

How the slices are joined: crossfade and its curve, microfades, gap, and whether silent slices are kept.

### SPACE (advanced)

Random silences between slices, and slices that overlap the next one and sound together.

### VARY (advanced)

Random pitch (in semitones, length kept) and speed (pitch kept) for some of the slices.

### Controls

- **CLEAR**: Removes every per-slice edit (level, mute, flip, delete, repeat).
- **CLEAR CUTS**: Removes every cut made by hand (MANUAL then plays the track as one slice).
- **DELETE**: This slice is left out of the result and of the export.
- **DIVIDE**: Each slice cut again into this many equal parts (1 = as found): rolls and stutters from hits.
- **EXPORT**: Saves each slice as its own WAV in a folder you pick, in order, with its level and flip; untouched slices are exact.
- **FLIP**: This slice always plays backwards (whatever REVERSE draws).
- **GAP**: Silence inserted between slices, 0 to 2000 ms (with a gap the crossfade becomes a fade in/out).
- **GRID**: GRID: one slice per step at the session's tempo, from the start of the audio (bars or parts of a beat).
- **LEVEL**: This slice's level, −48 to +12 dB.
- **MICROFADE**: A short fade at every slice edge, also on exported slices: no clicks at hard cuts (0 = the exact samples).
- **MIN SIL**: SILENCE: the shortest quiet stretch that separates two sounds; shorter pauses stay inside a slice.
- **MODE**: Where the cuts fall: equal slices, at the attacks, around silences, on the tempo grid, or by hand (long press the wave).
- **MUTE**: This slice keeps its place but is silent.
- **ORDER**: ORIG keeps the order, SHUFFLE mixes it (seeded), BACKWARD plays the slices from last to first.
- **OVERLAP**: Chance that a slice overlaps the next: the next one starts before this one ends and both sound together.
- **OVL LENGTH**: How long the two slices sound together, 1 to 4000 ms.
- **OVL LIMIT**: The most of the shorter slice an overlap may cover, 5% to 100%, so short slices are not swallowed.
- **PITCH**: Chance that a slice is transposed (its length is kept).
- **PITCH HI**: Highest transposition, in semitones (-24 to +24). Each chosen slice gets a whole number of semitones between LO and HI.
- **PITCH LO**: Lowest transposition, in semitones (-24 to +24).
- **REPEAT**: This slice plays this many more times, one after another (before any reordering).
- **REVERSE**: Chance that each slice plays backwards.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **SENS**: ONSETS: how small an attack still cuts. Low = only strong hits, high = every small change.
- **SHAPE**: The crossfade curve: equal power (default), linear or S-curve (both keep the level of material that continues).
- **SIL LENGTH**: Length of those silences, 1 to 4000 ms.
- **SIL VAR**: How much each silence is shortened at random: 0% = always SIL LENGTH, 100% = anywhere from 0 to it.
- **SILENCE**: Chance of a silence after each slice (on top of GAP).
- **SILENT**: KEEP all slices, or DROP the slices quieter than THRESH.
- **SIZE VAR**: How much the slice lengths differ: 0% = equal, 100% = lengths vary by up to ±90%.
- **SLICE**: The slice being edited, by its number in the cut (also: tap it on the wave).
- **SLICES**: How many slices the track is cut into, 2 to 512.
- **SPEED**: Chance that a slice plays faster or slower (its pitch is kept).
- **SPEED AMT**: How far the speed may go: 50% = 0.5x to 2x, 100% = 0.25x to 4x.
- **TEMPO**: The session's tempo and metre that GRID follows (change it in the project settings).
- **THRESH**: Level below which a slice counts as silent, in dB RMS.
- **XFADE**: Equal-power crossfade at each join, 0 to 200 ms (0 = hard cuts).

## Merge

Merges up to seven tracks slice by slice into a new sound: A is the selected track, B to G are chosen here. A sequence of cuts, never a sum.

### SOURCES

A and B, the share of B, how many slices each is cut into, how many pieces; ADD brings in more tracks.

### MIX

One source at a time (SRC): its level, place and chance of sounding; for C to G also track, weight and slices.

### ORDER

How the sources alternate, shuffle and reverse.

### TRANSITIONS

Crossfade and its curve, gap, each piece's envelope, and how long the result is.

### Controls

- **A**: Source A: the selected track (select another track to change it).
- **ADD**: Adds another track with audio as a source (C, D… up to seven in all) and shows it on MIX.
- **B**: Source B: tap to cycle through the other tracks that have audio.
- **B SHARE**: Share of the pieces taken from B: 0% = only A, 100% = only B.
- **CHANCE**: The chance each of this source's pieces sounds; the others keep their place silent.
- **CHANCE A**: The chance each of A's pieces sounds; the others keep their place silent (seeded): broken, sparse patterns.
- **CHANCE B**: The chance each of B's pieces sounds; the others keep their place silent (seeded).
- **ENV DEPTH**: How deep ENVELOPE dips: 100 % from silence, 50 % only to half.
- **ENVELOPE**: Each piece's level over its length: flat, swelling, decaying or arched. Shapes every transition.
- **GAP**: Silence between pieces, 0 to 2000 ms.
- **LEVEL**: This source's level in the result.
- **LEVEL A**: A's level in the result (its pieces only).
- **LEVEL B**: B's level in the result (its pieces only).
- **PAN**: Where this source's pieces sit left–right (a stereo result).
- **PAN A**: Where A's pieces sit left–right (a stereo result).
- **PAN B**: Where B's pieces sit left–right (a stereo result).
- **PATTERN**: ALT interleaves A and B evenly, RANDOM picks at random, A>B puts A first, B>A puts B first.
- **PIECES**: How many slices the result has, 2 to 1024 (sources repeat if needed).
- **REMOVE**: Takes this source out of the merge (the track is not touched).
- **REVERSE**: Chance that each piece plays backwards.
- **SEED**: The random seed: the same seed and settings always give the same result; change it for a new variation.
- **SHAPE**: The crossfade curve between pieces: equal power (default), linear or S-curve.
- **SHUFFLE**: NONE keeps each source's order, EACH shuffles each source on its own, ALL shuffles all pieces together.
- **SIZE VAR**: How much the slice lengths differ within each source.
- **SLICES**: How many slices this source is cut into.
- **SLICES A**: How many slices A is cut into, 2 to 256.
- **SLICES B**: How many slices B is cut into, 2 to 256.
- **SRC**: Which source MIX shows: tap to go through A, B, C…
- **SYNC**: FREE: PIECES pieces. A, LONGEST, SHORTEST: as long as that source; pieces are added until it is reached.
- **TRACK**: The track this source reads: tap for the next free track with audio.
- **WEIGHT**: How often this source is used, on the scale of A (1 − B SHARE) and B (B SHARE).
- **XFADE**: Equal-power crossfade at each join, 0 to 200 ms.

## Twilight

Precise editing and restoration of the selected track. Select on the timeline (long press and drag); Process applies the chosen operation.

### EDIT

Selection, clipboard, arrangement and pasting, all on regions: exact to the sample, undone at once.

### LEVEL

Gain, normalisation, fade-in and fade-out with their lengths and curves, envelopes, DC, soft clip, measurement.

### DYNAMICS

Gate, expander, compressor and true-peak limiter over the selection.

### TIME

Tempo with the pitch kept, pitch with the duration kept, tape speed, fit to a length, BPM to BPM.

### RESTORE

Noise reduction, de-hum, de-click, de-pop, de-clip, rumble, voice clean-up and silences.

### ANALYSIS

How the timeline shows the track (wave, spectrogram, spectrum), measurement and the before/after map.

### CHANNELS (advanced)

Swap, mono, one side, polarity, balance, split to tracks, mono and stereo files.

### MARKS (advanced)

Markers: add, move between, remove; attacks and beats found in the audio.

### HISTORY (advanced)

Every step that can be undone, newest first: go back to any of them.

### Controls

- **+ MARKER**: A marker at the playhead.
- **ALL**: Selects the whole track.
- **ANALYSE**: Mean spectrum of the selection and its strongest frequency (shown in the Spectrum view).
- **ATTACKS**: A marker at every attack found in the selection (or the track).
- **B/A MAP**: Shows or hides the small before/after map in the lower right corner of the timeline.
- **BACK**: Goes back to before this step (it and everything after it is undone).
- **BEATS**: Measures the tempo of the audio, marks the beats and puts the tempo in FROM of BPM → BPM.
- **CHANNELS**: Channels the rendering operations and polarity act on: both, left only or right only.
- **CLEAR**: Removes the selection.
- **CLEAR ENV**: Removes the volume envelopes of the regions the selection touches.
- **CLEAR MARKS**: Removes every marker.
- **COPY**: Keeps the selection in the clipboard (no audio is copied: regions point at the same files).
- **CROP**: Keeps only the selection of the whole track.
- **CUT**: Removes the selection and keeps it in the clipboard.
- **DEL MARK**: Removes the marker nearest to the playhead.
- **DELETE**: Removes the selection; with ripple what follows closes the gap.
- **DUP**: Puts a copy of the selection right after it.
- **EDGE IN**: Moves the start of the region nearest to the playhead to the playhead.
- **EDGE OUT**: Moves the end of the region nearest to the playhead to the playhead.
- **END**: End of the selection in seconds: type it, or nudge it by 10 ms.
- **FORGET**: Forgets the profile; noise reduction then estimates it from the quietest passages.
- **INSERT**: Inserts silence as long as the selection at its start.
- **JOIN**: Joins regions that continue each other; others are rendered into one file.
- **L ONLY**: The left side on both.
- **LEARN**: Learns the noise profile from the selection: select a pause that holds only the noise.
- **LENGTH**: Length of the selection in seconds (the start stays).
- **LOOP**: Puts the loop markers on the selection and turns the loop on.
- **MARK**: A marker at each silence found with the SILENCES settings.
- **MARK ▶**: Moves the playhead to the next marker.
- **MATCH**: A/B plays the original at the loudness of the result (fair comparison), or as it is.
- **MEASURE**: Peak, true peak, RMS, DC, loudness (LUFS) and clipped samples of the selection.
- **MONO**: Left and right averaged, on both sides.
- **MOVE**: Moves the selection to the playhead.
- **NORMAL**: Channels as recorded.
- **PASTE**: Pastes at the selection start or the playhead; how is set by the PASTE operation (insert, overwrite, mix).
- **POLARITY**: Inverts the polarity of the selection, on the channels chosen in CHANNELS.
- **R ONLY**: The right side on both.
- **REDO**: Redoes the step just undone.
- **REGION**: Selects the region under the playhead.
- **REMOVE**: Removes the silences (what follows moves up).
- **REVERSE**: Plays the selection backwards, exactly.
- **RIPPLE**: On: deleting or inserting moves what follows. Off: the rest stays in place.
- **SHORTEN**: Shortens each silence to the keep length.
- **SILENCE**: Silences the selection; nothing moves.
- **SPLIT**: Cuts the regions at the playhead.
- **SPLIT CH**: Puts left and right on two new tracks.
- **START**: Start of the selection in seconds: type it, or nudge it by 10 ms.
- **SWAP**: Swaps left and right of the selection.
- **S–E**: Selects between the start and end markers of the transport.
- **TRIM**: Trims the regions the selection touches to it.
- **UNDO**: Undoes the last step.
- **VIEW**: How the timeline shows the selected track: waveform, spectrogram, or the spectrum of the selection.
- **◀ MARK**: Moves the playhead to the previous marker.

## Sapphire

Compose on this Sapphire track: a modular instrument or SoundFonts, played from the keys, MIDI, sequencers or the tracker; Process renders it.

### SONG

The tracker song: its instruments (modular patches or SoundFont presets), channels, rows per beat, speed.

### PATTERN

The pattern shown in the tracker, its length, new or cloned patterns, and the order they play in.

### RACK

The modules of the patch. Connect by two taps: an output, then a lit input. Tap a module's name for its controls.

### CABLES (advanced)

Every connection, from output to input; ✕ removes one. 'late' cables close a loop one sub-block later.

### VOICE

How notes become voices: mono, legato or poly, unison, detune, stereo spread, portamento.

### KEYS

Play with several fingers; REC keeps the notes played while the transport runs.

### PATCH

A new instrument, the four examples, and presets kept in the session.

### Controls

- **ARP**: The channel's arpeggiator: off, up, down, up-down, order (as played), random, chord. Its held notes become a pattern on the grid of ARP RATE.
- **ARP GATE**: How long each arpeggiated note lasts, as a share of its step.
- **ARP LATCH**: On: the last chord keeps playing after the keys are up, until a new chord.
- **ARP OCTAVES**: How many octaves the arpeggio climbs (1 to 4).
- **ARP RATE**: Length of each arpeggiator step: 1/4, 1/8, 1/16, 1/32 or triplets.
- **ARP SWING**: Delays every second step, up to half a step.
- **ATTACK**: How long a note takes to reach full level.
- **BASS**: Example: mono bass, saw and sub through a ladder with its envelope, legato glide.
- **BEATS**: Length of the pattern being edited, in beats.
- **CHANNEL**: The channel the CHANNEL page sets (the tracker cursor's channel).
- **CHANNELS**: Channels of the tracker (7 to 16); each plays one note at a time with the instrument its notes name.
- **CHORD**: On: the cursor stays after a note, so the next notes make a chord.
- **CLONE**: Adds a copy of the shown pattern to the song (and to the end of the order).
- **CUTOFF**: Where the filter starts to act.
- **DECAY**: How long it then takes to fall to SUSTAIN.
- **DELAY**: Moves the note later inside its row.
- **DETUNE**: How far the unison voices are detuned, in cents (outer voices).
- **DRONE**: Example: low saw, fifth and pink noise through a resonant ladder moving slowly; hold a key.
- **DROP**: Removes the pattern being edited (and its clips in the arrangement).
- **ENV AMOUNT**: How many octaves the filter envelope opens (or closes) the cutoff.
- **ENVELOPE**: A SoundFont module's envelope: the file's own, or custom (ATTACK, DECAY, SUSTAIN, RELEASE for every note, from the preset's own).
- **FADE IN**: A fade at the start of the part kept, so it does not click.
- **FADE OUT**: A fade at the end of the part kept.
- **FILTER**: A SoundFont module's filter: off, low-pass, high-pass, band-pass or notch, shaped by CUTOFF and RESONANCE.
- **FINE**: Fine tuning in cents: of the selected notes, or of the whole sound on a layer or a SoundFont module.
- **FX 1**: The channel's first effect (Charon EQ, Heisenberg, Wagner, compressor, gate, limiter) with its default settings; tap to change it.
- **FX 1 MIX**: From the dry channel (0 %) to only the effect (100 %).
- **FX 2**: The channel's second effect, after the first.
- **FX 2 MIX**: From the dry channel (0 %) to only the effect (100 %).
- **FX EDIT**: Which of the channel's two effects the sliders below change.
- **FX MIX**: From the dry channel (0 %) to only the effect (100 %).
- **GAIN**: The sample's own gain, in dB (Normalize sets it so the part kept peaks at 0 dB).
- **GATE**: How much of its length the note sounds (the rest is silence before the next).
- **GLIDE**: Portamento: time for the pitch to move to a new note.
- **INSTRUMENT**: The instrument the selected notes play.
- **KEY TRACK**: How much the cutoff follows the key played.
- **LEGATO GLIDE**: On: glide only from a held note to the next. Off: every note glides.
- **LENGTH**: How long the selected notes last, in rows.
- **LEVEL**: The level of a layer or a SoundFont module, in dB.
- **LOOP FADE**: A crossfade over the loop's end into its start, so the loop does not click.
- **MIDI**: MIDI devices connected (USB or Bluetooth): their notes play the selected instrument track.
- **MODE**: mono: one note, each retriggers; legato: one note, held notes glide without retriggering; poly: one voice per note.
- **NEW**: PATCH: makes the empty track an instrument, or reloads the basic voice. PATTERN: adds an empty pattern to the song.
- **NEW LENGTH**: How long a typed note lasts, in rows.
- **NOTES**: The notes recorded on the track: they play with the transport and go into Process and exports; tap to clear.
- **OCTAVE**: The keyboard's lowest C.
- **PAD**: Example: poly pad, two saws per voice, unison 2, slow filter LFO, long envelope.
- **PAN**: Left or right (on a SoundFont module, added to each sample's own place).
- **PANIC**: Silences every instrument (a stuck note).
- **PATTERN**: The pattern shown and edited in the tracker.
- **PEDAL**: The sustain pedal of the channel at the cursor: down, up, none. While it is down, note ends wait for it.
- **PITCH**: Follows the keys (ROOT plays it as it is), or its own pitch on every key. Slices always keep their own pitch.
- **PLAY**: A sample played while the key is held (with its release), or once to its end whatever the key does (drums, hits).
- **PRINT ARP**: Writes what the channel's arpeggiator plays as notes in the pattern, and turns the arpeggiator off.
- **PROBABILITY**: How likely the note is to play each time (decided by the song's seed: a render sounds as heard).
- **QUANTIZE**: Moves the selected notes onto the rows.
- **REC**: On: notes played while the transport runs are kept on the track (Stop stores them; Undo removes them).
- **RELEASE**: How long the note fades once the key is let go.
- **REMOVE**: Turns the track back into an empty track (undo brings the instrument back).
- **RENDER CH**: Renders only this channel of the song (its arpeggiator and effects included) to a new audio track for Kadavra.
- **RESONANCE**: How much the filter rings at its cutoff.
- **ROOT**: The key at which the sample plays at its own pitch (or the scale's first note on SONG).
- **ROWS**: Length of the shown pattern in rows (1 to 256).
- **ROWS/BEAT**: Rows per beat of the session tempo: 4 makes each row a sixteenth note in 4/4.
- **SAVE PRESET**: Keeps this patch in the session under its name, to load on any instrument track.
- **SCALE**: The song's scale (14 built in). With SCALE LOCK on, typed notes land on it.
- **SCALE LOCK**: On: a note typed off the scale is written on the nearest note of the scale (ties go down).
- **SEQUENCE**: Example: an 8-step melody and a Euclidean hat that play with the transport (press Play).
- **SONG**: Makes a song of notes for this track (tracker, piano roll, curves, arrangement).
- **SPEED**: Ticks per row: how finely slides, vibrato, delays and retriggers move (Axx changes it in the song).
- **SPREAD**: How far the unison voices are spread left and right.
- **START**: Where in the sample the notes start.
- **STEP**: How many rows the cursor moves after a typed note.
- **SUSTAIN**: The level held while the key is down.
- **TAKE**: Another performance of the same song: the notes' chances, the arpeggios and every modulator's randomness drawn anew. 0 is the song as made.
- **TRACKER**: On: the instrument becomes a tracker song (its patch is instrument 01). Off: back to the single patch (Undo restores the song).
- **TRANSPOSE**: Moves the selected notes by semitones; on a SoundFont module, the whole preset (±24).
- **UNISON**: Oscillators per voice, detuned (DETUNE) and spread across the stereo field.
- **VELOCITY**: How hard the on-screen keys play. On a layer or a SoundFont module: how much velocity changes the level (0 %: always full).
- **VIEW**: What the view area shows in Sapphire: the timeline or the tracker.
- **VOICES**: Notes at once in poly mode (with unison, notes × unison is at most 16). On a SoundFont module: 1 to 32 (a stereo sample uses two).
- **VOLUME**: Level of the instrument before the track's fader.
- **WAVE**: The oscillator's shape: saw, square (with PULSE WIDTH), triangle, sine, noise.

