# Kadavra's evolution after 1.6 — assessment and plan

Written at 1.6.1 against the code, the tests and the documents as they are. It answers a request to make Sapphire the centre,
let the three studios talk through signals rather than files, share modulation everywhere, and deepen Sapphire, Lambda and
every Kadavra module. Each stage below is a version that builds, passes its tests on CI and is then tried on the Galaxy A55;
nothing is called done before that.

## 1. Where the project stands (from the code)

- **Sapphire** is a song of channels (`cindy/Notes.kt`: `SSong`, `SChannel.chain` of instrument links and effect slots,
  `SMaster`). `NotePlayer` renders the notes, the instruments, the channel effects and the master, live and offline with
  the same code.
- **Instruments**: the layer synth (`Layers.kt`, `LayerSynth.kt`: oscillators, WAV, SoundFont, PATCH, FM, pluck, wavetable,
  grain) with a fixed modulation matrix (`ModSource` × `ModDest`: 9 sources, 10 destinations) and MOTION (a DAHDSR and an
  LFO per target); the CINDY modular patch (`Defs.kt`: 26 modules with typed jacks — audio, control, gate, pitch) usable as
  a layer; the drum machine, the sampler, SoundFonts.
- **Kadavra's modules that run live** are `dsp/Processor` implementations used as effect slots (`InsertKind`, 16 kinds):
  Charon, Heisenberg, Wagner, the dynamics, chorus, pump, stutter, crusher, dynamic EQ, tape delay, convolver. **Offline
  only** (`Transform`): Mouton, Safo's offline render (a live Safo voice exists apart), Guglielmo, Velazquez, Slicer,
  Merge, Twilight's tools.
- **Lambda**: Field (a seeded mathematical field, heard, seen, exported as MP4) and Biology (an organism grown over a
  track) — both offline engines.
- **Control**: automation lanes, read at a control rate of 1024 frames. An effect's new settings are built as a whole new
  parameter object off the audio thread (`FxParamWorker`, 0.83) — right for slow automation, wrong for modulation
  (allocation, a block or more of delay, steps).

So the integration gap is three concrete missing pieces, not an abstract one:
1. **No real-time parameter path** into processors: a value can only arrive as a rebuilt object.
2. **No shared source**: modulation sources live inside the layer synth (per voice) and nowhere else.
3. **Lambda and the generators are offline**: they cannot be a source or an instrument while a song plays.

## 2. Judgement on the direction

**Follow as asked**
- Sapphire as the host where the three studios' tools meet; the studios stay usable alone.
- One modulation system shared by every studio, with several sources per parameter, depth, polarity, offset, curve,
  limits, smoothing and tempo sync, at voice, note, channel, device, bus and global scope.
- Typed ports and explicit adapters between domains, serialisation, offline = live.
- Heisenberg first among the modules, then each module deepened in its own direction.
- The needle (done in 1.6.1).

**Follow, but changed**
- *One graph for everything at once* — not recommended. Audio, control, events and images have different natural rates;
  running images or heavy FFTs at audio rate on a phone burns the battery and drops audio. The plan uses **three rates
  joined by explicit adapters**: audio (the output block), control (fixed sub-blocks of 64 frames, the same live and
  offline) and analysis (images, video, large FFTs, worker threads writing time-stamped control frames into lock-free
  buffers). Every domain still connects to every other through typed ports; it simply runs where it belongs.
