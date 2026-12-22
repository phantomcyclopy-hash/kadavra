# Changelog
## 1.18.0 — Many channels and effects without freezing, and a new arpeggiator
- **Many channels and effects no longer freeze or close the app**. Every edit worked out the whole song again on the
  screen's thread (a volume moved with 16 channels: 86 ms, dozens of times a second; Android closes an app that does not
  answer). Now the song is prepared in the background, only the latest change, and the notes only when they change (0.4 ms);
  the screen is never held. The sound is the same, bit for bit.
- **Several cores**: channels are rendered by up to three cores when they are heavy (none that listens to another).
- **Silent channels rest**: an equalizer, a compressor, a reverb… with nothing in or out for six seconds costs nothing.
- **Memory**: the app asks for a large memory; drum pads and convolver spaces are shared; an effect or a sound the phone
  has no memory for is left out and said, instead of closing the app.
- **Why it closed**: when Android ended the app (not answering, no memory), the next start shows the reason.
- The mixer's meters no longer compose the mixer again at each move.
- **The arpeggiator**: 16 orders, 16 rates (dotted, triplets, five and seven to a beat), octaves up, down, both or random,
  notes repeated, starting again by phrase, chord or bars; a pattern of up to 32 steps drawn with a finger (note, octave,
  semitones, chance, roll, length, tie); hits spread evenly over steps; chance, swing and rolls; climbing, a second voice,
  the song's scale; velocities, accents, strum and loose time. 18 to start from, one by chance, and a picture of what it
  plays. **The keyboard and the piano roll's keys play it live.** Old arpeggios play as before.
