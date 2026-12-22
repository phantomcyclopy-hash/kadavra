# Kadavra (v1.18.0)

Android audio workstation (Kotlin + Jetpack Compose) with a terminal-style, all-text interface.
Application ID `com.kadavra` · minSdk 26 · target Galaxy A55.

© 2026 Numinal. All rights reserved — see [LICENSE](LICENSE); the fonts and sounds by others keep their own licences
(listed there and in the app: ⚙ → About).

## Status (honest)
- **v0.53.0**: a bank of sounds in the app (SoundFonts, samples, kept instruments, for every song); the SoundFont module
  remade (preset browser with search, custom envelope, tuning, filter, level, voices).
- **v1.18.0**: Many channels and effects without freezing (songs prepared in the background, several cores, resting effects); a deep arpeggiator, live on the keys.
- **v1.17.2**: Songs play to their end; the needle on the bar numbers; the landscape keyboard folds and comes with effects.
- **v1.17.1**: The piano roll's keys played; velocity kept for new notes; the landscape mixer's neutral tone.
- **v1.17.0**: Modules with everything in sight; envelopes and LFOs drawn as they sound, beside their controls.
- **v1.16.4**: Stage 7: a performance hint for the audio threads, and a fast test APK.
- **v1.16.3**: Biology's senses as a modulation source.
- **v1.16.2**: A picture as a score: notes from Velazquez's readings.
- **v1.16.1**: Takes: the same song performed anew.
- **v1.16.0**: Bake a modulation into an automation row.
- **v1.15.1**: Stage 7: the audio code compiled before it is first played.
- **v1.15.0**: Per-note pressure and timbre (MPE) as modulation sources.
- **v1.14.1**: Stage 7: oversampling, exp2 and the modular filter, faster.
- **v1.14.0**: Stage 7: the layer synth's sources compiled, up to 30× faster.
- **v1.13.5**: Velazquez as a wavetable instrument.
- **v1.13.4**: Guglielmo as a live instrument.
- **v1.13.3**: Mouton's live spectral freeze.
- **v1.13.2**: Safo as a live granular insert.
- **v1.13.1**: Charon: dynamic EQ bands.
- **v1.13.0**: Wagner: shimmer, gated reverb, tail cuts.
- **v1.12.3**: Heisenberg: spectral delay.
- **v1.12.2**: Heisenberg: granular delay.
- **v1.12.1**: Heisenberg: multiband distortion.
- **v1.12.0**: Heisenberg: frequency-shifted and diffused repeats, tap patterns.
- **v1.11.4**: Waveguide physical models: blown reed, bowed string.
- **v1.11.3**: Modal synthesis: struck bars, bells, plates, drums, glass.
- **v1.11.2**: Four-operator FM: eight algorithms, per-operator envelopes, feedback.
- **v1.11.1**: Additive synthesis: 32 partials, tilt, odd/even, stretch, fading highs.
- **v1.11.0**: Phase distortion and wavefolding synthesis, band-limited.
- **v1.10.3**: Curves read from images and videos (brightness, motion, colour, detail) as modulation sources.
- **v1.10.2**: Field as an instrument: a seed's field as a streaming wavetable.
- **v1.10.1**: Lambda's Field as a modulation source.
- **v1.10.0**: Equation, Chaos and Automaton modulation sources (a formula you write, Lorenz's chaos, cellular automata).
- **v1.9.2**: MPE in (each note's bend and pressure); pitch wheel and aftertouch from any MIDI keyboard.
- **v1.9.1**: duophonic and paraphonic voice modes for the synths.
- **v1.9.0**: the synth's modulation routes read the channel's modulators (modulator 1..4).
- **v1.8.2**: the master's modulators; live rings on moved sliders.
- **v1.8.1**: a channel's modulators: shared by its effects, moving its volume (tremolo, duck) and pan.
- **v1.8.0**: one channel's level, attacks or brightness moving another's effect (the feature sidechain); Charon's bands and Wagner moved; moved controls marked ∿.
- **v1.7.0**: modulation, stage 1: an effect's MOD tab — LFO, random, drift, or the level, attacks or brightness of the sound coming in move Heisenberg, Chorus, Crusher, Tape delay and Pump while they play.
- **v1.6.1**: the Tracker and the piano roll stay where you leave them (Follow off by default, a kept choice of each); a fitted roll no longer rescales while you write.
- **v1.6.0**: all rights reserved to Numinal (LICENSE, ⚙ → About with the fonts' and sounds' credits); no word about the price; the Tracker left to right by default.
- **v1.5.9**: the app's ID spelled right — com.kadavra — before it reaches Google Play.
- **v1.5.8**: every text on screen translated (what each addable module does, messages, history steps, meters, export checks), and the dB numbers beside the waveform lined up.
- **v1.5.7**: ready for Google Play: Android 16 as the target, the signed app bundle from the release workflow, and the store's icon, feature graphic and screenshots.
- **v1.5.6**: five themes — Kadavra, Negative, White, Celeste and Dorfic (the last three keep the colours) — the light of every touch on the keys, softer sliders, and animations that can be turned off.
- **v1.5.5**: What to do translated, the screen turning with the phone by default, a Safe area page (margins, the camera's hole, the app's size, the corners' rounding), and dark grey and light themes.
- **v1.5.4**: eleven languages (French, Russian, Chinese, Korean, Hindi, Bengali, Arabic and Urdu added) with the manual in each, Portuguese reworded as it is spoken, the mixers' channels fading softly under the row above.
- **v1.5.3**: no more gaps while looping, Japanese and full translations of every setting, small lists instead of keys that go round, the gear by pages, windows over windows blurred.
- **v1.5.2**: no stutter at play (the output starts with the buffer the phone needs and remembers it), a look-ahead master limiter (nothing reaches the clip), meters that fall at a stop, a studio that rests when silent.
- **v1.5.1**: the window from edge to edge, header rows that never slide, Kadavra and Lambda places on their own time without M, Sapphire's channel header lined up, the keyboard only with an instrument open.
- **v1.5.0**: the landscape window tidied (status beside the logo, a full-height mixer, aligned rows, Import/Eject, compact channel header, centred sheets), a limiter on the master, a deeper buffer, a lighter synth, sliders and redraws.
- **v1.4.0**: the landscape window (Islands optional), the mixer on its side, Portuguese and Spanish, the slide's dot up and down, the vibrato's attack.
- **v1.3.0**: slides and vibrato drawn on notes (with connected glides), two-tap delete, paste where held, envelope/LFO pictures on deep blue, full screen.
- **v1.2.0**: one module at a time over the studio, LFOs under the envelope and filter, Sapphire's mixer like Kadavra's, the gear on Sapphire's bar, tap-to-act notes and paste marks, pencil-optional automation, landscape.
- **v1.1.0**: each studio plays and exports on its own; a gear everywhere (export, scrub, settings, diagnostics); Process applies by itself; What to do behind the ?; Jobs dot; Sapphire's keyboard in the mixer, envelope and LFO pictures, visible colours.
- **v1.0.0**: the first complete version, for approval on the phone (not published): the 0.99 line gathered — .kdv songs, low-latency output, pro dynamics and effects, sidechain, note tools, more instruments and kits.
- **v0.99.5**: dynamic EQ, tape delay, real-time convolution reverb on Kadavra's own spaces; Wagner rooms Studio, Spring, Vast.
- **v0.99.4**: twelve new instrument presets, three drum kits (Lo-fi, Trap, Techno; Boom and Punch renamed), SoundFont VARIATION.
- **v0.99.3**: multiband compressor, de-esser and transient shaper; sidechain between Sapphire channels; the piano roll's More edits (quantize %, swing, humanize, velocity, reverse, invert, strum).
- **v0.99.2**: TalkBack names and plays every key of a channel's keyboard; bigger Undo/Redo/?; Sapphire's screen code split in four.
- **v0.99.1**: low-latency output (blocks of the phone's bursts, a buffer that grows only after underruns); Steady output for phones that click.
- **v0.99.0**: .kdv song files in Documents/Kadavra/Projects (folders, import and export of many at once, with or without audio; sounds found on the phone); sample banks are any folders you choose.
- **v0.98.0**: the microphone in the transport, monitoring as a signal icon; Loop returns at the last bar's end without gaps; soft-edged sheet blur; no All key.
- **v0.97.0**: Lambda's audiovisual export — the Field as an MP4 (the field moving, the point its sound reads, and its sound).
- **v0.96.0**: Kadavra Console Bank 3 — Bank 2 plus 56 synthesized presets in six families (Experimental, Breakcore, Hyperpop, Dreamcore, Console era, Nostalgia) and four kits.
- **v0.95.0**: Export sheet in Kadavra and Lambda; each studio's master balance; the mixer's blurred edge; gain, pan and volume in channel heads.
- **v0.94.0**: Sapphire's wavetable (frames drawn by hand or built from harmonics, morphed, band-limited) and granular sources.
- **v0.93.0**: Lambda's Field (a seed's mathematical field, heard and seen; free or to the tempo, on the grid) and Biology (a sound organism grown over the selected track).
- **v0.92.0**: Sapphire's projects as folders on the phone (save, open, rename, colour, saving themselves); audio clips up to twenty minutes, read from storage as they play.
- **v0.91.0**: studio keys under the header (KADAVRA · SAPPHIRE · LAMBDA over their colours); Sapphire's mixer with up to 64 channels, M and S, Mute all / Reset, the selected channel's volume or the master's; per-channel gain; every pan centred.
- **v0.90.0**: the header fixed (Kadavra · Sapphire · Lambda); each studio with its own seven places (the mixer's 1–7) and its own mix (M); one Export… (to the phone, Sapphire or a sample bank); older projects open with each track in its studio.
- **v0.89.0**: Sapphire's General (the gear) with one Export (song, channels or MIDI; to the phone, Kadavra or a sample bank; WAV 16/24/32f) and Import; sample banks as named, coloured folders on the phone; +'s by the channels; drags that carry the view; clean audio waveforms.
- **v0.88.0**: the oscillator in motion — MOTION gives volume, cutoff, resonance, pitch, pan, pulse width and the new resonator their own DAHDSR envelope and LFO, drawn live; + Wave (three more waves per layer); a tuned resonator; + Layer; drift and ramp LFOs.
- **v0.87.0**: a new song starts with no channels (the Tracker's + adds them); the master works as a channel; the view follows the needle only while playing; brief channel names; labels on one line.
- **v0.86.0**: the master's volume in its own column's blocks; round frosted S and M (no ▶); marked blocks copied, pasted and deleted together.
- **v0.85.0**: the master's automation in blocks (rows beside its column); a channel's column is all its blocks (volume automated in a row); Add forward/backward; a note's options only on hold or for a group.
- **v0.84.0**: the master as the Tracker's first column; blocks marked together and moved as one; silent drawing while playing, one guide note when stopped; Loop back right after the last block; no top fade down.
- **v0.83.0**: effect-parameter automation applied off the audio thread (B9); Wagner's shelves and Heisenberg's oversampling change in place.
- **v0.82.0**: Kadavra Console Bank 2 — velocity layers (piano four), recorded strings, brass and woodwinds (VSCO 2 CE, CC0), a Telephone that rings, Upright Piano, Spiccato Strings, Console Chirp; unchanged programs identical to Bank 1 at full velocity.
- **v0.81.0**: Forward / Loop playback; Tracker heads with S, M, ▶ and the scope below; no fade at the start across; drag a selection's box in the piano roll.
- **v0.80.0**: the Console Bank inventoried and measured, quality criteria and three families planned (`docs/CONSOLE_BANK.md`); F10 consolidated.
- **v0.79.1**: the channel keyboard folds to a remembered bar; status messages without instructions.
- **v0.79.0**: no late allocation on the audio thread (metronome, effect automation); the diagnostic measures output latency.
- **v0.78.0**: Sapphire — one length control for several notes, Undo/Redo on every screen, a multitouch keyboard on each channel.
- **v0.77.0**: the waveform is the editing surface — select a region by long press, drag its edges and fade handles, move it; selection handles; keys by context.
- **v0.76.0**: the master plan re-audited against the code (phase F10: the core experience); documents only.
- **v0.75.0**: the boot no longer crashes or stutters (light layers made ahead, starts when the app is calm); no tip messages, help behind the ?.
- **v0.74.1**: the pearls' light is made once and stamped (the turning logo is fast again).
- **v0.74.0**: the logo's dots are faintly pearly (no shadows), in the boot and in every logo animation.
- **v0.73.0**: the boot's dots shine (a halo and a glossy reflection that fade) and gather without extra turns.
- **v0.72.0**: the boot's dots circle in around the logo, faster and faster, and settle with a very light recoil.
- **v0.71.0**: the boot under a second — plumper, smoother, each dot alive on its own.
- **v0.70.0**: a softer boot — plumper dots, a calm turn, shrinking to the logo, a blur behind that dissolves.
- **v0.69.0**: the boot is the logo — its dots fly in from all around on the sound's hit, spin into a ring and land
  at the top left, timed by the sound's wave.
- **v0.68.0**: the boot sound once the app has loaded, its wave drawn as it plays and opening onto the screen.
- **v0.67.0**: the boot sound — Kadavra's sound when the app opens (Manual → Boot sound to turn it off).
- **v0.66.0**: the Tracker across — time left to right, channels in rows (⇅ Down / ⇆ Across, remembered).
- **v0.65.0**: deeper modules, no presets — a plucked-string module (Karplus–Strong), a formant (vowel) filter and drive
  on every synth module; + Add offers modules only.
- **v0.64.0**: automation channels as wide as a channel, drawn with the finger as connected lines (never steps), the
  default value marked by a translucent line.
- **v0.63.0**: the Kadavra Console Bank — the app's own SoundFont (128 General MIDI instruments, bossa nova and
  Frutiger Aero voices, Console/Bossa/Aero kits), and Bossa and Aero kits in the drum machine. Credits: piano,
  Salamander Grand Piano V3 by Alexander Holm (CC-BY 3.0); mallets, harp, harpsichord, sax, kalimba, percussion, VCSL (CC0).
- **v0.62.0**: synthwave — an FM synth, 7-voice supersaw, new presets, Chorus and Pump effects.
- **v0.61.0**: SF3, and SFZ / DecentSampler libraries (.zip, .dslibrary) imported as SoundFonts.
- **v0.60.0**: audio channels in Sapphire — record or import audio as clips (tape or warped to the tempo, pitch,
  gain, fades, reverse, loop) with effects and automation.
- **v0.59.0**: breakcore — breaks sliced onto the pads (tuned to the tempo, their order as steps), backwards steps,
  ratchets on any note, and the Stutter (beat repeat) and Crusher effects.
- **v0.58.0**: a drum machine in Sapphire — 16 pads of synthesized 808/909-style drums or samples, kits, choke groups,
  and a step grid with velocity, chance, swing and ratchet rolls.
- **v0.57.1**: the long-press description readable (dark card over a blurred, darkened panel).
- **v0.57.0**: nothing squeezed into a thin line — module controls scroll at their natural height, Process/Preview keep
  theirs, the screen scrolls before the panels shrink below their least room; a slider's value floats above everything
  with "(fine)" inside; Show more under each module's main controls replaces the Simple/Full choice.
- **v0.56.0**: a full diagnostic on the phone (Bench): sound check against the tests' reference, engines with their
  slowest blocks, silent real-time playback (underruns, blocks, heat, thermal status, memory), a report to send.
- **v0.55.0**: tested on an Android emulator at every change (screens, steps, evidence published as a branch); Sapphire
  idle when silent (battery); a Light effects option.
- **v0.54.0**: the sampler remade — any audio file or a track as a sample; keep a moment of it, loop with crossfade,
  fades, reverse, normalize, find its note, slices on the keys, one-shot or held, fixed or tracked pitch.
- **v0.52.0**: Sapphire channels start empty and are chains of independent modules (instruments and effects in the order
  of the sound; copy, paste, duplicate); the channel's name in glass letters.
- **v0.51.0** (F9.3, F9.2): every build checks Android-version compatibility (lint NewApi) — it found and this version
  fixes a crash at start on Android 8.0/8.1; stress tests of the largest sessions run on every build.
- **v0.50.0** (F9.5): ready to release — release builds signed only with your own key (never in the repository), a
  `release` workflow that builds and verifies them, `docs/RELEASE.md`, `PRIVACY.md` (Kadavra collects nothing) and store
  texts. Still to choose: the project's licence (needed for F-Droid).
- **v0.49.0** (F9.6, F9.4): Simple or Full view per module (Show more since 0.57.0), a welcome, Tasks ("what do you want to do?"), long-press help,
  an in-app manual (also `docs/MANUAL.md`, and in eleven more languages in `docs/manual/`), text contrast checked, TalkBack descriptions for the Tracker and piano roll.
- **v0.48.0** (F9.8): the Tracker's and piano roll's edges dissolve (fade and blur) instead of cutting; nothing drawn
  escapes their frames; the channel's name in relief; sliders reset by double tap and show their value large while
  dragged; boxes fold and lift with short springs.
- **v0.47.0** (F9.7): Sapphire's channel screen rebuilt — it starts empty; one "+ Add" with sections and search for
  instruments, note effects and effects; modules as boxes in signal order with section tabs, folding and drag to reorder.
- **v0.46.0** (F8.2, F8.5; F8 complete): Opus export (Android 10+, tags, exact length, decoded back and measured) and a
  mastering chain on export (Charon EQ, three-band glue, true-peak limiter, loudness target reached by measuring).
- **v0.45.0** (F8.1, F8.3, F8.4): export as WAV or **FLAC** (Kadavra's own lossless encoder, checked by decoding back),
  at the session rate or 44.1/48/96 kHz, TPDF / shaped / no dither, stereo or mono, with tags (WAV INFO + BWF, FLAC
  comments).
- **v0.44.0** (F7.1–F7.2, F8.6): the master's meters (LUFS M/S/I, range, true peak, peak hold, RMS, correlation,
  goniometer, spectrum with hold, waterfall) and a check after each export (measured, read back and compared).
- **v0.43.0**: Sapphire's automation rows beside each channel (a wheel to choose, blocks drawn 0–100 %), velocity and pitch
  automation, and the Sapphire views drawing the play position without recomposing.
- **v0.42.0**: the work view plays only the selected track; the overview shows and plays every track, with regions moved
  and resized by touch (snapping across tracks) and the master M (live modules, export, the mix onto a track).
- **v0.41.0**: real liquid glass (refraction, dispersion, live rim reflections, no tint) for everything that floats, in all
  three sessions; 120 Hz and drawing straight from the finger for the EQ curve, sliders, playhead and scrubbing; the EQ's
  labels inside the frame; the piano roll sounding each pitch while notes are dragged and drawing notes at the last length.
- **v0.40.0** (F6.8–F6.9, F6 complete): SLICER cuts at attacks, silences, the beat grid or by hand on the wave, divides,
  edits each slice (level, mute, flip, delete, repeat) and exports the slices as exact WAVs; MERGE takes up to seven tracks
  with weight, level, pan and chance per source, fade shapes, piece envelopes and duration sync.
- **v0.39.0** (F6.5–F6.7): SAFO with per-grain filters, quantise, probability, LFO/envelope modulation, two layers,
  presets and a performance pad; GUGLIELMO with noise colours, four chaotic systems, random walks, struck strings, bells
  and metal; VELAZQUEZ reading photos upright, with a mapping table, resolution, feature maps, histograms and regions.
- **v0.38.0** (F6.2–F6.4): WAGNER with rooms, early reflections, band decay, freeze, ducking, reverse and offline
  convolution; HEISENBERG with tempo sync, taps, per-side feedback, modulation, freeze and 2×/4× oversampling; MOUTON's
  vocoder mode (attacks kept, FFT/overlap/window, smear, freeze, pitch) beside Paulstretch.
- **v0.37.0** (F6.1): CHARON is a parametric equaliser — eight bands of eight types with slopes up to 48 dB/oct, a curve
  with draggable points over a live analyser, Stereo / Left-Right / Mid-Side, solo, A/B, presets, as module and as insert.
- **v0.36.0**: Sapphire on a grid that follows the zoom (or a fixed size); pills by the selected notes and blocks, a quick
  menu on empty places; the needle on the piano roll's ruler; notes and keys heard as they are touched; blocks that double
  and shrink back; scale sheet with darker rows outside it; Solo by Record, rewind to the block or (twice) to the start;
  BPM · metre · metronome; a split stereo scope; frosted, rounded overlays.
- **v0.35.0**: audio scrubbing on the playhead (varispeed forwards and backwards, freeze by grain or spectrum); video
  imported with its audio, following every edit (stretch, Slicer, regions), shown small or large with the spectrum, and
  exported as MP4 with the track's or the mix's sound.
- **v0.34.0**: Sapphire in blocks — the Tracker shows the whole song with each channel's blocks (made, moved, repeated,
  stretched in proportion, copied), the piano roll and the automation (drawn like it) of a block, channel and master
  screens of modules with ≡ menus, name and colour wheel, Solo looping a block, notes heard through the channel, lists
  instead of cycling keys.
- **v0.33.0**: Sapphire's studio — the whole work area in four scopes (/pattern, /channels, /general, /master); notes as
  coloured blocks over their length with white L/R scopes and vertical automation strips; the piano roll as the note
  editor (pinch zoom on each axis, duration dot, marking, proportional stretch, snap to scale, legato, octave copies); a
  channel rack with reorderable modules and four-effect chains; the song's own tempo and tempo curve; Sapphire's own
  master with automation; the track receives only the audio Sapphire exports into it.
- **v0.32.0**: Sapphire's editors — tracker with chords and per-channel scopes, piano roll, curve editor, arrangement of
  clips, NOTE/CHANNEL pages, and the SOUND page (synthesis editor of layered instruments, seven sections).
- **v0.31.0**: Sapphire block A — layered instruments (oscillators, WAV, SoundFont, patch; envelopes, filter, LFOs,
  modulation matrix; per-note bend), WAV import, arpeggiator, scales with lock, two effects per channel, automation of
  instrument parameters in the engine, render of a single channel.
- **v0.30.0**: Sapphire plays **notes as events** (length, velocity, gate, fine, pan, probability, delay, pedal, curves,
  chords, clips). 0.28 tracker songs are converted note for note and sound the same (tested against the old engine). The
  grid still edits the old cells until the new tracker (S5).
- **v0.29.0**: three sessions in one project, chosen by the selected track's type: **Kadavra** (audio, 8 modules),
  **Lambda** (blue; Velazquez and Guglielmo) and **Sapphire** (red; the former CINDY: tracker, modular synth, SoundFonts).
  "+" asks the type. Tempo, metre, grid and click live in Sapphire only; Kadavra moves regions by time steps with a magnet.
- **v0.28.1**: tracker crash fixed; the module panel and the view share the height (Expand for more panel); compact
  one-line controls; fine control further from the slider, with an extra-fine level.
- **v0.28.0**: CINDY gets a **tracker** (OpenMPT-style patterns, 7–16 channels, IT effects) shown in the timeline's place,
  **SoundFont (.sf2)** instruments next to CINDY patches, an **expandable** waveform/spectrogram/tracker view (⤢), and a
  tidier rack. Not on the phone yet.
- **v0.27.0** (phase F5 complete): **CINDY**, modular synthesis, the 11th module (`docs/CINDY.md`): instruments built from
  26 modules connected by two taps in a rack, played live on instrument tracks (keyboard, MIDI, recorded notes,
  sequencers, arpeggiator), polyphonic with unison and portamento, through the track's inserts and buses, rendered offline
  exactly as heard; four example patches and presets in the session. Not on the phone yet.
- **v0.26.1**: build fix of 0.26.0 (a unit test used a desktop-Java API that the Android test classpath lacks).
- **v0.26.0** (phase F4 complete): **routing and automation** (MIXER → **Routing**): up to 4 inserts per track, bus and
  master (CHARON, HEISENBERG, WAGNER, Compressor, Gate, Limiter) with bypass, order and mix; up to 4 buses; sends pre/post;
  sidechain key for Compressor and Gate; automation lanes (gain, pan, bus and master gain, insert mix, dynamics thresholds)
  with OFF/READ/WRITE/LATCH/TOUCH and recording while playing, drawn on the timeline; latency compensated on every path,
  live and in exports; load per chain. **To module / Put back** between TWILIGHT and any module; five flows in
  `docs/FLOWS.md`. Edit bar: Undo/Redo fixed, the other keys slide. Not on the phone yet.
- **v0.25.1**: TWILIGHT is the 10th module of the carousel: its tools in the module panel by class, the selection and the
  audio on the studio's timeline (zoom to the sample, spectrogram and spectrum views, before/after map in the corner),
  fade-in and fade-out with their own lengths and curves. Here: whole app type-checked, 513 of 517 tests ran and passed.
- **v0.25.0** (phase F3 complete): **TWILIGHT**, the editing and restoration workspace (`docs/TWILIGHT.md`): waveform to
  the sample, typed and multiple selections, cut/copy/paste/ripple and the rest of the edit core on regions, markers;
  level, normalisation (LUFS), fades with curves, envelopes; gate, expander, compressor, true-peak limiter; tempo, pitch,
  fit and BPM changes (phase vocoder with attack protection, WSOLA, varispeed); noise reduction, de-hum, de-click, de-pop,
  de-clip, silences, voice clean-up; spectrogram and spectrum; channel tools; attacks and beats to markers. Preview, A/B
  and apply through the job queue; originals never written. Here: whole app type-checked, 513 of the 517 unit tests ran
  and passed. Built and running on the A55 (your report: "o Twilight está perfeito").
- **v0.24.0** (phase F2 complete): the ViewModel is split into controllers and a module registry (61 lines instead of
  1956); tracks hold **regions** with an edit bar (split, delete, duplicate, fades, reverse, gain, nudge, trim) and
  **undo/redo** of every session change; a **project library** (new from templates, duplicate, rename, delete, ZIP export
  and import); session **tempo**, time signature, beat grid with snapping, metronome click and a **44.1 / 48 kHz** session
  rate; a **job queue** (queue renders and previews while one runs, cancel, use or discard results). Parameter descriptions
  moved into the parameter model; Safo runs on the Processor contract. Here: the whole app type-checks against stand-ins for
  Android, and 478 of the 482 unit tests ran and passed. Built on Actions and running on the A55 (your report: "o app está perfeito").
- **v0.23.0**: the Slicer gets random silences between slices (chance, length, variation), overlapping slices (chance,
  length, limit), transposition per slice from −24 to +24 semitones (chance, range) and speed changes (chance, amount), pitch
  and speed independent of each other. Here: 449 of the 453 unit tests ran and passed; no Actions report (0.24.0 contains it).
- **v0.22.0** (F2 continued): 0.21.0 confirmed on Actions and the A55 by you. Every module panel is now generated from the
  parameter model (they look and work as before; Safo's MAGIC shows "phase dly" instead of a Portuguese word); every
  processing result shows its loudness in LUFS; new shared code with tests, not yet used by the app: live-capable versions of
  Heisenberg, Wagner and Charon, filters (including a modulation-safe state-variable filter), a cubic delay, smoothers,
  onset detection and a breakpoint-curve model. Built on Actions and running on the A55 (your report).
- **v0.21.0** (start of F2): 0.20.0 confirmed on Actions and the A55 by you. New: tracks at another sample rate than the
  session (a 48 kHz recording, say) are converted with a windowed-sinc resampler instead of linear interpolation (aliases and
  images about 80 dB down instead of a few dB); the Mouton, Charon, Heisenberg and Wagner panels are generated from a parameter
  model with stable ids (they look and work as before); a spectral core (real FFT, windows, STFT) and BS.1770 loudness and
  true-peak meters exist as code with tests, not yet shown in the app. Built on Actions and running on the A55 (your report).
- **v0.20.0** (end of F0, start of F1): you reported 0.19.1 built and running on the A55 with no bugs found, so F0 is closed
  (the benchmark report is still to come). New: rewind and loop keys back to the common size (new icons kept); S and E letters on
  the marker handles; the playhead limited to the S–E range; playback after a seek fixed (see "Clean starts after a seek"); live
  Safo loads its track into memory first; **Mose is now Charon** (sessions saved by earlier versions open with their Charon
  settings, format 2). Built on Actions and running on the A55 (your report).
- **v0.19.1** fixes the 0.19.0 build on Actions: the Safo panel used a constant kept in the ViewModel's private companion
  (`MAX_LIVE_BACK_S`); it is now `AudioInput.MAX_BACK_SECONDS`. Nothing else changed.
- **v0.19.0** (phase F0 of `docs/MASTER_PLAN.md`): 0.18.2 built green on Actions (reported by you), so F0.1 is done. New:
  waveforms are saved next to their audio and reused when a session opens (F0.4); live Safo from the microphone can granulate a
  window of up to 2 minutes ending up to 10 minutes behind the newest audio, read back from the recording file by a feeder thread
  (F0.5). Here: 367 of the 371 unit tests ran and passed (`CrashLogTest` needs Android); not built on Actions yet; nothing of
  0.17–0.19 has been checked on the A55 yet (checklist: `docs/RELEASE_1.0.0.md`, F0.2).
- **v0.18.2** fixes 0.18.1's build script: `java.util.Base64` did not resolve there (in a build script with plugins, `java` is
  Gradle's java extension); it is now imported. Reproduced and checked here with Gradle 8.14.3 and the `java` plugin applied.
- **v0.18.1** fixes the 0.18.0 build on GitHub Actions: it stopped at signing because the binary key file
  (`app/kadavra-debug.keystore`) never reached the repository (`*.keystore` is in `.gitignore`). The key now travels as text
  (`app/kadavra-debug.keystore.b64`). The 0.18.0 log showed the Kotlin compiling with two warnings and no errors (both warnings
  fixed now); its unit tests did not run, because the build stopped first. Here: 354 of 358 tests ran and passed.
- **v0.18.0 = phase 2 of the plan** (persistence, safe reading of the live input, float results, WAV 24/32f, benchmark) on
  top of the 0.17.1 adjustments. **Not built yet.** What was really run here: the Android-free sources compiled with
  Kotlin 2.0.21 and **353 of the 357 unit tests ran and passed** (all but `CrashLogTest`, which needs Android). Not run here:
  the Android/Compose code, `assembleDebug`, anything on the device (restoring after the app is killed, gestures, the
  benchmark's numbers).
- **v0.17.1** (adjustments after the first look at 0.17.0): easier sliders, more room for the module panel, start/end markers
  and a draggable playhead on the timeline, dB gridlines that no longer overlap, softer rewind and loop keys, and a fixed
  debug signing key so new APKs install over the old one. Not built yet; 324 of the 328 unit tests ran here and passed (CrashLogTest needs Android).
- **v0.17.0 = start of the professional-platform plan.** This delivery is an audit (`docs/AUDIT_0.16.0.md`), a module map and
  master plan (`docs/MASTER_PLAN.md`), a layout proposal (`docs/WORKSTATION_LAYOUT.md`) and the first interface change: the
  **module panel now sits above the timeline** and explains its controls. No new engine was added.
- **0.16.0** built on GitHub Actions. **0.17.0** has not been built yet.
- **What was really run for 0.17.0:** the Android-free part compiled with Kotlin 2.0.21; **312 of the 316 unit tests ran and
  passed** (all but `CrashLogTest`, which needs Android). Not run here: the Android/Compose code and `assembleDebug` (no Android
  SDK in this environment); the new layout has not been seen on a screen.
- **Fixed in 0.17.0:** Safo's shape slider did nothing in CLOUD mode; it is now hidden there and named FOCUS (PROB) or TURB
  (FIELD), the modes that read it.
- **Done in 0.18.0 (phase 2):** sessions survive the app being closed or killed; live Safo reads the microphone from a
  one-minute buffer without ever crossing the write head; engine results stay 32-bit float on their tracks; WAV 24-bit and
  32-bit float exports; an on-device benchmark. Still open from phase 2: waveform pyramids are rebuilt at start (not saved);
  Safo cannot yet read parts of a recording older than the one-minute buffer (that needs the disk reader thread).
- Not verified: everything that needs the device (see `docs/RELEASE_1.0.0.md`).
- `audio/SafoLive.kt` is dead code since 0.13.0 (kept, not used).

## Module panel (v0.17.0)
- Order on screen: header (logo, title, engine selector) · track bar and import · **module panel** · timeline · transport · mixer
  · status. The module panel takes the larger share of the height (weight 1.3 against 0.9 for the timeline).
- Under the module name, a line says what the module does. Page tabs marked **ADV** hold advanced settings (for example Safo ENV
  and FX, the slicer pre-stage); the main pages come first.
- Touching a slider, key or number shows a **context line** with the control's name, what it does, its range and unit (from
  `guide/ModuleGuide.kt`; a test checks that every control on every panel has one). With nothing touched, it shows what the page
  is for.
- The controls scroll inside the panel, independently of the timeline, in **two columns on a phone** (three on wide screens).
- **Sliders (0.17.1):** drag sideways from anywhere on a slider: the value moves with the finger and never jumps where you
  touch. A vertical swipe scrolls the panel instead. Move the finger more than about 40 dp above or below the slider while
  dragging for **fine** control (5x slower; "fine" shows next to the label). A tap shows what the control does. Values can
  still be typed.
- **Expand** (next to the module description) gives the module panel the timeline's room; **Timeline** brings it back. The
  transport stays.
- Listen / Apply / New track appear once there is a result.
- The mixer always shows meters, mute and solo; **Gain · Pan · Master** (folded by default) opens the sliders.

## Timeline: playhead and markers (0.17.1)
- **Playhead:** drag its line, or drag anywhere on the ruler, to move it (while playing, the transport jumps when you lift the
  finger). A tap still seeks.
- **Start marker (cyan, **S**) and end marker (pink, **E**):** drag them by their lettered handles at the bottom of the
  timeline. Outside them the timeline is dimmed. With the markers set, Play starts at the start marker (or where the playhead
  is) and stops at the end marker; Stop and Rewind return to the start marker. **Since 0.20 the playhead always stays between
  S and E** (tap, drag, Rewind): what lies outside them is neither played nor exported, so it cannot be chosen either; a marker
  moved past the playhead takes it along.
- **Clean starts after a seek (0.20):** tracks are streamed into memory by a disk thread, so the audio thread never waits for
  storage; after a seek the transport waits silently (at most about 0.3 s) until the new position is loaded, and the audio
  still queued in the device from the old position is dropped, so the jump is heard at once.
  Loop repeats what lies between them. **Range: markers** exports only that part (track, mix, all tracks). Markers covering the
  whole session are "unset" and follow it as it grows. Loop (a time selection's key) moves the markers to the selection and loops it.
- **Amplitude grid:** labels in dB (0, -3, -6, -12 …), per channel on stereo rows, spaced so they never overlap at any V+
  zoom.

## Installing updates over the previous version
APKs are signed with one fixed debug key kept in the repository as text, `app/kadavra-debug.keystore.b64`; `app/build.gradle.kts`
decodes it into `build/signing/` at each build. So each new build installs over the previous one and keeps the app's data.
**Once**, an app built with another key (every version before 0.18.1 that was installed) has to be uninstalled; after that,
updates install directly. If the `.b64` file is missing, the build still succeeds with the machine's own key (and
`SigningKeyTest` fails, to say so). The key is a debug key, public by design: it must never sign a release meant for
distribution.

## Sessions are saved (0.18.0)
- Everything is kept in the app's own storage (`files/projects/current/`, not the cache Android may empty): `session.json`
  (tracks, mixer, markers, loop, every engine's settings, the export choices; format "kadavra-session", version 1) and the
  tracks' audio in `audio/`. It is saved about a second after each change and when the app goes to the background, and
  opened again at start (the waveforms are rebuilt then, which takes a moment with long tracks).
- **Safe saving:** the file is written aside, flushed to the device and renamed over the old one, which is kept as
  `session.json.bak`; new audio always goes to a new file, the old one is removed only when nothing refers to it. If the
  app is killed while writing, the previous save (or the backup) opens.
- **Recovery:** an audio file that was cut short gives a shorter track, a missing one an empty track (the status line says
  which). A microphone or output recording that was running when the app was closed or killed is recovered as far as it
  reached the disk. A session saved by a newer Kadavra is kept aside (`session.vN.json`), never overwritten; a session that
  cannot be opened is moved aside whole (`projects/current-aside-…`), nothing deleted.
- Not restored: a result waiting to be applied (it lives in the scratch folder), the live voice, a running recording (it is
  recovered as a track instead).
- **New** (track bar, press twice) clears the session: every track and its audio.

## Formats (0.18.0)
- **Engine results are 32-bit float** (WAV float in the scratch folder, raw float on the track once applied), so a chain of
  modules no longer re-quantises to 16 bits at each step. Imports and recordings stay 16-bit (that is what they are).
- **Exports:** the format key in the track bar cycles **WAV 16 / WAV 24 / WAV 32f** for every export (track, mix, all tracks,
  result). 16 and 24-bit are dithered (TPDF, one step) from the mixer's float output; 32f is written as is
  (`WAVE_FORMAT_IEEE_FLOAT` with a `fact` chunk).
- FLAC and Opus are evaluated in `docs/MASTER_PLAN.md` (phase 7); MP3 is not planned (no platform encoder).

## Live input (0.18.0, extended in 0.19.0)
The microphone is kept in a one-minute circular buffer with an absolute frame count. Live Safo granulates its newest six
seconds, a window that ends at the newest audio, so grains never cross the seam between new and old audio as they could
before. **Freeze** holds that window while the capture (and a recording) goes on; the held audio stays playable until the
buffer has gone round once, then it reads as silence, never as newer audio. Reads never block, allocate or touch the disk.

Since 0.19.0 Safo's **INPUT** page sets the window: **WINDOW** 2–120 s (changing it restarts the live voice) and **BACK** 0–600 s,
how far behind the newest audio the window ends (changes while it plays). The last minute comes from memory; older audio
exists only while a **Mic** recording is running (or was just made) and is read back from its file by a feeder thread into a
fixed set of one-second buffers (about 11 MB), so the audio thread still never touches the disk. A second not loaded yet plays
as silence. Without a recording, anything older than a minute is silence.

## Waveform cache (0.19.0)
Each track's waveform is saved next to its audio (`audio/<file>.peaks`) and used when the session opens, but only if it
provably belongs to that file (same size, frames, channels and a fingerprint of the file); otherwise it is rebuilt and saved.
It is removed together with its audio.

## Benchmark (0.18.0)
**Bench** (track bar) times every engine on the phone: Mouton, Charon, Heisenberg, Wagner, Safo offline, Guglielmo, the mixer
with seven tracks and the live Safo voice, each on ten seconds of synthetic audio, and reports how many times faster than real
time each runs. The report can be copied and is saved as `files/benchmark.txt`. Cancel stops it.

## Slicer and Merge (tools)
Both are in the engine carousel, work on tracks without changing them, and give a result that goes through Listen / Apply / New
track / Export like any engine's. Both are built on one arrangement renderer: pieces of the sources played one after another,
joined by an equal-power crossfade or separated by a gap. Outside the crossfades exactly one piece sounds: a merge is a sequence
of cuts, never a sum of volumes (tested).
- **Slicer** (selected track): SLICES (2-512) and SIZE VAR (the same cuts as the slicer stage of the engines), ORDER (ORIG,
  SHUFFLE seeded, BACKWARD), REVERSE (chance per slice), XFADE (0-200 ms), GAP (0-2000 ms of silence between slices), SILENT
  (KEEP or DROP slices under THRESH dB), SEED.
- **Merge**: A = the selected track, B = chosen with the B key. SLICES A / SLICES B, PIECES (how many slices the result has),
  B SHARE (0% = only A, 100% = only B), PATTERN (ALT evenly interleaved, RANDOM, A>B, B>A), SHUFFLE (NONE, EACH source on its own,
  ALL together), REVERSE, SIZE VAR, XFADE, GAP, SEED. B is read at A's sample rate; the result has the larger channel count.

## Export
WAV 16-bit, 24-bit or 32-bit float (the format key; Android has no MP3 encoder). **Export track**: the selected track as it sounds in the mix (gain, pan; not the other
tracks, mute/solo or master), stereo 44.1 kHz. **Export mix**: all tracks through the mixer and master. **Export all**: every
track with audio, one file each ("01 Name.wav") in a folder you pick. **Export result**: the last render as rendered.
**Range: all / markers** sets what track, mix and all-tracks exports cover (markers: only between the start and end markers). Progress and Cancel; a cancelled or failed file is
removed; the originals are never written.

## Velazquez (image to sound)
Pick a picture (`Image` in the engine panel; read-only, the file is never changed), choose a MODE and press Preview (8 s) or
Process. The result is a stereo 44.1 kHz sound that goes through Listen / Apply / New track / Export like every other result.
- **SPECTRAL:** the picture is a spectrogram: x = time, y = pitch (log or linear axis between LOW and HIGH), lightness =
  loudness, hue x saturation = stereo position.
- **GRAIN:** a grain cloud: lightness and local contrast = how many grains, row = pitch, saturation = grain length, hue = pan.
- **STEP:** a step sequencer: columns = steps (BPM), rows = notes of a scale, lightness above GATE = a note and its velocity,
  saturation = decay, hue = brightness of the harmonics.
- **HARMONY:** a window travels across the picture; its colours are the chord: hue = note (30 degrees per semitone), area x
  saturation x lightness = loudness, lightness = octave.
SCAN reads the picture L>R, R>L, T>B or B>T; INVERT, GAMMA, WIDTH, TIMBRE, LEVEL, FADE and SEED apply to every mode. Every mapping
is in `docs/VELAZQUEZ.md` and covered by tests.

## Recording: two independent captures
- **Internal recording (red circle in the transport).** Records Kadavra's own output, the final master bus, into a new track. It
  needs no microphone and no permission. It captures what the mixer produces: the tracks, Safo live, gains, pans, mutes, solos,
  master volume and the limiter, including changes made while it records. It is not an acoustic recording and never contains the
  microphone, even when MON is on. The audio engine keeps running while it records, so pauses are recorded as silence; stopping it
  pauses the transport (so the new track cannot sound on top of itself) and creates track `Out n` (stereo, 44.1 kHz) with its
  waveform. While it runs, edits that rewrite tracks are refused.
- **External recording (`Mic` in the import area).** Records the microphone (mono, 16-bit, 44.1 kHz) into the selected empty
  track or a new one. `Mon` hears the microphone through the output (use headphones); it is not part of an internal recording.
- Both write 16-bit PCM through a lock-free ring and a separate writer thread, never from the audio thread, and report frames lost
  to a slow disk.

## Interface (look since v0.12.0)
- **Optical glass on absolute black.** The background is pure `#000000`. Panels, keys and slider beads are clear glass drawn
  with a small optical model (`ui/optics/`): a Schlick-Fresnel rim over an approximated bevel, thin-film interference colour
  (petrol blue, pearly cyan, deep blue, violet, soft magenta, pearly pink, champagne, amber; no green, no neon, no full
  rainbow), specular lines and lobes from one shared virtual light, an internal reflection, and a very faint cool/warm
  dispersion. Panels are discreet, keys strengthen when pressed or active, primary actions (Play, Process, Cancel) and slider
  beads are stronger. The light and the film colours drift slowly (96 s cycle, one shared 8 Hz clock for the whole screen, off
  while the app is in the background); with the system's "remove animations" the composition is static. Everything is drawn
  with Canvas brushes cached per size: no shader, no blur, no full-screen layer. The look is still to be judged on the real
  device; the preview used during development was a Python model, not a screen capture. Interface text is **Inter**, licence
  in `third_party/Inter-OFL.txt`. Channel names (0.52.2) use **Fredoka Bold**, SIL OFL 1.1, licence in
  `third_party/Fredoka-OFL.txt` (and beside the font in the app's assets). The logo and the title `K a d a v r a 𝆯` are unchanged (the title keeps DejaVu Sans Mono).
- **Neutral waveforms.** Waveforms, track names, the playhead and the selection are white/grey (`Aero.Wave`, `Aero.TrackName`,
  `Aero.Playhead`, `Aero.SelectionFill/Edge`); the selected row is brighter than the others. Meter colours, the loop band
  (amber), mute/solo, errors and the logo keep their own colours.
- **Motion:** the slow shared light (above); springs on press (a 3.5 % squash with a quick brightening), a short cross-fade for active keys, knobs that swell
  while dragged, content that fades in when the engine or page changes. No per-component animation loops run for idle components; with the system's
  "remove animations" every spring, fade, meter and progress bar becomes instant. The engine name in the header glows only while processing or live.
- Layout before 0.17.0 (now replaced by the order in "Module panel" above): header, track bar, transport, timeline, transport,
  mixer, engine panel, status.
- Timeline gestures: one finger pans, two fingers zoom, a tap seeks and selects the row, a long press and drag selects a
  region; buttons for zoom out/in, fit, and vertical zoom. The waveform comes from a peak pyramid (min/max per bucket,
  128 frames at the finest level); deeper zoom than that is blocky.
- Every slider value can be typed over. Portrait only.
- Results: `[Process]`/`[Preview]` render to a temporary WAV; `[Listen]` plays it through the mixer (it replaces the selected
  track's row while previewed); `[Apply]` puts it on the selected track (replacing its audio, so it can be processed again) and
  `[New track]` on a new one. A generator such as Guglielmo works on an empty track.

## Logo
12 dots. Rotation speed is eased (never cut): slow counter-clockwise while audio is loaded, faster clockwise
while processing (and it reverses smoothly), winding down to rest. While audio plays, colours intensify and each
dot's rise/fall and tremble grow with the loudness; the loudness is the file's peak envelope at the playhead
(or the live output level), with a fixed default sensitivity. While processing with measurable progress, dots light
up whole, one per twelfth. With "remove animations" on, it stays still.

## Engines
| Name | What | State |
|---|---|---|
| Mouton | Paulstretch-style spectral stretch (STFT, random phase), slicer/shuffler | done (compiled in 0.2.0) |
| Safo | Granular synth modelled on The Secret Laboratory's Grainstorm, **live and offline** | written, unverified |
| Charon (named Mose before 0.20) | 6-band biquad EQ, slicer/shuffler | written, unverified |
| Heisenberg | Delay (filtered, pitch-shifting feedback, ping-pong, tail) + distortion (soft, hard, asym, fold, bit-crush/sample-hold, drive, mix, level, pre/post), slicer/shuffler | written, unverified |
| Wagner | Feedback-delay-network reverb: 8 delay lines + Householder matrix, per-line damping, input diffusers, modulation, pre-delay, width, mix, tail; slicer/shuffler | written, unverified |
| Guglielmo | Noise and drone **generator** (needs no input audio): resonant band-pass bank at the partials of a root (stiffness stretch, Q, noise colour), wall of up to 128 micro-oscillators with slow amplitude drift, Lorenz-attractor chaos bending the bank, cross-fed saturating feedback loop; fixed 44.1 kHz stereo, deterministic by seed | written, unverified |
| Velazquez | Image to sound **generator** (no audio input): SPECTRAL (picture as spectrogram), GRAIN (grain cloud), STEP (step sequencer), HARMONY (colour chord); documented mapping in `docs/VELAZQUEZ.md` | built in 0.15.0; engine tests pass; not tried on the device |
| Slicer, Merge | Tools on tracks (see above) | written in 0.16.0; tests pass (JVM); not built yet |

Cindy (analyzer) was abandoned; Vlad was merged into Heisenberg.

Wagner's decay time (RT60) was measured in a prototype within about 3% of the setting (damping 0, modulation 0); it is a
synthetic room. Convolution with an impulse response is planned together with multitrack (another track can be the IR).

Guglielmo works without a loaded audio: `[Process]`/`[Preview]` generate the sound; `[Reintegrate]` then makes it the loaded
audio so any other engine can process it. Not done yet: spectral freeze and phase-vocoder smearing, using a loaded audio as the
bank's input.

Heisenberg is a stateful per-sample effect (`HeisenbergFx`) driven by an offline engine, so the same code can run live
and inside a track later. Not done yet: frequency-shifting, granular and spectral delays; no oversampling (hard clip,
fold and crush alias). The pitch shifter sits in the feedback path, so every repeat shifts again (440 → 873 → 1740 Hz
for +12 st, checked in a prototype).

### Safo vs. the original Grainstorm
Reference: https://thesecretlaboratory.com/apps/grainstorm/instructions (read for v0.7.0). Implemented, following
its documented behaviour: GRAINSIZE 5 ms–1 s, DENSITY 1–500 Hz, DEVIATION (random delay of each grain within
`deviation × sr / density` samples), RND READ (random read offset), PANNING (random L/R gain), ENV CYCLES and
ENV PHASE, PITCH, GLISS, REVERSE (probability), GRAINS/SILENCE (play N grains, skip M), loop START/END, SPEED
(1.0 = original), three loop modes (wrap, ping-pong with reversed grains, ping-pong), ENV1 shapes, real-time
playback with live parameter changes. Extras from other tools: S&H, spread/jitter, decay/ramp, smoothing filter,
Magic effects (chorus, tremolo, Haas, phased delay, vibrato), reverb with freeze, probability and vector-field
position modes.
**Not implemented from the original:** 4 simultaneous tracks, phase vocoder / cross synthesis, LFOs, envelope
followers, the effect rack (SSB, vocoder, convolution reverb, compressor, delays…), tape mode, other grain
envelopes (ENV2), grain-by-grain effects, recording/loading presets. "Exactly like Grainstorm" is a multi-step goal.

Real-time: `[Live]` decodes the loaded audio once to a cache file, then a worker thread renders 1024-frame blocks
and streams them to an `AudioTrack` (float, stereo). The status line shows LOAD (render time / block time) and
L/R levels. `[Process]`/`[Preview]` render offline (preview = at most 8 s of output for Safo, the first 4 s of
input for Mouton, 10 s for Charon and the others).

### Reintegrate
`[Reintegrate]` copies the result to a lasting cache file and loads it as the current audio, as many times as you
like; the previous material and result are discarded; your imported file is never touched. `[Eject]` removes
all audio and temporary files.

## Build
JDK 17, Android SDK 36 (target Android 16), Gradle 8.13. Without a PC: push to GitHub; `.github/workflows/build.yml` runs
the tests and builds the debug APK (Actions > Artifacts). Versions: AGP 8.12.2, Kotlin 2.0.20, Compose BOM 2024.09.00,
activity-compose 1.9.2, lifecycle 2.8.6, coroutines 1.8.1, JUnit 4.13.2. Release: the **release** workflow builds the
signed APK and the app bundle for Google Play from your key in GitHub secrets — see `docs/RELEASE.md`.

## Limits
Input ≤ 2 h, output ≤ 1 h and ≤ 1.5 GB (results are float since 0.18.0: an hour of stereo at 44.1 kHz is about 1.3 GB, so
long results at high sample rates hit the size limit sooner than before), mono/stereo only, WAV out (no MP3: Android has no MP3
encoder), result peaks above 0.98 are lowered by one gain (never boosted). Exports in 16 and 24-bit are dithered.

## Multitrack design (original notes; tracks, mixer, capture and recording were built in 0.11.0–0.13.0)
Aim: work with several audios at once, up to 7 tracks, and treat the whole as one living audio.
- **Model:** a Session of up to 7 Tracks. A Track = decoded PCM cache file + peaks, the chosen engine with its own
  parameters, and a mixer strip (gain, pan, mute, solo). The screen gets a track selector (1–7) like Grainstorm's.
- **Modes:** *individual* (select a track and work on it, as today); *mix* (all tracks to a master bus, live or bounced
  to a file); *merge* (generative: shuffle track order, randomise effect assignment/parameters with a seed, scheduled
  transitions/crossfades between tracks).
- **Live:** one audio thread renders every track's synth block by block, sums them on the master bus, limits, and streams
  to a single `AudioTrack` (no thread per track). `SafoSynth` and `HeisenbergFx` are already streaming and
  instantiable several times; Charon (biquads) is trivially streamable; Mouton needs a real-time STFT variant.
- **Freeze and capture:** a ring buffer records the master (or a track) output; "freeze" loops a selected region and can
  feed Safo as its source, so a frozen moment becomes grain material while everything else keeps moving.
- **Live recording:** `AudioRecord` (needs the RECORD_AUDIO permission, asked at first use) writes into a track's
  source while Safo reads behind the write head, as in Grainstorm's live mode; input monitoring is optional.
- **Limits to respect:** CPU (7 granular voices × density: the LOAD meter must gate new grains), RAM (sources stay on
  disk, random access), battery/thermal, and the static one-screen layout (the track selector replaces a row, not scroll).
- **Order of work:** M1 track model + selector + per-track parameters; M2 live mix bus with several Safo voices and a master
  meter; M3 merge tools (shuffle, random FX, crossfade); M4 capture/freeze; M5 live recording.

## Roadmap
After 1.6: `docs/EVOLUTION.md` — the assessment and the stages (a shared signal and modulation layer, Sapphire as the host,
Lambda live, deeper synthesis and modules).

Before it, the single plan was `docs/MASTER_PLAN.md` (it merges the eight-phase roadmap of 0.17, kept in `docs/archive/`, with the expansion
to eleven modules: MOUTON, SAFO, CHARON — the new name of Mose —, WAGNER, HEISENBERG, GUGLIELMO, VELAZQUEZ, SLICER, MERGE, and the
new CINDY, modular synthesis, and TWILIGHT, editing and restoration). TWILIGHT exists since 0.25, F4 since 0.26 and CINDY since 0.27. In short:
- **F0** validate 0.18.x on Actions and the A55, benchmark, waveform cache, Safo on long recordings.
- **F1** interface: device fixes, rename Mose → CHARON with session migration, workspaces, shared curve/spectrum views.
- **F2** infrastructure: ViewModel split and module registry, parameter model, processor contract and shared DSP core, regions
  and undo, project library, tempo/events, job queue.
- **F3** TWILIGHT · **F4** automation, inserts, buses, sends, sidechain · **F5** CINDY · **F6** expansion of the nine existing
  engines (one subphase each) · **F7** analysis and meters · **F8** formats and mastering · **F9** optimisation and release.
- Release scope: 1.0, 1.x and 2.0+ are defined in the plan (section 12), with the reasons for each choice.