- *Any parameter receives any source* — every parameter **declared modulatable**. Smooth scalars (a delay's time, a
  drive, a cutoff, a mix) take audio-rate or control-rate values; structural ones (an FFT size, an oversampling factor, a
  number of bands, a room's size that redesigns a network) are only automated, through the existing worker. Claiming the
  rest would mean clicks or allocation on the audio thread.
- *Video as a live source* — as **analysed tracks**: a video's motion, brightness, colour and edges turned into feature
  curves once (worker thread), aligned to the timeline, then read as sources. The same musical result, deterministic in
  an offline render, and a fraction of the battery of decoding frames while playing.
- *Kadavra's offline modules inside a live chain* — where the algorithm allows it. Mouton's extreme stretch looks far
  ahead and cannot be live; its live form is a freeze/smear insert. Slicer, Merge and Twilight are editing tools: in
  Sapphire they become clip processors (render in place, undoable), not chain modules.
- *MPE* — after the voice architecture: on a phone it arrives only through USB MIDI; per-note expression already exists
  (bends, slides, vibrato) and will be the same per-note modulation scope.
- *Physical modelling, modal, resonators* — a few strong models (modal bank, waveguide string and tube, membrane, plate)
  done well and measured, not a catalogue.

**Not now**
- A free patch-cable canvas for the whole song on a phone screen: on a 6.6" screen it becomes the disorganised wall of
  controls the request warns against. Connections are edited from the parameter (a ring on the control, a short list of
  its sources) and from the source (where it goes); CINDY's patch keeps its cables for those who want them.

**Risks**
- CPU and heat on the A55: every new source and model gets a measured cost in the Bench, a budget, and a test that the
  audio thread allocates nothing.
- Sound of old songs: every migration (the layer synth's matrix into the shared one, for instance) is tested sample for
  sample against the old engine, as in 0.30.
- Size of the work: the stages are ordered so that each one is useful on its own.

## 3. The shared layer (`com.kadavra.signal`)

- **Types**: audio, control (normalised −1..1 or 0..1), gate, pitch, event, spectrum (bands or centroid/flux/flatness),
  vector/matrix, field. A port is a name, a type and a rate.
- **Adapters** (explicit, each a small tested class): audio → control (envelope follower peak/RMS, loudness, transient,
  spectral centroid/flux/flatness, pitch), control → audio (ramp), event → gate, gate → envelope, image features →
  control (with an explicit map from spatial frequency, luminance, hue, edges or motion to a parameter range — never an
  implicit "spatial frequency = sound frequency"), vector/matrix → several controls.
- **Sources** step once per control block in a fixed order: LFO, random and sample-and-hold, envelopes, followers and
  analysers, sequencers, Lambda expressions (compiled once off the audio thread into an allocation-free program),
  chaotic systems (Lorenz, Rössler, Chua, Hénon, logistic), cellular automata, image/video feature curves.
- **Routes**: source → parameter id, with depth, polarity, offset, curve, range, smoothing and sync. Routes on one
  parameter sum in its normalised range and are mapped by its `ParamSpec`.
- **Processors**: a `Modulatable` contract — the processor lists its modulatable parameters and takes a normalised value
  per parameter per control block, without allocating, smoothing it itself.
- **Data**: routes stored with the channel, the effect slot and the master; versioned; older songs open with none.
- **Time**: control blocks counted from the song's start, so a live play and an offline render give the same samples
  (tested).

## 4. Stages

| Stage | Version | What | How it is checked |
|---|---|---|---|
| 0 | 1.6.1 | The needle: views stay where they are left; Follow a kept choice of each | JVM tests; CI; A55 |
| 1 | 1.7 | Signal core: routes, sources (LFO, random, drift; level, transients, brightness), smoothing, `Modulatable` on Heisenberg, Chorus, Crusher, Tape delay, Pump; the MOD tab. **1.7.0 written**; Charon and Wagner (their filters and network redesigned per block) move to 1.8 | allocation-free and live = offline tests; sound tests; Bench cost; CI; A55 |
| 2 | 1.8 | Sapphire as host. **1.8.0 written**: another channel's level, attacks or brightness as a source (the feature sidechain), Charon (each band's frequency, boost, Q; the output — sections recalculated in place) and Wagner (decay, damping, diffusion, movement, width, mix, early/late) moved, the moved controls marked ∿. **1.8.1 written**: a channel's modulators (a Modulators box), shared by its effects and moving its volume (tremolo, duck) and pan. **1.8.2 written**: the master's modulators (shared by its effects, lowering its volume, hearing the mix or a channel) and live rings on the moved sliders. Stage 2 done in code | as above; old songs identical |
| 3 | 1.9 | Voice scope. **Changed (1.9.0)**: the layer synth's matrix is not moved onto the shared routes — it already runs per voice, cheaply, and moving it risks every old patch's sound for nothing the player hears. Instead the matrix reads the channel's modulators (MOD1..MOD4: an LFO, a drift, another channel's level, attacks or brightness) — the bridge the request asked for. **1.9.1 written**: duophonic and paraphonic modes. **1.9.2 written**: MPE input (each note's bend and pressure), plain pitch bend and aftertouch. **1.15.0 written**: per-note sources — each note's pressure and timbre (MPE's CC 74) in the layer synth's routes (each note's random already was). | old sounds identical (tested); a route reading a modulator heard |
| 4 | 1.10 | Lambda live: expression sources, chaos and automata, Field as a streaming instrument and source, image and video feature curves with explicit maps. **1.10.0 written**: Equation (a formula of t, p, b, x, r, compiled once into an allocation-free program), Chaos (Lorenz, ρ 14..34), Automaton (16 cells, Wolfram rules) as sources for every modulation. **1.10.1 written**: Field as a source (the seed's field read along its path once a cycle; the module's own sound unchanged, hashed). **1.10.2 written**: Field as an instrument — the seed's field as a wavetable (cycles round a circle, at moments of its time), swept slowly under the keys, so every synth feature (envelopes, filter, matrix, MOD1–4, MPE) applies; a new seed on any wavetable layer. Chosen over a separate engine: the layer synth is tested and allocation-free, and the field's timbre is what an instrument needs. **1.10.3 written**: image and video feature curves (brightness, motion, saturation, hue, red, green, blue, detail, height; as measured or stretched, then the route's depth, offset and curve: the explicit map) played as a Curve source. **Stage 4 done.** | determinism and cost tests |
| 5 | 1.11 | Synthesis: additive, phase distortion, wavefolding, a 4-operator FM matrix, modal and waveguide models; band-limiting checked by spectrum tests. **1.11.0 written**: phase distortion (saw, pulse, resonant) and a wavefolder (with symmetry) as layer sources, their reach capped by the pitch; aliasing under −50 dB up to G7 by spectrum. **1.11.1 written**: additive (up to 32 phasor partials: tilt, odd/even, stretch, the highs fading; loudness kept; none above Nyquist). **1.11.2 written**: four-operator FM (eight algorithms, each operator's ratio, level, detune and envelope, operator 4's feedback); each connection whose first sideband would pass Nyquist is cut and the depths scaled together until every carrier fits (Carson): aliases under −45 dB up to C7. **1.11.3 written**: modal (a struck body's modes as two-pole resonators: bar, marimba, bell, plate, drum, glass, string; ring, damping, mallet hardness, strike position; none past Nyquist). **1.11.4 written**: digital waveguides — a reed blown into a tube (clarinet-like) and a bowed string (at twice the rate, a half-band filter back down; its loss follows the note; the controls span the region where it keeps to its note), the end filters' phase delay taken off the lines so both play in tune. **Stage 5 done.** | aliasing and stability tests |
| 6 | 1.12+ | Module by module, Heisenberg first: feedback matrix, multitap, frequency shifter, multiband distortion, spectral and granular delay, curves from Lambda; then Wagner, Charon, Safo as a live insert, Mouton's freeze insert, Guglielmo as a live source, Velazquez as a source. **1.12.0 written**: Heisenberg's loop gets a frequency shifter (a Hilbert pair: every repeat moved by Hz) and diffusion (four all-passes), and tap patterns (even, rush, drag, swing); off, it sounds exactly as before (hashed). **1.12.1 written**: Heisenberg's multiband distortion (Linkwitz–Riley split, flat when summed; each band its own drive and oversampler). **1.12.2 written**: a granular delay (grains of the line, pitched, scattered, backwards; feedback makes grains of grains). **1.12.3 written**: a spectral delay (513 STFT bands each delayed and fed back on its own, tilted over log frequency, scattered; memory made off the audio thread, up to 2 s). Heisenberg's part done. **1.13.0 written**: Wagner's shimmer (the tail pitched back into itself), a gate, the tail's low and high cut; off, it sounds exactly as before (hashed). **1.13.1 written**: Charon's dynamic bands (a bell's, shelf's or tilt's boost following its own level over a threshold, set every 32 frames in place). **1.13.2 written**: Safo as a live insert (grains of the last 4 s that came in: back, spray, pitch ± spread, reverse, pan, feedback, freeze). **1.13.3 written**: Mouton's live form (a spectral freeze and smear: bands held with their own pitch, trailed, their phases scattered into the Extreme mode's wash). **1.13.4 written**: Guglielmo as a live source (an instrument: each note its own resonant bank on its partials, its wall of detuned oscillators, its chaos). **1.13.5 written**: Velazquez as a source (a picture as a wavetable: each strip a cycle, its light the harmonics, swept left to right). Stage 6 done. **Next**: stage 7 | per module |
| 7 | along | CPU, heat, memory, recovery, audio quality on the A55. **1.14.0 written**: the layer synth's sources split out of its one routine (it had passed the JIT's size limit and ran interpreted on the JVM; the same sound, hashed; 6–30× faster there), a test against methods too big to compile on the audio path, 13 new live bench cases. **1.14.1 written**: the oversampler's half-band filters (no remainder per tap, only the taps that meet a sample; Heisenberg's 4× multiband 2.6× faster), 2^x without `Math.scalb`, CINDY's modulated filter without a pow per sample — all hashed. **1.15.1 written**: a warm-up at launch (every effect, layer and CINDY example played on copies at the lowest priority, so the code is compiled before it is first played; the bench's slowest block after the first second). **1.16.4 written**: the A55's first report (docs/BENCHMARK_A55.md) — a performance hint (ADPF) for the audio threads, a fast (not debuggable) test APK on every build, the diagnostic naming the build. **The fast APK on the A55** (docs/BENCHMARK_A55.md): no underruns in ten minutes, the heavy cases 10–11× real time (debug: 1.4–2×), the real-time load ≈ 20 % of the budget — the build was the cost. **1.17.0 written**: the module panels with everything in sight (no Show more, no ‹ 1/2 ›: tabs in lines, groups one under the other) and envelopes drawn as they sound (no false delay, every stage seen, its time under it), beside their controls. **1.17.1**: the piano roll's keys played, a new note's velocity kept, the landscape mixer's neutral tone, the islands' mixer beside a channel's list. **1.17.2**: a Sapphire song no longer stops at Kadavra's markers (the A55 report: "the needle stops near 11"), the needle on the bar numbers, a tap outside lets a block go, the landscape keyboard folds and comes with effects. **1.18.0 (freezing and closing with many channels and effects)**: reproduced here (16 channels × 4 effects: 86 ms on the screen's thread per edit, 250 MB with 64); songs prepared in the background and only what changed (0.4 ms), channels on several cores, silent effects at rest, memory asked for before it is taken, Android's reason for closing kept; and the arpeggiator grown (16 orders, step pattern, even hits, live on the keys). **Next**: the user's own sessions on the fast APK | Bench, device walk, the user's tests |

## 5. Openings not in the request

- **Feature sidechain**: any channel's loudness, centroid or transients driving any other channel — the mix reacting to
  itself without a single extra file.
- **Bake**: a modulation recorded into an automation lane, to edit it by hand afterwards. **1.16.0 written** (an effect's MOD tab → Bake; every modulation target can have a lane).
- **Seeds everywhere**: every random and chaotic source seeded, so a render is repeatable and a "variations" key can
  offer several takes of the same patch. **1.16.1 written** (the song's TAKE: every seed of the song moved together, reversible).
- **Image as a score**: Velazquez's STEP and HARMONY readings writing notes into a Sapphire block (the event domain),
  not only audio. **1.16.2 written** (the Tracker's Picture… → Steps or Chords, a new block).
- **Biology as a modulator**: the organism's senses (energy, brightness, activity) as sources that drift with the mix. **1.16.3 written** (the Organism source: a sense against what it has heard lately, a slow mood, a breath).