## 1.17.2 — Songs play to their end, the needle on the bar numbers, the keyboard folds
- **A Sapphire song plays to its end**: the start and end markers are drawn on Kadavra's and Lambda's timeline, but
  they also held in Sapphire, where nothing shows them — an end marker left there (or by Twilight's loop on a selection)
  stopped a song in the middle, and Loop went round a region no one could see. In Sapphire they are now unset (kept, not
  cleared: back on Kadavra they are where they were).
- **The needle on the bar numbers**: touch the Tracker's bar numbers and the needle goes there (on the grid); drag and it
  follows — where the song plays from, at once while it plays. Stopped, its line shows where Play starts.
- **A tap outside a selected block lets it go**: its pills leave (the quick menu no longer opens over them).
- **The landscape keyboard folds** to its bar (⌨ Keys ▴), remembered, and the channel's modules get the room; it also
  comes with an **effect** (or the modulators) open, on a channel that plays an instrument.
## 1.17.1 — The piano roll's keys played, velocity kept, the landscape mixer's tone
- **The piano roll's keys are played**: a key at the left sounds while the finger holds it and is lit; a slide plays
  the keys it crosses (it was a short blip, then the gesture went on). They play at the velocity the next note will have.
- **A note drawn keeps the velocity** of the last note placed, tapped or changed, as it kept its length (before any, the
  keyboard's velocity).
- **The landscape mixer in the portrait mixer's tone**: a neutral near-black pane with a faint rim; the glass over its
  bluish backing read blue-grey. Its layout is as it was.
- **Landscape islands**: with a channel open and no instrument in it, the mixer stays at the left (the room was left
  empty; the channel's list is in the right column). With an instrument open, its keyboard, as before.
- Words: L+R, S&H and Twilight's TRIM (regions to the selection) in every language.
## 1.17.0 — Everything in sight, and envelopes drawn as they sound
- **Modules, everything in sight**: no more Show more and no more ‹ 1/2 ›. A module's page tabs wrap into lines (none
  slides out of sight), and a page shows all its groups one under the other, a thin line between them. The panel scrolls.
- **Envelopes drawn as they sound**: nothing before the note (a delay of 0 no longer looks like a delay); every stage that
  takes time is seen, wider as it lasts longer on a compressed scale (a 2 ms attack beside a 10 s hold still shows); a
  stage of 0 happens at once, as it sounds; the sustain is a dashed plateau (it lasts as long as the key); each stage's
  time is written under it. The controls come in the stages' order: delay, attack, hold, decay, sustain, release.
- **Beside their controls**: on a wide screen an envelope's or an LFO's picture sits at the left of its controls; on a
  narrow one, centred above them. The LFO starts at the note (no flat stretch before it), its delay marked.
- The diagnostic's real-time line says the real block size (it said 1024 frames whatever they were).
- The A55's report on the fast APK in docs/BENCHMARK_A55.md: no underruns in ten minutes, the heavy cases 10–11× real time.
## 1.16.4 — Stage 7: the A55's report — a fast APK and a performance hint
- From the A55's diagnostic (docs/BENCHMARK_A55.md): every case 5–10× slower than the same code on a desktop runtime,
  the median block 22 % slower after a minute, and ten seconds when the audio thread was starved (1148 clicks).
- **A performance hint** (Android 12+): the player, the live Safo voice and the diagnostic tell Android, block by block,
  how long a block may take and how long it took (ADPF), so the system keeps the audio thread on a core and at a clock
  that meet it, instead of guessing from the load. The diagnostic says whether it was given.
- **A fast APK** on every build ("kadavra-fast-apk" beside the debug one): the release build — not debuggable, so the
  runtime optimizes the audio code fully — signed with the shared debug key, so it installs over the debug APK. For
  testing speed; not for distribution. The diagnostic now says which kind of build it ran on.
## 1.16.3 — Biology as a modulator
- **Organism**, a new modulation source (effects, channels, the master): Lambda's Biology as a modulator. It senses
  what it hears as Biology does — its **energy**, its **brightness** or its **activity** (the attacks) — each against
  what it has heard lately (it starts knowing the whole range and learns the mix over about 8 s), so it follows the
  music rather than fixed levels; its **MOOD** sets how slowly it follows, and it **BREATH**es a little on its own
  (seeded). It listens to its own sound or another channel's, like Level. Being a listener, it cannot be baked.
## 1.16.2 — A picture as a score
- **Picture…** (tap an empty place of a channel in the Tracker): notes read from a picture, written as a new block —
  **Steps**: Velazquez's STEP reading, the picture's columns as sixteenth-note steps and its rows as a major scale over
  two octaves (the bottom lowest), a lit cell plays, louder the lighter, a row lit across several steps one note held;
  **Chords**: its HARMONY reading, a chord a bar, left to right — the colours are the notes (red the root, green a major
  third…), how much of each the voices (up to four), how light the octave. Then it is notes like any others: any
  instrument plays them, they can be edited, moved, copied.
## 1.16.1 — Takes
- **TAKE** (the song's page): another performance of the same song — every seed it has moves together: the notes'
  probability, the arpeggiator's random choices, and every modulator's random, drift, chaos, automaton, field and
  equation r (the channels', the master's, each effect's). Step through takes and keep the one you like; back to 0 is
  the song exactly as it was made. Kept with the song; older songs are take 0, unchanged.
- Fixed: a song project's files were found (and renamed on the way in) by their quoted name anywhere in the song file —
  a file called like one of its fields ("take", "seed", "volume") was taken for a file, or the field's name renamed.
  Only values count now.
## 1.16.0 — Bake a modulation into automation
- **Bake** (an effect's MOD tab, on each modulation): what moves that control — every modulation to it, worked out
  along the song exactly as the modulation layer works it out while playing, synced sources on the song's beats — is
  written as an automation row over the whole song (a point every sixteenth of a beat, straight between), and the
  modulations go. Then it can be drawn on by hand. Undo brings them back. Only what needs no sound can be baked (not
  Level, Transients, Brightness, nor an equation that reads x).
- Automation reaches more: besides the delay's and the reverb's, every parameter the modulation layer moves (chorus,
  pump, crusher, tape delay, Charon's bands, the Safo and Mouton inserts…) can have its row.
## 1.15.1 — Stage 7: the audio code warmed up
- A few seconds after the app opens, a thread of the lowest priority plays every live effect, every kind of layer and
  CINDY's examples for a moment on throwaway copies (nothing in the song is touched): Android compiles code only once
  it has run often, and until then runs it many times slower — the first blocks of a new effect could overrun (the
  CI emulator's slowest blocks, 24 to 53 ms against a 23 ms budget, while 99 % stayed under 8). It stops when the
  app closes; an error in it never reaches the app.
- The benchmark shows each live case's slowest block after the first second beside its slowest overall, so a first
  block's wait for the compiler can be told from a real overrun.
## 1.15.0 — Per-note pressure and timbre
- Two new sources in the layer synth's routes, each note's own: **pressure** (its channel's pressure in MPE, the key's
  polyphonic aftertouch, or the keyboard's channel pressure) and **timbre** (MPE's third dimension, CC 74 — sliding a
  finger up and down the key). Route them to the cutoff, the level, the shape, anything a route reaches: only that note
  moves. A timbre sent before its note (as MPE does) is the note's from its start; a plain keyboard's CC 74 moves
  every note on its channel. (RANDOM was already each note's own.)
- Pressure still swells the note's level as in 1.9.2; with a route it can do more. Older instruments sound as before.
## 1.14.1 — Stage 7: oversampling, exp2 and the modular filter
- **Oversampling** (Heisenberg's distortion, every engine that oversamples): the half-band filters read a doubled
  history instead of wrapping every tap, compute only the taps that meet a sample (up-sampling stuffs zeros) and skip
  the outputs down-sampling throws away. Heisenberg's 4× multiband distortion: 5.6× → 15× real time on the JVM here
  (it was the heaviest insert, 1.8× on the CI's emulator).
- **2^x** (every pitch and envelope of the instruments): the power of two built from its bits instead of `Math.scalb`,
  which no runtime compiles inline — it was most of a modular voice's time.
- **CINDY's filter** under modulation: its resonance's damping worked out only when the resonance moves, not at
  every sample. The modular pad at 16 voices: 10.6× → 13.5×.
- **Every sound exactly as before**: the oversampler at 1×, 2× and 4×, Heisenberg's distortion one band and three,
  CINDY's four examples and 19 layer kinds checked sample for sample; 2^x compared bit for bit with `Math.scalb`
  over 200 000 values.
## 1.14.0 — Stage 7: the layer synth runs compiled
- The layer synth (every Sapphire instrument built from layers) had grown into one very long routine — past what a
  just-in-time compiler takes: on a desktop JVM it ran interpreted, and big routines compile badly on phones too. Each
  source now has its own (sample, pluck, wavetable, grains, waveguide, modal, FM, FM 4-op, additive, phase distortion,
  wavefolder, sub waves, resonator). **Every sound is exactly as before** (19 kinds of layer checked sample for sample).
  Measured on the JVM: strings 8 notes 3× → 17× real time, FM 4-op 2× → 20×, additive 32 partials 1.3× → 18×, bowed
  string 1.6× → 50×, a dense song 14× → 27×.
- A test reads the class files and fails if any method on the audio path grows past what a JIT compiles.
- The benchmark (Settings → Diagnostics) measures what 1.7–1.13 added: Heisenberg's granular, spectral and multiband
  delay, Wagner's shimmer, Charon's dynamic bands, the Safo and Mouton inserts, an effect under modulation, and FM 4-op,
  additive, modal, bowed and Guglielmo instruments holding chords — 30 cases.
## 1.13.5 — Velazquez as a source
- **Velazquez** as an instrument (+ Add → Velazquez, then a picture from the phone): the picture read as Velazquez's
  SPECTRAL mode reads it — the bottom low, the top high on a log axis, lightness the level — into the eight cycles of a
  wavetable, one per vertical strip, its 32 harmonics the strip's light at their heights (sloped by 1/√h, so white is
  bright, not harsh; a black strip is a silent cycle). The position sweeps through the picture and back (12 s each way);
  the wavetable editor's POS motion and frames change it like any other.
- In the wavetable editor, **Picture…** fills a table's frames from a picture the same way.
## 1.13.4 — Guglielmo as a live source
- **Guglielmo** as an instrument (+ Add → Guglielmo, or + Layer): its noise and drone played from the keys. Each note
  gets its own **bank** — noise through up to 16 resonant band-passes on its partials (**MODES**, **RESONANCE** 5 to
  1000, **STRETCH** like a stiff string's, **COLOR** darker towards the highs) — and its own **wall** of eight
  oscillators on the first six harmonics, detuned by up to **SPREAD** cents and swelling slowly on their own (**WALL**
  balances the two); a Lorenz attractor per voice (**CHAOS**, **SPEED**) bends the bank by up to ±3 semitones and
  swells the wall. The SHAPE motion moves the resonance.
- As loud whatever the resonance, the modes or the balance; stable; saved with the song; nothing allocated while it
  plays.
## 1.13.3 — Mouton's live freeze
- **Mouton** as an insert (+ Add → Space): its live form, a spectral freeze and smear. **FREEZE** holds every band of
  what comes in — its level and its own pitch — and plays it without end; **SMEAR** lets each band trail and swell over
  30 ms to 9 s; **SCATTER** washes the phases out (at 100 % the stretched sound of Mouton's Extreme mode); **WIDTH**
  scatters the two sides apart; **WINDOW** short, medium or long; **BLEND**.
- With SMEAR and SCATTER at 0 it passes the sound unchanged, a window late. As loud as what comes in whatever the
  scatter; the same at any block size; nothing allocated while it plays; SMEAR, SCATTER, WIDTH and BLEND can be
  moved by the modulation layer.
## 1.13.2 — Safo as a live insert
- **Safo** as an insert (+ Add → Space): grains of what comes in, taken **BACK** up to 4 s in the past, scattered by
  **SPRAY**, **GRAIN** 5 ms to 1 s long, **DENSITY** 1 to 200 a second, **PITCH** ± **SPREAD** in semitones (the length
  kept), **REVERSE** as a chance per grain, **PANNING** at random, **FEEDBACK** (grains of grains), **FREEZE** (the last
  4 s held) and **BLEND**.
- As loud as what comes in at any density and length; the same at any block size; nothing allocated while it plays;
  GRAIN, DENSITY, BACK, SPRAY, PITCH, SPREAD and BLEND can be moved by the modulation layer.
## 1.13.1 — Charon: dynamic bands
- **DYNAMIC** on every bell, shelf and tilt band of Charon: the band's boost moves by up to that many dB (− pulls the
  band down when it is loud: a de-esser, a tamed boom; + lifts it) as the band's own level goes over **THRESH** — all of it
  12 dB over. It adds to the band's own boost; it works per side in Left/Right and Mid/Side.
- Measured with a band-pass at the band, set every 32 frames in place (nothing allocated). Off, Charon is unchanged
  (checked sample for sample); in the module, the inserts and the mastering chain alike.
## 1.13.0 — Wagner: shimmer, gate, tail cuts
- **SHIMMER** on Wagner's COLOUR page: the tail pitched by **INTERVAL** (an octave by default; a fifth, down…) and
  fed back into itself — every pass climbs again as it fades; bounded even frozen and at full.
- **GATE**: the tail cut this long after the sound falls under **GATE AT** — the gated drums of the eighties.
- **LOW CUT** / **HIGH CUT** on the tail alone: a cleaner reverb under the bass, a darker, further one.
- Shimmer and the cuts can be moved by modulation. Algorithmic mode; off, Wagner is unchanged (checked sample for sample).
## 1.12.3 — Heisenberg: spectral delay
- **SPECTRAL** on Heisenberg's LOOP page: the sound cut into 513 frequency bands, each delayed and fed back on its
  own — **TILT** sends the lows or the highs back last (at its middle, all together: a plain delay), **SCATTER** moves
  each band's time a little at random (the repeats shimmer and smear). FEEDBACK feeds every band; FREEZE holds them.
- Up to 2 s; its memory is made the first time it is switched on (not on the audio thread). The loop's filters,
  shifts, diffusion, grains and taps stand aside while it is on. Tilt and scatter can be moved by modulation.
## 1.12.2 — Heisenberg: granular delay
- **GRAINS** on Heisenberg's LOOP page: what is heard and fed back is not one read of the line but grains of it —
  **GRAIN SIZE** (10–500 ms), **DENSITY** (1–100 a second), **SPRAY** (how far around the delay time), **GRAIN PITCH**
  (±12 semitones: with feedback, every repeat climbs again), **REVERSE** (each grain's chance of playing backwards).
- As loud as the plain delay whatever the size and density; a grain never reads past what has been written; with
  FREEZE, the grains read what the line holds. Size, density, spray and pitch can be moved by modulation.
## 1.12.1 — Heisenberg: multiband distortion
- **MULTIBAND** in Heisenberg's distortion: the sound split at **SPLIT LOW** and **SPLIT HIGH** (Linkwitz–Riley,
  summed flat) and each band shaped with its own drive — **DRIVE LOW**, **DRIVE MID**, **DRIVE HIGH** (moved by
  modulation too): a dirty middle over a clean bass, a crunchy low end under clear highs.
- Every shape but CRUSH; each band with its own oversampling and anti-aliasing; the dry part split the same way, so the
  MIX stays in phase. Off, Heisenberg is unchanged.
## 1.12.0 — Heisenberg: frequency shifter, diffusion, tap patterns
- **FREQ SHIFT** (−1000..1000 Hz) in Heisenberg's loop: each time round, every frequency moves by that many Hz — not
  semitones, so the repeats spiral up or down and turn metallic (a single-sideband shifter, the other side suppressed).
- **DIFFUSION**: four all-passes in the loop smear each repeat — from clean echoes to a wash near a reverb; the loop
  stays bounded at any feedback.
- **PATTERN** for the taps: even, rush (closer and closer), drag (further apart), swing.
- Both new loop controls can be moved by modulation. Off, Heisenberg sounds exactly as before (checked sample for sample).
## 1.11.4 — Waveguide models: blown reed and bowed string
- **Blown reed** and **Bowed string** (+ Add, or a new **Waveguide** layer with MODEL reed or bow): digital waveguides —
  travelling waves in delay lines, reflected at the ends, kept going by the breath or the bow while the key is held, dying
  away after. **BREATH** / **BOW WEIGHT** (the SHAPE motion moves it), **NOISE** (breath or rosin), **TONE** (how
  bright the ends reflect), **POSITION** (where the string is bowed: nearer the bridge brighter).
- In tune over the keyboard: the end filters' own delay at the note is taken off the lines (within 10 cents, tested from
  E2 to C6). The reed's tube gives odd harmonics, as a clarinet's.
- The bowed string runs at twice the rate and comes back through a half-band filter, its loss following the note; the
  controls span the region where the string keeps to its note (lighter or darker, a modelled string flips octaves).
## 1.11.3 — Modal synthesis
- **Modal** (+ Add → Modal, or a new layer): a struck body ringing in its own modes — **BODY** bar, marimba, bell,
  plate, drum, glass or string (their measured mode ratios). **RING** how long the fundamental rings, **DAMPING** how
  much sooner the higher modes die (the SHAPE motion moves it), **HARDNESS** the mallet (felt to metal; harder strikes
  brighter), **POSITION** where it is struck (the middle leaves out the modes with a node there).
- A second strike adds to what still rings; modes past the Nyquist frequency are left out; stable for any ring time.
## 1.11.2 — Four-operator FM
- **FM 4-op** (+ Add → FM 4-op, or a new layer): four sine operators connected by one of **eight algorithms** (from a
  single stack to four carriers), operator 4 feeding back into itself (FEEDBACK). Each operator: RATIO, LEVEL (a
  carrier's loudness, a modulator's depth), DETUNE and its own envelope (ATTACK, DECAY, SUSTAIN); OPERATOR steps
  through them. It starts as an electric piano (a body and a bright tine). The SHAPE motion moves every depth together.
- Kept clean at high notes: a connection whose first sideband would pass the Nyquist frequency is cut, and the depths
  are scaled together until what every carrier makes fits — what folds back stays more than 45 dB under the sound up to C7.
- The original two-operator FM stays as it was.
## 1.11.1 — Additive synthesis
- **Additive** (+ Add → Additive, or a new layer): up to **32 sine partials**. **TILT** sets their levels (0 all equal,
  1 a saw's, 2 a triangle's; the SHAPE motion moves it), **ODD / EVEN** keeps the odd or the even ones, **STRETCH**
  spaces them a little wider as they rise (bells, pianos), **HIGHS FADE** lets the higher ones die first as a note holds.
  The partials are drawn above the controls.
- Loudness stays the same whatever the tilt (the partials' levels are scaled together); a partial that would pass the
  Nyquist frequency is faded out, so nothing folds back.
## 1.11.0 — Phase distortion and wavefolding
- **Phase distortion** (+ Add → Phase distortion, or a new layer): a cosine whose phase is bent — **saw**, **pulse** or
  **resonant** (a peak that moves up the harmonics) — by SHAPE; its PW motion (now SHAPE) opens it at each note.
- **Wavefolder**: a sine folded back on itself by FOLD, from round to metallic; SYMMETRY moves it off centre for even
  harmonics (the offset this makes is removed).
- Both are **band-limited by the pitch**: how far they reach is capped so their harmonics stay under the Nyquist
  frequency — checked by spectrum: what folds back stays more than 50 dB under the sound up to G7.
- Every layer feature applies: envelopes, filter, motions, matrix, sub waves, resonator, MPE.
## 1.10.3 — Image and video feature curves
- **Curve** source: read from an **image** (column by column, left to right) or a **video** (frame by frame, ten a
  second, up to 512 values): brightness, motion, saturation, hue, red, green, blue, detail or height (where the light
  sits). The map is explicit: the feature, as measured or stretched to fill its range, then the route's depth, offset and
  curve. It plays once a cycle — a video's own length to start with, or any rate, or in time with the song.
- The video is read off the screen's thread at 48 pixels a side, upright as shown; the file is copied to the app's cache
  for reading and removed after; only the curve is kept with the song.
## 1.10.2 — Field as an instrument
- **Field instrument** (+ Add → Field): a seed's field as a wavetable — eight cycles read round a circle in the field at
  moments of its own time — its position swept slowly (every note together), so the field streams under the keys. It is a
  wavetable layer: envelopes, filter, motions, the matrix, the channel's modulators and MPE all apply.
- **Field…** on any wavetable layer: every frame from a new seed's field (the seed's own family or one of Lambda's six).
## 1.10.1 — Field as a modulation source
- **Field** source: the seed's field (one of Lambda's six families, or the seed's own) read along the path the Field
  module plays it, once a cycle — free at its rate or in time with the song; a new seed is a new movement, the same
  seed always the same. On every MOD tab and as channel and master modulators.
- The field's value is now worked out on its own, allocation-free, for the audio thread; the Field module's sound is
  unchanged (checked against a hash of its output from before).
## 1.10.0 — Equation, Chaos and Automaton modulation sources
- **Equation** source: a formula you type, of `t` (seconds), `p` (its own phase 0..1, free or in time with the song),
  `b` (the song's beats), `x` (the level of what it hears) and `r` (a random value each cycle); + − × / % ^, parentheses,
  `sin cos tan abs sqrt exp log floor ceil frac tanh sign tri min max pow atan2 step clamp`, `pi`, `e`. Compiled once,
  off the audio thread; a formula that cannot be read is shown in red and not taken.
- **Chaos** source: Lorenz's system, its rate and how wild it is (CHAOS: from a spiral that settles to a path that never
  repeats); the same seed, the same path.
- **Automaton** source: a row of 16 cells grown by one of Wolfram's 256 rules once per cycle (free or in time); the four
  middle cells read as a stepped value. "Rules" lists those that keep growing.
- On every MOD tab and as channel and master modulators. Older songs play as before.
## 1.9.2 — MPE, pitch bend and aftertouch from MIDI
- **MPE in.** From an MPE controller (USB or Bluetooth MIDI, lower zone): each note's own **bend** (48 semitones on
  its member channel, the MPE default) and **pressure** (pressing harder swells the note, up to twice as loud); the
  master channel's bend moves every note. A bend sent before its note (as MPE does) is kept for it.
- **Plain keyboards**: the pitch wheel (±2 semitones, every note) and aftertouch — channel pressure for the notes on
  that channel, polyphonic aftertouch per key — now reach the synth the keys play.
- Through Sapphire's instrument queue (the audio thread applies them between blocks, as the notes).
## 1.9.1 — duophonic and paraphonic voices
- **Duophonic** (VOICE → MODE): two voices; a third note takes the older one, and when a key is let go a note still
  held that lost its voice comes back — the two-voice leads and basses of the late 70s.
- **Paraphonic**: many pitches, one envelope — a note played while others are held joins their envelopes and LFOs
  where they are (no attack of its own): chords that swell as one, pads that breathe together.
- The modular patch keeps mono, legato and poly (its list and its cycle key no longer offer the two new modes).
## 1.9.0 — the synth hears the channel's modulators
- **The synth hears the channel's modulators.** In an oscillator's MOD section, a route's source can now be
  *modulator 1* to *modulator 4* — the channel's Modulators box: one channel LFO giving every voice the same vibrato
  or filter sweep in time with the song, the kick's level (another channel) closing the pads' filter on each hit, the
  vocal's brightness opening a synth.
- A route that does not read them sounds as before; songs before 1.9.0 are unchanged (the sources keep their names and
  places).
- docs/EVOLUTION.md: stage 3 changed — the synth's matrix stays where it is (per voice, cheap) and reads the shared
  modulators, instead of being moved onto the shared routes (which risked every old patch's sound).
## 1.8.2 — the master's modulators; live rings
- **A recording closed at once keeps its last samples**: the writer thread read the ring once more after the stop
  (it could see the ring empty just before the last samples arrived and stop without them — found by CI's
  MicPipelineTest).
- **The master's modulators.** On the master, + Add → *Modulator*: the same box as a channel's, shared by the master's
  effects ("LFO 1 · master" in their MOD tab) and lowering the master's **VOLUME**. A sound-reading modulator hears the
  whole mix (or a channel).
- **Live rings.** While the song plays, each moved control (∿) shows a thin ring on its slider: where the modulation
  has it right now, travelling around the bead (the setting).
## 1.8.1 — a channel's modulators
- **A channel's modulators.** + Add → *Modulator* puts a **Modulators** box on the channel: each modulator (LFO,
  Random, Drift, or a sound's Level, Transients, Brightness — the channel's own or another's) has its own controls and
  can move the channel's **VOLUME** (lowered by it, never raised: an LFO makes a tremolo, a level a duck) and **PAN**
  (either way, half the field at full depth).
- **Shared by its effects**: an effect's MOD tab → + Modulation lists the channel's modulators first ("LFO 1 ·
  channel"): one LFO can move a delay's time, a filter and the pan in step.
- Removing a modulator removes what read it; songs before 1.8.1 have none and sound as before.
## 1.8.0 — one channel moves another; Charon and Wagner modulated
- **One channel moves another (the feature sidechain).** A Level, Transients or Brightness source has *Hears*: its own
  sound (the sound coming into the effect) or any channel's (after its effects) — the kick's attacks crunching a
  Crusher on the bass, a vocal's level opening a delay on the pads, a lead's brightness darkening a reverb.
- **Charon moves**: each band's frequency, boost and Q ("FREQ 3"), and the output — the band's filters recalculated in
  place, the same coefficients as its design, nothing allocated; a band moved by a route keeps its filters even at
  0 dB, so a sweep can start from flat.
- **Wagner moves**: decay (RT60), damping, diffusion, movement, width, mix and early/late — worked out again in place.
  (Size and pre-delay move the delay lines: automation only.)
- **Marks**: a control a modulation moves shows ∿ after its name.
- The allocation test of 1.7.0 reaches the thread's counter by reflection (CI's unit tests compile against android.jar).
## 1.7.0 — modulation: effects that move while they play
- **Modulation (stage 1 of docs/EVOLUTION.md).** An effect's **MOD** tab: *+ Modulation* asks what moves it — an
  **LFO** (sine, triangle, saw, square), **Random** steps, a **Drift**, or the sound coming in: its **Level**, its
  **Transients**, its **Brightness** — and which control it moves; each modulation has its **DEPTH** (−100..100 %, the
  other way when negative) and its source's own controls (rate, or a cycle in time with the song: 1/16 to 4 bars;
  attack and release; sensitivity; smoothing). Several may move one control: they add up.
- **What can be moved**: Heisenberg (time when free, feedback, delay mix, drive, distortion mix, the loop's low- and
  high-pass, shift, modulation depth and rate), Chorus (rate, depth, width), Crusher (bits, rate, drive, tone, output),
  Tape delay (time, feedback, wow, flutter, tone, drive, echo), Pump (depth, release, curve, offset). A moved delay time
  glides (30 ms) so it never clicks.
- **How**: `com.kadavra.signal` — sources, routes and a wrapper that plays the effect in control blocks of 64 frames
  counted from the start, so a song renders the same in any block size, live or exported; nothing is allocated while it
  plays; a depth of 0 is exactly no modulation; automation still sets the control, the modulation moves around it.
- Songs saved before 1.7.0 open with no modulation and sound as before.
## 1.6.1 — the view stays where you leave it
- **The view stays where you leave it.** Sapphire's Tracker and piano roll no longer follow the needle by default:
  playing, pausing, writing, editing and selecting never move them — only your hand does (pan, zoom, Fit, the needle
  dragged on the ruler).
- **Follow is a kept choice of each**: ⚙ → Tracker → *Tracker: follow the needle* (also in the Tracker's More…) and
  ⚙ → Tracker → NOTES → *Piano roll: follow the needle* (also the roll's new **Follow** key). On, the view moves only
  while the song plays, and rests for 2.5 s after a touch, as before.
- **A fitted piano roll keeps its scale** while its block grows (or shrinks) around the notes being written; Fit fits
  it again.
- Words for the Tracker's More… list (*follows the needle (while playing)*, *stays where you leave it*) in the eleven
  languages.
## 1.6.0 — all rights reserved to Numinal; the Tracker left to right by default
- **All rights reserved to Numinal.** A `LICENSE` file: © 2026 Numinal, no licence granted; the fonts (Inter,
  Fredoka, DejaVu Sans Mono) and the sounds by others (Salamander Grand Piano V3 by Alexander Holm, CC-BY 3.0; VSCO 2 CE
  and VCSL by Versilian Studios, CC0) keep their own licences, listed there. The README says it too.
- **⚙ → About** (every studio's gear): the notice and those credits, in the eleven languages. The gear's page keys are
  at most four a row (nine pages: three rows of three).
- **Nothing says what Kadavra costs** — the price is not decided: the store's texts and feature graphic, the privacy page
  and the plan no longer say "free" (they still say: no ads, nothing collected). The release guide tells what a free or
  a paid listing means; F-Droid (free software only) is no longer offered.
- **The Tracker left to right by default**: a new install (or settings without that choice) has time running to the
  right, the channels in rows; a choice already made is kept. In ⚙ → Tracker → Direction, **⇆ Left/Right** is first.
## 1.5.9 — the app's ID spelled right: com.kadavra
- **The app's ID is com.kadavra** (it was misspelled com.kadrava.audio), fixed before the app reaches Google Play,
  where an ID can never change. The code follows it: every package is com.kadavra.
- **On a phone that has an earlier Kadavra** this version installs as a **new app** beside it: Android sees another
  app. The old one's settings, current session, projects kept inside it and sample bank stay with it — export the
  projects you want (Projects → Export) and import them here; songs in Documents/Kadavra/Projects open as they are
  (allow the folder once again). Then the old app can be uninstalled.
- The drum kit's line ("kit Punch") translated.
## 1.5.8 — what each addable module does, the messages and steps, in every language; the dB numbers lined up
- **Translated, all of it**: the line under each instrument and effect in **+ Add** (what it does), the sections, the
  limits ("a channel holds 4 instruments at most"); the **messages** at the bottom of the screen; the **steps** of the history
  ("delete notes", "move block"…); the meters' headings, the export's checks, the dither choices, the diagnostic report —
  about 400 more texts in each of the eleven languages. Sentences with a name or a number in them are translated around it
  ("Add to Channel 3", "3 more pages · 21 more controls"); what you type (a search) and names (songs, channels, pads,
  tracks) stay as they are.
- **The dB numbers** beside the waveform (Kadavra and Lambda): right-aligned in their column, digit under digit, each
  centred on its line by its own height, with a true minus sign (−12).
- The track's name on the waveform is no longer passed through the translation (a track called "Drums" stays "Drums").
## 1.5.7 — ready for Google Play: Android 16 as the target, the app bundle, the store's art
- **Android 16** as the target (API 36, as Google Play asks of new apps and updates since 31 August 2026), built with
  the Android Gradle plugin 8.12.2 on Gradle 8.13. The app was already drawn edge to edge, handles no back key of its own
  and has no native code, so nothing changes in how it is used.
- **The app bundle**: the release workflow now also makes `Kadavra-<version>.aab`, signed with your key and checked not to
  be a debug key — what Google Play takes.
- **The store's art** in `fastlane/metadata/android/en-US/images/`: the icon (512 × 512), the feature graphic
  (1024 × 500) and six screenshots; `tools/store/make_art.py` draws the first two from the launcher icon.
- `docs/RELEASE.md` § 6: publishing on Google Play, step by step.
- The device walk picks the theme list's own Kadavra item (the logo is also called Kadavra).
## 1.5.6 — the themes Kadavra, Negative, White, Celeste and Dorfic, the light of every touch, the sliders' glide
- **Themes** (⚙ → Screen → Theme): **Kadavra** (the black design, as always), **Negative** (1.5.5's light, renamed),
  and three new ones that keep the colours: **White** (light grey ground, white panels, graphite words), **Celeste** (a
  calm, soft blue ground, frosted panels, sky-blue lit keys, navy words) and **Dorfic** (warm white, the lit keys and
  the glass's rims in orange). In each, the logo's dots, the meters and the studios' marks keep their own colours —
  darkened only where they would fade into the light ground — and stay apart from one another. The dark grey is gone.
- **The light of every touch**: the light a held key showed now comes to every quick tap too — it rises in a few
  frames, a soft glow spreads from where the finger touched, and it fades on a gentle spring; a key that becomes
  selected flares once and settles into its light.
- **Sliders**: the bead rises as soon as the finger touches (not only once it moves) and glides back softly; a value
  set by typing glides there.
- **Animations** (⚙ → Screen): off, everything changes at once (as the phone's own "remove animations" does).
## 1.5.5 — What to do translated, the screen turning with the phone, safe area and display scaling, light and dark grey
- **What to do translated**: the list behind the ? (what you want to do, and what each does under it) in all eleven
  languages beside English.
- **The screen turns with the phone**, now the default: ⚙ → Screen → **Rotation** — Automatic (as the phone's own
  rotation setting allows), Upright or Sideways (the old Landscape switch). A phone that had landscape chosen starts on
  Automatic.
- **Safe area** (a page of its own in the ⚙): extra room kept clear at the **Top**, **Bottom** and **Sides** (0 to 48 dp),
  the **Camera** hole (kept clear upright only, always or never); **Display scaling**: the **Size** of the whole app (80 to
  125 %) and its **Corners** — almost square, slight, rounded (as before), very rounded, or the screen's own corners.
- **Themes**: ⚙ → Screen → **Theme** — Black (as designed), **Dark grey** or **Light**; the titles' letters and the
  studios' colours stay as they are under each.
- Portuguese: the glass's Light effects are *Efeitos leves*.
## 1.5.4 — eleven languages with their manuals, the mixers' channels fading under the row above
- **Eleven languages**: French, Russian, Chinese (Simplified), Korean, Hindi, Bengali, Arabic and Urdu join
  Portuguese (Brazil), Spanish and Japanese — every word on screen (settings, values, lists, sheets, messages) and
  **the manual**: the ? sheets (a module's and the whole manual) open in the chosen language, block by block, the
  English kept only where a block has no translation yet. Arabic and Urdu are written right to left inside the same
  window.
- **Portuguese as it is spoken**: Alongamento (not Esticamento), and other words reread — a struck sound's ring is
  its Vibração, a pattern's DROP is Descartar, the Twilight's INSERT is Inserir; Spanish slices are Cortes.
- **The mixers fade**: the channels slide under the master (Kadavra) or under the keys above (Sapphire's column)
  with a soft blur at the edge, instead of a hard cut.
## 1.5.3 — no gaps while looping, Japanese, lists instead of cycles, the gear by pages
- **No gaps while looping**: with Loop on, every 9 seconds or so the playback fell silent for up to a second, in
  bursts. The disk streamer keeps the loop's start loaded beside the next two seconds; both lived in one ring of 96
  pieces, and every 96 pieces (9 s) the play position landed on the loop start's places — the two took them from each
  other on every round, the audio read silence. The loop start has its own places now (measured: no silent block, and
  356 loads in 30 s instead of 8 500).
- **Japanese**, beside Portuguese (Brazil) and Spanish; and in all three every module's settings and values, the
  lists, the sheets and the messages — the audio world's words as the localised studios name them, the modules' names
  and Kadavra's own words as they are.
- **Lists instead of cycles**: every key that went round its values with each tap (a module's mode, window, shape…,
  the Routing's output, sidechain and automation mode, the meters' FFT, averaging, hold and target, fades, nudge step,
  session rate, the tracker's step and length, a channel's FX, the keyboard's velocity, Merge's sources, Velazquez's
  view, a curve point's shape) opens a small list of them; on/off stays one tap. The lists are small (not the width of
  the screen).
- **The gear by pages**: the studio's own first (Kadavra and Lambda: sound out and waveform; Sapphire: Song, Tracker,
  Files), then **Screen**, **Language**, **Sound** and **Diagnostics** — no sliding row named APP; each setting a row
  with its value, the Tracker's direction from a list.
- **A window over another blurs it** (a list over the gear's sheet showed the sheet sharp through it).
- **Sapphire's ?** at the end of the window's top row, Projects, New and Jobs beside the scale (off the mixer's foot).
## 1.5.2 — no stutter, no clipping
- **No stutter at play**: each play began with a buffer of two small blocks (about 8 ms) that grew only after the
  phone had clicked — at every play and every resume. A session at 44.1 kHz on a 48 kHz phone (the usual case) is not
  given the system's low-latency path, so its track is mixed the ordinary way, whose minimum is far above that: it
  clicked several times each time. Now the output asks which path it got: on the ordinary one it starts at the system's
  minimum, with larger blocks (the audio thread wakes less often), and on any path it starts where this phone already
  needed to be (kept while the app runs), its whole buffer filled before it starts. The low-latency path starts at four
  blocks (was two).
- **No clipping**: the master's limiter looks at the whole block before it plays it — each peak's gain is already
  down when it arrives (in about 1.5 ms), so no frame ever passes the knee and the soft clip bends nothing; below the
  knee every frame is untouched, as before. The metronome's click joins softly (it was cut at full scale over a loud mix).
- **Meters fall at a stop**: they kept the last level (often in the yellow) after a stop or a pause, in every studio;
  now they read nothing, and Sapphire's scopes go flat.
- **Cooler when nothing plays**: after a stop Sapphire's studio kept seeing its last sound in the scopes and redrew
  20 times a second for as long as it stayed open; it rests now.
- Measured: nothing on the audio thread allocates memory while playing (mixer, Sapphire's player, every insert).
## 1.5.1 — the whole width, rows that never slide
- **The whole width**: sideways the camera's hole no longer keeps a band clear at one side — the window takes the
  screen from edge to edge. The logo keeps its own width (the status in what is left after it) and stays on one line.
- **Rows that never slide**: the window's two rows of keys start and end together and never slide sideways; on a
  screen too narrow for them they are drawn a little smaller, all keys still there. Sapphire's gear moved to the
  transport's row, after Undo and Redo (as Kadavra and Lambda have it); the ? at the foot of its mixer is small, at
  the left.
- **Kadavra and Lambda, each place on its own**: the view's time is the selected place's own — a shorter audio is no
  longer drawn against the longest one — and play ends where it ends. The mixer's **M** (the studio's master and its
  screen) is gone; **Gain · Pan** opens the place's sliders. An older session whose studio level was moved still shows
  that slider, to bring it back.
- **Sapphire's channel in the window**: its header lines up with the window's — ≡ and the name under the studios' keys,
  the wave (less round) from the transport to ✕. With a module open there is no header at all (Undo, Redo and ? are
  around it). The **keyboard** shows only while an instrument (or the arpeggiator) is open, everywhere; folded, the
  list takes the room.
- **The piano roll** goes down to the bottom while its block has no notes; the velocities' lane comes with the first.
## 1.5.0 — a tidier window, a cleaner and lighter sound
- **The landscape window, tidied**: the status (and the version) beside the logo; the mixer a column the whole height
  of the screen, always there (a channel open too). The rows beside the studio keys spread to the same edges, every key
  one height. Kadavra and Lambda: the Undo and Redo beside Loop went (they are in the row below); the gear took their
  place. Sapphire: Undo and Redo stay beside Loop, lined up; its gear after Jobs.
- **Kadavra: Import or Eject** — Import while the track is empty, Eject once it has its audio. **Remove** is gone
  everywhere (Eject does the same).
- **Sapphire, a channel open in the window**: one compact row — ≡, the name smaller, the channel's scope to its right,
  ✕; the volume, pan, S and M row went (the mixer at the right does it); the channel's menu keeps automating and
  rendering its mix. The piano as it was.
- **Sapphire's mixer**: the master's row at the top, under the meters and Gain · Pan · Volume; the ? at its foot.
- **The grid's key** in the Tracker's corner, left of the bar numbers, when the Tracker runs left to right.
- **Sheets** (the gear's General and the rest) sit in the middle over everything, all of it blurred behind.
- **The sound**: a safety limiter on the master rides the level down before it would clip (below it nothing changes);
  the output buffer grows further (to about 85 ms) and faster when the phone clicks; Sapphire's synth about twice as
  light (no per-sample switching, a sine table, the filter's envelope per block); the chorus makes no garbage while
  playing. **Sliders** send their value about 30 times a second while dragged (the song is rebuilt that often, not at
  every touch), and the moving parts redraw about 30 times a second while playing — less heat.
## 1.4.0 — the landscape window, Portuguese and Spanish
- **The landscape window** (the default sideways): the whole screen one glass. At the top, the logo — eased a little
  smaller, and back when the window goes — with the studios' keys under it; beside them the tempo, metre, metronome and
  scale (Kadavra and Lambda: the module's arrows) and the studio's keys (Projects, New, Jobs, ⚙), and under those the
  transport with Undo and Redo and the status. The work fills the rest: Sapphire's studio, or Kadavra's module and view.
  **The mixer on its side** lies over the work at the right: MIXER and its keys on top in two rows, the channels one
  under the other with their meters filling left to right and M over S, the master's row at the bottom, the words
  upright. A channel open: its keyboard at the bottom centre, three octaves, taller keys; the channel's screen in the
  middle, no wider than it needs. **Islands** (the gear) brings back the two columns of 1.2.0.
- **Portuguese and Spanish** (⚙ → Language): the keys, titles, menus and settings; the audio world's words (Master,
  Envelope, LFO, Pan, Solo, the parameters' names) stay; Jobs is Tarefas / Tareas. What TalkBack reads, the manual and
  names stay as they are.
- **Slides**: the dot is where the glide arrives — sideways along the note (when), up or down to the note it goes to (a
  connected slide only sideways); dragging the note itself bends the curve. Connect slide works in the curves' mode too.
  Two fingers sliding sideways together set the vibrato's attack (it grows in later or at once; a buzz at once). A 1.3.0
  slide sounds as it did.
- **Pictures**: the envelope and LFO on black, a solid faint grid, a white line, a little taller; the LFO is not
  numbered.
- **The Tracker**: no S and M in the heads (the mixer has them), the heads narrower; the heads' band starts under the bar
  numbers (the corner is empty); one + only, after the last channel — it adds an instrument, audio, an empty channel or
  a row of automation. The way time runs is named Up/Down or Left/Right.
- **Sheets** sideways: centred, about three quarters of the screen at most (never edge to edge).
## 1.3.0 — slides and vibrato on notes, full screen
- **Slides and vibrato** (Sapphire's piano roll): a selected note's **Slide** pill puts a black line on it. The
  curve key **∿** (where the scale was; only with a slide in the block) turns the roll to the curves: drag a sliding note
  sideways for its curve and up or down for where it goes; drag its dot for when the glide starts; with it selected, two
  fingers closer together give it a vibrato, apart take it away (a short buzz when it is gone). Hold another note while
  one is selected: **Connect slide** — the earlier glides into the later (the line breaks between them, never drawn
  without a note). Connected notes marked together share one vibrato. A vibrato goes ±0.6 semitone at most. Played by
  every instrument, as the note's pitch curve.
- **Notes**: a note drawn is not selected (the next tap draws the next); a tapped note is not heard again (drawing and
  moving one are; a group moved is not). Two quick taps delete a note — or the marked notes (both in General → NOTES).
  Holding empty space with notes copied marks a short fading line with **Paste here** (the needle stays); what is
  pasted stays selected to be moved together.
- **Pictures**: the envelope and LFO pictures on deep blue, a dotted grid of 2 × 4, one near-white line, no glow.
- **Full screen**: the clock and battery bar is hidden (⚙ → Status bar brings it back); the camera's notch is kept clear.
- **The open module**: its ˅ (back) in its own head, left of its ≡; ? in the header's corner, Undo and Redo beside it.
  Folded, a module is moved by a hold anywhere on its head.
- **The scale** in the top row, left of Undo and Redo.
- **The Tracker's heads** no longer spill into the corner over the bar numbers when scrolled: they dissolve there.
## 1.2.0 — one module at a time, the same mixer, landscape
- **One module at a time** (a Sapphire channel or the master): the modules are listed by name; a tap opens one over the
  whole studio — the tempo row steps aside, the header shrinks to ≡, the name, Undo/Redo, ? and ˅ (back). A module just
  added opens at once. No fold arrows.
- **LFOs where they act**: LFO 1 under the ENVELOPE (on: it moves the level), LFO 2 under the FILTER (on: the cutoff) —
  on/off, their picture, where they go and how much, shape, rate, sync, delay. No LFO section; no wave picture on SOURCE.
- **Sapphire's mixer is Kadavra's**: the same header, strips (number, two segmented meters, two round keys — here M and
  S written on them — and a line of the channel's colour) and M column; channel 64 slides wholly out of the fading edge.
- **The gear on Sapphire's bar** (by Projects, New, Jobs); the Tracker's Down/Across is in it.
- **Piano roll**: a tapped note (or notes marked by a hold and drag) shows Copy, Delete, Snap, More… at once; drawing a
  note shows none. A hold on empty space marks a dashed line: Paste here, or the needle there.
- **Automation**: the pencil ✎ (off by default) draws with the finger; off, a finger moves the lane and two zoom it. A
  point added (or moved) past the block's end makes the block longer.
- **Landscape** (in every gear): the whole app sideways — two columns, the same parts: the logo, the studios and the
  module at the left, the view, transport and mixer at the right; Sapphire's studio takes the right. Portrait stays the
  default. The gear sheets scroll only when they do not fit.
## 1.1.0 — each studio on its own, a gear everywhere, pictures of the sound
- **Each studio on its own**: leaving a studio, or another place of it, pauses playback and lets go of every note. The
  mix (M) and Every audio export only the open studio's places, as long as they sound. A Sapphire channel goes out
  from its first sound to its last; the song keeps its start and loses the silence after its end.
- **A gear in every studio**: Kadavra's and Lambda's ⚙ holds Export…, Scrub on/off and Freeze, the app's settings
  (light effects, boot sound, steady output) and **Diagnostics…** (what was Bench). Sapphire's General has the same
  app row, fits without scrolling, and its titles are white.
- **No Apply, no Listen**: Process puts its result in place by itself — in the track it was asked for, or back where a
  selection sent from Twilight came from; Preview plays (A/B on a Twilight preview). Tools… left the edit bar.
- **What to do** (it was Tasks): behind the ?, a guide to everything Kadavra and Lambda do (and Sapphire for a song),
  each opening the studio, module and page that do it.
- **Jobs**: no number — a white dot sending out rings while something is processed, a still dot for a finished job
  not yet seen; the list opens in the middle over the blurred studio.
- **Undo and Redo** are two arrow keys everywhere. Sapphire's top row: tempo, metre, metronome, Undo and Redo on the
  left, plain keys; the ? on the right.
- **Sapphire**: an open channel's keyboard takes the mixer's place at the bottom (back to the mixer on leaving). MOTION
  is gone; the ENVELOPE, FILTER, LFO and SOURCE sections show small pictures of what they shape, in the channel's colour
  (amp and filter delay and hold moved to ENVELOPE and FILTER). A channel's colour stays visible: its brightness only
  goes as far as it can still be seen.
## 1.0.0 — the first complete version (for your approval)
The 0.99 line, gathered (no new feature in 1.0.0 itself; the screens walk adds a Convolver to a channel):
- 0.99.0 — songs as **.kdv** files in Documents/Kadavra/Projects; sample banks are any folders you choose.
- 0.99.1 — **low-latency output** (blocks of the phone's bursts, a buffer that grows only after underruns); Steady output.
- 0.99.2 — **TalkBack** names and plays every key of a channel's keyboard; bigger top-row keys; Sapphire's code in four files.
- 0.99.3 — **Multiband**, **De-esser**, **Transient**; **sidechain** between Sapphire channels; the piano roll's **More
  edits** (quantize %, swing, humanize, velocity, reverse, invert, strum).
- 0.99.4 — twelve **instrument presets**, drum kits **Lo-fi, Trap, Techno** (Boom and Punch renamed), SoundFont
  **VARIATION**.
- 0.99.5 — **Dynamic EQ**, **Tape delay**, **Convolver** (real-time convolution on Kadavra's own spaces); Wagner rooms
  Studio, Spring, Vast.

**State**: a candidate for your approval on the Galaxy A55 — not published, no release made, the licence still to be
chosen by you.
## 0.99.5 — dynamic EQ, tape delay, convolution, more rooms
- **Dynamic EQ** (+ Add → EQ): one band (FREQ, Q) that cuts when loud, lifts when loud or lifts when quiet, by up to
  RANGE with its own threshold, ratio, attack and release; at rest it is exactly transparent.
- **Tape delay** (Space): an echo through a tape loop — TIME or SYNC (1/4 … 1/8 dotted, triplets), FEEDBACK (saturating,
  so it never runs away), WOW, FLUTTER, TONE (darker repeats), DRIVE, ECHO; changing the time sweeps the pitch like tape.
- **Convolver** (Space): convolution reverb in real time (partitioned, overlap-save, 256-frame blocks) on responses
  Kadavra makes — Room, Hall, Plate, Cathedral, Bright space, Dark space — with LENGTH (0.2–2.5 s), PRE-DELAY, TONE,
  WIDTH, WET. A new space or length makes a new response; wet and width move live.
- **Wagner rooms**: Studio (a short dry booth), Spring (short bright metallic lines), Vast (a 12 s space).
## 0.99.4 — more instruments, kits and living SoundFonts
- **Twelve instrument presets** (a layered instrument's ‹ › choose them): Acid bass, Detuned bass, Boom bass, Wobble
  bass (filter on an LFO locked to 1/8), Rave hoover, Brass stab, Square lead, Drawbar organ, Lo-fi keys, Choir (formant
  filter), Nylon pluck (plucked string), Ambient drone. Twenty-six in all.
- **Drum kits**: Lo-fi (dark, driven, swung), Trap (long boom, crisp hats), Techno (driven kick). The kits once named
  after machines are Boom and Punch; songs that name the old ones still find them.
- **SoundFont VARIATION** (LEVEL section): each note a little different in pitch (±6 cents) and level (±1.5 dB) at
  100 %, so repeated notes do not sound like a machine. Off by default; a stereo pair varies together. (A SoundFont has
  one sample per note: this is not true round robin; release samples remain for later.)
## 0.99.3 — multiband, de-esser, transients, sidechain, note tools
- **Multiband** (an effect everywhere: Sapphire channels and master, tracks, buses): three bands with crossovers that
  sum flat, each compressed apart (threshold each, ratio, speed) with its own gain.
- **De-esser**: listens above FREQ and turns down a loud "s" — only that band (split) or the whole sound (wide), at most
  RANGE dB; LISTEN plays what it hears.
- **Transient**: the attack and the sustain of each hit louder or softer (±12 dB), whatever the level.
- **Sidechain between channels**: a compressor or gate on a Sapphire channel listens to its own sound or another channel's
  ("Key: 1 Kick" on its box) — the kick ducking the bass, the voice ducking the pads.
- **Piano roll → More edits…**: quantize to the grid or half way (the ends kept), swing, humanize (repeatable), crescendo,
  decrescendo, even out or widen the velocities, reverse in time, invert the melody, strum chords up or down.
- Device walk: the keyboard's description is on its frame (0.99.2's key nodes hid it from the accessibility tree), the
  black keys' nodes on top.
## 0.99.2 — keys for every finger and for TalkBack
- **TalkBack on the keyboard**: every key of a channel's keyboard is its own node, where it is drawn, named ("F sharp
  3"); a double tap plays it briefly. Before, the keyboard was one picture.
- Sapphire's top row: Undo, Redo and ? are bigger targets (40 × 36 dp, were 34 × 28).
- Output: a phone whose bursts are longer than 1024 frames (the emulator's 1088) writes whole bursts.
- Code: `SapphireStudio.kt` (3070 lines) is split, unchanged, into the studio and its Tracker, `SapphireNotes.kt` (piano
  roll, automation editor), `SapphireChannel.kt` (a channel's and the master's screens) and `SapphireSheets.kt`.
## 0.99.1 — low-latency output
- **Low-latency output**: blocks are whole bursts of the phone's audio (at least 192 frames, at most 1024) and the device
  buffer starts at two blocks, growing by one after each underrun (to eight at most) — the smallest delay the phone keeps
  without gaps, found while playing. Before: four blocks of 1024 frames (≈ 85 ms at 48 kHz).
- **Steady output** (Manual's keys): the 0.98 sizes, for a phone that clicks with the small ones; a running player starts
  again with the new sizes (never during a recording).
- The routing sheet shows the output delay while playing; the diagnostic measures with the player's own sizes.
- The pre-roll wait for streamed tracks is counted in frames, so it lasts as long whatever the block.
## 0.99.0 — .kdv songs, the Projects folder, sample folders
- **.kdv**: one file holds a Sapphire song and everything about it — channels, blocks, piano-roll notes, automation,
  mixer, modules — and the list of the sounds it plays (samples, SoundFonts), each with a fingerprint to be found again.
- **Projects** (Sapphire → Projects) is the app's own folder, always **Documents/Kadavra/Projects**: seen in the phone's
  Files, kept if Kadavra is removed (allowed once). Folders inside it as you like; songs saved (into their own file a
  little after each change, or as a new one), opened, renamed, coloured, moved, duplicated, deleted.
- **Import** .kdv files or whole folders of them (their folders kept); **export** some — or all at once — with the audio
  inside (opens on any phone) or without (smaller).
- **Opening a .kdv** brings its sounds in: from inside it, from the app, from the sample folders, the Kadavra Console;
  still missing, from the phone's music (the permission is asked for then). What is not found is said.
- **Sample folders**: a sample bank is now any folder of the phone you choose, as many as you want; its sounds are the
  audio files in it and its folders (WAV, MP3, FLAC, OGG, M4A…). The banks of the old Kadavra folder are brought in, and
  its projects (0.92–0.98) can be brought as .kdv files.
## 0.98.0 — the microphone in the transport, a loop without gaps, soft sheets
- **The microphone** records from the transport: an icon beside the red record key (Kadavra). **Monitoring** keeps its
  place in the bar, now a signal icon (a dot with waves around it).
- **Loop** goes back to the start — or the start marker — as soon as the content ends: a song at the end of its last bar
  (a block ending on a bar line: right there; inside a bar: when that bar is over), audio at its end. No more silence of
  the release tail before it comes back, no more returning to wherever play began, and audio of tracks not being heard
  no longer lengthens it. ⟳ without markers loops the content as it grows.
- **Sheets**: the dimming behind them fades out with rounded corners (no hard square inside the studio), the blur
  behind Sapphire's sheets has soft edges, and Kadavra's and Lambda's Export sheet now blurs what is behind it.
- **Tracker**: tapping an empty place of the master marks it in the master's column (the line no longer jumps away).
- **No All key**: each audio is seen alone, tapped in the mixer; Sapphire is where audio is arranged.
## 0.97.0 — Lambda's field as video
- **Export → Field video** (Lambda): an MP4 of the Field module's settings — the field moving in time, the point its
  sound is reading (a white dot with a fading trail, along the path the sound follows), and that sound, made again from
  the same settings so picture and sound are one field. 720 × 720, 24 frames a second.
## 0.96.0 — Console Bank 3
- **Kadavra Console Bank 3**: every sound of Bank 2 as it was, and **56 new presets** in six families of its own, all
  synthesized:
  - **Experimental**: glass drone, spectral fog, circuit-bent FM, ring bell, bowed metal, granular haze, tape choir,
    detuned organ, feedback pad, alien pluck;
  - **Breakcore**: reese bass, hoover, rave stab, gabber lead, jungle sub, acid line, break bell, static pad;
  - **Hyperpop**: supersaw, bubble pluck, vox chop, boom bass, sparkle bell, pump pad, pitched lead, plastic keys;
  - **Dreamcore**: liminal pad, pool room, mall choir, underwater keys, music box dream, distant strings, glow bell,
    sleep flute;
  - **Console era**: pulses (12, 25, 50 %), 4-bit wave bass and organ, stepped triangle bass, metal noise, arcade lead,
    disc-era piano, strings and choir, FM chip bass and brass, handheld bell;
  - **Nostalgia**: toy piano, cassette keys, VHS strings, ringtone, Sunday organ, old radio voice, lullaby bell,
    cartoon whistle;
  - four kits: **Breakcore**, **Hyperpop**, **Chip**, **Lo-fi**.
- Songs made with Bank 2 keep playing their own copy, unchanged.
## 0.95.0 — Export sheet, master balance, the mixer's blur, channel heads
- **Export** in Kadavra and Lambda is a sheet like Sapphire's: **WHAT** (this audio, the mix, every audio, the result,
  a video), **WHERE** (the phone, Sapphire, a sample bank — only where it can go), **RANGE** (all, or between the
  markers), **QUALITY** (16, 24 or 32-bit float; More… for WAV or FLAC, rate, dither, mono, tags), then **Export now**.
- **Each studio's master has its own balance**: **M PAN** beside its level in M (Kadavra, Lambda), **MASTER PAN** in
  Sapphire's mixer. It is part of the studio's mix and of its export.
- **Sapphire's mixer**: the strips sliding under the master now blur as they fade, like the Tracker's edges.
- **Channel heads** (General → CHANNEL HEADS): Gain, Pan and Volume can be shown in each head, under the name.
## 0.94.0 — wavetable, additive, drawn waves, granular
- **Wavetable** (+ Add → Wavetable, or + Layer): up to eight frames, each a cycle **drawn** with a finger or built from
  its **harmonics** (32 bars to draw: additive synthesis). **POSITION** reads between them, morphing; MOTION's **POS**
  tab moves it with an envelope or an LFO. Unison and detune as the oscillator's. Every frame is kept at six bandwidths,
  so high notes do not alias. Shape… starts a frame from sine, triangle, saw, square, organ, hollow, bright or formant;
  Smooth softens it; Drawn ↔ Harmonics turns one into the other.
- **Granular** (+ Add → Granular, or + Layer): a sample (from the bank, a file or a track) in grains — **GRAIN POS**
  (shown on the waveform, with the spray around it), **GRAIN SIZE**, **DENSITY**, **SPRAY**, **SCAN** (moving through
  the sample, or frozen), **PITCH RAND**, **WIDTH**; the keys play it at their pitch from ROOT, or at its own. MOTION's
  **POS** tab moves where the grains are taken.
## 0.93.0 — Lambda: Field and Biology
- **Field** (Lambda): a seed makes a mathematical field (fractal, spiral, grid, interference, chaotic or hybrid) that is
  heard and seen — the panel shows the field the sound reads.
  - Two voices: **harmonic** (one voice and its harmonics) and **ensemble** (fundamental, partials, sub and grain noise).
  - **Free**: it lasts the seed's own length (or the one given) and glides, as in the Lambda app.
  - **To the tempo**: it lasts some bars at the project's tempo and metre (or its own) and, with a STEP, is read and
    struck once a quarter, eighth, triplet or sixteenth, accented on the bar and the beat; it loops on the bar.
- **Biology** (Lambda): the sound organism grown over the selected track — grains, four resonant creatures and an echo
  cloud that follow its energy, brightness and activity; its strength moves from the start to the end along a curve.
  The same seed always grows the same organism.
## 0.92.0 — Sapphire's projects in folders, long audio clips
- **Projects** (Sapphire's bar):
  - Sapphire's songs are kept in folders on the phone, in the Kadavra folder under "Projects". Each holds the song, the
    samples and SoundFonts it plays, and its colour.
  - **Save** writes into the song's own folder; **Save as new…** makes a new one.
  - A song with a folder saves itself there a few seconds after each change.
  - **Open** brings a project in (its files too) in an empty place of Sapphire.
  - **Rename** (the folder too) and **Colour** work as for the sample banks; **+ New song** gives an empty place.
  - **In the app…** opens the projects older versions kept inside the app, to save them as folders.
- **Long audio clips**:
  - An audio clip can be up to twenty minutes (was two). Past two minutes it is read from the phone's storage as it plays,
    never copied into memory.
  - Kadavra's (or Lambda's) Export → Sapphire sends a whole song, and importing audio into an audio channel keeps it whole.
- The file and folder pickers the banks and exports ask for now answer in every studio (Kadavra's Export → a sample bank
  waited for a picker that only Sapphire's screen had).
## 0.91.0 — Sapphire's mixer, 64 channels
- **Studio keys** under the header, as the tracks' numbers once were: **KADAVRA**, **SAPPHIRE**, **LAMBDA** in white
  capitals, each over a line of its colour (Kadavra's the rainbow). The header shows the open studio's name again, with
  its modules' arrows.
- **Sapphire's mixer**, in the place of the numbers while Sapphire is open:
  - Its channels, up to **64** (was 16). Those that exist are lit, with their number, a line of their colour, their level,
    and two round keys, **M** (mute) and **S** (solo); the rest are dim.
  - Seven show at once; the others slide in under the master, which stays put, fading as they pass.
  - **Held**, any strip offers **Mute all** or **Reset** (nothing muted, nothing soloed).
  - The fixed column is the **selected channel's volume** (a fader over its level), or the **master's** when M is chosen.
  - **Gain · Pan · Volume**: the selected channel's (gain in dB, new; 0 dB as before) or the master's.
- **Every pan fills from the middle**, left or right, with a mark at the centre (mixer, channels, layers, notes, pads).
## 0.90.0 — three studios, seven places each
- **The header is fixed**: Kadavra · Sapphire · Lambda, always in this order. The open studio is spelled out in its
  colours; a tap on another opens it where it was left.
- **Each studio has its own seven places** (before, all three shared seven tracks):
  - The list of tracks is gone; the mixer's 1–7 are the open studio's places.
  - A tap opens a place (an empty one is darker, and tapping it makes it ready for import or recording).
  - **M** is that studio's mix: its places playing together, with its own master level. A number plays its one audio.
  - Each studio remembers its master and the place you were on.
- **What each studio does**:
  - Kadavra: Import, Mic, Mon, Export…, Eject, Remove, Jobs, Tasks, Bench.
  - Lambda: Export…, Eject, Remove, Jobs.
  - Sapphire: Projects, New, Jobs.
- **One Export…** in Kadavra and Lambda:
  - what and where: this audio, the mix (M), every audio, the result or a video — to the phone, to **Sapphire** (a new
    audio channel there, named after it), or to a **sample bank**;
  - the range and quality in the same list.
- A preview (a result heard before it is applied) is marked on its place, and never replaces it.
- **Older projects open** with every track in its studio's places: Lambda tracks in 8–14, Sapphire songs in 15–21.
  Their automation, sidechain keys and selection follow; their audio files are untouched.
## 0.89.0 — Sapphire's General, sample banks, one export
- **Drags carry the view**: a block, a group, a length or a note dragged to an edge of the Tracker or the piano roll scrolls
  the view that way, faster the nearer the edge, and what is dragged goes with it. It works with the finger held still,
  so anything can be taken anywhere in one gesture.
- **New channels from the +'s by the channels**:
  - one after the last channel, in the heads;
  - with two channels or more, one on the line between the selected channel and the next (the line a little brighter).
  - Each offers Instrument (with a block at the playhead), Audio or Empty.
- **The gear (⚙) is General**, where the + was. It holds the song's tempo, metre, rows per beat and scale, then Export…,
  Import… and Sample banks…. The General and Import/Export tabs are gone, and so is the quick menu's + Channel.
- **Sample banks**: folders of sounds on the phone, in a Kadavra folder you choose once (under "Sample Banks").
  - Each has a name and one of the channels' colours, shown in the channels' type.
  - Renaming a bank renames its folder.
  - They are how sounds travel between Kadavra, Lambda and Sapphire.
- **An audio channel's + Audio**:
  - **Import audio**: straight in, kept in this song only.
  - **Import to sample bank**: kept in a bank too.
  - **Import from sample bank**: a sound of a bank, or New, which brings a file into the bank and uses it at once.
- **Export**, one sheet:
  - what: the song's mix, each channel (a file each), or MIDI (the notes as they play);
  - which bars;
  - where: a folder of the phone, Kadavra (new audio), or a sample bank;
  - quality: WAV 16 or 24 (dithered), or 32-bit float.
- **Audio blocks' waveforms** are smooth outlines, with the peak as a soft halo and the body (RMS) solid. Each is read
  over the stretch of the file each step really covers, so it is clean at any zoom, with no steps or gaps.
## 0.88.0 — the oscillator in motion
- **MOTION** (a new section of an oscillator, FM or plucked layer, between FILTER and LFO): tabs **VOL, CUT, RES, PITCH,
  PAN, PW, RESO**, each with an **Envelope** and an **LFO**.
  - Envelopes are DAHDSR: delay, attack, hold, decay, sustain, release, and an amount in the parameter's own units
    (± 24 semitones of pitch, ± 6 octaves of cutoff, % for the rest). VOL's and CUT's are the layer's own amp and
    filter envelopes, now with delay and hold.
  - LFOs: shape (sine, triangle, saw, square, random, and new **drift**, a smooth wander, and **ramp**), speed in Hz or
    to the tempo, delay, attack (fade in), amount, and **global** (every note on one shared LFO, or each note its own).
  - The graph draws what is chosen: the curve in white on glass, its area faintly blue, and a dot running along it at
    its real speed (still with reduced motion). Tabs that move something are marked with •.
- **+ Wave** (SOURCE): up to three more waves under the same layer, with its envelopes, filter and motion — each its own
  shape, interval (± 48 semitones), fine tune and level.
- **Resonator** (FILTER): a comb tuned to the note (ratio, ± 24 semitones), with ring and damping — metallic, plucked,
  bowed colours. Its mix can move (RESO).
- **+ Layer** on the sound's head: a layer of its own scheme (oscillator, FM or plucked string) beside the others.
- Older sounds are unchanged: every new value defaults to off, and the engine's output with the defaults is the same,
  sample for sample (tested).
## 0.87.0 — a song that starts empty, a master like any channel, a view that stays put
- **The view**: More… → **View: follows the needle** or **View: stays where you leave it**.
  - Following happens only while the song plays. A finger on the grid pauses it for 2.5 seconds, so you can work while
    it plays.
  - A tap on a block, a selection or an edit no longer moves the view. Before, the follow restarted whenever the
    selection changed and jumped to the needle even when stopped.
  - The piano roll follows too. Its view now belongs to the block opened, so an edit that gives the block its own
    pattern no longer resets the zoom and scroll.
- **Brief names on the heads**: the channel's own name, or its number and the first word of what it plays ("2 Grand",
  "4 Audio").
- **The master works as a channel**:
  - A tap on an empty place of the master opens the same small menu: + Block (a mix block in its column; the row's
    block in a row), + Automation (the tempo, its effects) and Paste.
  - A hold and a move marks the master's blocks along with the channels'. The marked blocks move, copy and delete
    together; master blocks move in time only and keep their curves.
  - A selected master block has a length dot at its end, as a channel block does.
- **+ in the Tracker**, and **a new Sapphire song starts with no channels**. The + offers:
  - Block (a new instrument channel with a block at the playhead);
  - Audio (a new audio channel);
  - Empty channel;
  - Mix block (the master's volume at the playhead);
  - Master automation row.
  - A song may also go back to no channels. Everything that shows a channel handles none.
- **Labels never break into a column of letters**: text on the Tracker's canvas is laid out on one line. Near the edge
  it runs on under the dissolving side ("B l o c k" down the edge, before).
- Tests: `SapphireViewAndMasterTest` (5: a song with no channels plays silence; master blocks move, copy and paste with
  a group; brief names; the wiring). Five older tests now state the new contract: a new song has no channels, and a
  song may go back to none. The device walk adds its two channels with the +.
- Here: 894 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.86.0 — the master's own blocks, round S and M, a group copied and deleted
- **The master's volume (the mix) is automated in the master's own column**, without a row of its own.
  - A tap on an empty place of the column: + Block here, or + Automation row for the tempo or the master's effects. The
    tempo and effects stay as rows beside it (AUTO M).
  - The column's blocks work like the rows': tap to select, tap again to draw, drag to move, hold for Edit, Length and
    Delete.
  - A 0.85.0 song with a Volume row has it folded into the column, blocks and sound unchanged.
- **The heads' S and M** are two round keys of light frosted glass: a faint white with a soft sheen from the top, lit
  in their colour (amber, red) when on, and wider than before.
  - The ▶ key is gone: S already plays the channel alone.
- **Blocks marked together**: their pills, by the group's box, are **Copy**, **Delete** and **Done**. Moving them is
  still a drag in the box.
  - After Copy, an empty place's quick menu has **Paste**. The first block goes there and the lowest channel becomes
    that one; the others keep where they sat. Blocks that would fall past the last channel, or audio clips that would
    land on an instrument channel (or the reverse), are left out, and you are told how many.
  - The pasted blocks come marked.
- Tests:
  - `SapphireMarkBlocksTest` (+1): copy, paste as placed, the edge, delete together;
  - `SapphireMasterBlocksTest` (+1): a Volume row from before goes to the column;
  - the heads' two keys.
- Here: 889 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.85.0 — the master's automation in blocks, whole channels, channels beside, quieter notes
- **The master's automation is in blocks**, in rows beside its column (AUTO M), as a channel's automation:
  - A tap on the master's column chooses what to automate: volume, tempo, or its effects' mix and settings.
  - In a row: a tap on an empty place offers + Block here (four beats, starting at the level there). Tap a block to
    select it, and again to draw it in the curve editor, from its start to its end. Drag a block along. Hold it for
    Edit, Length (1–16 bars) and Delete.
  - Blocks of one row cannot overlap. Outside them the curve holds, as a channel's automation does.
  - The points stay in the master's curves (and the song's tempo), so playback reads them as before; the blocks say
    where each curve is drawn.
  - The master screen's "Automate …" and "Tempo curve…" open the row's first block, or make one over the song.
  - Songs from before: each master curve becomes one block over its points, so they sound the same.
- **A channel's column is all its blocks'**: the narrow volume strip at its right, and the tap on it, are gone. A
  channel's volume is automated like anything else, in a row (+ Automation → Mix → Volume). Lanes drawn inside blocks
  before still play.
- **Add forward / Add backward**: in a channel's menus (its head held, its screen's ≡). They add an empty channel right
  after it (to its right; under it across) or right before it. The channels after it move along with their blocks.
- **A note's options** (Copy, Delete, Snap, More…) no longer appear when a note is drawn or tapped. They appear when a
  note is held, or for a group of two or more. For a group they float clear of its stretch ring and length dot, so
  moving and stretching stay in reach.
- Tests: `SapphireMasterBlocksTest` (6):
  - old curves become blocks with the points unmoved;
  - blocks keep their points through edits, moves and length changes, and do not overlap;
  - the tempo row writes the song's tempo;
  - blocks are saved and read back;
  - a channel is added beside another;
  - the touches are wired.
- Here: 887 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.84.0 — the master first, blocks marked together, quiet drawing, a tighter Loop
Your notes from the A55 on 0.83.0.
- **The Tracker down** no longer darkens its top edge, under the heads, where the song starts. Only the far sides
  dissolve, as across since 0.81.0.
- **Drawing notes**:
  - While the song plays, notes drawn or moved in the piano roll are silent. They sound when the needle reaches them.
    The keys at the piano roll's left still sound when touched.
  - Stopped, dragging a note up or down plays one guide note at a time: each new pitch ends the one before (its
    release, no cut).
  - **The cause of the stutter and clicks**: every step of a drag started its own timer, and an older timer could put
    the audio output to sleep in the middle of the drag. There is now one timer.
  - The note's final pitch is no longer played a second time when the finger lifts.
- **The master's column** is the Tracker's first: at the left down, at the top across.
  - It is as wide as a channel, with its name, its scope and the tempo or volume curve.
  - It is not a channel, so it cannot be removed or moved. A channel or block dragged onto it lands on the first
    channel.
  - It used to be a narrow strip after the last channel.
- **Marking blocks** (as notes in the piano roll):
  - Hold on the grid, then move: the blocks the marking touches are marked together, with the held block and the one
    already selected. A light box surrounds them.
  - A drag anywhere in the box moves them all on the grid, in time and across channels. The earliest leads. The group
    stops at the song's start and at the first and last channels. Automation blocks keep their row.
  - A tap on an empty place lets them go; a tap on a block selects it alone.
  - A hold lifted without moving still opens the block's menu, or the empty place's quick menu. They now open when the
    finger lifts.
  - Undo, redo, or any edit that adds or removes blocks lets go of the marking.
- **↺ Loop** goes back as soon as the last block (or audio) ends. Before, it waited out the two seconds of release the
  session adds after the content.
  - Started in the silence after the content: that silence is played out once, so you hear that time is left, then
    from the start, now looping on the content.
  - End marker set: as before.
- Tests: `SapphireMarkBlocksTest` (3: a group moved as one, its limits, the touches wired); the Loop range
  (`loopToContent`); the edge test covers both directions. The device walk taps channel heads after the master's column.
- Here: 881 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.83.0 — effect automation off the audio thread (B9)
The last known allocation on the audio thread, found in 0.79.0, is gone.
- **What it was**: in Sapphire, a lane on a delay (Heisenberg) or reverb (Wagner) setting rebuilt the effect's settings
  on the audio thread, every 1024 frames while the lane moved. That meant the settings object, a map of values, a
  filter design. Allocation there can stall the audio and click on a phone.
- **Now**:
  - The audio thread still works out each lane's value at the control rate. It leaves the value in the song's plan,
    marks it, and posts the plan to a small worker thread (`FxParamWorker`). Posting is a slot in a fixed array and a
    wake-up, so nothing is allocated.
  - The worker builds the settings and hands them to the effect. Effects already took new settings from another thread
    (an edit while playing), the same way.
  - Only the session's live player does this. Renders (export, Render to audio) apply each change in place, so a render
    is the same every time.
- **What the effects did on the audio thread when new settings arrived, also fixed**:
  - Wagner's low and high decay shelves were new filters at each change. They are now set in place, keeping the signal
    in flight, so a moving decay no longer restarts them. Switched on, they still start from rest.
  - Heisenberg's oversampling made new oversamplers and delay lines when its quality changed. One pair per factor
    (1×, 2×, 4×) is made with the effect; a change switches to it and clears it.
- **Measured** (`FxAutomationWorkerTest`, five lanes moving across a delay with 2×→4× oversampling and a reverb with
  shelves):
  - 200 blocks of 512 frames allocate about 500 KB on the rendering thread when applied in place, and under 2 KB live
    (the counter's and the JIT's own, as in `TrackerTest`);
  - live, with the worker caught up after each sub-block, plays exactly what the render plays.
- Here: 878 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.82.0 — Kadavra Console Bank 2: the same instruments, answering the touch
Your answer to 0.80.0: one bank, inside the app, no new families; the current instruments with more quality and
depth; and a Telephone that sounds like one.
- **One file, `Kadavra_Console_2.sf2`** (`ConsoleBank.VERSION = 2`), 46.3 MB (was 18.0), 146 presets. The picker is
  the same: + Add → Kadavra Console → family → sound. Bank 1's own family is now called **Kadavra voices**.
- **Velocity layers** (none before; 55 presets now):
  - the piano (Grand, Bright, Honky-tonk) has four recorded dynamics, Salamander layers 4, 6, 8 and 10, sampled every
    minor third (every sixth before), so each note is shifted less;
  - electric pianos, clavinet, guitars, basses, sitar, koto, bells and the other struck or plucked engines have a
    second, softer and darker strike for velocities up to 84;
  - the recordings have their softest and loudest dynamics.
- **Recorded orchestra** from VSCO 2 Community Edition (Versilian Studios, CC0), two dynamics each where recorded:
  Violin, Viola, Cello, Contrabass, Tremolo, Pizzicato, Strings and Slow Strings, Trumpet, Trombone, Tuba, Muted
  Trumpet, French Horn, Brass, Oboe and English Horn, Bassoon, Clarinet, Piccolo, Flute.
  - Each recording's tuning is measured on its strongest partials and corrected.
  - A file named a semitone off is moved to the note it plays: the clarinet's "F#5" plays F5.
- **0:124 Telephone** is now a bell telephone. Two bells are struck by a clapper twenty times a second, and it rings
  for as long as the key is held. Bank 1's warble is kept, smooth and held, as **1:124 Console Chirp**.
- **New voices in bank 1**: Upright Piano (VSCO, two dynamics), Spiccato Strings, Console Chirp.
- **What did not change**: at full velocity (the default for a new note), every program not listed above plays
  exactly Bank 1's samples, checked zone by zone with `identity.py`. The generator draws phases and noise from one
  random stream, so each program now starts from the state it had when Bank 1 was built (`rng_console1.json`).
  - Two of the piano's zones are kept at a lower sample rate, because they now cover fewer keys.
- **Old songs**: a project keeps its SoundFonts in its own folder, so a song made with Bank 1 keeps playing Bank 1.
  On a phone that had 0.81.0, `Kadavra_Console_1.sf2` stays in the bank (18 MB beside the new 46 MB). Nothing is
  deleted.
- **Measured (C1–C10 in `docs/CONSOLE_BANK.md`)**:
  - loops: worst seam 5.8 dB (Bank 1's Telephone was 20.1);
  - tuning: median 2.9 cents (partials measure) and 2.4 (`qa.py`);
  - brightness rises with each layer in 51 of 52 layered presets. The exception is Tremolo, whose soft recording has
    more bow noise.
  - `inventory_console2.json` describes the shipped file, with a second tuning measure that a weak fundamental cannot
    pull off.
- **APK**: the bank is stored uncompressed, so the APK grows by about 28 MB.
- **The demo player** (`sf2play.py`) now honours velocity ranges, as the app's player always did.
- Tests: `ConsoleBankTest` (3 new):
  - the piano's four layers, the soft one quieter and darker, and the engines' second strike;
  - the orchestra's two dynamics;
  - Telephone and Console Chirp ring while held, and the new voices exist.
  - Every preset is checked for a sounding zone at every key and at seven velocities.
  - The size bound is now 50 MB. The inventory test points at Bank 2.
- Here: 880 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.81.0 — Forward / Loop, the Tracker's heads, a selection moved from anywhere
Your notes from the A55 on 0.80.0.
- **Piano roll**: a drag anywhere in a selection's box (the whitish area) moves every selected note, as a drag on one of
  them does. The earliest note leads and lands on the grid. A tap there still lets go of the selection; a long press
  still marks.
- **The Tracker across**:
  - The dissolving edge on the left is gone. It darkened where the song starts, beside the heads; right and bottom
    keep theirs.
  - Each head has its name at the top, a row of keys under it, and the channel's scope across the lower half, left
    to right.
- **Every channel's head (across and down) has S, M and ▶**:
  - **S** solos the channel. While any channel is soloed only soloed channels sound; mute still wins on its own
    channel. The new `SChannel.solo` is worked out with the play plan (off the audio thread).
  - **M** mutes it.
  - **▶** plays only that channel's block, looping: the block under the playhead in that channel, or its first. It uses
    the block Solo, aimed at one channel; ▶ again stops it.
  - Down, the heads are taller (64 dp) to fit the keys. A channel's screen gains **S** beside its **M**.
- **Forward / Loop** replaces Sel → Loop in the transport:
  - **→ Forward** keeps playing past the end of the content until you stop. Before, playback stopped at the end.
  - **↺ Loop** goes back to where play started when the content (or the end marker) ends. It wraps inside the mixer,
    sample-exact. If play started at the end, it goes back to the start.
  - The marker loop ⟳ still comes first. A result being listened to still stops at its end. The choice is remembered.
  - Sel → Loop was not lost: since 0.77.0 a time selection's keys on the waveform have **Loop**, which does the same
    (markers to the selection, looping).
- Tests: `SapphireTransportTest` (3):
  - a soloed channel is the only one heard (equal to muting the other), all soloed equals none, mute wins;
  - the Loop range and when playback stops by itself;
  - the touches wired.
  - The device walk taps channel heads on their names (the keys are under them).
- Here: 873 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.80.0 — the Console Bank measured, with criteria before building (F10.E, F10.F)
From your audit, phase E, then the consolidation of F10 (phase F). The bank itself is unchanged.
- **Inventory** (`tools/consolebank/inventory.py`, data in `inventory_console1.json`, report in
  `docs/CONSOLE_BANK.md`). It reads the shipped SoundFont itself. For every one of its 143 presets it gives:
  - source and licence;
  - zones, velocity layers, loops, rates and size;
  - quality measured without listening: worst loop seam, worst tuning, brightness, level.
- **What it found**:
  - 18 presets are recorded (Salamander piano; VCSL harpsichord, mallets, tubular bells, harp, timpani, saxophones,
    kalimba, agogô, woodblock); the rest is synthesized. Every licence is CC0 or CC-BY (credited).
  - **No preset has more than one velocity layer**; no round robin, no release samples.
  - Loops are clean (median seam 0.0 dB). The one outlier, 0:124 Telephone at 20.1 dB, is to be checked by ear.
  - Tuning: median 1.3 cents. Eight flags, all at the range's ends or on sounds detuned by design, are to be checked by
    ear before any fix.
  - The player maps the file (`Sf2.load`), so a song reads only the samples it plays: on-demand loading already exists.
- **Quality criteria C1–C10**: provenance and licence, loop seams ≤ 6 dB, tuning ≤ 10 cents, level within ±3 dB of the
  family, the Console Original's identity held to its baseline (±10 % brightness, ±1 dB), velocity layers for acoustic
  instruments, noise ≤ −60 dBFS, size per family, keyboard coverage, and your listening.
- **Three families**:
  - **Console Original**: today's file, unchanged and fingerprinted.
  - **Acoustic Natural**: Salamander with more layers; VSCO 2 Community Edition (CC0) for strings, brass, woodwinds
    and orchestral percussion; VCSL.
  - **Experimental Signature**: Kadavra's own engines and modules, CC0.
  - Each family is its own file.
  - Nothing is built until you decide where Acoustic Natural lives (inside the app, about +40 MB, or a file you import:
    Kadavra has no internet to download it) and which family comes first.
- **Consolidation of F10** (`docs/MASTER_PLAN.md`, section 2): each phase is listed with its state in code, CI,
  emulator and A55, and the limits that remain.
  - New: the emulator's first measured latency: about 168 ms of output and up to 189 ms from a key to its sound.
    That emulator has no low-latency path; the A55's figure comes from its diagnostic.
  - Not covered by the emulator walk: the waveform gestures of 0.77.0. The walk has no Kadavra track with audio.
- `ConsoleBankTest` +1: the inventory describes the shipped bank (presets, size, file).
- Here: 870 ran and passed (`CrashLogTest`, 4, needs Android). CI of 0.79.1: the build passed, and the emulator walk
  passed, including the channel keyboard (`28-channel-keys`).

## 0.79.1 — the keyboard folds to a bar; no instructions in status messages
- **The emulator walk of 0.78.0 failed for a real reason.** With the keyboard always open, a channel's modules were left
  with about one row on a phone-sized screen, and the walk could no longer see the sampler it had just added.
  - The keyboard now sits at the bottom as a slim **⌨ Keys** bar, opened or folded with one tap, the choice remembered
    (`AppPrefs.channelKeys`).
  - Access stays permanent, the modules keep their room, and every held note ends when it folds.
  - The walk now opens the keyboard, takes its picture (`channel-keys`) and folds it.
- Following your rule of no tips, the status messages no longer carry instructions. They say what happened:
  - "tone.wav" instead of "… — drag its edges on SAMPLE to keep a part";
  - "block copied", "channel 2 has no block yet", "LFO added", "recording into channel 1", "sent 3.2 s to track 4",
    "select some audio first".
- Here: 869 ran and passed (`CrashLogTest`, 4, needs Android). 0.79.0's walk ran into the same keyboard problem.

## 0.79.0 — nothing allocates late on the audio thread; latency measured (F10.D)
From your audit, phase D. No C++ rewrite and no Oboe/AAudio: nothing yet shows the engine cannot meet the need.
- **The two late allocations are gone**:
  - `Mixer.clickBuf` is made with the mixer (off the audio thread) for blocks of up to 8192 frames. Live blocks are 1024
    and bounces carry no click; a longer block simply has no click. Before, it grew inside `render()` the first time the
    metronome was used.
  - `NotePlayer.fpLast` now belongs to the play plan (`NotePlan.fpLast`), sized when the plan is built off the audio
    thread. A plan swap only refills it. Before, it grew inside `renderSub()` the first time effect-parameter
    automation ran.
- **The render path audited** (`Mixer.render`, `MixGraph.mix`, `NotePlayer.render`, `renderSub`, `swap`): no disk
  I/O, no locks, no blocking calls. The note-on queue is a lock-free ring; its `@Synchronized` push is on the caller's
  thread. Only error paths allocate (their messages).
  - **One more finding (B9)**: Sapphire's effect-parameter automation rebuilds the effect's parameter object on the
    audio thread (`InsertSlot.with` → `InsertSpecs.update`), at most once per 1024 frames per automated parameter that
    changed.
  - Fixing B9 needs per-parameter setters on the effects. It is planned, not done here, so as not to refactor every
    effect at once. It runs only while such a lane moves.
- **Measurements**: the on-phone diagnostic (Manual → Diagnostic, and the emulator test) now measures the **output
  latency** from the track's timestamps. It reports the median, the device buffer and the render block, and what a key
  waits for at most.
  - By the code: a 1024-frame block (21.3 ms at 48 kHz) plus the device buffer asked for (4 blocks, 85 ms) makes up to
    about 106 ms from a key to its sound, before the device's own path.
  - The A55's real figure is to come from the diagnostic.
  - On the CI emulator (2 slow cores, no low-latency path, a 20-voice load), the last run gave: the mixer with 7 tracks
    at 31×, 2 underruns in 15 s, a p99 block of 37.7 ms against a 21.3 ms budget, and Sapphire's 16-voice pad at 1.7×.
    These are emulator numbers, not the phone's.
- Tests: `AudioThreadTest` (4):
  - the click buffer is ready before the first block and never replaced, and the click is still heard;
  - the lane values belong to the plan;
  - the render functions contain no allocating construction (checked as source);
  - the latency report.
- Here: 869 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.78.0 — Sapphire: one length control, undo everywhere, a keyboard on every channel (F10.C)
From your audit, phase C.
- **Piano roll**:
  - One selected note keeps its own length dot.
  - With several, the dots on every note are gone: **one length control** (a filled dot at the selection's lower
    right) shows their common length as a note value ("1/16", "3/8", "1") or **"mixed"**. Dragging it changes them all
    by as much, the note that ends last landing on the grid.
  - The ring at the upper right still stretches in proportion; the two are told apart by shape and place.
  - Unchanged: rectangle selection, collective move, resize and stretch, quantise, scale, legato, undo, direct note
    drawing with its sound (`addNote`).
  - The Tracker keeps single-block selection; nothing was added there.
- **Undo ↶ and Redo ↷ always in Sapphire's top row**, on every screen (Tracker, piano roll, a channel, the master).
  They use the one session history (`HistoryController`), so gestures stay grouped as before, the labels say what will
  be undone, and nothing parallel was created.
- **A preview keyboard at the bottom of a channel's screen** (channels with an instrument):
  - true multitouch: each finger a note, chords, glissando as a finger slides;
  - − / + octave (C1–C7), velocity soft / medium / hard;
  - it plays through the channel's own instrument, effects and the master on the song's engine
    (`SapphireController.keyDown` → `route` → `NotePlayer`). No second engine: a parameter or an effect changed is
    heard at once.
  - Notes are counted per key (`HeldKeys`): two fingers on one key start it once, and it ends with the last.
  - Every held note ends when a finger lifts or slides off, when the touch is cancelled, when the octave changes and
    when the screen closes.
- Tests: `SapphireKeysTest` (4): which key is under a finger (white, black, edges), held notes never stuck or ended
  twice, the common length or "mixed", and that the keyboard, its releases and Undo/Redo are wired where they should
  be.
- Here: 865 ran and passed (`CrashLogTest`, 4, needs Android). Not yet seen on the emulator or the A55; the latency of
  the keys is to be measured (phase D).

## 0.77.0 — the waveform is the editing surface (F10.B)
From your audit: common edits made on the sound itself, with one gesture grammar and no conflicts. Twilight's engines are
untouched; its nine pages stay for the advanced tools.
- **The grammar** (`waveform/WaveGrammar.kt`, written down in full before any gesture changed):
  - **tap**: the playhead (as before). In the work view a tap no longer selects a region; outside the selected region it
    lets go of it.
  - **one-finger drag**: pan; **two fingers**: zoom (as before).
  - **ruler, playhead, S/E handles**: as before, and first.
  - **long press a region** without moving: selects it. Its handles appear and the time selection goes.
  - **its edges**: trim. **Its fade handles** (round, at its top corners): the fade-in and fade-out lengths, drawn as
    they change. **Long press and drag its body**: move it.
  - **long press and drag elsewhere**: a time selection (as before). **Its edges** now have handles and can be dragged.
  - Handles are taken at once, before pan, tap and long press. Only the selected region has them, so an unselected
    waveform pans and seeks exactly as before, and a quick drag over a selected region still pans.
  - **Snapping is predictable**: an edge lands on another region's edge, the playhead, a marker or a named marker only
    within 10 dp, and the line it holds to is drawn.
  - **Fine**: with the finger moved 40 dp above or below the row, a drag follows ×0.2 (×0.04 at twice that) and does
    not snap — the sliders' fine control.
  - Every edit is made once, when the finger lifts, as one undoable step. Originals are never written.
- **Keys by context** (the edit bar):
  - nothing selected: Split, To module, Scrub, Tools… (Kadavra) or To Kadavra (Lambda), and Paste when the clipboard
    holds something;
  - a region: Split, Dup, Rev, −dB, +dB, To ▏, Delete, To module, ✕;
  - a time selection: Fade in and Fade out *across* the selection (new: `TwilightController.fadeAcross`, with Twilight's
    shapes), Silence, Crop, Trim, Copy, Cut, Paste, Delete, Loop, Normalize, To module, Tools…, ✕;
  - **⋯** shows every key of before (nudges, step, magnet, freeze, rate…);
  - Undo and Redo stay fixed. Sapphire's bar is unchanged.
- Tests: `WaveGrammarTest` (9): the press priorities, the conflicts settled (marker over edge, edge over playhead line,
  selection over region on a tie, fade handles only in their band), the region body, fine factors, snapping, selection
  edges never crossing, fades inside the region, the keys per context.
- Here: 861 ran and passed (`CrashLogTest`, 4, needs Android). Not yet seen on the emulator or the A55.

## 0.76.0 — the plan describes the code (F10.A)
From your audit of 0.75.0. This is the first delivery of phase F10, the core experience. It changes documents only; the app
is unchanged.
- **Baseline**:
  - branch `main` at `3eecb62` (0.75.0, versionCode 94), equal to `origin/main`, clean tree;
  - here 856 of the 860 JVM tests ran and passed (`CrashLogTest`, 4, needs Android);
  - the whole app type-checks against the Android/Compose stand-ins;
  - CI of 0.75.0: the build and the emulator screens walk passed (6 min 13 s).
- **`docs/MASTER_PLAN.md` re-audited against the code**:
  - The 0.18.2 audit moves to `docs/archive/MASTER_PLAN_AUDIT_0.18.2.md`. Its twelve problems are all resolved.
  - Section 3 now describes 0.75.0:
    - sizes by package;
    - the one playback engine;
    - Sapphire on the one history;
    - Twilight as panel plus infrastructure;
    - the parameter model and the contracts;
    - what the audit found (B1–B8), each confirmed in the code. The two late allocations on the audio thread are
      `Mixer.clickBuf` and `NotePlayer.fpLast`.
  - Section 2 now lists:
    - what waits for the A55 (0.63–0.76);
    - that the A55 Bench numbers were never collected;
    - the optimisations confirmed in code and CI.
  - Section 8 gains **phase F10** (A baseline, B waveform as the editing surface, C Sapphire, D audio thread, E Console
    Bank, F consolidation) with acceptance criteria. Section 15 points to it as the one sequence.
  - Section 16's rules:
    - the four states are kept apart (code, CI, emulator, A55), and nothing is called tested on the A55 unless you did it;
    - the governance you gave: autonomy for decisions, tests, branches, commits and pushes, with hashes reported. Signed
      public releases and the licence stay yours.
- The changelog's history is untouched. Older versions are not rewritten as if they had the current architecture.

## 0.75.0 — a boot that flows, and no tips
Your report from the A55 (0.74.1): the boot stuttered as the app opened, sometimes froze, and once closed. The log said
`ending radius must be > 0`. You also asked for no tip messages, with everything behind the **?**.
- **The crash**: a dot not yet born (size 0) still drew its halo, a gradient of radius 0, which Android refuses. Unborn
  dots are now skipped, and no light is drawn at radius 0. It happened only when the first frame came early enough,
  hence "sometimes".
- **Smooth**:
  - The halo and the extra reflection are now stamped from soft-light layers made once, like the pearls. No gradient
    is built for any dot in any frame.
  - All the layers are made before the boot, off the main thread, alongside the sound's player, so no frame stops to
    build one.
  - The boot now starts only when the app's frames are calm: eight in a row on time, at most 3 s of waiting under the
    black. It no longer starts while the app is still busy opening.
  - The blur behind is not computed while the black still hides the screen. It changes in whole-dp steps, each blur
    made once.
- **No tips**: help is only behind the **?**.
  - Gone:
    - the welcome;
    - the line under a module's tabs describing the touched control or page;
    - the card that opened on a long press;
    - the module's role line;
    - the hint over an empty song;
    - the long text under an empty channel's + Add;
    - the explanations in Export options, Projects, Jobs, Tasks, Sapphire's Import/Export, the audio channel, the drum
      machine, the modular and the layers.
  - Empty states now say only what they are ("No clips yet", "No cables yet", "No block yet", "empty").
  - Sapphire gains its own **?** in its top row. It opens the whole manual.
- Tests:
  - `PearlTest` +1 checks the soft lights.
  - `WorkstationLayoutTest`'s check of the old description card becomes a check that the tips are gone and the ? is
    there.
  - The screens walk no longer meets a welcome.
- Here: 856 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.74.1 — pearls that cost nothing
0.74.0's pearls were made of three gradients built anew for every dot in every frame. On the test devices the turning
logo (whenever audio is loaded) became slow: frames took more than 0.7 s and the screens walk took over 25 minutes
instead of about 6. The look is now made once and stamped:
- Whitening a colour towards the nacre is the nacre laid at that alpha over the colour. So the whole sheen (body,
  highlight and rim) is one colour-free light layer over the plain dot.
- `PearlSpec.sprite` builds that layer once per size (radius 8, 16, 32, 64 or 128 px, scaled at most 2× down).
  `drawPearl` draws the plain circle and stamps the layer on it with a transform, so it stays sub-pixel smooth as the
  logo turns. The look is the same as 0.74.0's.
- `PearlTest` (+1): the layer is clear outside the dot, has only light colours inside, is brightest up-left, and leaves
  most of the dot its plain colour.
- Here: 855 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.74.0 — pearly dots
Your note on 0.73.0: the dots slightly pearly, with no shadows, in the boot and in every other animation of the dots.
- **Pearls**: each of the logo's dots is now faintly pearly. It has a creamy sheen lit from the top left, a soft
  highlight, and a faint lavender-white rim, a little stronger at the lower right. It is all light, with no shadow: no
  part of a dot is darker than its own colour, and most of it stays its plain colour.
- **Everywhere the dots move**: the boot (its own shine still fades into the pearl's), and the logo while it turns,
  plays, processes (the dots not yet lit stay faint pearls) and shows an error. The light stays at the top left while
  the logo turns: the turn now moves each dot rather than rotating the drawing.
- `PearlSpec` holds the numbers. `PearlTest` (4) checks that nothing darkens, the colour stays the dot's own, and the
  gradients are well formed.
- Here: 854 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.73.0 — the dots shine, and gather without spinning
Your notes on 0.72.0: a shine on the dots, a subtle reflection that fades, and a settling with no extra turns: the dots
arrive and gather in the middle.
- **Shine**: each dot has a soft halo of its own colour (brighter on the sound's hit) and a glossy reflection of light,
  up and to the left, with a faint rim along its lower edge. The reflection and the halo fade as the dots settle, gone
  when they become the logo (which stays plain).
- **No extra turns**: the circling now eases to a stop at seven tenths of the orbit. After that the dots only close in,
  gathering towards the middle of the logo. Their very light recoil is inwards only (it no longer turns).
- Here: 850 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.72.0 — the dots circle in
Your notes on 0.71.0: the dots approach in circles there, on a curve that starts at an easy pace and keeps speeding up
(never straight), then settle into the logo with a very light recoil; and the boot was a little too fast.
- **Circling in**: each dot comes from its own place on a curve that meets an orbit around the logo, then circles it a
  turn and a little more (each its own). The circles tighten into the dot's place. Their centre drifts in from inside
  the screen onto the logo, so the circles stay in view.
- **Easy, then faster**: the way in starts at an easy pace and keeps speeding up to the arrival. Nothing moves in a
  straight line.
- **A very light recoil**: at the arrival the dots go on a little (inwards, along their turn) and come back to rest:
  10 % of the ring, 5°, easing out.
- **A little slower**: 0.975 s, as long as the sound is heard plus a breath, under a second. The motion follows more of
  the clock and less of the hit (a quarter loudness, three quarters time), so the dots arrive at about nine tenths.
- Here: 850 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.71.0 — the boot, under a second and alive
Your notes on 0.70.0: plumper dots, a faster boot (all of it under a second, though the sound file runs a little
longer), smoother, with each dot more alive.
- **Under a second**: the boot lasts as long as the sound is heard, 0.875 s here: the hit and its tail down to −70 dB,
  plus a breath, capped at 0.92 s. The silence at the end of the file is not waited for. The motion is still timed by
  the sound's wave inside that length, and done at its end.
- **Plumper**: in the large ring the dots are a quarter of its radius, almost touching. They stay plump longer, then
  shrink to the logo's size.
- **Smoother**: every phase uses a quintic ease (no jolt where a move starts or ends), and they overlap into one
  flowing motion: born, gathering, home. Each dot grows in softly. The black and the blur behind ease away.
- **Alive, each its own**: every dot drifts, breathes and pulses at its own rates and phases. It lands with a soft
  overshoot and settles, calming as it nears home. The ring turns slowly (0.6 of a turn).
- Tests: `BootSoundTest` (+1): the boot lasts as long as the sound is heard, under a second, and its progress and turning
  end exactly there. Here: 850 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.70.0 — the boot, softer
Your notes on 0.69.0: plumper dots, a calmer spin, the dots shrinking to the logo's size, the logo born from the
animation, and a blur behind that dissolves.
- **Plumper dots**: in the large ring they are a sixth of the ring's radius (they were a ninth). They swell less with
  the loudness (×1.3) and breathe more slowly.
- **Calm turning**: three quarters of a turn in all (it was two), with a steadier speed that still follows the sound.
- **Shrinking all the way**: the dots get smaller over the whole animation, down to the logo's own size, rather than
  staying large and shrinking only at the end.
- **The logo comes from the animation**: the header's logo is not there before; it appears only as the dots land on it.
- **A blur that dissolves**: the black fades early onto the screen, blurred (28 dp). The blur dissolves as the logo
  comes home, sharp when it lands (Android 12+). The blur is in the screen's layer, so nothing is recomposed for it.
- Here: 849 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.69.0 — the boot is the logo
Your correction: the animation follows the audio by mapping its wave (so it never loses the timing), but what moves is
the logo, turning and alive, its dots coming from places of their own and coming to rest at the top left, where they
stay.
- **The boot animation is the logo**: the 0.68 wave drawing is gone. Once the app has loaded, the sound starts and:
  - the twelve dots pop in on the sound's hit, each somewhere of its own across the screen (some just off it), each a
    few milliseconds after the other;
  - each flies on its own curve into a large ring;
  - the ring spins (two turns) and breathes with the sound, its dots swelling and glowing with the loudness;
  - it shrinks and travels to the top left, while the black fades onto the screen, and stops exactly as the header's
    logo, which takes over from there (it was hidden and held still while the dots flew).
- **Timed by the sound's wave, not a clock**: how far the dots have gone follows how much of the sound has been heard
  (its loudness in dB, plus a little plain time so they never stop). The ring turns fast while the sound is loud and
  slowly in its fading tail. Everything is at rest exactly when the sound ends.
- Reduced motion: the dots stay in the logo, the black fades with the sound.
- Tests:
  - `BootSoundTest` (+1): the boot's progress goes 0 → exactly 1 at the sound's end, never back and faster on the hit;
    the turning is all to come at the start, none at the end, faster while loud.
  - Here: 849 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.68.0 — the boot, drawn
Your request: the sound only once the app has loaded, and an animation that follows its wave, as a transition into the
screen.
- **The boot sound waits for the app**: while the app loads, the screen stays black. Once the player is ready and the
  screen beneath has been drawn, the sound starts. It no longer starts at the very first moment.
- **The boot animation**: the sound's own wave (read from the file) is drawn as it plays.
  - The bars light up behind a glowing play point that swells with the sound's loudness, and those near it lift with
    it. KADAVRA fades in under the wave, breathing with it.
  - As the sound ends, the wave flattens into a line of light, and the black opens from that line, up and down, onto the
    screen (0.6 s). About 2.3 s in all, the same moment every time.
  - With reduced motion: the sound and a plain fade.
  - Touches wait until it is over; a turned screen does not boot again. Manual → Boot sound turns both off.
- Tests:
  - `BootSoundTest` (+2): the boot sound's wave (length, peaks, loudness in time), and a synthetic wave read back.
  - The device walk waits for the boot to end and captures it (`boot`).
  - Here: 848 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.67.0 — the boot sound
Your request: your "Kadavra Console" sound as Kadavra's boot.
- **Boot sound**: your "Kadavra Console" sound (1.7 s, 48 kHz stereo, in the APK as `assets/sounds/kadavra-boot.wav`)
  plays once when the app opens. It does not play when the screen turns or the activity is made again. It plays at
  media volume, off the main thread, and the app opens the same if it cannot play.
- **Manual → Boot sound** turns it off or on (heard the next time the app opens). It is on by default, and an older
  preference file reads as on.
- Tests:
  - new `BootSoundTest` (3):
    - the asset is a short 16-bit PCM wave;
    - it plays on a fresh start when on, not on a turned screen or when off;
    - on by default and remembered.
  - Here: 846 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.66.0 — the Tracker across
Your request after 0.62.0: a horizontal view of the tracker, for those used to it.
- **⇅ Down / ⇆ Across** (the first key over the Tracker): the Tracker can lie across, with time running left to right
  and the channels in rows. The heads (name, scope) make a column on the left, the bar numbers a ruler on top, and the
  automation channels are rows under their channel. Notes rise upwards in a block, as do automation curves and their
  default lines. Everything else works the same way, turned:
  - tap a place for a block, paste, + Automation;
  - drag a block in time or to another channel, and its dots to lengthen or stretch it;
  - pinch to zoom, follow what plays;
  - hold a head to move the channel.
  The app remembers the choice (an older preference file reads as Down).
- Tests:
  - new `HorizontalTrackerTest`: the choice is saved, loaded, and older files read as Down;
  - the device test turns the Tracker across, takes a screenshot (`tracker-across`) and turns it back.
  - Here: 843 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.65.0 — deeper modules, no presets
Your request after 0.62.0: no shallow presets; modules deep enough to shape any sound.
- **No preset sounds**: + Add offers modules only. The Preset sounds section is gone; songs that used presets keep their
  instruments unchanged (they were always stored whole). Your own kept instruments, the SoundFont presets and the effects'
  presets (Charon, Safo) stay.
- **Plucked string** (+ Add → Instrument): a Karplus–Strong string module.
  - BRIGHTNESS goes from felt to pick: how fast the highs die.
  - RING is the seconds to −60 dB at middle C (lower notes ring longer).
  - POSITION is where the string is plucked: near the bridge thin, the middle round.
  - Velocity brightens the pluck. Pitch follows bends, glides and modulation.
  - It has the envelope, filter, LFOs and modulation of any module: guitars, harps, kotos, basses, plucked bells.
- **Formant filter** (MODE → formant) on oscillator, FM and plucked modules: three vowel resonances, u o a e i as the
  cutoff rises (the slider reads VOWEL), RESONANCE sharpens them. The filter envelope, LFOs and modulation move the
  vowel: talking basses, choirs, vowel sweeps.
- **Drive** (FILTER): saturation after the filter, clean at 0 (as before) to hard at 1.
- Tests:
  - new `DeepModulesTest` (4):
    - the string is in tune from A2 to A5, rings and fades;
    - RING and BRIGHTNESS do what they say, and the release stops the string;
    - the formant filter goes from u to i;
    - drive flattens the wave within its ceiling, and no drive changes nothing.
  - `ChannelRackTest`: no preset section, the plucked string among the instruments.
  - Here: 842 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.64.0 — automation channels, drawn as lines
Your request after 0.62.0: automation in a channel's own space, drawn by connecting points (a zigzag), not in steps,
with a translucent line at the default value.
- **Automation channels**: in the Tracker, + Automation adds an **automation channel** beside its channel. It is as
  wide as a channel (it was a narrow row), its head says AUTO, the channel and what it moves, and a translucent line
  runs down it at the parameter's default value. Its blocks show their curve.
- **Drawing** (Edit on an automation block, or any automation lane):
  - with **✎ Draw** on (the default), a finger drawn across makes the curve. The stroke shows as it is drawn and becomes
    points joined by straight lines: a zigzag that follows the finger, never a step. It is simplified within 1.5 % of
    the range, the points at least a quarter of the grid apart. What it passes over is replaced; before and after it
    stay. Drawing back over a place redraws it.
  - **Two fingers** move and zoom (the place under them stays under them).
  - **✋ Move** scrolls with one finger, as before.
  - Taps add points, a drag moves one, a hold changes its shape.
- **The default value** shows as a translucent line across the editor, labelled.
- Tests: new `AutomationDrawTest` (4):
  - a stroke becomes lines that follow it;
  - a wavy stroke keeps its shape within the tolerance with far fewer points;
  - what the stroke passes over is replaced and the rest stays;
  - backwards and out-of-range strokes, close points and empty strokes.
  - Here: 838 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.63.0 — Kadavra Console Bank
Your request after 0.62.0: Kadavra's own default bank of instruments, round and soft like a console's, with bossa nova
and Frutiger Aero drums and percussion. Studied against a console SoundFont's numbers; none of its audio is used.
- **Kadavra Console** (+ Add → Instrument, first): the app's own SoundFont, shipped in the APK and put in the sound
  library once (as `Kadavra_Console_1.sf2`, also in the bank's SoundFont list). Chosen by family, then sound:
  - the 128 General MIDI instruments;
  - the bank's own voices: Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Breathy Flute, Aero Pad, Sky Choir,
    Glass Bell, Bubbles, Water Kalimba, Sparkle;
  - three kits on the General MIDI drum map: Console, Bossa (felt kick, cross-stick, brushes, shaker, surdo, pandeiro,
    agogô, cuíca, triangle) and Aero (round kick, glass snap, synthetic hats, water-drop toms, shimmer, bubbles).
  It plays as a SoundFont module (envelope, tone, level, voices).
- **How it sounds**: 32 kHz (16 and 22.05 kHz for low zones, like the console), short seamless loops, hot level, each
  program's brightness set to the reference's or a little rounder.
- **Where the sounds come from**:
  - synthesized by Kadavra: FM, plucked strings, bowed strings, voices, drawbars, bars and bells, water drops;
  - piano: Salamander Grand Piano V3 by Alexander Holm (CC-BY 3.0, credited);
  - mallets, harp, harpsichord, sax, kalimba and acoustic percussion: VCSL (CC0).
  - The generator is in `tools/consolebank` (build, QA, demo).
- **Exclusive classes** in the SoundFont player: a closed hi-hat cuts the open one, in any SoundFont that marks them.
- **Drum machine**: two new kits, **Bossa** (a little swing) and **Aero**, and two new synthesized sounds, **water
  drop** and **shaker**.
- Tests:
  - new `ConsoleBankTest` (7):
    - every GM program, bank 1 and the kits are there;
    - every melodic preset covers the keyboard with valid zones;
    - every preset sounds, stays finite and releases;
    - the closed hat chokes the open one;
    - the families hold every preset once;
    - the install copies once and never keeps a half copy;
    - the catalogue offers it first.
  - `DrumMachineTest`: the kits' list, and the drop rising and the shaker bright.
  - `ChannelRackTest`: the instruments' order.
  - Here: 834 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.62.0 — synthwave
Your request after 0.57.1: synthwave and more sophisticated instruments.
- **FM synth** (+ Add → Instrument): a layer source of two operators — a sine carrier phase-modulated by a sine at RATIO ×
  the note, DEPTH (index) falling over DEPTH DECAY to DEPTH HOLD (the bright attack of a DX piano or a bell), FEEDBACK on
  the modulator. It takes every section of an oscillator (envelope, filter, LFOs, modulation, level, voices) and can be a
  layer of any layered instrument.
- **Supersaw**: oscillators go up to 7 unison voices (4 before), spread in pitch and across the stereo field.
- **Presets** (+ Add → Preset sounds): Synthwave lead (7-voice supersaw and a square an octave down, delayed vibrato),
  Juno pad (PWM pulse and saws, slow filter), 80s bass (saw and sub, snappy filter), Arp pluck, FM piano, FM bass, FM bell.
- **Chorus** (+ Add → Movement; tracks, buses, master too): two short delay lines swept by opposite triangles, the dry
  sound kept — modes I (slow), II (deeper), I+II (fast shimmer) or free rate and depth; WIDTH.
- **Pump**: the level ducks every 1/4, 1/8, 1/2, bar or 1/16 and comes back over RELEASE of it along a CURVE, from an
  OFFSET — sidechain pumping on the song's beat (Sapphire's tempo; the session's on tracks), 1.5 ms smoothing.
- Tests: new `SynthwaveTest` (3: FM without depth is a sine, depth brightens and falls, feedback stays finite; a 7-voice
  supersaw and every preset sound and stay finite; the chorus widens a mono sound, the pump ducks on the beat and comes
  back; both are inserts updated in place). `ChannelRackTest`: FM synth and the Movement section. Here: 826 ran and passed
  (`CrashLogTest`, 4, needs Android).

## 0.61.0 — SF3, SFZ and DecentSampler
Your request after 0.57.1: SF3 and other instrument formats.
- **Import…** in the SoundFont list (and wherever a .sf2 was imported) now also takes:
  - **.sf3** — a SoundFont whose samples are Ogg Vorbis: each is decoded by the phone's decoders (its loop counted from its
    start, as SF3 has it), the presets kept as they are;
  - a **.zip** (or a DecentSampler **.dslibrary**) holding **SFZ** and/or **DecentSampler** instruments with their samples
    — every instrument in it becomes a preset of one SoundFont (paths as written, then without case; WAV read directly,
    FLAC, OGG and the rest through the phone's decoders).
  A lone .sfz or .dspreset is refused with why (its samples are beside it: zip the folder).
- What is kept: key and velocity ranges, root key, tuning (tune, transpose; DecentSampler's tuning), volume, pan,
  loops (loop_mode, loop points, or the sample's own), the part of a sample (offset/end, start/end), the volume envelope
  (delay, attack, hold, decay, sustain, release); SFZ's #define, #include, comments, note names, default_path,
  note/octave offsets; stereo samples as two zones panned apart. Not yet: filters, modulation, release triggers,
  keyswitches; of round robins and random layers only the first.
- Under it: `Sf2Writer` writes SoundFont 2 files (samples streamed to a temporary file, so big libraries stay small in
  memory); the result is an ordinary .sf2 in the bank, so the SoundFont module plays it with its preset browser, envelope,
  filter and level.
- Tests: new `InstrumentFormatsTest` (5: the writer's file read back and played — zones, ranges, tuning, pan, attenuation,
  envelope, loops, offsets, samples; SFZ with defines, groups, note names, loops, release / round-robin regions left out;
  DecentSampler groups passing their settings; a zip of SFZ and DecentSampler instruments with a stereo and a missing
  sample; an SF3 decoded into an SF2). Here: 823 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.60.0 — audio channels
Your description after 0.57.1: channels you add, record into or import audio into, with no piano roll, automation and
effects, for vocals, risers, any audio — on the grid or not, stretched, pitched, every setting.
- **An audio channel**: + Channel → Audio channel, or + Add on an empty channel → Audio channel. Its clips are audio;
  instruments and the arpeggiator are not offered there (effects are, and automation rows as on any channel).
- **Bringing audio in**: **● Rec** records the microphone from the playhead while the song plays (the take becomes a clip
  where it started, kept in the project and the bank); the bank; a Kadavra track from its playhead; any file the phone
  decodes (Import…). In the Tracker an empty place of an audio channel offers + Audio, ● Rec, + Automation, Screen.
- **A clip**: moves and resizes like a block, its waveform drawn down it. **Tape**: its own speed, PITCH moving the speed
  (a turntable); the clip's length cuts it. **Warp**: the part it covers is stretched to the clip (phase vocoder with
  attacks kept), so it follows the song's tempo and the grid, PITCH apart; **FIT** to 1–16 bars; **LENGTH** back to as it
  lasts. GAIN, START in the file, FADE IN / OUT, REVERSE, LOOP, duplicate, delete. Tapping Edit on a clip opens its
  channel's screen with it.
- How it plays: a tape clip is read from its sample as it plays; a warped one is stretched once on a background thread and
  plays as tape at the speed that fits until it is ready (never silent); renders and exports stretch every clip first.
  2 ms edges so cuts never click. Channel volume, pan, mute, effects and automation apply.
- Tests: new `AudioChannelTest` (5: tape — place, speed, pitch, end; offset, backwards, loop, gain; fades, volume, mute, pan,
  a missing file; warp — the length filled, the pitch kept, prepared before a render, tape until then; saved with the song
  and nothing more for note blocks; effects only on an audio channel, an empty one can become one, duplicate / clone /
  solo keep the audio). `ChannelRackTest` unchanged (the Audio section is new). Device tests: channel 2 made an audio
  channel, its Rec and Import shown. Here: 818 ran and passed (`CrashLogTest`, 4, needs Android).
- Not yet: the recording is not shifted by the input's latency (a take may sit a few milliseconds late: nudge it), and
  TalkBack reads a clip as a block.

## 0.59.0 — breakcore
Second part of your request after 0.57.1.
- **Slice a break** (drum machine → KIT): a loop from the bank, a Kadavra track at the playhead or any audio file, cut at
  its hits (transients) or into 8 or 16 equal slices, one per pad (at most 16; they cut each other, choke group 4), tuned
  so the whole break lasts 1, 2 or 4 bars at the song's tempo (faster: higher, as jungle did) and +6 dB, and its own order
  written as steps into a new block — then rearrange, roll and reverse them on STEPS.
- **Backwards steps**: REVERSE on a step plays its pad backwards (the keys an octave and a third above the pads, 52–67,
  are the pads reversed — 2 ms fades at both ends so they swell in without a click); the grid marks them with ◂.
- **Stutter** (+ Add → Breaks & dirt; also on Kadavra tracks, buses and the master): a beat repeat. EVERY (a beat to 4
  bars), from WHERE for HOW LONG of it, a slice of GRID (1/4 to 1/64, 1/8 and 1/16 triplets) is caught as it plays, then
  repeated; each repeat FADEs and moves PITCH (±12 st per repeat), REVERSE plays them backwards, CHANCE is decided per
  interval the same way every time. It follows the song's beat (Sapphire: its own tempo and curve; tracks: the session's);
  joined in the middle of a repeat (a start or a seek there), that repeat passes untouched.
- **Crusher**: DRIVE (0–36 dB) into a SHAPE — soft clip, hard clip, wavefold, rectify (its offset taken away) — then the
  RATE held down (300 Hz – 48 kHz), BITS (1–16), a low-pass TONE and the OUTPUT level.
- **Ratchets on any note**: the NOTE page (Tracker, piano roll) has RATCHET, ROLL PITCH and ROLL VELOCITY.
- Effects that follow the beat get it from the players (`BeatSynced`): Sapphire's player per block (exact, with the song's
  own tempo), the mixer from the session's position and tempo.
- Tests: new `BreakcoreTest` (7: the stutter catches and repeats on the beat, passes outside, chance 0 and a late join pass;
  reverse, fade, chance the same every time; the crusher's bits, rate, shapes, rectify; both are inserts that update in
  place and sit in Breaks & dirt; a break chopped onto pads, tuned, written in order; a step backwards; a stutter on a drum
  channel on the song's beat). `ChannelRackTest`: the new section. Device tests: KIT shows Slice a break.
  Here: 813 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.58.0 — the drum machine
Your request after 0.57.1 (drum machines, breakcore, synthwave…), first part. Sapphire's channels get a **drum machine**.
- **+ Add → Drum machine**: 16 pads on keys C2 up (36–51, the General MIDI drums' place). Each pad is a **synthesized
  drum** in the manner of the classic analogue machines — kick (sine with a pitch sweep and a click), snare (two tones and
  filtered noise), clap (three bursts and a tail), closed and open hats and cymbal (six metallic square waves, as the
  808's), toms, rim, cowbell, clave, zap, noise — or a **sample**: from the bank, from a Kadavra track at the playhead,
  or any audio file the phone decodes. A hit plays to its end (a drum ignores the key's release).
- Per pad: tune (±24 st), decay (×0.1–4; a sample: the length kept), tone, snap, drive, level, pan, **choke group** (the
  closed hat cuts the open one, with a 5 ms fade), reverse, a sample's start and end.
- **Kits**: 808 (long boomy kick), 909 (punchy, bright), Synthwave (long snare and clap), Crushed (driven, bright).
- **STEPS**: a grid of the 16 pads over the channel's block (+ 1 / 2 / 4 bars makes one; ‹ › other blocks; pages
  past 16 steps). Tap a step on or off, hold it to edit it: **velocity**, **chance**, **ratchet** (the hit 1–16 times
  inside its step), **roll pitch** and **roll velocity** (across the ratchet's hits), and for the grid: 1/8, 1/16, 1/32 or
  triplets, **swing** (50–75 %: the off-beats delayed), **fill** a pad (every step, every 2nd, off-beats, beats, every
  8th, clear). The steps are ordinary notes, so the Tracker and the piano roll show them, and undo, export and render
  work as for any note.
- **Ratchets for every instrument**: a note's ratchet, roll pitch and roll velocity are the note's own (`SNote`), so a
  synth line can roll too (the piano roll's controls for them come with 0.59).
- A drum machine has no patch: its box shows only its SOUND sections (no RACK, CABLES, VOICE of a modular patch).
- Sound: rendered once per setting and kept (a kit changes only the pad that changed); the kit changes while playing
  without cutting the hits that ring; pads peak at −10 dB so a full kit hitting at once stays clear of clipping.
- Tests: new `DrumMachineTest` (10: every sound made, finite, at its peak, the same every time; kicks low, hats bright;
  decay and tune; keys, release, choke, velocity; sample pads — part, stereo, reverse, tune, length, a missing file; a new
  kit while playing; the kit saved with the song and nothing more for other instruments, its samples as bank files;
  ratchets and rolls; a drum channel sounding; the grid's notes, swing, fill, clear; + Add offers it). `ChannelRackTest`:
  the drum machine among the instruments. Device tests: + Add → Drum machine, a pad, STEPS, + 1 bar, a step turned on.
  Here: 806 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.57.1 — the description card readable
Your screenshot of 0.57.0: a control's long-press description (STRETCH) was hard to read — its glass had nothing behind
it to refract, so the sliders, MODE and Show more showed through the text.
- The card now sits on a nearly opaque dark fill under its glass, over a dark scrim that covers the controls, and the
  controls behind it blur (Android 12 and later). Tap anywhere to close, as before.
- Tests: `WorkstationLayoutTest` — new: the card has a scrim, an opaque fill under the glass and the blur. Here: 796 ran
  and passed (`CrashLogTest`, 4, needs Android).

## 0.57.0 — nothing squeezed; the value above everything; Show more
Your screenshots of 0.54.0: Charon's Process and Preview pressed into a thin line, Mouton's STRETCH value covering "fine"
and itself pushed behind; and the Simple / Full choice to go.
- **No control squeezed into a line, anywhere.** The module panel gave its controls whatever height was left under the
  module's picture (Charon's curve, Velazquez's image, Slicer's waveform) — sometimes nothing — and then squeezed the
  actions. Now the picture, the module's role and its controls sit at their natural height in a part that **scrolls**
  (a soft shadow at the bottom says there is more), and **Process / Preview / Live** and Listen / Apply below keep their
  whole height. And the screen itself: the module panel and the timeline never get less than 190 dp each (Sapphire's
  studio 340): when the header, tracks, transport, an open mixer and the status leave less, **the whole screen scrolls**
  instead of squeezing them (`panelsMinDp`, `columnHeight`, measured parts in `FixedHeights`).
- **A slider's value floats above everything.** It was drawn inside the slider, so the scrolling page clipped it and what
  came after covered it. Now it is drawn last, over the whole screen (`FloatLayer`, `FloatLayerHost`), kept on screen at
  the edges; **"(fine)" / "(extra fine)" is inside it**, in parentheses after the value — no separate label under it.
  Every slider of the app (`AeroSlider`).
- **Show more instead of Simple / Full.** No view to choose any more: not at the welcome (now a single Start), not in the
  tab row, not in the manual. Every module shows its main controls (its main pages, their first group, the first six
  controls) and **Show more**, full width under them, says what it adds ("2 more pages · 9 more controls") and opens
  every page, group and control; **Show less** closes them. Remembered per module (`AppPrefs.more`; the old choice in
  app-prefs.json is read past). A task that opens a page behind Show more opens it.
- Page tabs and the group arrows a little taller (32 dp).
- Device tests: the welcome's Start; then every Kadavra module, one after another (and Show more on the first three):
  Process must be on screen at its whole height — a squeezed panel fails the run — and each is captured.
- Tests: `WorkstationLayoutTest` — the rule "the controls scroll inside ModuleView" (which allowed the squeeze) replaced
  by "the module scrolls at its natural height and the actions keep theirs"; new: least room of the panels, the value
  over everything, no Simple/Full; `GuideTest` — Show more remembered per module (and an old file read), what Show more
  says. Here: 795 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.56.0 — the full diagnostic, on the phone
**Bench → Full diagnostic** (quick: 2 min of real time, about 4 min in all; long: 10 min, about 12): what the emulator
cannot measure, as a report to copy and send (also saved as diagnostic.txt). The screen stays on while it runs.
- **The phone**: model, Android, processor cores and their top speeds, memory and the heap limit, the audio output
  (its rate, frames per burst, low latency, pro audio).
- **Sound check**: seven fixed pieces through the real engines (reverb, EQ, delay with folding, the routed mixer, a dense
  Sapphire song, a layered instrument, an edited sampler), each reduced to a signature and compared with the unit tests'
  reference — the same sound on the phone as in the tests. (On the emulator: identical.)
- **Engines**: the benchmark, now with the slowest blocks of each live case against a block's time (an average that
  keeps up still clicks if single blocks run over).
- **Real time, silent**: a player set as the app's own (float stereo, low latency, 1024-frame blocks, the audio thread's
  priority) at volume 0, fed with a heavy session — seven tracks with EQ and compressor, a reverb bus, a limiter, and an
  eight-channel Sapphire song. Every five seconds: underruns (the phone's own count), block p50/p99/max against the
  budget, battery temperature, thermal status and headroom, heap and PSS.
- **Memory** after a collection, against before.
- **Summary**: underruns, the worst block, how much room is left, whether it slows down as it warms (throttling), heat,
  a growing heap, and any sound that differs.
- Device tests: a second test runs the diagnostic on the emulator (15 s of real time) and publishes its report with the
  screenshots; the sound check there is identical to the JVM's.
- Tests: new `DiagnosticTest` (4: block statistics, the sound is the reference, a change of sound is seen, the report's
  conclusions). The sound check is also a guard: a change of any engine's sound now fails `DiagnosticTest`, which prints
  the new signature. Here: 791 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.55.0 — the app tested on an Android emulator; idle when silent; light effects
**Device tests** (your question after 0.54.0: validate with real tests, not by eye)
- A new workflow, **device tests**, installs the app on an Android emulator on GitHub at every push to main and uses it as
  a person does, through the accessibility tree (UI Automator): from a clean install through the welcome, a Sapphire
  track, channel 1, + Add, an oscillator, a SoundFont and a sample from the bank. Every step checks what must be on screen
  and every screen is captured. Android 8.0 and 11 too, by hand (Run workflow).
- Its evidence survives a failure: the logcat from the start, a screenshot every 8 s taken from outside the emulator, the
  test's own screenshots and accessibility-tree dumps — published as the branch `device-results-api34` (readable with git,
  where artifacts are not).
- The emulator draws on the processor, so its timings mean nothing for the A55: that is the next step's job (an on-phone
  diagnostic).

**What the emulator found**
- **Sapphire redrew 20 times a second while stopped and silent** (the scopes' poll forced a redraw each time). On the A55
  it went unseen but cost battery; on the emulator every redraw took a second and the app never went idle. Now the views
  redraw only while playing, while something sounds, or once when it falls silent.
- "1 presets" → "1 preset". A sampler showed its waveform twice (the old strip over the SAMPLE editor). Adding a sample
  from the bank said nothing in the status line.
- Not an app bug as far as can be told: Compose sends no "content changed" notices to UI Automator (it is not TalkBack:
  touch exploration is off), so the test refreshes Android's accessibility cache itself. To confirm with TalkBack on.

**Light effects** (Manual → Light effects)
- The glass without live refraction, blur or shadows (clear dark glass instead): for phones whose graphics struggle. The
  device tests use it.

- Unit tests: 787 run and pass here. Device test: `ScreensTest` passes on Android 14 (emulator).

## 0.54.0 — the sampler remade
**Bring a sound in**
- + Add → Sampler (the bank): a sample kept there, **Import audio** — any file the phone decodes (WAV, MP3, FLAC, OGG,
  M4A…; decoded to a WAV, at most two minutes) — or **from a track**: a Kadavra track's audio from the playhead. All kept
  in the bank too. On a sampler, **Sample…** swaps the sound the same ways.

**Make it an instrument** (SAMPLE, the sampler's first section)
- The whole waveform with **S** and **E**: drag them to keep a **moment** of the audio (outside it is dimmed); the time
  shows large while dragging; the change is one undo step.
- **Loop** on/off (on: the second half of the part kept, its two **L** ends draggable); **LOOP FADE** crossfades the loop's
  end into its start so it does not click; "off" also silences a file's own loop.
- **Normalize** (the part kept to 0 dB, in GAIN), **Find note** (the note it sounds becomes ROOT, the cents FINE: the keys
  play in tune), **Reverse**, **FADE IN / FADE OUT**, **GAIN**.
- **Slices…**: at the transients (hits, syllables) or 4/8/16/32 equal; slice 1 on ROOT, the next on the next key, each
  at its own pitch, played once (numbered on the waveform; drag a line to move it).
- **PLAY**: while the key is held, or once to its end (drums). **PITCH**: follows the keys, or its own on every key.
- **Keep in bank**: the sampler with its sample and every setting, for other songs.
- Envelope, filter, LFOs, modulation, level and voices stay as they were (the other sections).
- Edits are made on a copy prepared when the song changes, never on the file and never while playing. Older samplers sound
  the same (START is now the start of the part kept, as it was where notes started).

- Tests: new `SamplerTest` (10: the part kept, reverse, gain, fades, normalize, the loop and its crossfade, no loop,
  slices' bounds, the note found within 5 cents — also on a sawtooth — and none in noise, transients, the waveform and the
  WAV writer, each key its slice once, a fixed pitch, an older sampler unchanged). Here: 787 ran and passed.

## 0.53.0 — the SoundFont module remade; a bank of sounds in the app
**The bank of sounds** (your request after 0.52.3)
- SoundFonts and samples are kept **in the app**, for every song. Everything imported goes there too (once: the same file
  under another name is not copied twice). + Add → SoundFont or Sampler now opens the bank: kept instruments, then the
  files (a SoundFont asks for the preset), and **Import** for a new file. ✕ removes from the bank; songs keep their copy.
- A song **copies** what it uses into its project, so a project and its ZIP stay whole whatever happens to the bank.
- **Keep in bank** (on a SoundFont module's PRESET) keeps the module — SoundFont, preset and every control — to add to
  other songs.

**The SoundFont module**
- **PRESET**: the preset's name large, its number and file, ‹ ›, **Presets…** (the whole list, with a search when long),
  **SoundFont…** (another from the bank, or import), Keep in bank. The name follows the preset unless you renamed it.
- **ENVELOPE**: the file's own, or **custom** — attack, decay, sustain, release for every note (it starts from the
  preset's own, so nothing jumps).
- **TONE**: transpose (±24 semitones), fine (±100 cents), a filter per voice (low-pass, high-pass, band-pass, notch) with
  cutoff and resonance.
- **LEVEL**: level (dB), pan, velocity sensitivity (100 %: the SoundFont's own curve; 0 %: always full), voices (1–32).
- Older songs sound the same: every control starts where the file has it.

- Lists with more than twelve choices (a SoundFont's presets) get a search. A slider can now be shown dimmed when it does
  nothing (the custom envelope's, while the file's own plays).
- Tests: new `SoundFontModuleTest` (7: the defaults as the file has it, tuning/level/pan/velocity measured, a custom
  envelope, the filter and voices, the controls saved, the bank keeping files once and copying them into projects, kept
  instruments). Here: 777 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.52.3 — no dark fade on the left of the piano roll
- The piano roll no longer dissolves (fade and blur) on its left side, where time starts beside the keyboard — as the
  Tracker's left side since 0.52.1. Top, right and bottom keep the soft edge.

## 0.52.2 — channel names in rounded glass letters
- The channel's name is now drawn in **Fredoka Bold** (rounded; SIL Open Font License 1.1, bundled with its licence in
  `assets/fonts/`) as **3D glass**: a clear body lightly tinted by the channel's colour and denser below, the colour gathering
  at the thick edges, a bevel (light above left, shade below right), a sheen over the top, light caught at the bottom
  edge, an iridescent rim whose hues turn a little either side of the channel's, and a soft shadow.
- It is drawn once per name, colour and width into a bitmap with a software canvas, so it looks the same on every Android
  version (the screen blurs strokes itself only from Android 9) and costs nothing per frame. Long names shrink to fit
  (24 → 15 dp), then end in "…". TalkBack reads the name.
- The recipe was tuned on a prototype of the same drawing steps before going into the app.
- Tests: `PolishTest` — the glass colours (rim hues within ±54° of the channel's, a clear body, a lighter edge), the fit,
  and the face shipped with its licence. Here: 770 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.52.1 — the slider's floating value shows; the Tracker's left side sharp
- **Sliders**: while dragging, the value floating over the knob was an empty dark pill — the text, drawn above the
  slider, was refused by the text guard (it skips anything above the canvas). It now shows, and the value at the right of
  the label fades out meanwhile (its room kept), so only one value changes on screen.
- **Tracker**: no fade or blur on the left side (where the grid meets the bar numbers); top, right and bottom keep it.
  The "tap a channel's column…" hint sits closer to the numbers and is subtler (a little transparent, a lighter shadow).
- Tests: `TrackerTest` checks both text guards (`stxt` fits the canvas; `stxtFree` lays out first, so it may float above).

## 0.52.0 — Sapphire channels as chains of independent modules; glass channel names
**Channels and modules** (your request after 0.51.0)
- **Every channel starts empty**, in a new Sapphire track and when one is added: silent until a module is added.
- **No layers, nothing replaced.** + Add puts each instrument (oscillator, sampler .wav, SoundFont .sf2, modular patch, a
  preset sound) as **its own module after the others**; all of them play. The "+OSC / +WAV / +SF2 / +PATCH" layer keys and
  the song's list of instruments ("already in the song", "+ Patch / + Layers / + .sf2 / + .wav") are gone.
- **Order is the sound.** Modules run top to bottom and an effect works only on what comes before it: in
  oscillator → Wagner → oscillator, the second oscillator is dry. Drag any box (instrument or effect) to change it.
- **Copy, paste, duplicate.** A module's ≡: Copy module (with its settings and preset), Duplicate (right after it, same
  channel), Remove; + Add on any channel offers **Paste** first. Copying a whole channel carries its modules.
- A preset sound made of several parts (an old layered preset) arrives as one module per part, each shaped on its own.
- Up to 4 instrument modules per channel (and 4 effects, as before).
- **Older songs sound the same**: a channel's instrument becomes its first module, its effects follow; channels that
  played each note's own instrument still do.

**Design**
- The channel's name in **glass letters**: a clear body tinted by its colour, an iridescent rim (a thin film's colours
  pulled towards the channel's), a coloured fringe either side, a white sheen and a soft shadow.
- Every **≡** menu key is neutral (never the channel's colour); the rest keeps the colour.
- Name and search fields are **rounded** wells, with a hint while empty.
- The Tracker's "tap a channel's column…" hint no longer fades into the left edge: past it, a little brighter, same tone.

- Tests: new `ChannelChainTest` (6: empty channels are silent, modules add up, an effect processes only what is before
  it, old songs identical, module operations, the chain saved and read back); `ChannelRackTest` updated (box order,
  catalogue without layers or existing instruments, 4-module limit); `PolishTest` +1 (glass name colours). Here:
  769 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.51.0 — F9.3 compatibility check (and a crash on Android 8 fixed), F9.2 stress tests
**Compatibility (F9.3)**
- Every build on Actions now runs Android lint for the API-level rules (`NewApi`, `InlinedApi`): a call to anything newer
  than Android 8.0 (the minimum) without a version check fails the build.
- It found one, and it was real: the crash log read the app's version with a call that exists only from **Android 9**. On
  **Android 8.0 and 8.1** that threw at every start, outside what the code caught, so **the app closed at once**. Fixed
  (the older call there, and the catch now holds anything). Nothing else in the app needs a newer Android than it checks for.

**Stress (F9.2)** — the heaviest sessions the app allows, run on every build
- Seven tracks (the maximum) at 22.05 to 96 kHz, mono and stereo, staggered, each with four effects (all six kinds): the
  mix is finite, bounded, faster than real time on the build machine, and identical when rendered twice.
- A project of seven tracks with 300 regions each and their effects: saved and read back whole, in under 10 s and 20 MB.
- The phone's own numbers (load, heat, memory over an hour) remain F9.1's, from the A55.

**Sapphire**
- A dragged effect lands exactly where it is let go, also among boxes of very different heights (each box is measured;
  0.47–0.50 estimated from one).

- Tests: new `StressTest` (2), `ChannelRackTest` +1 (landing). Here: 762 ran and passed (`CrashLogTest`, 4, needs Android).
  Lint ran on Actions (a trial branch) and found only the line fixed here.

## 0.50.1 — fix: a release test failed without the release workflow
- On Actions, `ReleaseReadinessTest.theReleaseIsSignedOnlyFromOutside` failed (FileNotFoundException): it also read
  `.github/workflows/release.yml`, which the repository does not have until the hidden `.github` folder is copied. The
  workflow check is now its own test, skipped (not failed) when the file is absent; the Gradle signing checks still run
  always. Also: no warning on `System.getProperty`.
- Here: 759 ran and passed, the new test included (`CrashLogTest`, 4, needs Android).

## 0.50.0 — F9.5 ready to release: signed builds, privacy, store texts
- **Release signing** (`app/build.gradle.kts`): a release is signed only with **your own key**, read from the environment
  or `~/.gradle/gradle.properties` (`KADAVRA_RELEASE_KEYSTORE_B64` or `KADAVRA_RELEASE_KEYSTORE`, `…_STORE_PASSWORD`,
  `…_KEY_ALIAS`, `…_KEY_PASSWORD`); without them it stays unsigned — never the debug key. Not debuggable, not shrunk
  (projects are read by reflection).
- **Workflow `release`** (`.github/workflows/release.yml`; by hand, or a tag `v<version>`): checks the four secrets and
  that the tag matches `versionName`, runs the unit tests, builds the release APK, verifies its signature (and that it is
  not a debug key), uploads `Kadavra-<version>.apk` with its SHA-256 and certificate printout. It publishes nothing.
- **`docs/RELEASE.md`**: making the key (and keeping it), the secrets, building, checking on a clean phone, moving from the
  debug builds (export projects, uninstall, install, import), GitHub / F-Droid / Play.
- **`PRIVACY.md`**: no internet permission, nothing collected or sent; microphone only while recording; files only when
  picked; crash reports stay on the phone. Also in the manual.
- **Store texts** for F-Droid (and Play): `fastlane/metadata/android/en-US/` (title, short and full description, changelog).
- Tests: new `ReleaseReadinessTest` (4: no key file in the repository and `.gitignore` refuses them; no internet permission;
  the release signed only from outside, the workflow verifies and publishes nothing; store texts within their limits, a
  changelog for the current versionCode). Here: 758 ran and passed (`CrashLogTest`, 4, needs Android). The Gradle and
  workflow changes cannot run here (no Android SDK): the first run on Actions is their test.

## 0.49.0 — F9.6 Simple and Full views, tasks, help; F9.4 manual and accessibility
**Simple or Full**
- Every module of Kadavra and Lambda can show a **Simple** view: its main pages only, the first group of each, and in it
  the first six controls with anything drawn (curves, pictures, keyboards); "More controls (n) · Full view" is one tap
  away. **Full** is the panel as before. The key sits in the panel's tab row; the choice is kept **per module**, across
  projects.
- A **welcome** the first time (and once after updating): what tracks, modules, tasks and export are, and the choice
  Simple (recommended to start) or Full. Closing it keeps Full. Later: ? → All simple / All full.

**Tasks** (first key of Import/Export)
- "What do you want to do?": stretch a sound, turn it into a texture, clean noise and hum, fix the level, shape the tone,
  add space, add echoes, slice and rearrange, make a drone, turn a picture into sound — each opens the right module on the
  right page (or says which kind of track to select); master for streaming and share a small file set up the export
  options; measure the loudness opens the meters.

**Help**
- A **long press** on a slider opens its whole description, with its range and default, over the panel.
- **?** in the panel: the **manual** of the open module (its role, pages, every control), or all of it. The same text is
  in `docs/MANUAL.md`, made from the app's own descriptions so it cannot fall behind.

**Accessibility**
- Text colours checked against WCAG 2 (4.5:1 on black and on the glass panels): Sapphire's dim text (bar numbers, rows,
  labels) was 2.8:1 and is now brighter.
- TalkBack describes the Tracker and the piano roll (channels, blocks, notes, selection, what a tap does).

- Tests: new `GuideTest` (5: the Simple view's pages and controls; every task's module and page exist; the view choice is
  saved, toggled per module, survives a damaged file; the manual covers every module and page; contrast of the text
  colours). Here: 754 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.48.0 — F9.8 polish: edges that dissolve, a name in relief, livelier sliders and boxes
**Edges that dissolve** (Tracker and piano roll)
- What scrolls out of the frame — under the channel heads, the bar numbers, the keys, the ruler, above the velocity lane,
  at the sides — no longer meets a hard line: over 14 dp it fades out while a **blurred** copy of it rises and fades in
  turn, so it softens and dissipates (the blur on Android 12+; the fade alone before).
- Nothing escapes the frame any more: blocks no longer run under the bar numbers, notes and the selection no longer cover
  the keys, the ruler or the velocity lane, and no key shows above the ruler.

**The channel's name in relief**
- Extruded down and to the right in five steps of the channel's colour (deepest darkest, lit from above left like the
  glass), a soft shadow under it, a thin lit edge on top, and the white face with a halo of the colour.

**Sliders**
- **Double tap** puts a slider back to its default (every module parameter whose default the slider can show — 384 of 392
  —, the effects' controls, a channel's volume and pan, the master's volume).
- While dragging, the **value floats large** above the knob on a small dark glass, so the finger never hides it; it rises
  and fades in, and out when let go.

**Boxes**
- Folding and unfolding glide (a short spring); an effect picked up to be moved **lifts** (a little larger, a shadow) and
  settles back. All of it off with "remove animations".

- Tests: new `PolishTest` (every reachable default is where a double tap lands, and gives the default back). Here: 749 ran
  and passed (`CrashLogTest`, 4, needs Android).

## 0.47.0 — F9.7 Sapphire's channel screen, rebuilt
**Starts empty, one "+ Add" for everything**
- A channel's screen now holds its header, its scope and a **slim strip** (volume, pan, M; ≡ with automation and render),
  then **only what the channel has**. A new channel has nothing: one large **+** in its colour. (Until it has an
  instrument, its notes play the one written on each, as channels did before 0.33.)
- **+ Add** opens a list in sections, with a **search** on top: **Instrument** (oscillator, layers, sampler from a .wav,
  SoundFont .sf2, modular patch, or one already in the song — marked ● when it is the channel's), **Note effects**
  (arpeggiator), and the audio effects by kind — **EQ** (Charon), **Level** (compressor, gate, limiter), **Echo & space**
  (Heisenberg, Wagner). Each line says what it is; what cannot be added says why (four effects at most, 99 instruments).
  The master's + Add offers the effects.
- **Boxes in signal order**: instrument → note effects → audio effects. Each box has a clean head — power, name with what
  it is beneath (tap to choose another), **fold** ˄/˅, ≡ — and **section tabs** inside (the instrument's SOUND / RACK /
  CABLES / VOICE; an effect with many controls: MAIN / MORE), showing only that section's controls.
- **Effects reorder by drag**: a long press on an effect's name, then drag; it lifts, follows the finger and lands where
  it is let go.
- Removing: the instrument (≡ → Remove from the channel; it stays in the song) and the arpeggiator (≡ → Remove) like the
  effects. Keys of 40–48 dp throughout.

- Old sessions open with the boxes they use and sound the same; only channels added from now on start empty.
- Tests: new `ChannelRackTest` (3: boxes in signal order and only what exists; an empty start; + Add's sections, the
  current instrument marked, every effect in its section, the master's list; search; what cannot be added and why).
  Here: 748 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.46.0 — F8.2 Opus, F8.5 mastering chain (F8 complete)
**Opus** (Options → File: WAV → FLAC → Opus; on Android 10 and later, where the phone has an Opus encoder)
- Small files for sharing: 64–256 kbit/s (160 by default), always 48 kHz from 16-bit samples (converted on the way).
- The packets come from the phone's encoder; the Ogg file around them is written by Kadavra, so it carries the **tags**
  (title, artist, album, date, comment, encoder) and its **exact length** (the encoder's delay and padding are trimmed by the
  last page's position).
- Check after the export: the file's pages are read again (CRCs, order, end, length), then the phone **decodes it** and the
  measurements (peak, **true peak**, RMS, LUFS) are of what is heard — encoding raises the true peak a little.
- Export all names the files `01 Name.opus`.

**Mastering** (Options → Mastering; off by default; for every export)
- **EQ**: Charon's present curve (optional) → **Glue**: three bands (below 200 Hz, to 3 kHz, above; Linkwitz–Riley
  crossovers that add up flat), each compressed gently (light / medium / strong, slower at the bottom) → **limiter** with a
  **true-peak ceiling** (−1, −2, −0.5 or −0.1 dBTP) → **loudness target**: −14 (streaming), −16 (podcasts), −9 (loud),
  −23 (broadcast) LUFS, or the level it came in with.
- The target is reached by measuring the limited result and correcting it, usually in two or three passes; the true peak
  is measured independently and, if a peak got through, the ceiling is lowered and the pass redone.
- It works on the delivered layout (after the rate change and mono), so the loudness measured is the file's. The export
  check shows what it did ("mastered: −27.9 → −14.0 LUFS, true peak −1.1 dBTP…").

- Checked outside the tests: an Opus file made by ffmpeg, its packets rewritten by Kadavra's Ogg writer, decodes in ffmpeg to
  exactly the same samples and length, with the tags read.
- Tests: new `F8MasterOpusTest` (6: the three bands add up flat within 0.05 dB from 50 Hz to 9 kHz; mastering reaches −14,
  −9, −23 and −16 LUFS within 0.5 LU from very different levels with the true peak under the ceiling, the length kept;
  mono; without a target or glue the samples come back within 1e-4 and in time; silence; Opus TOC lengths, pre-skip from
  the encoder's data, Ogg pages and tags round trip, damage caught; an Opus export at 48 kHz/16-bit with the exact length;
  mastering inside an export to mono FLAC measured at −14 LUFS; options saved). Here: 745 ran and passed (`CrashLogTest`,
  4, needs Android).

## 0.45.0 — F8.1 FLAC, F8.3 rate / dither / mono on export, F8.4 tags
**Export options** ("Options" beside the Format key in Import/Export; saved with the project)
- **WAV or FLAC.** FLAC is written by Kadavra itself (no system encoder, so the same on every phone): lossless, 16 or 24
  bits (a 32f choice goes out as 24), mono or stereo, smaller than the WAV (how much depends on the material: about 55–85 % of its size). Each file carries the MD5 of its
  samples, as the format provides. Export track, mix, all and result; Export all names the files `01 Name.flac`.
- **Sample rate**: the session's (as before), or 44.1, 48 or 96 kHz, converted with the high-quality resampler.
- **Dither** for 16 and 24 bits: **TPDF** (as before, the default), **Shaped** (the hiss moved above ~12 kHz: about 16 dB
  less below 5 kHz; for 16-bit masters), or **none** (plain rounding).
- **Stereo or mono** (the average of the two channels).
- **Tags**: title, artist, album, date, comment. WAV: LIST/INFO (UTF-8) and a Broadcast Wave `bext` chunk (version 2: the
  comment, "Kadavra 0.45.0", date and time, the measured loudness and true peak, a coding history). FLAC: Vorbis comments
  (and ENCODER). Empty fields are left out; with all empty no tag is written.
- With the options at their defaults the files are byte for byte what 0.44 wrote.

**Export check**
- Now also after **Export result**. For FLAC, the file is **decoded again**: every frame's CRCs, the MD5 and every sample
  are compared with what was encoded ("FLAC decoded again: … match").
- The format line says WAV or FLAC.

- Checked outside the tests too: ffmpeg decodes these FLAC files (16/24-bit, mono/stereo, a full-scale square that needs
  the 25-bit side channel) to exactly the samples encoded, with its CRC checks on, and reads the WAV tags.
- Tests: new `F8ExportTest` (13: FLAC lossless at 16/24 bits mono/stereo with an odd last block; extremes, silence, DC,
  noise, one frame, none; size and Vorbis comments; damage caught; TPDF equal to the old encoder, no dither exact on the
  grid, shaped noise below 4 kHz ≥ 10 dB lower and above 18 kHz higher; 48 → 44.1 kHz and mono keep tone and level; default
  options redo nothing; FLAC export = the WAV's samples and the check sees damage; tagged WAV chunk order, INFO, bext fields,
  RIFF size, untouched samples; staging rate/channels/dither; options saved with the project, older sessions get the
  defaults; key labels). Here: 739 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.44.0 — F7.1–F7.2 meters of the master, F8.6 export check
**Meters** ("Meters" in the mixer's header and on the master M strip; a sheet of liquid glass)
- Loudness (ITU-R BS.1770 / EBU R128): **momentary**, **short-term**, **integrated** (gated), **loudness range**, the
  maxima of momentary and short-term, all against a **target** (−14 streaming, −16 podcasts, −23 broadcast, −9 loud
  masters): green within ±1 LU, red above.
- **True peak** (4× oversampled) per channel, red above −1 dBTP; **sample peak** with hold; **RMS** over 300 ms.
- **Correlation** (+1 the same, 0 unrelated, −1 opposite) and a **goniometer** (mid up, side across).
- **Spectrum** on a log axis (20 Hz–20 kHz, calibrated: a full-scale sine reads 0 dB): FFT 1024–8192, averaging
  off/fast/slow, held peaks (off, 3 s, ∞) as a line; a **waterfall** of the last seconds.
- Reset by hand, and (optional, on by default) each time playing starts.
- How: while the sheet is open the mixer copies the master (after its gain) into a lock-free ring; a background loop reads
  it 30 times a second. Closed, nothing runs and nothing is copied.

**Export check** (mix, track and all-tracks exports)
- After each export, a sheet with the file's format, length, **sample peak, true peak, RMS, LUFS, DC and clipped
  samples**, measured from the file as written, and a **read-back**: the file is read again from where it went and compared
  byte for byte (CRC-32 and length) with what was made. Warnings for clipping, true peak above −1 dBTP, DC offset, or a
  file that differs.

- Tests: new `MetersTest` (5: the ring hands over and counts what was lost; a full-scale sine reads 0 dB on the spectrum
  and true peak, −3 dB RMS, correlation +1; correlation −1 and ≈0; the EBU reference −23 LUFS within 0.1; the export check
  in 16/24/32f). Here: 726 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.43.0 — Sapphire's automation rows, and a lighter Tracker and piano roll
**Automation as sub-channels**
- **New automation…** (a channel's menu, or "+ Automation" on an empty place of its column) opens a **wheel** of what the
  channel can automate: first the kinds (Mix: volume, pan, **velocity**, **pitch**; its effects; its instrument), then
  their parameters on one or two rings (lit when the row exists). Choosing one adds an **automation row** right beside the
  channel, headed by its name.
- In that row, blocks are made, selected, moved (in time), lengthened, stretched, copied, pasted, duplicated and deleted
  like note blocks. A new one starts flat at the parameter's present level. Inside each block its curve is drawn from 0 %
  (left) to 100 % (right).
- **Edit** opens the automation grid: time across, **0–100 %** up (of the parameter's own range; the tempo keeps its BPM),
  points drawn, moved, shaped as before. The row's head (or "Row…") offers another automation or removing the row with its
  blocks.
- New parameters for every channel: **velocity** (each note's velocity × the lane at its start) and **pitch** (−12..+12
  semitones, fractions as cents, taken by each note at its start).

**Optimisation**
- Sapphire's views no longer recompose 20 times a second: the play position and scopes are read only where they are drawn;
  while playing they are read on every display frame (the needle glides), 20 times a second when stopped.
- The Tracker finds the lanes of its strips once per change instead of on every frame, and draws only the visible
  repeats of a block.

- Tests: new `SapphireAutomationRowsTest` (4: rows and blocks made, kept, copied, removed and saved; a velocity block
  softens, a pitch block moves an octave, only on its channel). `SapphireBlocksTest` adapted (the mix module now lists
  velocity and pitch). Here: 721 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.42.0 — The work view, the overview and the master M
- **Work view** (as Kadavra opens): the timeline shows and plays **only the track being worked on**, with its module above.
- **Overview**: the key at the top right of the timeline (drawn as three track rows, "All"; in Sapphire next to the tabs)
  hides the module panel and shows **every track**, all playing together. A long press on a region takes it: by its middle
  it **moves**, by an edge it **resizes** (shorter cuts, longer opens more of its file); its edges **snap** to the other
  tracks' regions, the playhead and the markers, with a line showing what it caught. **Cut** at the playhead, delete,
  duplicate, fades and the rest stay in the edit bar. The key then reads "Track" (one row and a slider) and goes back.
- **Master M** under the overview's tracks (and "M" in the mixer instead of "MST"): it is an output, not a track.
  **Modules** opens its live chain (Charon, Wagner, Heisenberg… over the whole mix); **Export** writes the mix as a WAV;
  **→ Track** puts the mix on a new track (or one you choose when all seven are taken), in 32-bit float, to process it like
  any audio with any module; the tracks that went into it are muted, so nothing doubles (unmute them to hear them again).
- The module panel's "Expand/Compact" key is gone; Sapphire's editors keep their own ⤢.
- Tests: new `ArrangeTest` (5: moving keeps the audio, an edge resizes and keeps the other edge's audio, reversed regions,
  snapping within reach and limits, edges in session frames). `WorkstationLayoutTest` adapted to the new rule (the panel no
  longer expands; the overview key). Here: 717 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.41.0 — Liquid glass, fluidity, the EQ's scale, the piano roll's guide
**Liquid glass (Kadavra, Lambda, Sapphire)**
- The slate-blue plates are gone. Lists to choose from, sheets (Jobs, Projects, Routing, reports), the pills beside a
  selection, Sapphire's sheets, keys and cards are now **liquid glass**: clear, with no colour of their own (a light neutral
  smoke keeps letters readable), showing what is behind softened and **bent**: near the rounded rim the glass thickens like a
  lens and pulls the light along the edge, each colour by a slightly different amount (a faint fringe), and the rim catches
  the light and mirrors what is under it (it moves with the content).
- Behind a list or a sheet the screen stays blurred, as before. Sapphire's pills refract the Tracker or the piano roll
  under them.
- How: the screen (or the editor) records itself as the glass's backdrop; each pane blurs it and runs an AGSL lens shader.
  Android 13+: everything; 12: blur without the lens; earlier: clear dark glass.

**Fluidity**
- The screen asks for its fastest mode (120 Hz on the A55) while Kadavra is in front.
- **EQ curve**: the dragged point and curve are drawn on every frame from the finger, and the app (and the sound) gets the
  change at most every 30 ms and when the finger lifts; the curve is computed in one pass (each band designed once instead
  of 160 times).
- **Sliders**: the knob is drawn where the finger is this frame.
- **Playhead**: while playing, read from the output on every display frame (it stepped at 30 Hz).
- **Scrubbing**: the read head follows the finger twice as closely (21 ms instead of 43 ms behind), with a quicker turn.

**CHARON**: the frequency labels (10k, 20k…) sit inside the frame (they were cut at the bottom); 20k is labelled.

**Sapphire's piano roll**
- Dragging notes up or down plays each new pitch as it passes (snapped to the scale when the scale is locked).
- A new note drawn with a tap is as long as the last note placed, resized, stretched or tapped (one grid step before any).

- Tests: new `GlassAndFluidityTest` (3: the one-pass curve equals the point-by-point one on 40 random settings, the lens
  shader declares every uniform the app sets, the floating surfaces have no colour of their own). Here: 712 ran and passed
  (`CrashLogTest`, 4, needs Android).

## 0.40.0 — F6.8–F6.9: SLICER and MERGE (their 1.0 parts; F6 complete)
**SLICER**
- **MODE**: EQUAL (the former cut), **ONSETS** (attacks by spectral flux, SENS), **SILENCE** (each sound between silences;
  THRESH and MIN SIL, the shortest silence that separates two sounds), **GRID** (2 bars, bar, ½ bar, beat, ½, ⅓, ¼ beat at
  the session's tempo and metre) and **MANUAL** (cuts by hand). **DIVIDE** cuts every slice again into 2–16 equal parts.
- The cut is drawn over the wave in the panel's header: **tap** selects a slice, a **long press** cuts there (or removes the
  cut under the finger); from another mode the cut on screen becomes MANUAL's starting point.
- New **SLICE** page, one slice at a time: **LEVEL** (−48…+12 dB), **MUTE** (keeps its place), **FLIP** (always backwards),
  **DELETE**, **REPEAT** (up to 15 more times), **CLEAR**; edits follow their slices when cuts are added or removed.
- **EXPORT**: every slice as its own WAV into a folder you pick ("Track slice 001.wav"…, in the export format), with its
  level and flip; a slice without microfade or level change is the exact source samples (no dither, no peak scaling).
- JOINS: **SHAPE** of the crossfade (equal power as before, linear, S-curve) and **MICROFADE** at every slice edge.

**MERGE**
- Up to **seven sources**: A, B and C…G (**ADD** on SOURCES); each further source has its track, **WEIGHT** (how often it is
  used, on A's and B's scale), SLICES, LEVEL, PAN and CHANCE.
- New **MIX** page (SRC cycles A, B, C…): level, pan and **chance of sounding** per source (a piece that does not sound keeps
  its place silent). Panning makes the result stereo.
- New **TRANSITIONS** page: XFADE, **SHAPE** (power, linear, S-curve), GAP, **ENVELOPE** per piece (swell, decay, arch) with
  ENV DEPTH, **SYNC** (free = PIECES pieces, or as long as A, the longest or the shortest source; the end fades out).
- Patterns with more than two sources: ALT spreads them evenly in proportion, RANDOM draws by weight, A>B and B>A in blocks.
- Sources at other rates and layouts are adapted as before; no track is changed.

- Old sessions sound the same: with everything new at its default the slicer and merge give bit for bit the output of
  0.39.0 (checked against a copy of the 0.39.0 code on 120 random settings; six fingerprints kept in the tests).
- Tests: new `F6SliceMergeTest` (14: fingerprints of 0.39.0, onsets within 5 ms on a click track, silence slicing, grid on
  beats and bars, manual cuts moving edits, level/mute/flip/delete/repeat, exported slices bit-exact, microfades and fade
  shapes, output-length bound, source ratios over seeds, never a sum with four sources, level/pan/chance, duration sync and
  envelopes, validation and saving). Earlier tests unchanged. Here: 709 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.39.0 — F6.5–F6.7: SAFO, GUGLIELMO and VELAZQUEZ (their 1.0 parts)
**SAFO (granular)**
- Per grain: a **filter** (low-, high-, band-pass) with CUTOFF, CUT SPREAD (random octaves per grain) and RESO; a random
  level (**LVL SPREAD**); read positions snapped to **QUANTISE** places of the loop; a **CHANCE** each grain plays.
- **Modulation**: an LFO (sine, triangle, random; rate, depth) and an envelope over the length (rise, fall, rise-fall;
  ±depth), each to position, pitch, grain size, density, pan or the filter. Applied as each grain starts: never a click
  (tested on every target).
- **Two layers**: a second track as source (offline), its LAYER MIX (equal power) and LAYER PITCH.
- **Presets**: 10 starting points (cloud, shimmer, rain, stutter, broken tape, frozen pad, wobble, rising swarm, scrub) and
  your own, saved in the session; the loop region and length stay when one is chosen.
- **PERFORM**: a big pad (across: where the grains read, the loop window moving; up: pitch) and a big FREEZE for Live.
- Growing buffers: done since F0.5 (Live reads a recording in progress); unchanged.
- New pages SHAPE, MOD, LAYER, PERFORM. Everything new at its default leaves the former sound (tested).

**GUGLIELMO (generator)**
- **Noise colours**: white, pink (−3 dB/oct), brown (−6), blue (+3), violet (+6) (each within 0.5 dB/oct, tested), or
  Blend (the former mix); **RAW NOISE** sends it straight out as well as into the bank.
- **SYSTEM**: Lorenz, Rössler, Hénon or the logistic map (bounded, seeded); **WALK**: each partial drifts in a bounded
  random walk.
- **STRIKE**: Karplus–Strong **strings**, modal **bells** (hum, prime, tierce, quint, nominal …) and **metal bars**
  (free-bar partials), struck by a pluck, a noise burst or a mallet; HITS, RING, BRIGHT, level. The first strike at ROOT,
  then random harmonics. Modal frequencies tested within 0.5 %.

**VELAZQUEZ (image to sound)**
- Photos read **upright** (EXIF orientation, all 8 cases).
- **MAP** page: which feature drives the loudness, the pan, the events and the colour weight (lightness, saturation, hue,
  edges, red, green, blue, constant; pan also warmth, pitch, centre), in all four modes; **RESOLUTION** (time columns).
- The header shows, on a tap of the picture, its **feature maps**; beside it the **histograms** (lightness, hues) and a
  4×4 **region** analysis (mean lightness, saturation and dominant hue).

- Tests: new `F6GeneratorsTest` (11: noise slopes, attractors bounded and seeded, modal and string frequencies, Guglielmo
  compatible and seeded; Safo modulation without clicks, defaults unchanged and layers, probability/filter/level, presets
  round-trip and saved; photos upright, mapping deterministic and round-trip, histograms and regions). Earlier tests
  unchanged. Here: 695 ran and passed (`CrashLogTest`, 4, needs Android).

## 0.38.0 — F6.2–F6.4: WAGNER, HEISENBERG and MOUTON (their 1.0 parts)
**WAGNER (reverb)**
- **Rooms**: Room, Hall, Plate, Chamber, Cathedral, Ambience (each its own delay set and early reflections; choosing one
  sets the decay, size, pre-delay, diffusion, damping and the rest it suggests) and Classic (the former network, the
  default, so older sessions sound the same).
- **Early reflections** and EARLY (early/late balance); **LOW DECAY / HIGH DECAY**: below 200 Hz and above 3 kHz the tail
  rings ×0.25–4 / ×0.1–2 the decay time (shelves in each line sized so every band falls 60 dB in its own time; tested
  within 10 %). **FREEZE** (endless tail), **DUCK** (the reverb steps back while the dry is loud), **REVERSE** (offline:
  the tail swells into each sound).
- **Convolution** (offline): import a WAV impulse response (kept among the project's samples, so it goes in the ZIP);
  IR START, IR LENGTH, NORMALISE, IR REVERSE; uniform partitioned FFT in double precision (the same as direct convolution,
  error < 1e-5), aligned with the dry; pre-delay, ducking, width and mix after it.
- As an insert: the algorithmic part (rooms, early, band decay, freeze, ducking); convolution and reverse stay offline.

**HEISENBERG (delay + distortion)**
- **SYNC** to the session's tempo: 1/1 … 1/32, straight, dotted or triplet (exact; inserts follow the tempo too).
- **LINK / FEEDBACK R** (each side its own feedback), **TAPS** 1–4, **MOD DEPTH / MOD RATE** (modulated time), **FB DRIVE**
  (saturation in the loop), **FREEZE** (the buffer repeats without end), a soft **loop limiter** (unchanged below ±1).
- **QUALITY 1× / 2× / 4×**: the distortion oversampled with half-band filters, and FOLD and HARD with antiderivative
  anti-aliasing: a 15 kHz sine through FOLD leaves its aliases at −76 dB at 4× (−9 dB at 1×). Offline the small delay is
  made up (output aligned). New page LOOP.

**MOUTON (spectral stretch)**
- **MODE Extreme** (Paulstretch, as before) or **Vocoder**: StretchCore's phase vocoder with phase locking and attacks
  kept (ATTACKS), **FFT** 1024–16384 or auto, **OVERLAP** 4×/8×, window Hann or Blackman-Harris, **SMEAR**, a spectral
  **FREEZE** (holds the sound at FREEZE AT for some seconds) and **PITCH** ±24 semitones (duration kept). Up to 20× in
  Vocoder (Extreme beyond). At stretch 1 it gives the sound back (null below −60 dB).
- StretchCore (TWILIGHT too): with attacks kept, each attack now lands at its own stretched time (it drifted by about a
  hop per attack before); the overlap-add gain is exact for any window and overlap.

- Tests: new `F6EnginesTest` (14: decay per band, rooms and early reflections, freeze and ducking, reverse, convolution =
  direct, convolution through Wagner aligned and exact, IR trim/reverse/normalise/resample; aliases at 4×, synced times,
  taps/feedback per side/freeze, bounded loop and aligned oversampling; vocoder null test, onsets within one hop, freeze,
  pitch; no allocation live). All earlier tests unchanged. Here: 684 tests ran and passed (`CrashLogTest`, 4, needs Android).

## 0.37.1 — Actions fix (a test tool, not the app)
- 0.37.0 failed on Actions in `TrackerTest.theTrackerAllocatesNothingWhilePlaying` (11 KB "allocated"). The Tracker did
  not allocate: the tests' `AllocationCounter` reads the JVM's per-thread allocation by reflection, and on JDK 17 (Actions)
  reflection generates an accessor class on the 16th call — that call happened to land inside that test's measured
  window (the new allocation test in `CharonTest` moved the count). JDK 21, used here, does not do this, so it passed here.
- `TestSupport.AllocationCounter.open()` now calls the counter 40 times first, past the threshold. Reproduced here with
  JDK 17's reflection (`-Djdk.reflect.useDirectMethodHandle=false`): failing before, all 670 passing after, in both class
  orders. No test, tolerance or app code changed.

## 0.37.0 — F6.1: CHARON becomes a parametric equaliser
First delivery of F6 (one engine per version, in the plan's order).
- **Eight bands**, each on or off, of eight types: **bell, low shelf, high shelf, high-pass, low-pass** (12, 24, 36 or
  48 dB/oct; Butterworth, the Q above 0.71 makes it resonant), **band-pass, notch, tilt**; frequency 20 Hz – 20 kHz,
  gain ±24 dB, Q 0.1 – 18; output ±24 dB. Minimum phase, no latency, double-precision filters.
- **The curve**: frequency across (log), gain up, computed from the very filters that process. Each band is a numbered
  point: **drag it** (frequency, and gain where it has one), **pinch** for its width (Q), **tap** to open it, **tap twice**
  to switch it on or off; tapping an empty place puts a band that is off there. In L/R and M/S two curves (L or M white,
  R or S amber). The open band's own shape is drawn lightly.
- **Analyser behind the curve**: the selected track's spectrum at the playhead (before), and through the curve (after),
  following the playhead while it plays or is dragged; off, before, after or both.
- **Stereo modes**: Stereo, **Left/Right** and **Mid/Side**, each band on both sides or on one.
- **Solo** a band: heard alone (its region as a band-pass, or the pass filter itself). Preview plays the solo; Process
  ignores it.
- **A/B**: two settings, switch to compare, copy one to the other. **Presets**: 14 starting points (low cut, vocal
  presence, warm bass, de-mud, air, smile, telephone, hum notches 50/60 Hz, tilts, M/S wide sides and mono bass) and your
  own, saved in the session.
- Panel: the curve and the band chips above the pages **BAND** (the open band's numeric fields) and **EQ** (mode,
  output, A/B, presets, analyser, reset), and SLICES as before.
- **Live insert** (tracks, buses, master, Sapphire channels and master): the same Charon, edited on its own curve instead
  of a list of sliders. Changes while playing keep the filters running (no restart from rest).
- **Older sessions and inserts keep their sound**: the six former bands are bands 1–6 with the same ids and defaults; a
  session's six gains become them (tested: the same samples as the former engine). A band set above 0.45 × the rate is now
  designed there instead of being skipped.
- Benchmark: + *Charon 8 bands M/S* (all bands on, the pass filters at 48 dB/oct).
- Tests: new `CharonTest` (10: what is heard = the curve within 0.1 dB; analytic values of bells, pass filters at every
  slope, shelves, tilt, notch, band-pass; M/S and L/R sides; solo; live == offline; old sessions and inserts; parameters by
  id and presets; saved with the session; changes without restarting; no allocation). `ParamModelTest` follows the new parameters (±24 dB, eight
  bands); `BenchmarkTest` counts the new line. Here: 670 tests ran and passed (`CrashLogTest`, 4, needs Android).

## 0.36.0 — Sapphire: everything on the grid, pills by the selection, needle, metronome, frosted look
- **The grid**, under everything: blocks made, moved, lengthened and stretched; notes drawn, moved (alone or in groups),
  lengthened and stretched; automation points; the needle. **Grid · Auto** (the default) follows the zoom: zoom in and it
  gets finer (down to 1/32), out and it gets coarser (up to bars); or a fixed size from a list (1 bar, 1/2 … 1/32, eighth
  and sixteenth triplets). The note under the finger lands on a grid line and the others keep their distance from it.
  The grid left the edit bar (it is the studio's now).
- **Tracker**: tapping an empty place no longer makes a block at once: a **quick menu** appears there (+ Block, Paste,
  + Channel, More… with Follow and Keys). A selected block shows its **pills** beside it: Edit, Copy, Dup, Delete, More…
  (paste after it, **octave up / down** — the notes move, the name no longer gets "+12" —, its own, solo). Above the
  Tracker only **Grid** and **Scale**. Blocks and notes are drawn rounded.
- **Blocks**: four beats when made; the dot lengthens or cuts them on the grid. The pattern inside — the white area of the
  piano roll — is always a doubling (4, 8, 16 … beats): it grows when notes need it and **shrinks back** when they no
  longer do (e.g. to 4 beats). A block cut shorter than its area shows where it is cut (dashed line, shaded after it).
- **Piano roll**: the Tracker/General/Import/Export tabs step aside while it is open (**Done** brings them back). On top:
  Done, Grid, Scale, Automate, Keys, Write. **Selected notes show pills by them**: Copy, Delete, Snap (onto the grid),
  More… (paste, duplicate, duplicate ±8va, legato, onto the scale, ×½, ×2, ±1, ±12, properties, select all / none). **The
  numbered ruler** (now a dark band) moves the **needle** — tap or drag, it follows the finger on the grid; pastes land
  there (a Paste pill appears by it). **Notes are heard**: each note drawn or tapped, and **the keys at the left** when
  touched (the output wakes for them even with the transport stopped; the on-screen keys too).
- **Scale**: one sheet for the root, the scale (e.g. C Lydian) and the lock. In the piano roll the rows outside the scale
  are darker.
- **Transport**: **Solo** sits by Record. With Solo on, rewind goes to the start of the selected block and plays it in a
  loop (Solo on starts there too). Otherwise **rewind twice** goes to the very start of everything.
- **Tempo, metre, metronome**: at the studio's top, left to right: the BPM (tap: drag or type it), the metre (tap: a list)
  and the **metronome** (on/off; a click on each beat while playing, higher on the bar's first, through the instrument
  track).
- **Scopes**: the stereo scope is split by a vertical line — left channel in the left half, right channel in the right.
- **Look**: lists, sheets, reports and pills float on **frosted, nearly opaque, rounded** glass, and what is behind them
  is blurred (Android 12 and later). The channel screen has no coloured band: its name is raised on the clear glass with a
  touch of the channel's colour; ≡ and ✕ are round keys. The colour wheel, the BPM box, modules and swatches are rounded.
- Tests: new `SapphireGridTest` (7: auto grid by zoom, fixed grids, snapping, blocks doubling and shrinking, a cut block's
  area, octave without a name change, metronome clicks). `StudioTest` updated: Sapphire's edit bar no longer has Grid.
  Here: 660 tests ran and passed (`CrashLogTest`, 4, needs Android).

## 0.35.0 — Audio scrubbing on the playhead, and video that follows the audio
Both parts at once, as asked (video cuts exact, re-encoded; scrubbing on the playhead itself, no virtual platter; both freezes).
- **Scrubbing** (Kadavra and Lambda): take the playhead (its line or the ruler) and the audio plays as the finger moves it —
  like tape pulled past the head or a record under the hand: slowly forwards slow and low, fast forwards fast and high,
  backwards reversed (**varispeed**, **shuttle**, **scratch**, all from the playhead). The read head follows the finger
  smoothly (≈ 40 ms behind, up to 6× speed, cubic interpolation), so a hand's steps become a continuous speed.
  **Held still, the moment freezes**: *Grain* (a short grain repeated with crossfades, a stopped tape) or *Spectral* (the
  instant's spectrum sustained with fresh phases, a smooth pad), or *Off* (silence). Let go: it fades out; if the transport
  was playing it goes on from there. Edit bar: **Scrub** (on/off) and **Freeze: …** (a list). The tracks' gain, pan, mute and
  solo apply; their inserts and buses do not while scrubbing. Nothing is allocated on the audio thread (tested).
- **Video**: **Import** a video file: it asks *Audio and video* or *Audio only*. With video, the file is kept in the project
  (`video/`, also in the project ZIP) and linked to the track's audio.
  - **It follows the audio**: region edits (split, move, trim, reverse), the modules' results (a stretch slows the video by
    the same factor; the **Slicer** cuts and shuffles it with the slices, reversed slices play backwards; the shared slices
    option too), TWILIGHT replacements, *To module* / *Put back*. Any other change of length spreads the video evenly. A track
    can turn this off (**Follow**): the video then runs with the track from its start.
  - **A small picture** of the playhead in the timeline's lower right corner (a little taller than the before/after map),
    also while scrubbing. Tap it: **the video takes the module panel's place, over the spectrum of the audio** at the
    playhead (64 bands); ⤡ back. There: Follow, Audio only (drops the video).
  - **Export**: **Video + track** (the video track's sound as it plays) or **Video + mix** — MP4, H.264 + AAC, the picture
    following the audio frame by frame (re-encoded, exact cuts; black where the audio has no picture), the source's
    orientation kept, over everything or between the markers. Audio-only exports are unchanged.
- Lists over keys tapped repeatedly continue: the freeze is a list.
- Tests: new `ScrubAndVideoTest` (9: scrubbing forwards/backwards and its speed, the three freezes and the release, no
  allocation; video time through regions, stretch, slices, pieces, overlaps, TWILIGHT replacement; saving the link; YUV).
  Here: 653 tests ran and passed (`CrashLogTest`, 4, needs Android). The decoding, encoding and muxing (`video/`) need a
  device: not run here.

## 0.34.0 — Sapphire in blocks: the Tracker holds everything; channel screens of modules; automation like the piano roll; Solo
Following your screenshot and the four answers (blocks per channel, a block doubles when notes go past its end, scopes
Tracker · General · Import/Export, automation belongs to the block).
- **Scopes**: **Tracker · General · Import/Export** (no slashes; the channel rack and /master are gone as scopes). Next to
  them only the metre (**4/4**): tap it to change the metre (from a list) and the tempo (drag up/down or type).
- **Blocks**: a channel's music is in blocks of its own. The Tracker shows the whole song, a column per channel, time
  running down: **tap an empty place to make a block of four beats** (on the beat grid), tap a block to select it, **tap it
  again to edit its notes**; drag it to another time or channel; drag the **dot** under a selected block to repeat or cut
  it, the **ring** at its corner to **stretch it in time with its notes in proportion** (to the grid); hold a block for its
  menu (edit, duplicate, copy, paste after it, delete, ±12, make it its own, solo). Hold an empty place to paste a block.
  Keys over the Tracker: ✎ Edit, Dup, Copy, Paste, Del, −12, +12, + Channel, Follow, Keys. Songs of whole-song patterns
  become blocks at their first edit and sound the same (tested).
- **In the piano roll**, a block **doubles (4 → 8 → 16 beats)** when a note goes past its end; other channels' blocks
  sounding at the same time show as shadows; **notes are heard as you place or select them, through the channel's
  instrument, effects and the master** (the keys too). Len is a list; Write turns typing at the cursor on and off; Automate.
- **Grid** (the edit bar, the "player" keys): blocks land on beats, notes and points on rows; **off: anywhere** — including
  the proportional stretches. **Solo** (also in the edit bar): only the selected block, **looping**; the other tracks are
  silent too.
- **A channel's screen** (tap its head; ✕ back to the Tracker), in Kadavra's style after your picture: a header in the
  channel's colour with **≡** (copy effects, copy instrument, copy everything, paste, clear, clone channel, delete), **the
  name — tap it for the name and a colour wheel** (hue around, strength outwards, brightness) — and ✕; its scope; then its
  **modules**, one under another, each with its ● power (effects), what it is (tap to choose from a list) and its own **≡**
  (automate its parameters; move, copy, paste, reset, remove): Channel (volume, pan, mute, render), Instrument (the song's
  instruments, + Saw, + Layers preset, + Sampler .wav, + SoundFont .sf2, + Modular patch, per note; then its sections),
  Arpeggiator, the effects in order, **+ Add module**.
- **The master** is the last column: tap its head for the same kind of screen (volume, effects, ≡ copy/paste/clear
  effects) and its column for its automation (volume, tempo, effects) along the song.
- **Holding a channel's head**: drag sideways to move the channel; hold still for Delete, Copy, Paste, Clone, Mute.
- **Automation is drawn like the piano roll**: time across (pinch, scroll), the value up, the block's notes lightly behind;
  tap to add a point, tap it again to remove it, drag it, hold it for its shape (step, straight line, two curves). Opened
  from a module's ≡ or a channel's strip; it belongs to the block (moves and copies with it).
- **Lists instead of keys tapped over and over**: scale, root, rows per beat, metre (also the project's signature in the
  edit bar), arpeggiator mode and rate, wave, filter, LFO shape and sync, modulation routes, voice mode, instrument, Len.
- General: tempo, metre, rows per beat, scale, root, lock, + channel. Import/Export: the export of 0.33 and importing a
  .wav (sampler) or .sf2 as an instrument of the song.
- Model: `SClip.ch` (a block), `SChannel.rgb`, `SSong.beatUnit`; `SongPlayback.previewChannel`. Older projects open as
  before. Tests: new `SapphireBlocksTest` (8). Here: 644 tests ran and passed (`CrashLogTest`, 4, needs Android).
- Not tested on a device yet.

## 0.33.0 — Sapphire's studio: four scopes, the piano roll as the note editor, a channel rack, its own master and tempo
The Sapphire redesign asked for, with the four answers chosen (whole screen, one scope at a time; the track only receives
exported audio; Sapphire's own master; tempo automation now).
- **The whole work area**: on a Sapphire track, Sapphire takes the module panel's and the view's place (the transport, the
  mixer and the status bar stay). Above it, the scopes **/pattern · /channels · /general · /master**, one at a time.
- **/pattern**: the channels side by side, time running down. **Each note is a block of its channel's colour from its start
  to its end** (a chord's notes side by side); thin white lines between the channels; at each channel's head a **white
  scope at full resolution, left above the middle line and right below** (tap it to open the channel, hold it to mute);
  **at the right of each channel its automation, drawn top to bottom** (tap the strip to edit it below), and a last strip
  with the tempo or the master's volume. Pinch to zoom rows (up and down) or channels (sideways). Keys: pattern ‹ ›,
  **✎ Edit**, Arrange, Keys, Write, Len, Step, arrows, Follow, Auto, Pedal, Del, Copy, Paste, None.
- **The piano roll is where notes are edited**: tap a note, then ✎ Edit (it opens on that note's channel, in its colour;
  other channels are shadows in theirs). **Pinch: apart sideways zooms time, up and down zooms the keys, diagonally both.**
  Tap empty space to draw (with notes selected the first tap clears the selection); tap a note to select it; drag a note
  to move the selection; **drag the dot after a selected note to lengthen or shorten every selected note**; **hold, then
  drag, to mark notes** (a held note joins the selection); with two notes or more the selection's area shows **lightly
  white** with a **ring after it: drag it to stretch the selection in time, keeping the proportions of intervals and
  lengths**. Bars at the bottom: velocity. Keys: Done, channel ◀ ▶, Len, Del, Copy, Paste, Dup, **Snap scale**, **More**
  (Dup ↑8va, Dup ↓8va, **Legato**, Quantize, Len ±, ×½, ×2, ±1, ±12, All, None), Props (the NOTE properties), Keys, Fit.
- **/channels, a channel rack**: per channel its colour (tap to change), name and instrument, scope, volume, mute, ↑ ↓,
  ✕, and **+ Channel**. A channel now **plays one instrument for all its notes** (or "per note", as before; old songs keep
  per note). Open, a channel has **modules you can reorder and fold**: INSTRUMENT (choose one of the song's, **+ Saw**,
  + Layers, + .wav, + .sf2, + Patch, Own copy; then SOUND with its layers — now also reorderable — and seven sections, or
  RACK, CABLES and VOICE for a patch), MIX (volume, pan, mute, automation, render), ARPEGGIATOR, EFFECTS.
- **Effect chains of up to four effects** (channels and master): add any of the six (Charon, Heisenberg, Wagner,
  Compressor, Gate, Limiter), bypass, ↑ ↓, ✕, mix and every parameter. Heisenberg's and Wagner's parameters can be
  **automated** (lanes "fx<k>.<parameter>"; they change at a control rate while they play).
- **/general**: the **song's own tempo — drag up or down, or tap the number and type it** — or the project's; beats per
  bar, rows per beat, scale, root, lock, patterns; and **EXPORT**.
- **/master**: Sapphire's own master after the channels: volume, its effect chain, its scope, and the **automation of
  its volume, the tempo and its effects along the song** (the curve editor, in arrangement time).
- **The tempo curve** (BPM over the song, 40–240 on the editor) plays now: playing, the editors, rendering and the
  song's length all follow it (`SongClock`). The project's own tempo is not changed by Sapphire.
- **What Kadavra hears of a Sapphire track**: only what /general exports into it — the whole song or bars FROM … TO — as
  audio (float), keeping the instrument; **EXPORT CHANNELS** puts each channel with notes on a new track (as many as there
  is room for, before the master). While the Sapphire track is selected, its song plays live as before; selected another
  track, the mix plays its exported audio; exports of the whole session include only that audio. The timeline shows
  "Sapphire — nothing exported yet" on a track with none.
- Fix: the keys' instrument scope read the master's when the song had fewer than 16 channels.
- Tests: new `SapphireStudioTest` (10); `CindySessionTest` adapted to the new length rule (an instrument track counts while
  it is the one edited; outside, its exported audio) — a spec change, no tolerance lowered; `TrackerTest`'s text guard
  now also checks `SapphireStudio.kt`. Here: 636 tests ran and passed (`CrashLogTest`, 4, needs Android).
- Not tested on a device yet: the whole studio is new; the A55 list in MASTER_PLAN covers it.

## 0.32.0 — Sapphire blocks B and C: the editors (tracker with chords, piano roll, curves, arrangement, synthesis editor)
Both remaining blocks of the plan in one delivery, as asked.
- **Songs of notes are what Sapphire edits**: a new Sapphire track starts with a song (four bars, the basic voice). A 0.28/0.29
  tracker song is shown and played as notes and stored as notes at its first edit (one step of Undo). The 0.28 grid and its
  controller are retired (their files are left empty with a note).
- **View area** (in the timeline's place on a Sapphire track): Tracker · Piano roll · Curves · Arrange · Timeline.
  - **Tracker**: rows of the pattern; each channel as wide as its chords need (one lane per note sounding at once); a note
    shows its name and velocity where it starts (≈ when it starts off the row) and a line down its length; red dot =
    probability below 100 %; pedal marks ▼ ▲. Tap a cell: cursor and the notes starting there; tap a channel's head: mute.
    **Each channel's head has a small L/R scope.** Keys: Edit, Chord (the cursor stays, notes stack), Len, Step, arrows,
    Pedal, Del, Dup, Copy, Paste, Quant, ±1, ±12, All, None.
  - **Piano roll** of the cursor's channel: other channels as shadows, the scale's notes lighter; tap to draw (Len long),
    tap a note to select, drag it to move (to the rows and keys), drag its end to lengthen, drag the bars at the bottom for
    velocity, drag elsewhere to scroll; zoom keys.
  - **Curves**: the channel's lanes (volume, pan, effects' mix, layered instruments' parameters) and the selected note's
    expression and bend. Tap to add a point, drag to move, double-tap to remove, hold (or Shape) to cycle step / straight /
    bent; Clear.
  - **Arrange**: clips of patterns along the bars (overlaps on separate rows); tap empty space to place the pattern being
    edited, tap a clip to select it (its pattern becomes the one edited), drag to move, drag its end to repeat or cut, Dup,
    Del, transpose ±1 ±12.
  - Drags change the song once, when the finger lifts: one Undo step per gesture.
- **Panel pages**: SONG (instruments, patterns, channels, rows per beat, scale), NOTE (velocity, gate, length, fine, pan,
  probability, delay, instrument, transpose, delete, duplicate, quantize, pedal, typed length, step, chord), CHANNEL
  (volume, pan, mute, arpeggiator with PRINT ARP, two effects **with their parameters** and mix, render), **SOUND** — the
  synthesis editor of the selected instrument: layer chips (add OSC/WAV/SF2/PATCH, remove) and seven sections SOURCE,
  ENVELOPE, FILTER, LFO, MOD (four routes), LEVEL (with key and velocity zones), VOICES, with **the instrument's scope and
  the WAV's waveform** at the top. A patch or SoundFont instrument becomes layer 1 when a layer is added. RACK, CABLES and
  VOICE edit a patch instrument (or a patch layer).
- Fix in the shared mixer code: the Charon insert allocated an iterator per sample on the audio thread; it no longer does.
- Tests: new `SapphireEditingTest` (12); `TrackerTest`'s check that every grid text goes through the fit guard now checks
  the new views. Here: 626 of 630 tests ran and passed (`CrashLogTest`, 4, needs Android).
- Not tested on a device yet: every screen of this version is new; the A55 list below covers them.

## 0.31.0 — Sapphire block A: layered instruments, arpeggiator, scales, channel effects, automation engine, channel render
The first of the three deliveries agreed for the rest of the plan (A: engine; B: note editing; C: editors and arrangement).
- **Layered instruments (S7)**: up to five layers per instrument. A layer is an oscillator (saw, square with pulse width,
  triangle, sine, noise; up to 4 unison oscillators spread in stereo), a WAV sample (root key, loop, start), a SoundFont
  preset or a modular patch. Oscillator and sample layers go per voice through SOURCE (octave, semitone, fine), ENVELOPE,
  FILTER (low/high/band-pass, notch; cutoff, resonance, its own envelope, key tracking), two LFOs (free or tempo-locked,
  fade-in), a MODULATION matrix (envelopes, LFOs, velocity, key, expression, wheel, random → pitch, cutoff, resonance,
  level, pan, pulse width, LFO rates) and LEVEL (dB, pan, velocity sensitivity, key and velocity zones); SoundFont and
  patch layers play as a whole and take LEVEL and the pitch offset. VOICES: poly (up to 16), mono, legato, glide.
  **Each note bends and swells on its own** (the 0.30 limit of chords is gone for layered instruments).
  Six built-in presets: Warm pad, Pluck, Electric piano, Mono bass, Strings, Glass bell.
- **WAV samples**: "+ .wav" copies a WAV (8/16/24/32-bit PCM or 32-bit float, mono or stereo, its own loop) into the
  project ("samples/", included in project ZIPs) and makes an instrument that plays it at its own pitch on C-4.
- **Arpeggiator per channel (S10)**: up, down, up-down, as played, random (the same every time), chord; rate 1/4 to 1/32
  and triplets; octaves; gate; swing; latch; a pattern of steps (rest, velocity, octave, tie) in the engine. It works on
  the song's time where the song is prepared, so live, renders and exports are the same.
- **Scales (S10)**: the song's scale and root (14 built in, plus the song's own); SCALE LOCK writes typed notes on the
  nearest note of the scale.
- **Effects per channel (S10)**: two slots per channel with the mixer's processors (Charon EQ, Heisenberg, Wagner,
  compressor, gate, limiter) and a dry/wet mix.
- **Automation in the engine (S9)**: channel lanes for volume and pan (as before), the effects' mix, and parameters of
  layered instruments (instrument level, wheel, and per layer pitch, cutoff, resonance, level, pan), read every 32 frames.
  Drawing them comes with the curve editor (block C); the converted 0.28 songs already use the pan lane.
- **Render a channel (S11)**: RENDER CH turns one channel (with its arpeggiator and effects) into a new audio track.
- Panel: SONG gets "+ Layers" (‹ › change the preset) and "+ .wav"; a new CHANNEL page holds the arpeggiator, the two
  effects, the scale and RENDER CH, for the channel under the tracker cursor.
- Not yet on screen: the layer editor (sections per layer) and the curve editor are block C; the new tracker and piano
  roll are block B. Effects use their default settings (their parameters come with block C).
- Benchmark: new line "Sapphire layers: strings x8 notes (live)".
- Tests: new `SapphireBlockATest` (18). Here: 614 of 618 tests ran and passed (`CrashLogTest`, 4, needs Android).

## 0.30.0 — Sapphire plays notes: the event model and the note player (S3 + S4 of the plan)
- **Notes are events now** (`cindy/Notes.kt`): a note has a start and a length in ticks (960 per beat by default), and its
  own velocity, gate, fine tune, pan, probability, delay, expression curve, bend curve and instrument; channels have a
  sustain pedal and pan/volume lanes; patterns are placed in an arrangement as clips (repeat, transpose). Curves hold,
  slide or bend (tension). All of it is saved by the same codec as the session (tested), ready for the new editors.
- **0.28 songs are converted, not reinterpreted** (`LegacyTracker`): the song is played through once by the tracker's own
  rules (order list, jumps, breaks, speeds, every IT effect) and written down as notes — lengths from note offs, cuts and
  the next note; slides, glides, vibrato and arpeggios as the note's bend; volume column and slides as its expression;
  retriggers as new notes; pans as the channel's lane. The tick rate is chosen so every tick of every row is a whole tick:
  nothing is rounded.
- **The note player** (`NotePlayer`) now plays every Sapphire song, live and in renders and exports: chords on one channel
  (a poly patch gets the voices its chords need), velocity, gate, delay, fine tune, per-note pan, probability decided by
  the song's seed (the same in every render), the sustain pedal, curves applied every sub-block, clips. Editing while
  playing keeps the notes that are still there sounding. It allocates nothing while playing.
- **Same sound as 0.29**: a test renders a song with patches, a SoundFont, glides, arpeggio, vibrato, volume slides, pan,
  retrigger, cuts and delays with the 0.28 tracker engine and with the note player: the largest difference is below
  0.0001 (rounding of the mix order). Per-tick bend, volume and note equal the tracker's for every effect. One deliberate
  difference: when a channel switches instrument, the release of the previous one keeps its own volume (the tracker gave
  it the new note's).
- The grid still edits the 0.28 cells (the new tracker is S5); each edit is converted at once. Velocity, gate, probability,
  delay, pedal, chords and curves are in the engine and tested, but nothing on screen sets them yet: that comes with the
  new tracker and the piano roll (S5, S6).
- Known limit until the layered instruments (S7): bend and fine tune act on a channel's instrument, so in a chord they
  follow the channel's latest note.
- Benchmark: new line "Sapphire song 8 ch, chords (live)".
- Tests: new `SapphireNotesTest` (15: curves; saving; conversion with lengths, cuts, delays, retriggers, pans and odd
  speeds; jumps and breaks; every effect per tick against the tracker; the whole sound against the tracker; the app using
  the note player; chords with velocity, gate and delay; the pedal; probability by seed; fine tune and curves; clips;
  offline equals live; edits while playing; no allocation). Here: 596 of 600 tests ran and passed (`CrashLogTest`, 4,
  needs Android).

## 0.29.0 — three sessions: Kadavra, Lambda, Sapphire (S1 + S2 of the Sapphire plan)
Your answers to the plan ("Sapphire, Lambda e Kadavra — auditoria e plano técnico"): the session follows the track's type;
the beat grid leaves Kadavra; the modular synth becomes part of Sapphire; S1 and S2 first.
- **Three sessions, one project.** The selected track decides the session, and with it the header, the colours and the
  modules the arrows ‹ › go through:
  - **Kadavra** (audio tracks, the title and dots as before): Mouton, Safo, Charon, Wagner, Heisenberg, Slicer, Merge,
    Twilight.
  - **Lambda** (blue: "L a m b d a", blue dots): Velazquez and Guglielmo, generating into a Lambda track.
  - **Sapphire** (red: "S a p p h i r e", red dots): the former CINDY (tracker, modular synth, SoundFonts) on a Sapphire
    track. The module is shown as Sapphire; its id stays `cindy`, so projects keep working.
  Tracks and the mixer are shown in every session. Each session remembers the module last used in it.
- **"+" asks the type**: Audio, Lambda or Sapphire (all three count towards the 7 tracks). A Sapphire track starts with the
  basic instrument. The mark under each track number has its session's colour.
- **Between sessions**: a Lambda track can go **To Kadavra** with its audio (edit bar); **To module** copies a selection
  to a new Kadavra track, as before. A Lambda result put on a new track stays in Lambda; a rendered Sapphire track goes to a
  new Kadavra track. Import and Mic are off on a Sapphire track, and the output recording no longer lands on one (before,
  recording onto an empty instrument track replaced its instrument).
- **Musical time belongs to Sapphire.** Kadavra's and Lambda's edit bar no longer has BPM, tap, metre, Grid or Click;
  Sapphire's has them (plus the session rate, shown everywhere). Region moves in Kadavra and Lambda go by **time steps**
  (**Step**: 10 ms, 100 ms, 1 s) with a **Magnet** that stops a region at the first edge on its way (other regions, the
  playhead, the markers) instead of passing it. The timeline reads seconds in Kadavra and Lambda, bars and beats in
  Sapphire; markers snap to beats only in Sapphire. TWILIGHT's BEATS still marks the beats and measures the tempo, but no
  longer sets the session tempo: it fills FROM of "BPM → BPM" instead; typed times no longer accept bars there. The
  template "Beat grid" became **Sapphire** (one Sapphire track, grid and click on).
- Projects saved before 0.29.0 open unchanged: an audio track is a Kadavra track, an instrument track a Sapphire track.
- Tests: new `StudioTest` (12: one session per module, the track type and its saving, the shared limit of 7, the module
  following the session, tempo keys only in Sapphire, time steps and magnet, step and magnet not counted as edits, the
  Sapphire template, Kadavra code no longer reading musical time). `LibraryAndQueueTest` checks the Sapphire template (and
  that the old id still opens it). Here: 581 of 585 tests ran and passed (`CrashLogTest`, 4, needs Android).
- Not in this version (next steps of the plan): note events with length (S3), the new tracker and the piano roll, layered
  instruments, the mini oscilloscope per channel that will replace the waveform view in Sapphire.

## 0.28.1 — tracker crash fixed; panel and view share the height; compact controls; calmer fine control
- **Crash fixed** (your two reports, "maxWidth(-1/-3) must be >= minWidth(0)" in `TrackerView`): the tracker grid drew a
  channel's text starting past its right edge, which Compose refuses. Every text of the grid now goes through the same
  fit check the timeline uses since its own crash of that kind (`TimelineMath.labelFits`); a test makes sure the grid has
  no other way to draw text.
- **Heights, as you proposed**: the module panel and the waveform/spectrogram view now share the height equally;
  **Expand** gives the panel the larger share it had until now (the timeline stays visible; **Compact** goes back); ⤢ still
  gives the view the room. The rule lives in `panelWeights` and is tested.
- **Compact controls, so a page fits without scrolling**: switches and choices are one line (label and value inside the
  button); number fields are one line (− label/value +); sliders are 26 dp tall instead of 34; tighter spacing, page tabs
  and explanation line (two lines). Roughly a third less height per row of controls; nothing moved to other screens and the
  touch targets stay at least 34 dp tall with 8 dp between them.
- **Fine control**: it starts with the finger 64 dp above or below the slider (was 40), so the value stays visible and a
  small wobble no longer switches modes; twice as far it becomes **extra fine** (1/20 of the speed; fine is 1/5). The label
  says "fine" or "extra fine" while it is on.
- Tests: `WorkstationLayoutTest`'s two checks of the old rule (panel always larger; expanding hid the timeline) were
  replaced by checks of the new rule you asked for (equal; expanded larger with the timeline kept; the view expanded) and
  of the two fine levels. Here: 569 of 573 tests ran and passed (`CrashLogTest`, 4, needs Android).

## 0.28.0 — CINDY tracker, SoundFonts, expandable view, a cleaner rack
Your request after 0.27.0: CINDY with notes edited like a tracker (OpenMPT), at least 7 channels, .sf2 files, a view
that expands, and a tidier interface. Your answers: the tracker in the timeline's place, an instrument per channel, the
cleanup for CINDY and the view. Details in `docs/CINDY.md` ("The tracker").
- **Tracker** (PATCH → TRACKER on): patterns (up to 128, 1–256 rows), an order list, **7 to 16 channels** (8 by default),
  rows per beat and speed. Shown in the timeline area while CINDY is open (**Tracker** / **Wave** keys): rows of
  `note instrument volume effect`, beats and bars shaded, the playing row lit and followed, mute by tapping a channel.
  Editing: notes from the keys or MIDI at the cursor (Edit, Step) or on the playing row (REC while playing), note off,
  note cut, clear, insert/delete row, blocks (copy, paste, erase, transpose), and the instrument, volume and effect of the
  cell under the cursor. Effects A B C D E F G H J Q SC SD X (IT letters). Rows follow the transport exactly; the render
  and exports equal what was heard; the song's patterns are drawn as blocks in the track's row.
- **Instruments per channel**: each note names an instrument, a **CINDY patch** (RACK and VOICE edit the selected one) or
  a **SoundFont preset**. **.sf2** files are copied into the project (`soundfonts/`, included in project ZIPs) and played
  memory-mapped: zones, tuning, loops, attenuation, pan, volume envelope; 16 voices per channel.
- **Expandable view**: ⤢ in the timeline's header (and in the tracker) gives the waveform/spectrogram view — or the tracker,
  with a keyboard under it — most of the screen; rows grow up to 640 dp; ⤡ gives the module panel back.
- **Cleaner CINDY**: rack cards closed by default (name, poly, "2 in · 1 out"); open one for its jacks, controls and the
  move/duplicate/remove keys at its foot; while a connection waits, closed cards show only the inputs that can take it.
  New pages SONG (instruments, channels, rows per beat, speed) and PATTERN (pattern, rows, new, clone, order).
- Tests: new `TrackerTest` (8: a SoundFont written byte by byte parses and plays in tune, order flow with jumps and
  breaks, row timing, 8 channels, every effect tick by tick, offline == live with patches and SoundFonts, no allocation,
  save/load). `WorkstationLayoutTest` reads panel weights from the source; it now also understands the new
  `if (viewWide) … else 0.85f` form (the comparison of the default weights is unchanged). Nothing removed or loosened.
  Here: the app type-checks; 567 of 571 tests ran and passed (`CrashLogTest`, 4, needs Android).
- Not in 0.28.0: MOD/XM/IT import, per-channel inserts, song loops by jumps, SoundFont modulators/filters/LFOs.

## 0.27.0 — F5 complete: CINDY, modular synthesis
0.26.1 confirmed by you ("ótimo"); you chose F5 next. Delivered whole; my decisions are in `docs/MASTER_PLAN.md` (section 2);
the user guide and the reference of every module are in `docs/CINDY.md`.
- **CINDY, the 11th module** (arrows ‹ ›). PATCH → **NEW** makes the selected empty track an **instrument track** (on a
  track with audio, a new track is added). An instrument plays live through the track's fader, inserts, sends and buses —
  also with the transport stopped, so it can be played at any time — and plays its recorded notes with the transport.
- **RACK** (F5.4): the patch as module cards. Connect by two taps: an output, then an input — the inputs that can take the
  signal light up. Tap a module's name for its controls (the step sequencer gets a row per step: gate, pitch, ratchets,
  velocity). Add modules by group; ▲▼, duplicate, remove. **CABLES** lists every connection. Every edit is an undo step.
- **Engine** (F5.1): typed jacks (audio, control, gate, pitch) with the plan's rules; loops allowed through a
  one-sub-block delay; compiled off the audio thread; value changes go straight to the running modules; structure changes
  crossfade over 10 ms with each surviving module's state carried over (no restart of oscillators or sequencers); renders
  in 32-frame sub-blocks whatever the block size; allocates nothing on the audio thread (tested); a 51-module patch
  compiles in well under 50 ms here.
- **Modules** (F5.2, 26): KEYS, VCO (sine, triangle, PolyBLEP saw and pulse with PWM, sub-octave, exponential and linear
  FM, hard sync), NOISE (white, pink, brown, blue), FILTER (12 dB multimode with drive), LADDER (24 dB, self-oscillating),
  ADSR, LFO (six shapes, free or locked to bars and beats), FOLLOWER, S&H, SLEW, RANDOM, MIXER, VCA, ATTENUVERTER, OFFSET,
  MULTIPLE, INVERTER, QUANTIZER (14 scales), GATE TOOL, SUM, OUTPUT, CLOCK, CLOCK DIV, STEP SEQ (16 steps, ratchets),
  EUCLID, ARP (up, down, up-down, random, as played; 1–4 octaves).
- **Voices** (F5.3): mono, legato, poly (paraphonic by patching through SUM); unison up to 8 with detune and stereo
  spread; portamento with a legato-only option; voice stealing (released longest ago, then held longest); a CPU guard that
  stops opening voices above 80 % of the budget.
- **Sequencing** (F5.5): clocks and sequencers read the transport position (never count), so they stay on the grid for any
  length; stopped, "auto" runs them free at the session tempo.
- **Playing and recording** (F5.6): a two-octave keyboard on KEYS (several fingers), OCTAVE, VELOCITY, PANIC; **MIDI in**
  from USB and Bluetooth devices (`android.media.midi`, optional feature in the manifest); **REC** keeps the notes played
  while the transport runs on the track (drawn in its row; NOTES clears them). **Process** renders the instrument (notes
  and sequencers) between the markers or to its last note; Preview its first seconds; the result goes to a new track (an
  instrument track keeps its instrument). The offline render equals what was heard, sample for sample (tested with
  irregular blocks and with a recorded performance). Mix and track exports include instrument tracks.
- **Patches**: four examples (Bass, Pad, Drone, Sequence), presets kept in the session (save, load, delete). Instruments,
  notes and presets are saved with the session (older sessions open unchanged).
- Benchmark: new line "CINDY pad 16 voices (live)" (the 16-voice load; it will set the default voice limit on the A55).
- Tests: new `CindyModulesTest` (15: alias level of the saw, filter responses, ladder self-oscillation pitch, ADSR timing,
  LFO sync, noise slopes, quantizer scales, clock after 30 minutes, divider/multiplier, sequencer, Euclidean patterns vs
  Toussaint's, arpeggio orders…), `CindyEngineTest` (14: rules, loops, polyphony, click-free swap, offline == live,
  recorded performance, allocation, compile time, stealing, legato and glide, voice freeing, MIDI parsing),
  `CindySessionTest` (3: mixer live/stopped/inserts, bounce == player, save/load). `SessionModelTest` asserted that CINDY did
  not exist yet; it now asserts what CINDY is. `BenchmarkTest` expects 12 lines. The allocation counter moved to
  `TestSupport.kt` (shared). Nothing removed or loosened. Here: the whole app type-checks against the Android stand-ins
  (MIDI stand-ins added, matching the Android API); 559 of 563 tests ran and passed (`CrashLogTest`, 4, needs Android).
- Not in 0.27.0: editing recorded notes (piano roll, 1.x), patch files, pitch bend and controllers, MIDI out.

## 0.26.1 — build fix
- 0.26.0 failed on Actions while compiling the unit tests: the allocation test of `RoutingAndAutomationTest` named
  `java.lang.management` / `com.sun.management.ThreadMXBean`, which exist on a desktop JVM (where the tests run, and
  where they ran here) but not in `android.jar` (which the unit tests are compiled against). It now reaches the same
  counter by reflection; the test and its limit (under 2048 bytes for 100 blocks) are unchanged, and it was checked here
  that it really measures (136 bytes, the reflection call itself).
- Rule from now on: test code uses no `java.lang.management`, `javax.*`, `com.sun.*` or `sun.*` names directly; before
  packaging, the sources are searched for them (the local type-check only covers the app code).
- The log shows Actions still running the old workflow (`gradle testDebugUnitTest assembleDebug` in one step): the hidden
  `.github` folder was not copied. No other change. Here: app type-checked, 527 of 531 tests ran and passed.

## 0.26.0 — F4 complete: automation, inserts, buses and sends, sidechain, latency compensation, flows between modules
0.25.2 confirmed by you ("lindo, lindo… tudo está bem"). Phase F4 delivered whole, as you asked, with your request for the
edit bar. Decisions were mine (recorded in `docs/MASTER_PLAN.md`, section 2).
- **Edit bar**: **Undo** and **Redo** stay where they are; the other keys slide sideways behind them. New key **To module**.
- **Routing sheet** (MIXER → **Routing**): choose whose chain (T1…T7, B1…B4, MST) and:
  - **Inserts (F4.2)**: up to 4 per track, bus and master — CHARON, HEISENBERG, WAGNER, Compressor, Gate, Limiter — with
    the modules' own parameters (tap an insert to unfold them), MIX, **Byp**, ▲▼ to reorder, ✕. Inserts play the same live
    and in the export (tested to the sample) and the audio thread allocates nothing (tested).
  - **Buses and sends (F4.3)**: **+ Bus** (up to 4), bus gain, mute, output to the master or another bus (loops refused);
    on a track **+ Send** with level and **Pre/Post**, and **Output** to the master or a bus. A send to a WAGNER bus at
    100 % wet is exactly the insert plus the dry signal (null test).
  - **Sidechain (F4.4)**: **Key** on Compressor and Gate picks another track; the detector hears it before its inserts,
    even when that track is muted (music ducked under a voice, live and offline).
  - **Automation (F4.1)**: lanes for track gain and pan, bus gain, master gain, every insert's mix, and the Compressor's
    threshold/ratio/makeup and the Gate's threshold/range. Modes OFF, READ, WRITE, LATCH, TOUCH; **+ Point** at the
    playhead with the present value; **Clear**. With WRITE/LATCH/TOUCH, moving the control while playing records it
    (TOUCH lets go 300 ms after the last move); Stop or Pause stores the curve as one undo step, thinned. Evaluation is
    sample-accurate and independent of the block size. Each track's gain (green) and pan (blue) lanes are drawn in its
    row of the timeline.
  - **Latency and load (F4.5)**: look-ahead inserts (the limiter) delay every other path by the same amount, so nothing
    shifts — live, through chains of buses, and in exports (the export pre-rolls by the latency). The sheet shows the
    load of the chain and the compensated latency. The benchmark has a new line, "Mixer 7x2 inserts+bus (live)".
- **Flows between modules (F4.6)**: **To module** copies the TWILIGHT selection (or the selected region, or the whole
  track) to a new track and opens the last module used; after processing, the result row offers **Put back**: the result
  replaces the original selection, and what follows moves if the length changed (ripple), as one undo step.
  `docs/FLOWS.md` describes five flows (voice clean-up → normalise → export; GUGLIELMO drone + CHARON + ducking; TWILIGHT
  pitch + WAGNER bus; selection → module → put back; HEISENBERG bus + bus automation + master limiter, aligned export);
  `ModuleFlowsTest` runs each offline.
- Routing and automation are saved with the session (new fields with defaults: older sessions open unchanged).
- Workflow: artifacts kept 7 days (`retention-days: 7`), so old APKs no longer fill the storage quota. Copy the hidden
  `.github` folder too, or the repository keeps the old workflow.
- Not in 0.26.0: dragging automation points on the timeline, automation of the other insert parameters, an underrun counter.
- Tests: none removed or loosened; new: `RoutingAndAutomationTest` (8) and `ModuleFlowsTest` (6); `BenchmarkTest` expects
  the new benchmark line (11 cases instead of 10). Here: the whole app type-checks against the Android stand-ins;
  527 of 531 tests ran and passed (`CrashLogTest`, 4 tests, needs Android).

## 0.25.2 — build fix
- 0.25.1 failed on Actions: `ui/TwilightScreen.kt` (the full-screen window of 0.25.0) was removed from the delivery, but
  extracting the ZIP over the folder keeps files a delivery no longer has, so the old window was still compiled against the
  new TWILIGHT state. The file now ships empty (a comment explains it); it can be deleted from the repository.
- Decision: from now on a delivery that removes a file ships it empty instead, so extracting over the folder is always safe.
- No other change. Here: whole app type-checked (including the empty file), 513 of 517 tests ran and passed.

## 0.25.1 — TWILIGHT as a module of the studio
0.25.0 confirmed by you ("o Twilight está perfeito"). As you asked, TWILIGHT no longer opens a window of its own:
- **A module in the carousel**: the 10th, after Merge, chosen with the arrows ‹ › like the other nine. Its tools are in the
  module panel, organised by class: EDIT, LEVEL, DYNAMICS, TIME, RESTORE, ANALYSIS, CHANNELS, MARKS (advanced), HISTORY
  (advanced). On a page with operations the **OPERATION** key chooses one, its parameters follow, **Process** applies it
  and **Preview** renders up to 8 s of it; after a preview the result row offers **A/B** and **Apply**.
- **The selection is the timeline's** (long press and drag on the track): every edit and operation acts on it, or on the
  whole track when nothing is selected. On page EDIT the START, END and LENGTH fields type or nudge it (10 ms).
- **The audio is the studio's timeline**: with TWILIGHT open it zooms down to single samples (drawn from the samples
  themselves, with dots when they are far apart), and two keys join its zoom keys: **Wave / Spec / Freq** switches the
  selected track's row to the spectrogram (computed for the visible part, filling in from left to right) or the timeline to
  the spectrum of the selection; **B/A** shows or hides the small **before/after map** in the lower right corner (mean
  spectra of the original in grey and the result in colour; tap it while the preview plays to switch A/B).
- **Fade-in and fade-out with their own length and curve** (LEVEL → OPERATION Fades): FADE IN and FADE OUT from off to 60 s,
  IN CURVE and OUT CURVE (equal power, linear, exponential, S-curve); the fade-in starts at the selection start, the
  fade-out ends at its end.
- Named markers are drawn on the timeline (amber line, name on the ruler) for every module; MARKS moves between them.
- Not kept from 0.25.0: several selections at once (the timeline holds one), and the marker list with names typed in
  (markers are named M1, M2… or by what made them; renaming needs a text field the panel does not have yet).
- Tests: no test changed or removed; the TWILIGHT capabilities are declared like the other modules'
  (`SessionModelTest` checks every module of the carousel has them). 513 of 517 ran and passed here; the whole app
  type-checks against the Android stand-ins.

## 0.25.0 — F3 complete: TWILIGHT, the editing and restoration workspace
0.24.0 confirmed by you (Actions green, "o app está perfeito"). Phase F3 delivered whole, as you asked. Decisions were mine
(recorded in `docs/MASTER_PLAN.md`, section 2); the workspace is described in the new `docs/TWILIGHT.md`.
- **The workspace (F3.1, with the F1.3 mechanics it needs).** A **TWILIGHT** button in the studio opens the selected track
  full screen; back or ✕ returns. Transport kept. Waveform down to single samples (zoom −/+/Fit/Sel/1:1, overview strip to
  move), tap = playhead, drag = selection; typed selection (START/END/LENGTH as `1:02.345`, `62.3 s`, `250 ms`, `12345 smp`
  or `b3.2`); several ranges at once (**+Sel**); selection from a region or the S–E markers; history page with "undo to here".
- **Edit core (F3.1).** Cut, copy, paste (insert/overwrite/mix), delete, silence, insert silence, crop, trim, split, join,
  duplicate, repeat (with crossfades), reverse, move, region start/end to the playhead, crossfade at a cut, loop the
  selection; **ripple** on or off. Everything works on regions, exact to the frame (tested sample by sample), and is
  undoable at once. A split inside a fade now keeps the fade's exact levels (before, the fade was shortened). Clipboard
  across tracks and projects. **Markers** with names (saved with the session) and **named regions**.
- **Level and dynamics (F3.2).** Gain, normalise to peak / true peak / RMS / LUFS (within 0.1 LU, tested), fades with four
  curves (equal power, linear, exponential, S), volume envelopes, polarity, DC removal, soft clip, measurement (peak, true
  peak, RMS, DC, LUFS, clipped samples). New **DynamicsCore**: gate, expander, compressor (attack and release measured
  within 10 %), true-peak **limiter** (never over its ceiling, tested).
- **Speed, pitch, duration (F3.3).** New **StretchCore**: phase vocoder with identity phase locking and **attack
  protection** (a click train stretched 2× keeps every click within ±1 ms; the plain vocoder smears them), WSOLA for speech,
  sinc varispeed. Tempo (pitch kept), pitch (±24 semitones and cents, duration kept, within 1 cent), speed and pitch
  together (optionally backwards), fit to a duration, BPM → BPM; quality fast / standard / high / speech. MOUTON's
  Paulstretch untouched.
- **Restoration (F3.4).** Noise reduction with a learnt or estimated profile (≥ 8 dB better SNR on the test material),
  de-hum that follows a drifting mains frequency (hum −30 dB), de-click and de-pop/impulsive noise (AR detection, LSAR
  rebuild: ≥ 90 % of clicks repaired), de-clip, rumble filter, voice clean-up chain, silences found to ±5 ms (mark,
  shorten, remove).
- **Spectrum (F3.5).** Spectrogram of the view, computed progressively (as many FFTs as the view has columns, so a long file
  stays fast), and the mean spectrum of the selection with its strongest frequency.
- **Channels and transforms (F3.6).** Swap, mono sum, one side on both, balance, polarity per side (all non-destructive),
  split to two tracks, mono → stereo and stereo → mono files; attacks → markers; beats → markers plus the session tempo.
- **Rendering operations** go through the job queue with **Preview** (up to 8 s), **A/B** against the original (loudness
  matched or not) and **Apply**; the result is a new file for that range, the original file is never written, undo is
  instant.
- Session: regions gained fade shapes, envelope, polarity, channel map and balance; the session gained markers. Fields with
  defaults: sessions of 0.24 open unchanged (format still 3).
- Tests added: `TwilightEditTest` (9), `DynamicsAndStretchTest` (9), `RestorationTest` (7), `SpectrumAndBeatsTest` (4),
  `TwilightOpsTest` (4), `TwilightSessionTest` (2). Total 517. No test removed or changed, no tolerance loosened.
- Verified here: the whole app type-checks against the stand-ins for Android, and 513 of the 517 tests ran and passed (all
  but `CrashLogTest`). Not verified: the Actions build, the phone, and Compose's own rules.
- Known limits: zoom by keys and the overview (no pinch yet); region moves by keys or "move to playhead"; spectral editing
  is 1.x; stereo channels are stretched independently; the noise profile is kept while the app runs (not saved).

## 0.24.0 — F2 complete: controllers, regions and undo, project library, tempo and metronome, job queue
Phase F2 delivered whole, as you asked ("F2 completa"). Decisions were mine (recorded in `docs/MASTER_PLAN.md`, section 2).
- **F2.1 — ViewModel split.** `KadavraViewModel` went from 1956 lines to 61: it creates a `SessionHost` (shared state:
  session, mixer, player, sources, waveforms) and thirteen controllers in the new `app/` package — transport, tracks,
  modules, jobs, live, recording, export, projects, history, regions, tempo, library, queue. The screen calls them directly
  (`vm.transport.play()`, `vm.jobs.startSafo()`); the module panels come from a **module registry** (`ModuleRegistry` in
  `ui/StudioPanels.kt`), so the screen's `when (engine)` is gone. Behaviour unchanged.
- **F2.2 — guide texts in the parameter model.** The description of every parameter now lives with the parameter
  (`param/ParamHelp.kt`, keyed by its id: 138 texts moved out of `ModuleGuide`). Two controls with the same label in one
  module get their own text: Heisenberg's two **MIX** (echoes / distortion) and Guglielmo's two **LEVEL** (wall / output)
  were one shared sentence before. Controls that are not parameters (seed fields, Safo's microphone window, merge sources,
  band labels, FOCUS/TURB) keep their text in the guide.
- **F2.3 — Safo on the Processor contract.** `SafoProcessor` runs the live Safo voice as a block processor (adds its grains or
  replaces the input; non-finite samples written as 0). With Heisenberg, Wagner and Charon from 0.22 every streaming engine
  is now on the contract. Not used by the app until insert chains (F4).
- **F2.4 — regions and undo.**
  - A track now holds **regions** (source file, in/out, position, gain, fades, reverse, name, colour) over immutable
    files. **Session format 3**: a session from 0.23 or earlier opens with each track as one region, same sound (tested).
  - New **edit bar** above the timeline: **Undo / Redo** (with the name of the step), **Split** at the playhead, **Delete**,
    **Dup**licate, **Fade in / Fade out** (cycle 0 / 10 / 50 / 200 ms / 1 / 3 s), **Rev**erse, **−dB / +dB**, **◀ ▶** nudge
    (one beat with Grid on, else 100 ms), **To ▏** (move to the playhead), **Trim** (to the selection or the markers). Tapping the
    timeline moves the playhead and selects the region of the selected track under it; regions show their edges and fades.
  - **History**: every change to the session is undoable (up to 200 steps; audio kept only for the history is limited to
    1 GB); a slider drag is one step. The history is kept while the app runs; it is not saved with the project and is
    cleared when you switch projects. Audio files still referenced by the history are not deleted by the orphan cleanup.
- **F2.5 — project library.** **Projects** button: open, new (from a template), duplicate, rename, delete (two presses; never
  the open project), export a project as a **ZIP** and import one. Templates: Empty, Seven tracks, Beat grid, and your own
  ("save as template"). Your current session becomes the first project of the library; nothing is lost. **New** no longer
  clears the session: it creates a new project.
- **F2.6 — tempo, grid, metronome, 48 kHz.** Session **BPM** (− / tap / +), time signature (4/4, 3/4, 6/8, …), **Grid**
  (bar lines and numbers on the ruler; markers and region nudges snap to it), **Click** (metronome while playing; added
  after the recording tap, so it is never recorded or exported), and the **session rate 44.1 / 48 kHz** (tracks keep their
  own rate and are resampled). The time readout shows the bar and beat. Event types for later sequencing (`NoteEvent`,
  clock) exist as code with tests.
- **F2.7 — job queue.** While something is processing you can queue more: **+ Queue** (a render) and **+ Preview** (goes
  before queued renders). **Jobs** shows waiting, running and the last six finished jobs: cancel, use or discard. Each job
  works in its own folder, so a cancelled job never leaves partial files; a preview with unchanged settings is served from
  the cache at once.
- Tests added: `RegionTest` (11), `HistoryTest` (4), `TempoTest` (5), `LibraryAndQueueTest` (5),
  `ParamHelpAndSafoProcessorTest` (3), `ProjectStoreTest` +1 (v2 → v3 migration). Total 482.
- Tests changed, with the reason (none removed, no tolerance loosened):
  - `ProjectStoreTest`: the old-format sessions are now built by a `legacy()` helper that writes the 0.23 track layout, and
    the expectation of a stored file name moved from the track to its region (`"file"`), because format 3 stores audio per region.
  - `ExportPlanTest`, `SessionModelTest`, `InternalRecorderTest`, `VelazquezResultFlowTest`: tracks with audio are built
    with regions (`withAudio`) instead of the removed single-file fields; the assertions are the same.
- Verified here: the whole app (Android and Compose code included) now type-checks against stand-ins for the Android
  classes, and 478 of the 482 tests ran and passed (all but `CrashLogTest`). Not verified: the Android build on Actions,
  the device, and the rules of Compose that the stand-ins cannot check — if Actions fails, I fix it in 0.24.x.
- Known limits: regions are moved with the nudge keys or To ▏, not by dragging yet; one job runs at a time (a preview waits
  for a running render unless its result is cached); the history is not saved across restarts.

## 0.23.0 — Slicer: random silences, overlaps, pitch and speed per slice (your request)
- **0.22.0 confirmed** by your report.
- **Slicer, page SPACE:**
  - **SILENCE** — chance of a silence after each slice (on top of GAP); **SIL LENGTH** 1–4000 ms; **SIL VAR** shortens each
    silence at random (0 % = always the length, 100 % = anywhere from 0 to it).
  - **OVERLAP** — chance that a slice overlaps the next: the next one starts before this one ends and both sound together;
    **OVL LENGTH** 1–4000 ms; **OVL LIMIT** 5–100 %, the most of the shorter slice an overlap may cover (so short slices are
    not swallowed). Overlap and silence never fall on the same join (overlap wins).
- **Slicer, page VARY:**
  - **PITCH** — chance that a slice is transposed; **PITCH LO / PITCH HI** from −24 to +24 semitones; each chosen slice
    gets a whole number of semitones in that range. Its length is kept. Moving LO above HI pushes HI along, and vice versa.
  - **SPEED** — chance that a slice plays faster or slower; **SPEED AMT** how far (50 % = 0.5x to 2x, 100 % = 0.25x to
    4x). Its pitch is kept.
- Every decision has its own seeded random stream: raising one chance never reshuffles the order, reversals or the other
  choices, and a slice that was already transposed keeps its value when you raise PITCH. With all chances at 0 the result is
  exactly what 0.22 gave (tested).
- How it works (new `tools/PieceSources.kt`): pitch and speed are done per slice with **WSOLA** time-stretching (Hann frames
  of ~23 ms placed where they best continue the previous one, so tones keep their waveform and attacks stay sharp) followed
  by windowed-sinc resampling for the pitch. Streamed with bounded memory, whatever the slice length. Measured here: a
  440 Hz slice at +12/−12/+7/−24 st comes out at the right frequency within 1 % and the same level within ~1 dB; stretched
  slices keep 330 Hz within 0.5 %. A 30 s stereo file with every slice pitched and sped up or down renders ~100x real time on
  this machine's JVM.
- The size check before a slicer run now accounts for slowed slices and silences (`SliceToolParams.maxOutputFrames`).
- Guide: texts for the two new pages and eleven controls. A new test checks that every parameter in the model has a guide
  text (since 0.21 most labels come from the model, which the old check could not see).
- Tests added: `SlicerVariationTest` (12), `ModuleGuideTest` +1. Total 453.
- Verified here: 449 of the 453 tests ran and passed (all but `CrashLogTest`); the slicer panel was compiled and every
  control exercised here against stand-ins for the UI classes. Not verified: the Android build of 0.23.0, the device, and
  how it sounds — WSOLA on very dense or noisy material can sound slightly grainy at large transpositions; tell me what you
  hear.

## 0.22.0 — F2.2 and F2.3 continued: every panel from the parameter model, shared core completed, loudness in results
- **0.21.0 confirmed** by your report ("tudo ótimo"): built on Actions and running on the A55.
- **Parameter model, part 2 (F2.2).** Safo, Guglielmo, Velazquez, the Slicer and Merge tools and the shared SLICES page are
  described by specs too (`param/ModulesMore.kt`, built with a small `SpecTable` helper), and **all their panels are generated
  from them** — every module of the app now is. Each parameter class is covered field by field (a test checks it), so a
  preset by id carries a whole module. New in the model: a slider range narrower than the valid range (Safo's GRAINS,
  SILENCE and ENV CYCLES slide over 1–16 as before, typing still reaches 64/64/32), a display factor (percentages typed and
  shown as 25 % for 0.25), and a bipolar logarithmic scale (Safo's SPEED, the same curve as before). Labels, ranges, steps
  and readouts are unchanged, checked against the formulas the panels used. Fixed on the way: Safo's MAGIC effect read
  "delay-fase" (Portuguese in the English UI); it reads "phase dly" (sessions store the effect by its internal name, so
  nothing changes for saved sessions).
- **Curve model (F2.2):** `param/Curve` — breakpoints with linear, hold, exponential (with tension) and S-curve segments,
  allocation-free evaluation; the shared description for automation, fades and envelopes to come. Not used by the app yet.
- **Shared core, rest of F2.3:**
  - `dsp/Processor.kt`: the **Processor** (stereo, in place, block by block, real-time safe) and **Transform** (whole
    material) contracts; `ProcessorTransform` renders any processor offline; Heisenberg, Wagner and Charon as processors.
    Their offline output equals the existing engines' sample for sample (tested), so the same code can later run live.
  - `dsp/Filters.kt`: RBJ low/high/band-pass, notch and all-pass (checked against the analytic Butterworth response to
    1e-6 dB), a **TPT state-variable filter** (stable when cutoff and Q change every sample; matches its analog prototype
    within 0.02 dB), a **cubic-interpolated delay** for modulated delays (at least 5x more accurate than linear on a 2 kHz
    tone), and **smoothers** (linear ramp, exponential) against zipper noise.
  - `analysis/OnsetDetector`: spectral flux with an adaptive threshold, then each attack placed in the time domain; on click
    tracks and tone bursts it lands within 0.2 ms (the plan asked for 5 ms); silence, noise and sound endings give none.
    `analysis/LevelStats`: peak, RMS, DC offset, crest factor.
- **Visible: loudness of every result.** The offline renderer measures the result while writing it (BS.1770 integrated
  loudness and range; costs almost nothing — the meter runs ~1000x real time here), and the result line shows it, e.g.
  `0:20 44100Hz 2ch peak -0.4dB -14.3 LUFS`. True peak is not measured there yet: at the quality it needs it would add
  noticeable time to long renders on the phone; it comes with the metering views.
- Tests added: `SharedCoreTest` (8), `CurveAndOnsetTest` (6), `ParamModelTest` +2 (all modules against their engines, field
  coverage, Safo's controls as before), `LoudnessTest` +1 (loudness of rendered results). No test removed or loosened.
  Total 440.
- Verified here: 436 of the 440 tests ran and passed (all but `CrashLogTest`); the new panel code was compiled and every
  control exercised here against stand-ins for the UI classes (each module's parameters still validate after pressing
  everything); static check clean apart from its known false positives. Not verified: the Android build of 0.22.0 and the
  device.

## 0.21.0 — F2 begins: sinc resampling, spectral core, loudness meters, parameter model
- **0.20.0 confirmed** by your report ("tudo perfeito"): built on Actions and running on the A55 without bugs.
- **Resampling (F2.3, audit A6).** The mixer and `ResampledPcmSource` used linear interpolation whenever a track's rate
  differed from the session's (a 48 kHz phone recording in the 44.1 kHz session, for example): highs dulled, images and
  aliases let through (a 30 kHz tone in a 96 kHz file came back at 14.1 kHz, about −3 dB). Now `dsp/SincKernel`: windowed sinc
  (Kaiser), cutoff at the lower Nyquist, widened when downsampling, every phase normalised to DC 1. Between two rates the
  ratio is a fraction (48 k → 44.1 k = 160/147) and its phases are tabulated exactly, positions in integers (no drift, even
  hours in); other ratios interpolate 256 tabulated phases. Two qualities: REALTIME (48 taps, the mixer and track
  conversion) and HIGH (128 taps). Measured here: alias of that 30 kHz tone −87 dB (HIGH −111 dB), image of an 8 kHz tone
  upsampled 22.05 → 44.1 kHz −79 dB (HIGH −112 dB), a 1 kHz tone 48 → 44.1 kHz within −75 dB of the ideal one (level and
  phase), passband flat within 0.1 dB to 16 kHz. Kernels are attached when the mixer state is set, so the audio thread
  builds nothing.
- **Mixer:** the per-block meter array is no longer allocated (two buffers used in turn), the last known allocation on the
  audio thread.
- **Spectral core (F2.3, A7):** `dsp/RealFft` (real FFT through a half-size complex one, float in/out, no allocation per
  call), `dsp/Windows` (periodic Hann, square-root Hann, Blackman-Harris, overlap-add gain check), `dsp/Stft` (streaming
  STFT/ISTFT with square-root Hann at hop size/2, /4, /8…: the identity comes back exactly, block size irrelevant). Nothing in
  the app uses them yet; they are the base for the spectral modules.
- **Loudness and true peak (F2.3):** `analysis/LoudnessMeter` — ITU-R BS.1770-4 / EBU R128: K-weighting designed for any rate
  (matches the standard's 48 kHz table to 1e-9), momentary, short-term, gated integrated, loudness range (Tech 3342);
  `analysis/TruePeakMeter` — ×4 oversampling below 96 kHz (×2 below 192 kHz). Checked against the EBU Tech 3341 cases 1–5
  and Tech 3342 cases 1–3. Not shown in the app yet (the metering views come with F7); the benchmark measures their cost.
- **Parameter model (F2.2, first part):** `param/ParamSpec` (stable id such as `heisenberg.delayMs` — the field name sessions
  use —, range, linear/log scale, steps, "off" end with snap, readout format, toggles and choices) and `ModuleParams` (values
  by id for presets: unknown ids ignored, values clamped). Specs for Mouton, Charon, Heisenberg and Wagner; **their panels
  are now generated from them** (`specSlider`, `boundSlider`, `boundButton` in `EngineSpecs`): same labels, ranges, steps and
  readouts as before. One difference, decided: Wagner's DAMP (0–0.95) now uses the whole slider travel (it used to stop at
  95 %). The old unused `dsp.ParamSpec` (with a Portuguese label) is replaced; `PaulstretchParams.specs` now returns the new
  specs. Safo, Guglielmo, Velazquez, Slicer and Merge follow in the next part of F2.2.
- **Benchmark:** two cases added — "Mixer 7 tracks 48k (live)" (every track resampled) and "Loudness + true peak". On this
  machine's JVM: resampled mixing 35x real time (114x without resampling), meters 34x; the A55 numbers will tell (F0.3).
- **Tests** added: `ResamplerQualityTest` (9), `SpectralCoreTest` (8), `LoudnessTest` (13), `ParamModelTest` (6). Changed:
  `MixerTest.otherSampleRatesKeepPitchDurationAndStartPoint` checked the triangle that linear interpolation makes of an
  impulse (exact neighbour values 0.2); with sinc the impulse rings, so it now checks what the test is about — silent until
  the kernel reaches the impulse, peak exactly at the expected frame, symmetric, and the right energy (sum within 1e-5).
  `BenchmarkTest` expects 10 cases instead of 8. No test removed, no tolerance loosened. Total 423.
- Verified here: 419 of the 423 tests ran and passed (all but `CrashLogTest`); the generated panel code was compiled and exercised here
  against stand-ins for the UI classes; static check clean apart from its known false positives. Not verified: the Android
  build of 0.21.0 and the device.

## 0.20.0 — F0 closed, F1 begins: clean playback after seeks, S/E markers, Charon
- **F0 closed** on your report (0.19.1 built and ran on the A55 without bugs); the benchmark report (F0.3) is still to come.
- **Playback after choosing a time (investigated and fixed).** Causes found: (1) the mixer read track files on the audio thread
  (`RawPcmFileSource` in every block): after a seek the region was not in the system's cache, so the audio thread waited for
  storage and missed its deadline (stutters, gaps); (2) the ~0.1 s already queued in the device kept playing the old position
  after the jump; (3) playback started with an empty device buffer. Fixes: `session/TrackStreamer` + `StreamedPcmSource` — one
  disk thread loads every track (and the result preview) ahead of the playhead into a fixed pool of immutable chunks (published
  by one reference store; a buffer is reused only after the reader has started two more blocks), the audio thread reads only
  memory; the mixer asks each block for 2 s ahead and, when looping, 1 s from the loop start (`Prefetchable`), and after a seek
  or a start waits silently, position held, until the block is loaded (pre-roll, at most 12 blocks ≈ 0.28 s; `prerollBlocks`);
  `MixPlayer.flush()` drops the device's queued audio on a seek while playing; the device buffer is filled (2 blocks) before
  the track starts. No allocation added to the audio thread.
- **Live Safo from a track** loads the track into memory first (`dsp/MemoryPcmSource`, 16-bit, up to 16 M samples ≈ 3 min stereo
  at 44.1 kHz; progress shown, Live again cancels); its grains read anywhere at any moment, which could stutter when read from
  storage. Longer tracks still read from storage, with a message saying so.
- **Transport keys:** rewind and loop are the same size as the others again; their new icons are kept.
- **Markers:** the handles carry **S** and **E** (soft top-lit tabs with a faint rim and a halo, dark letters); the playhead is
  confined to S–E (tap, drag, Rewind; a marker moved past it takes it along); Rewind always goes to S (until 0.19 a second press
  went to 0:00 — `TransportRules.rewindFrame` and its test changed with this decision).
- **F1.2 Mose → Charon:** id `"charon"` everywhere (catalog, capabilities, guide, panel `charonSpec`, `startCharon`, result
  names `*_charon.wav`, benchmark line); `PREVIEW_IN_MOSE_S` (shared by several engines) became `PREVIEW_IN_S`. Session format
  **2**: format-1 files are migrated (`"mose"` → `"charon"` in tracks' `engineId` and `selectedEngine`), so earlier sessions open
  with their Charon settings. Found while doing it: a track that failed validation would have come back as a default "track 1";
  tracks are now decoded one by one and an unreadable one is left out and reported.
- **Workflow:** the APK is built and uploaded first (named `kadavra-<version>-debug-apk`), then the unit tests run; a failing test
  turns the run red but the APK stays downloadable, and the test report is uploaded (`kadavra-<version>-test-report`).
- Tests added: `TrackStreamingTest` (10), `MemoryPcmSourceTest` (4), `ProjectStoreTest` +2 (format-1 migration, unreadable
  track); one expectation changed by decision (`rewindFrame`). Total 387.
- Verified here: 383 tests ran and passed (all but `CrashLogTest`); static check including private-companion use. Not verified:
  the Android build of 0.20.0 and the device.

## 0.19.1 — build fix
- **Fix:** 0.19.0 failed in `compileDebugKotlin`: `EngineSpecs.kt` used `KadavraViewModel.MAX_LIVE_BACK_S`, which lives in the
  ViewModel's private companion object. The constant moved to `AudioInput.MAX_BACK_SECONDS` (public, next to
  `MAX_WINDOW_SECONDS`); the three uses changed, nothing else. The local JVM compile cannot see this because it skips the
  Android files; the static checker now also reports members of a private companion used from another file (it flags exactly
  the two lines of the Actions log in 0.19.0 and none in 0.19.1).
- Verified here: 367 tests ran and passed (all but `CrashLogTest`).

## 0.19.0 — phase F0: waveform cache, live Safo on long recordings
- **F0.1 done:** 0.18.2 green on Actions (your report). `docs/MASTER_PLAN.md` section 2 updated (Actions column).
- **F0.4 waveform cache:** `waveform/PeakCache` saves each track's pyramid next to its audio (`<file>.peaks`; magic, version,
  audio length, CRC32 fingerprint of the first and last 64 KiB, geometry) atomically; loaded at restore only when everything
  matches, otherwise rebuilt and saved. `PeakPyramid.writeTo/readFrom/sameAs`. Cache files are kept and removed with their audio.
- **F0.5 live Safo beyond the ring:** `record/DiskTape` — a feeder thread reads the running (or last) microphone recording
  file back into a fixed pool of one-second buffers; loaded seconds are published as immutable chunks by a single reference
  store, and a buffer is reused only after the audio thread has started two more blocks. `RecordingWindowSource` takes a
  length up to 120 s, `backFrames` (how far behind the newest audio it ends, up to 600 s) and reads older-than-ring audio from
  the tape. `AudioInput`: `tape`, `useWindow`, the recording file's position in the ring captured at its first block.
  Safo: new **INPUT** page (WINDOW, BACK; described in the module guide); both saved with the session.
- **Bug found and fixed during this delivery:** the first version of `DiskTape` used a stamp check before and after copying;
  the race test failed once in about 25 full runs (a sample of another second) because a slot could go A → B → A during a copy
  (ABA). Replaced by the immutable-chunk design above; the tape and ring tests then passed 200 runs in a row. `RecordingRing`'s
  comment now states why it is safe on ARM (real-time writer, growing counter).
- Docs: F0.2 device checklist in `docs/RELEASE_1.0.0.md`; README.
- Tests added: `PeakCacheTest` (5), `DiskTapeTest` (8); total 371. Two
  expectations of mine in `DiskTapeTest` were wrong (a loaded-seconds count and a boundary read of a second never requested)
  and were corrected after checking the code.
- Verified here: Android-free code compiled with Kotlin 2.0.21; 367 tests ran and passed (all but `CrashLogTest`); the tape and
  ring tests 200 times in a row.
  Not verified: the Android build of 0.19.0, anything on the A55.

## Planning (with 0.18.2, no code changed)
- `docs/MASTER_PLAN.md` rewritten as the single master plan: the eight-phase roadmap of 0.17 (archived as
  `docs/archive/MASTER_PLAN_0.17.md`) merged with the expansion to eleven modules (CHARON replaces Mose; new CINDY and TWILIGHT).
  Contents: state of 0.18.2 in three states (code / Actions / A55), audit and architecture problems, module boundaries, shared
  integration architecture, CINDY and TWILIGHT architectures, phases F0–F9 with deliveries and acceptance criteria, a classified
  catalogue of every feature, dependency and module matrices, 1.0 / 1.x / 2.0+ scope with reasons, effort, risks, sequence.
- README roadmap points to it; `docs/RELEASE_1.0.0.md` marked as written for 0.16.0.

## 0.18.2 — build script fix
- **Fix:** 0.18.1 failed while compiling `app/build.gradle.kts`: "Unresolved reference: util" at `java.util.Base64`. In a build
  script that applies plugins, `java` names Gradle's java extension, which hides the `java` package. `Base64` is now imported at
  the top of the script. My earlier check used a script without plugins, so it missed this; reproduced here with Gradle 8.14.3
  and the `java` plugin applied (same error), then the fix passed the same check and decoded the key with the same SHA-256
  fingerprint. The Android plugin itself cannot be loaded here, so the rest of the script is checked on Actions.
- Verified here: 354 tests ran and passed (all but `CrashLogTest`).

## 0.18.1 — the build on GitHub Actions signs again
- **Fix:** 0.18.0 stopped at `validateSigningDebug`: "Keystore file … app/kadavra-debug.keystore not found". The binary key never
  reached the repository (`*.keystore` is ignored by `.gitignore`, and a binary can also be lost when copying). The same key now
  travels as text, `app/kadavra-debug.keystore.b64`, decoded by `app/build.gradle.kts` into `build/signing/` at configuration
  time (checked here with Gradle 8.14.3: the decoded key has the same SHA-256 fingerprint). Without the file the build still
  succeeds with the machine's own debug key and logs a warning. The binary file and its `.gitignore` exception were removed.
- **Warnings fixed:** `ParamCodec` (`enumConstants` is nullable), `Aero` (`quadraticBezierTo` → `quadraticTo`).
- Test added: `SigningKeyTest` (the text key exists and is a PKCS12 key store with `androiddebugkey`); total 358.
- Verified here: 354 tests ran and passed (all but `CrashLogTest`). The 0.18.0 log on Actions showed `compileDebugKotlin`
  with only those two warnings; the unit tests and the APK there are still to come.

## 0.18.0 — phase 2: sessions saved and recovered, float results, safe live-input reads, WAV 24/32f, benchmark
- **Sessions (decision A):** `project/ProjectStore` keeps the session in app storage (`files/projects/current/`):
  `session.json` (format "kadavra-session", version 1, migration hook) and `audio/`. Atomic saves (temporary file, `fsync`,
  rename; previous save kept as `.bak`), autosave about 1 s after a change and on going to the background, a last save in
  `onCleared`. Restore at start rebuilds waveforms and the mixer; repairs: audio cut short (shorter track), missing audio (empty
  track), running recordings adopted (`RecordingMark`), newer format kept aside, an unopenable session moved aside whole.
  `TrackFiles`: new audio always goes to a new file; files are deleted only when nothing refers to them (checked file by file).
  `project/Json` (reader/writer, no dependency) and `project/ParamCodec` (field-name codec: missing fields keep defaults,
  unknown ones are ignored, values failing `validate()` fall back to defaults). **New** key (press twice) clears the session.
  The old cache folder of earlier versions is removed at start.
- **Formats (decision C):** `dsp/SampleFormat` (PCM16, PCM24, FLOAT32), `SampleEncoder` (clip, TPDF dither), `SampleDecoder`,
  `WavFormat.header` (24-bit PCM; float with an 18-byte fmt and a `fact` chunk), `WavTranscode`. `RawPcmFileSource` reads any
  format; `TrackModel.sampleFormat`. **Engine results are float** (render, preview, Apply, New track keep float);
  `OfflineRenderer` takes a format and dither; planners count float result sizes (`resultWavBytes`). **Export format key**
  (WAV 16 / 24 / 32f) for every export; "Export result" converts when the formats differ.
- **Live input (decision B):** `record/RecordingRing` (one-minute ring with an absolute frame count; the writer publishes after
  writing, in pieces no larger than a guard band; a read re-checks the count and silences anything overwritten meanwhile; no
  locks, allocation or disk) and `RecordingWindowSource` (the newest 6 s for live Safo; follows the newest audio once per block,
  holds when frozen while the capture continues). `AudioInput` uses them; `SafoVoice` takes a per-block hook. `CaptureWindow`
  is no longer used (kept for its tests).
- **Benchmark:** `bench/Benchmark` times Mouton, Mose, Heisenberg, Wagner, Safo offline, Guglielmo, the mixer with seven tracks
  and the live Safo voice on the device; **Bench** key, report overlay with Copy, saved as `files/benchmark.txt`.
- Tests added: `ProjectStoreTest` (12), `SampleFormatTest` (7), `RecordingRingTest` (7), `BenchmarkTest` (3); total 357.
  Two expectations of mine in `SampleFormatTest` were wrong and were corrected (not loosened): the integer formats write
  v x (2^(n-1) - 1) and read / 2^(n-1), the convention of the 16-bit code since the first versions, so -1.0 reads back as
  -32767/32768. One expectation in `RecordingRingTest` was wrong (it assumed the whole held region was overwritten when only
  part of it was) and was corrected.
- Verified here: Android-free sources compiled with Kotlin 2.0.21; 353 tests ran and passed (all but `CrashLogTest`); static
  check of the Compose files (one false report: a nested class written with its outer name). Not verified: the Android build,
  saving and restoring on the device, killing the app while recording, the benchmark's numbers.

## 0.17.1 — adjustments: sliders, panel room, timeline markers, keys, updates over the old app
- **Texts:** Mouton "Extreme spectral time stretch: …"; Safo "Advanced granular synthesis: …" (also in the engine catalog).
- **Sliders:** relative drag (the value never jumps where the finger lands), only sideways movement drives them so a vertical
  swipe scrolls the panel, **fine mode** (finger more than 40 dp off the slider: 5x slower, shown as "fine"), taller touch area
  (34 dp); a tap shows the description instead of setting the value. `ControlMath.kt` (pure): `sliderStep`, `gridColumns`.
- **More room for the module panel:** two columns of controls on phones; **Expand / Timeline** key hides the timeline (the
  transport stays); Listen / Apply / New track only appear with a result; mixer details folded by default; weights 1.4 / 0.85.
- **Timeline:** the playhead can be dragged (its line, or anywhere on the ruler); **start (cyan) and end (pink) markers** with
  handles at the bottom; outside them is dimmed. Play, Stop, Rewind and Loop follow the markers; the mixer goes silent exactly at
  the end marker (`MixerState.stopAt`, `Mixer.pastStop` so the playhead stops when the marker is heard) and the transport
  stops there. "Range: loop" became **Range: markers**; with unset markers it exports everything (`ExportPlan.effectiveScope`).
  New pure rules in `TransportRules` (markers, markersSet, startFrame, rewindFrame, dragMarker, storedMarkers) and
  `TimelineMath` (dbTicks, labelTop, grabAt).
- **Fix:** the amplitude labels piled up with V+ (1.0 and 0.5 were clamped onto the lane edge). The grid is now in dB, per
  channel on stereo rows, and skips lines closer than 12 dp.
- **Keys:** Rewind and Loop slightly smaller (38 x 32 dp); rewind softer (shorter bar, rounder triangle); loop redrawn as a round
  290° arc with round ends and an arrowhead on its tangent.
- **Updates:** a fixed debug keystore (`app/kadavra-debug.keystore`, allowed in `.gitignore`) signs every debug build, so new
  APKs install over the previous one. The app installed before 0.17.1 must be uninstalled once.
- Tests added: `MarkersAndControlsTest` (11), `WorkstationLayoutTest` +1 (expand hides only the timeline); total 328.
- Verified here: Android-free sources compiled with Kotlin 2.0.21, 324 tests ran and passed (all but `CrashLogTest`); static
  check of the Compose files. Not verified: the Android build, gestures and drawing on the device.

## 0.17.0 — audit, master plan and the module panel above the timeline
- **Layout:** the screen is now header · track bar and import · **module panel** · timeline · transport · mixer · status. The
  module panel has the larger share of the height (weight 1.3 vs. 0.9) and its controls scroll inside it, independently of the
  timeline. Typography, optical materials, logo and title are unchanged.
- **Module guide** (`guide/ModuleGuide.kt`, pure Kotlin): for every module a role line, a summary and a tier (MAIN / ADVANCED)
  per page, and a description with range and unit for every control, taken from each engine's `validate()` limits.
- **Module panel:** the role line under the engine name; page tabs of advanced pages are dimmed and marked ADV; a **context line**
  shows the touched control's description (sliders, keys, numbers via `LocalParamFocus`) or, with nothing touched, the page
  summary.
- **Mixer:** meters, mute and solo always visible; the gain/pan/master row folds away (`Gain · Pan · Master` / `Less`).
- **Fix (Safo):** the shape slider was shown in CLOUD mode, where the engine never reads it. It is hidden there and labelled FOCUS
  (PROB) or TURB (FIELD).
- Docs: `docs/AUDIT_0.16.0.md` (architecture, module map, 15 findings), `docs/MASTER_PLAN.md` (per-module tables, infrastructure,
  SYNTHESIS architecture proposal, formats evaluation, phases with acceptance criteria, recommended order), `docs/WORKSTATION_LAYOUT.md`.
  README status and roadmap updated.
- Tests added: `ModuleGuideTest` (6: every panel label and page in `EngineSpecs.kt` is described, no stale entries, runtime labels
  resolve, text length, Safo CLOUD hides the shape control), `WorkstationLayoutTest` (4, source-level: component order, panel
  weights, scrolling inside the module panel, mixer fold); total 316.
- Verified here: the Android-free sources compiled with Kotlin 2.0.21; 312 tests ran and passed (all but `CrashLogTest`); static
  check of the Compose files (brackets, imports). Not verified: the Android build, how the new layout looks and feels on the A55.

## 0.16.0 — release candidate (Stage D completed: slicer, merge, export)
- **Arrangement renderer** (`tools/Arrangement`): pieces of one or more sources in sequence, equal-power crossfades (never more
  than half a piece) or gaps of silence, reversed pieces, mono/stereo adaptation, progress and cancel; the sources are only read.
- **Slicer tool** (`tools/SliceTool`): the standalone slicer on any track: slices and size variation (same cuts as the engines'
  slicer stage), order ORIG / SHUFFLE (seeded, never the original order) / BACKWARD, reverse chance, crossfade, gap, dropping
  slices below a silence threshold. In the engine carousel as "Slicer".
- **Merge tool** (`tools/MergeTool`): two tracks slice by slice: slices of A and B, number of pieces, share of B, patterns ALT /
  RANDOM / A>B / B>A, shuffle NONE / EACH / ALL, reverse, crossfade, gap, seed; B resampled to A's rate. In the carousel as
  "Merge", with A = the selected track and B chosen on the panel.
- **Export:** `ExportPlan` (pure): ranges for the mix and each track, whole or the loop region (`Range: all / loop`); a track is
  now exported **as it sounds in the mix** (gain and pan, without the other tracks, mute/solo or master) instead of its raw
  cache; **Export all** writes one WAV per track ("01 Name.wav", `ExportNames`) into a picked folder, reporting failures per file;
  `MixBounce` can start at any frame.
- `EngineCaps` and the catalog list Slicer and Merge as tools.
- Docs: `docs/RELEASE_1.0.0.md` (acceptance criteria with evidence, device checklist for the A55, open decisions).
- Tests added: `SliceMergeToolsTest` (20), `ExportPlanTest` (5); total 306.
- Verified here: the Android-free sources compiled with Kotlin 2.0.21; 302 tests ran and passed (all but `CrashLogTest`).
  Not verified: the Android build, the screens, file creation in a picked folder, anything on the device.

## 0.15.0 — Stage E, first part: Velazquez (image to sound)
- **Velazquez implemented** (`velazquez/`): `ImageGrid` (bounded RGB picture, Rec. 709 lightness, HSV, alpha over black, four
  scan orientations, box resampling), `VelazquezParams` (validated) and `VelazquezEngine` with four modes: SPECTRAL (rows =
  sines, lightness = amplitude, hue x saturation = pan), GRAIN (grain cloud: lightness and Sobel contrast = grain rate,
  saturation = grain length), STEP (step sequencer over a scale: lightness above gate = note and velocity, saturation = decay,
  hue = harmonics, swing, humanise), HARMONY (a travelling window's colours as a chord: hue = note, weighted area = loudness,
  lightness = octave, detuned pairs with glide). Deterministic by seed, 44.1 kHz stereo, tanh-limited, fades, progress, cancel.
- **App integration:** `Image` in the engine panel (document picker, read-only; decoded through a stream to at most 1024 px,
  never written), a picture preview with its size, mode and scan; pages IMAGE / mode / PITCH / SOUND; Preview (8 s) and Process
  through the existing generator path, so the result uses Listen, Apply, New track and the exports like Guglielmo's. The engine
  catalog and `EngineCaps` mark it implemented (generator, offline, track source).
- **Bug found by its own tests and fixed before release:** in HARMONY each note's two oscillators started at independent random
  phases; with no detune they could cancel (amplitude 0.03 for one note with seed 1), so a colour's loudness depended on the
  seed. They now start in phase. Two test expectations of mine were wrong and were corrected, not loosened: SPECTRAL loudness is
  absolute and only scaled down (tested against a white reference row), and HARMONY notes are panned by hue (measured on both
  channels).
- `EngineSpec.header` (optional content above an engine's pages); the status bar now shows a generator's problem (such as "pick
  an image") even when the selected track is empty.
- Docs: `docs/VELAZQUEZ.md` (every visual-to-sound mapping, tests, limits, measured cost).
- Tests added: `VelazquezTest` (26), `VelazquezResultFlowTest` (2); total 281.
- Verified here: the Android-free sources compiled with Kotlin 2.0.21 and 277 JUnit tests run and passed (all but `CrashLogTest`,
  which needs Android). Not verified: the Android build, the screens, image decoding on the device.

## 0.14.0 — Stage D (play-after-recording fix, internal recording, import-area microphone)
- **Fix: Play did nothing after a recording until MON was toggled** (and, in general, replaying after a playback that had ended). Cause: the transport decided on the rendered mixer position, which is stale while a seek is pending. New `Mixer.currentPosition()` (counts a pending seek) and `TransportRules.startFrame/reachedEnd`, used by `play()`, `pausePlayback()` and the ticker; `Mixer.soundingPosition()` follows a pending seek. Details in `docs/AUDIT_0.13.0_TO_0.14.0.md`.
- **Internal recording (new):** the red circle in the transport records what Kadavra itself plays (the final master bus: tracks, Safo live, gains, pans, mutes, solos, master and every change made meanwhile) into a new track, with no microphone and no permission. `Mixer.tap` (`MasterTap`) hands the final block to `InternalRecorder`, which copies it into a lock-free `FloatRing`; a separate thread converts it to 16-bit PCM and writes the file, so the audio thread does no I/O. The track that receives it is reserved when recording starts; stopping first waits for the render that may hold the tap, then writes everything left in the ring, so no final buffer is lost. The audio engine keeps running while it records (silences are recorded). The microphone monitor is mixed after the tap (`Mixer.monitors`), so the microphone is never in the recording. The key shows the recorder's real state (idle disc, lit key with a breathing halo while recording, dimmed while saving); a health rule stops the recording, keeping what was captured, if the writer fails, the tap is removed or the engine stops. Structural edits (import, eject, remove, apply result, microphone recording) are refused meanwhile. New `SourceKind.INTERNAL`.
- **Microphone recording moved** from the transport to the import area (track bar: `Mic`, `Mon`, next to `Import`); behaviour unchanged. Its disk writer is now the shared `ShortRingWriter` and closing waits for the last captured block.
- **Timeline:** every `drawText` goes through `drawLabel`, which skips a label that would be laid out with a negative size (`TimelineMath.labelFits`); the ruler guard of a817d2f covered only one of four calls.
- `TrackExport.writeWav` (pure) used by the track export.
- Test fix (found by the first Actions run of 0.14.0, 252 of 253 passed): `MixerTapTest.theRecordingFollows...` compared the RMS of two blocks of free-running 220 and 330 Hz sines, which are different stretches of the signal (the RMS of their sum wanders about 12% between blocks, so the ratio came out 0.223 instead of 0.25 although the mixer applies the gain exactly). It now uses sources that repeat exactly every 1024 frames, compares every block with analytic values at a 1e-4 tolerance, and also covers Solo (and Solo winning over Mute), which the old test never exercised. The mixer and the tap were not at fault.
- Tests added: `TransportRulesTest`, `PlaybackAfterRecordingTest`, `MixerTapTest`, `InternalRecorderTest`, `MicPipelineTest`, `TimelineLabelAndLayoutTest`.
- Not verified: no Gradle build or test run was possible where this was written; nothing was run on a device.

## 0.13.0 — v1.0.0 Stage C (recording, live Safo in the mixer, crash report)
- Live recording: `AudioInput` (AudioRecord, capture thread, disk-writer thread, `ShortRing`), `Rec` and `Mon` in the transport, RECORD_AUDIO asked when needed, input level/time/lost samples in the status bar; the result is a RECORDED track with its waveform.
- Safo live is now a `LiveVoice` of the central `Mixer` (`SafoVoice`): same audio thread, master and limiter as the tracks, plays with the transport, parameters and Freeze live; source = selected track (resampled if its rate differs) or the live microphone window (`CaptureWindow`). `SafoLive` (its own AudioTrack) is removed. The mixer gained `transportOn` and `voices` (a voice that throws is removed, not fatal).
- Closing bug (Preview/Listen/Apply): not found by reading; hardened the ticker (try/catch), the audio thread (catches Throwable) and `soundingPosition`; every coroutine now has an exception handler; selecting a track keeps a finished result; `CrashLog` writes uncaught exceptions with the last 60 actions and the next start shows them with a Copy button.
- Safo `EngineCaps.record = true`.
- Tests added: `ShortRingTest`, `LiveVoiceTest`, `CrashLogTest`, `ResultFlowTest` (the Preview/Listen/Apply data path, mono and stereo at three sample rates).
- Not verified in a build or on a device.

## Unreleased — Advanced optical glass material system (UI only, no audio change)
- New package `ui/optics/` replaces the single `Aero.glass()` modifier. Pure-Kotlin maths (no Android, unit-tested): `ThinFilm`
  (two-beam thin-film interference with an analytic CIE colour-matching fit, sRGB output, closed thickness loop), `Fresnel`
  (Schlick reflectance sampled over a quarter-circle bevel profile), `OpticalLighting`/`LightSpec` (one shared virtual light:
  intensity, colour temperature, softness, height, rest position, travel, period, ambient, reach), `Specular` (edge-facing
  lobes from that light) and `OpticalMaterial` (Panel, Key, KeyPrimary, Bead presets with per-function strength).
  Compose side: `OpticalEnvironment`/`ProvideOptics` (one clock for the whole screen), `opticalGlass` (Canvas drawing of the
  rim in layers) and `BeadKit` (slider bead).
- Palette: petrol blue, pearly cyan, deep blue, violet, soft magenta, pearly pink, champagne, amber. The film window
  (378 nm +/- 52 nm) was chosen with a hue check so that the ring contains no green and no saturated yellow; the angle
  dependence of the film is deliberately attenuated (`ThinFilm.ANGLE_STRENGTH = 0.15`, a visual choice, not physics).
- Layers per surface: Fresnel-weighted rim, film rings at three bevel depths, a thin primary specular line, a softer secondary
  lobe, an internal reflection on the opposite side, a small hotspot, a very slight cool/warm dispersion pair, and a faint
  optical-depth tint. Panels are discreet, keys gain strength with press/active state, primary actions are stronger, slider
  beads are the most polished. Highlights fade over four vertical bands instead of one hard cut.
- Animation: a single wall-clock-based clock (8 Hz, 96 s period) drives the light and the slow drift of the film colours for
  every surface; no per-component loops. It stops when the app is in the background. With "remove animations" the clock is
  fixed and the composition is static. The clock is read at draw time (no recomposition); glass is a separate layer from
  panel content, and the timeline canvases have their own layers, so a lighting tick does not re-record waveforms.
- Brushes are built once per size and reused; moving highlights and film colours are slid by translating static brushes, so a
  tick has minimal allocation (the glass reuses its Stroke objects and scratch buffers; the slider bead's strokes and the boxing of
  some State reads remain). Canvas only: no AGSL/RuntimeShader, no blur, so minSdk 26 needs no fallback.
- Not touched: audio/DSP/mixer/transport/recording/export/session code, the logo and its animation, waveform/track-name/
  playhead/selection colours, meters, typography, layout. `AeroBackground.kt` remains in the project, unused.
- Tests: `OpticsTest` (12 tests: film colours against an independent Python model, thickness/angle behaviour, palette without
  green or saturated yellow, closed loop, Schlick bounds, light path, tint, surface geometry, lobe, material tiers).
- Not verified: Gradle build (no Android SDK or plugins reachable here), the Compose files compile only against hand-written
  API stubs, no emulator/device run, no profiling; the preview images came from a Python model of the renderer, not from a
  screen capture. Look, strength and frame cost on the Galaxy A55 are still to be checked on the device.

## Liquid Glass redesign (UI only, no audio change; superseded in part by the optical system above)
- Restrained Liquid Glass: almost clear surfaces, hairline rim, small specular line, faint cool/warm corner fringe; the flowing
  iridescent lips, the 12 s reflection clock (33 ms loop) and the sweeping sheen are gone. `Aero.glass()` uses `drawWithCache` to reuse its
  brushes between draws (they depend only on the size) and takes `lit`/`press` as draw-time lambdas, so a press redraws the
  surface but recomposes nothing. Quiet keys by default, `prominent` for primary actions.
- Waveforms, track names, playhead and selection are neutral white/grey (`Aero.Wave`, `TrackName`, `Playhead`, `Selection*`);
  `Aero.trackColor`/`TrackColors` removed (no remaining user). Meters, loop band, mute/solo, errors and the logo are untouched.
- Layout: the engine selector moved from the engine panel to the header (navigation first); the status line is no longer a card
  and carries the version; the "n/7 tracks" label and the "TIMELINE" caption were redundant and removed.
- Timeline: the playhead and loop band are a separate canvas, so waveforms are no longer redrawn on every playback frame; the
  waveform pass reuses its Path and buffers instead of allocating them per draw.
- Reduced motion: new `LocalReducedMotion` makes press, lit, slider, fade, `LevelMeterBar` and `AeroProgress` updates instant.
- `AeroBackground.kt` remains in the project but is not used by the UI (nothing references it; the entry below that said it was
  deleted was inaccurate). Removed in this change: `Iridescence.at/cell`, `Spectrum`, `lipPath`.
- Not built here (no Android SDK / Gradle plugins reachable): compile and tests still to be run.

## 0.12.0 — v1.0.0 Stage B (workstation)
- New graphical workstation (neutral liquid glass on pure black): glass panels, tactile buttons, glossy sliders, segmented meters; the old terminal screen, its widgets and the light theme are gone. Logo and title unchanged.
- Session-based ViewModel: up to 7 tracks, per-track settings kept when switching tracks, import into the selected track, per-track processing from the track's PCM cache (no re-decode), Listen/Apply/New track, Eject, Remove, export of a track / the mix (offline mixer bounce) / the result.
- Playback of everything through the central `Mixer` + `MixPlayer` (the MediaPlayer path is gone); playhead from the frames actually heard; loop and selection to loop; Safo live still has its own output.
- Timeline: `PeakPyramid` (real min/max peaks at several resolutions), `TimelineMath` (zoom, pan, ruler in seconds), pinch/drag/tap/long-press gestures, stereo lanes, amplitude axis, loop band, selection.
- `RawPcmFileSource` can skip a header (plays rendered WAVs directly); `MixBounce`; `Meter` scale.
- Tests added: peak pyramid, timeline math, mix bounce, WAV-header PCM source, meter scale.
- Design change 2: clearer glass with flowing iridescent edge lips and sweeping sheen (animated reflections on panels and active buttons), Inter as the interface font (`inter_*.ttf` in `res/font`, licence in `third_party`), engine names white and upper-case.
- Design change: the perspective-grid background is gone (pure black), and the whole look is now neutral liquid glass (translucent white panels, rim light, specular sheen, no blue) with spring animations on buttons, slider knobs, meters, progress and panel content. `AeroBackground.kt` is no longer used (the file itself remains in the project).
- Fix (found by the first 0.12.0 build): `TruncatedPcmSource` was missing from `dsp/PcmSource.kt` (a script of mine that added `headerBytes` to `RawPcmFileSource` overwrote the rest of the file); restored with its own test file `TruncatedPcmSourceTest`.
- Not verified in a build or on a device.

## 0.11.0 — v1.0.0 Stage A (foundation)
- Fix: results of generators (Guglielmo) can be played, rewound and seeked with no imported audio; `[Original]` clears a generator-only result; `[Eject]` is enabled whenever there is a result.
- New `session` package: `SessionModel`/`TrackModel` (up to 7 independent tracks), `EngineCaps`, per-track `EngineSettings`, `TrackCache`.
- New `Mixer` (central block-based mix: sample-aligned tracks, gain/pan/mute/solo, offsets, resampling, loop, seek, meters, master gain, soft limiter) and `MixPlayer` (one thread, one AudioTrack). Not wired to the UI yet.
- Docs: `docs/AUDIT.md`, `docs/ARCHITECTURE.md`.
- Not verified in a build.

## 0.10.1
- Guglielmo chaos fixed (found by `chaosBendsTheBankOverTime`): the Lorenz source started near (1,1,1) with a warm-up measured in control steps (about 4 system time units at rate 1, almost none at low rates), so the trajectory was the same for every seed and moved little; `x/20` gave a standard deviation of about 0.4, i.e. +-1.2 semitones instead of the documented +-3. Now: `LorenzAttractor` (RK4, sub-steps of at most 0.005, seed-dependent start, 25 time units of warm-up so it is on the attractor, tanh-normalised outputs), control interval 32 samples. Measured in a prototype: spread 21-27 Hz -> 118-138 Hz, seeds decorrelated, x std 7.92 (theory 7.9).
- Tests: `LorenzTest` (determinism, seed variety, long-run statistics, step invariance, range); the chaos test now uses a spectral centroid over 17 windows and reports the measured values; added a seed-trajectory test.

## 0.10.0
- Guglielmo: noise/drone generator (resonant bank with stiffness stretch, micro-oscillator wall, Lorenz chaos, saturating feedback loop), no input audio needed; generative processing path in the ViewModel.
- `TermUi.kt`: coroutine imports added (the 0.9.0 compile fix, now in the source).
- Not verified in a build.

## 0.9.0
- Wagner: FDN reverb (RT60, size, damp, pre-delay, diffusion, mod, width, mix, tail) with the slicer/shuffler; `WagnerFx` is a streaming per-sample effect.
- Light theme (`[Light]`/`[Dark]`), remembered; system bar icons follow.
- Touch feedback only flashes (about 0.26 s) instead of staying highlighted.
- Portrait-only orientation.
- Not verified in a build.

## 0.8.1
- Heisenberg: `asym` distortion output now stays within +-1 after DC removal (0.9 headroom). 0.8.0 compiled; 98/99 tests passed.

## 0.8.0
- Heisenberg: delay (time, feedback, mix, ping-pong, tail, feedback low/high-pass, feedback pitch shift) and distortion (soft, hard, asym, fold, crush with bits/rate, drive, mix, level, pre/post), with the slicer/shuffler; `HeisenbergFx` is a streaming per-sample effect.
- Multitrack goal documented in the README (design only).
- Not verified in a build.

## 0.7.0
- UI: single static screen, modules extend sideways (pages/sub-pages, 3-column grid), fixed `.:[Export].:` bar, all text in English, no prose, `[Empty]`, `[Eject]`, logo beside the title; removed Logout, the bars above the version and the mini waveform.
- Logo: eased rotation (CCW slow with audio, CW while processing), loudness-reactive colours/tremor, whole dots as progress.
- Safo rebuilt as a streaming synth with Grainstorm-accurate parameters (deviation, rnd read, env cycles/phase, gliss, reverse, loop start/end/speed/modes, ENV shapes); real-time player (AudioTrack) with live parameter changes; precise loop sliders.
- `[Listen]`/`[Reintegrate]` above the player; reintegrate can be repeated forever, discarding the previous material.
- Not verified in a build.

## 0.6.1
- Safo: página GRANULATION com os controles do Grainstorm da The Secret Laboratory (GRAINSIZE, DENSITY, DEVIATION, RNDREAD, PANNING, ENV CYCLES, GRAINS, SILENCE, PITCH); módulos em páginas numeradas com `[<]` `[>]`.
- Novos parâmetros do motor: sizeDeviation, envCycles, burstGrains, burstSilence; RNDREAD vale em todos os modos.
- Referência corrigida no README (era Ijo Audio). Não verificado em build.

## 0.6.0
- Safo no estilo Grain Storm: módulos GRAIN/PITCH/SHAPE/TONE/MAGIC/VERB, move/scrub, spray, spread/jitter, decay/ramp/s&h, filtro, largura, Magic (5 efeitos), reverb com freeze; saída estéreo.
- Motores trocados com `[<]`/`[>]` ou deslize; sem contorno; brilho no nome ao processar.
- Sliders de 10 traços com valor digitável; linha de busca com tempo digitável; miniforma `.:i`.
- `[Preview]` e `[Reintegrate]`; logo com bolinhas inteiras e movimento individual.
- Não verificado em build.

## 0.5.0
- Safo: síntese granular (nuvem, probabilidade, campo vetorial), offline, com testes (SafoTest) e OfflinePlanner.
- Cindy removida; Vlad fundido ao Heisenberg. Nomes dos motores com cores do arco-íris e contorno branco.
- Logo menor e girando de verdade durante processamento; espaço vazio no lugar do nome de saída.
- Não verificado em build.

## 0.4.1
- Design: cabeçalho `K a d a v r a 𝆯`; tudo branco exceto logo, nome (7 cores), botões e sliders (vermelhos).
- Seleção: só o último botão/slider muda de cor (fade); cursor verde removido; waveform e gráfico da Cindy em branco.

## 0.4.0
- Cindy: analisador espectral FFT (janelas, pico/RMS/crest, eixo log/linear, peak-hold, instantâneo no playhead) com gráfico ASCII.
- Mose: equalizador de 6 bandas biquad, offline, com Picotador/Embaralhador opcional.
- OfflineRenderer genérico (Mouton e Mose); runner de processamento unificado no ViewModel.
- Testes: EqualizerTest, SpectrumAnalyzerTest. Não verificado em build.

## 0.3.0
- Interface de terminal (DejaVu Sans Mono), cabeçalho arco-íris, cursor de toque, nomes novos (Mouton etc.).
- Picotador + Embaralhador (Slicer, SlicedPcmSource) integrado ao Mouton; pré-escuta do resultado; miniforma de onda; linha de busca.
- Removido o visualizador ASCII multilinha e o painel antigo. Não verificado em build.

## docs
- README reescrito: rebranding dos motores (Mouton, Cindy, Mose, Wagner, Heisenberg, Vlad, Safo, Guglielmo, Velazquez), módulo Picotador/Embaralhador, princípios da interface terminal, roteiro por fases.

## 0.2.0
- Paulstretch end-to-end: STFT, planner de limites, renderer em 2 passes, WAV 16 bits, exportação SAF, cancelamento, painel com sliders ASCII, testes JVM.
- Não verificado em build (ver README).
## 0.1.0
- Fundação: tema OLED, logo de 12 pontos animada, tela inicial, importação SAF, decodificação em
  streaming para picos, visualizador ASCII iridescente, player, testes unitários da lógica pura.
- Não verificado em build (ver README).
