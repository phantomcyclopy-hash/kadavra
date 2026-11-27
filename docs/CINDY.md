# CINDY — modular synthesis and tracker (F5 0.27.0, tracker 0.28.0)

> Since 0.29.0 this is the **Sapphire** session: add a track with **+ → Sapphire** (it starts with the basic instrument)
> instead of PATCH → NEW on an empty track; tempo, metre, grid and click are in Sapphire's edit bar. The module id stays
> `cindy`. The rest of this document still describes how it works.
>
> Since 0.30.0 songs play as **notes** (`SSong`, `NotePlayer`): the tracker cells are converted to notes on every edit
> (`LegacyTracker`), with the same sound. The cells stay the editing format until the new tracker (S5).
>
> Since 0.32.0 the cells are no longer edited: Sapphire's editors (tracker with chords, piano roll, curves, arrangement,
> SOUND) work on the song of notes; a 0.28 song becomes notes at its first edit.
>
> Since 0.34.0 the scopes are Tracker · General · Import/Export: the Tracker holds each channel's blocks, the piano roll,
> the automation and the channel and master screens (a patch is edited in a channel's Instrument module: RACK / CABLES /
> VOICE).
>
> Since 0.33.0 Sapphire fills the work area with four scopes: /pattern (channels and the piano roll), /channels (channel
> rack: instrument, layers, arpeggiator, effects), /general (tempo, metre, export) and /master. The modular patch described
> here is one of the instruments a channel can play (INSTRUMENT → + Patch, then RACK / CABLES / VOICE).

CINDY is the 11th module of the carousel. An instrument is a **patch**: modules connected by cables. A patch lives on an
**instrument track**, plays live through the track's fader, inserts, sends and buses (also while the transport is
stopped, so it can be played from the keys), plays the notes recorded on the track with the transport, and renders to
audio with **Process** (a result like any module's: Listen, New track).

## Getting started

1. Select an empty track, open CINDY (arrows ‹ ›), **PATCH → NEW**: the track becomes an instrument with a basic voice
   (KEYS → VCO → VCA ← ADSR → OUTPUT). On a track with audio, NEW adds a new track for it.
2. **KEYS**: play the two-octave keyboard (several fingers at once); OCTAVE moves it; a MIDI keyboard (USB or Bluetooth)
   plays the selected instrument track too.
3. **RACK**: tap a module's name for its controls. **Connect by two taps**: an output, then an input — the inputs that can
   take that signal light up, the others dim. A new cable into an input replaces the old one. **+ module** at the bottom,
   by group. ▲▼ reorder the cards (the sound does not depend on the order), ⧉ duplicates, ✕ removes.
4. **CABLES** lists every connection (✕ removes one). **VOICE** sets polyphony. **PATCH** loads the examples and keeps
   presets in the session.
5. **REC** (KEYS) on, Play, play: Stop keeps the notes on the track (one undo step). They play with the transport, appear
   in the track's row, go into Process and exports. **NOTES** clears them.

Every patch edit is a step of the history (Undo/Redo), and is heard at once: a change of values is applied at the next
sub-block; a change of structure is compiled off the audio thread and swapped in with a 10 ms crossfade, every module that
stays taking the running state of its predecessor, so oscillators, envelopes and sequencers continue without a jump.

## The tracker (0.28.0)

An instrument track can hold a **tracker song** instead of a single patch: patterns of rows, played in an order, on 7 to 16
channels, edited like OpenMPT. PATCH → **TRACKER** turns it on (the track's patch becomes instrument 01; turning it off
returns to the patch, and Undo brings the song back).

**Where it is.** While CINDY is open on a tracker track, the timeline area shows the tracker (the **Tracker** key in the
timeline's header, **Wave** to go back). ⤢ makes the tracker (or the waveform/spectrogram view of any module) take most of
the screen; in the tracker it then shows a keyboard under the grid.

**The grid.** One row per line, OpenMPT-style; each channel shows `note instrument volume effect`, e.g. `C-4 01 48 J37`.
Rows on a beat and on a bar are shaded; the row playing is lit green; with **Follow** the grid keeps it in view. Tap a
cell to put the cursor on its column (note, instrument, volume, effect); drag to scroll rows and channels; tap a
channel's number to mute it.

**Writing.** With **Edit** on, every key (screen or MIDI) writes its note with the selected instrument at the cursor and
moves down **Step** rows. With REC on while playing, keys are written on the row playing. `===` note off, `^^^` note cut,
**Clear**, **+Row / −Row**, a block (**From**, **To**) to **Copy**, **Paste**, **Erase** or transpose (**−12 −1 +1 +12**).
With the cursor on the instrument, volume or effect column, the bar below the keys sets it (instrument ‹ ›, a volume
slider, the effect letters and their value).

**Timing.** A row lasts 1 / ROWS/BEAT of the session's beat, counted from the start of the session; rows follow the
transport position exactly (a row starts with the first 32-frame sub-block at or after its time, ≤ 0.7 ms late), and an
offline render equals what was heard. Each row has SPEED ticks for the effects.

**Channels and instruments.** A channel plays one note at a time (a new note releases the previous one; the release
still sounds). Each note names its instrument (or keeps the channel's last); instruments are CINDY patches (edited in RACK
and VOICE when selected on SONG) or **SoundFont** presets. Velocity is full; the volume column and volume slides set the
channel's gain, times the channel's and the instrument's volume.

**SoundFonts (.sf2).** SONG → **+ .sf2** copies a SoundFont into the project (folder `soundfonts/`, exported with the
project ZIP) and adds its first preset; ‹ › go through its presets. The bank stays memory-mapped (no size limit from
memory). Played: key and velocity zones, root key and tuning, loops (continuous, or until release), attenuation, pan,
the volume envelope (delay, attack, hold, decay, sustain, release); 16 voices per channel, linear interpolation. Not
played: modulators, the modulation envelope and LFOs, filters, reverb/chorus sends, 24-bit samples (16-bit used).

**Effects** (IT letters, as OpenMPT shows them):

| | |
|---|---|
| Axx | speed: xx ticks per row from this row on |
| Bxx | jump to order position xx |
| Cxx | break: row xx of the next order position |
| Dxy | volume slide: up x or down y per tick |
| Exx / Fxx | pitch down / up by xx/16 semitone per tick |
| Gxx | glide to the row's note at xx/16 semitone per tick (no new attack) |
| Hxy | vibrato: speed x, depth y/8 semitone |
| Jxy | arpeggio: the note, +x, +y semitones, tick by tick |
| Qxy | retrigger the note every y ticks |
| SCx / SDx | cut the note at tick x / start it at tick x |
| Xxx | pan: 00 left, 80 centre, FF right |

The order list is played once: a jump back to a row already played ends the song (so its length is known and it can be
exported). The song's pattern blocks are drawn in the track's row of the timeline.

## Signals and connections

| Type | What | Jack text |
|---|---|---|
| audio | sound, about ±1 | audio |
| control | modulation, −1..1 or 0..1 | control |
| gate | 0 or 1; any signal read through a threshold (high above 0.5) | gate |
| pitch | semitones from A4 (A4 = 0, C4 = −9) | pitch |

- Audio feeds audio, control and gate inputs; control feeds control, pitch and gate; gate feeds gate and control; pitch
  feeds pitch and control. Control, gate and pitch reach an audio input only through a module whose input takes any
  signal (VCA, MIXER, OFFSET, ATTENUVERTER…).
- An output feeds any number of inputs; an input takes one cable.
- **Polyphony** follows the cables from KEYS: every module fed (directly or not) by KEYS runs once per voice; the rest is
  shared by all voices. **SUM** and **OUTPUT** bring the voices back to one signal. A patch whose oscillators go through
  SUM before one filter and one VCA is paraphonic.
- **Loops** are allowed: the cable that closes a loop carries the signal one sub-block (32 frames, 0.7 ms) late, so
  feedback is always computable and the same every time. CABLES marks those cables.
- At most 64 modules and one KEYS per patch.

## Voices

| | |
|---|---|
| MODE | **mono**: one note; every note retriggers; releasing a note returns to the previous held one. **legato**: one note; a note played while another is held changes the pitch without a new attack. **poly**: one voice per note. |
| VOICES | notes at once in poly (1–16) |
| UNISON | voices per note (1–8), detuned symmetrically by ±DETUNE cents and spread over the stereo field by SPREAD (notes × unison ≤ 16) |
| GLIDE | portamento time (linear in semitones); LEGATO GLIDE: only between held notes |
| VOLUME | the instrument's level |

When all voices are taken, a new note takes, in order, the voice released longest ago, then the voice held longest. The
same note played again restarts its own voice. Released voices are freed once silent. When the patch uses more than 80 %
of the real-time budget, no new voice is opened (notes steal instead) until the load falls.

## Timing

The patch runs in sub-blocks of 32 frames whatever block the mixer asks for; notes take effect at the start of the sub-block
they fall in (keys and MIDI at the next one: at most 0.7 ms late). Clocks, sequencers and synced LFOs read the transport position directly (they never count), so
they stay on the grid for any length of time; with RUN **auto** they run free at the session tempo while the transport is
stopped. When the transport starts (or jumps), every module starts from its initial state at that position, which is why
**an offline render equals what was heard** (same patch, same start, same notes), sample for sample.

## Examples

- **Bass** — mono legato bass: saw and sub through a resonant ladder swept by its envelope, 45 ms glide between held notes.
- **Pad** — poly pad: two detuned saws per voice, unison 2 spread in stereo, a slow LFO on the filter, long envelope.
- **Drone** — hold a key: low saw, its fifth and pink noise through a resonant ladder moved by a slow random LFO.
- **Sequence** — press Play: an 8-step melody through a quantizer (minor pentatonic) into a plucked voice, and a Euclidean
  E(5,16) noise hat.

## Modules

### Voice

**KEYS** (`keys`): The notes played (keyboard, MIDI, recorded notes), one voice each: pitch, gate, velocity and a trigger.

- Jacks: `pitch` The note's pitch (with portamento); `gate` High while the note is held; `vel` How hard the note was played, 0 to 1; `trig` A short pulse when a note starts.


### Sources

**VCO** (`vco`): Oscillator: sine, triangle, saw, pulse and a sub-octave square, band-limited; FM, PWM and hard sync.

- Jacks: `pitch` Pitch in semitones (from KEYS or a sequencer); `fm` Exponential FM: 1 = FM DEPTH semitones up; `lin` Linear FM at audio rate, through zero: bell and metallic tones; `pw` Pulse width modulation; `sync` Hard sync: the cycle restarts at each rising zero crossing; `sine` Sine; `tri` Triangle; `saw` Saw: bright, every harmonic; `square` Pulse of WIDTH (square at 0.5); `sub` Square one octave below.
- Controls: `tune` Coarse tuning in semitones (−48 to +48) added to the pitch input; `fine` Fine tuning in cents; `pw` Width of the pulse output: 0.5 is a square, towards the ends thinner; `fm` Semitones the FM input moves the pitch per unit; `lin` Depth of linear FM: 1 swings the frequency by its own value per unit of input.

**NOISE** (`noise`): Noise in four colours: white, pink, brown and blue.

- Jacks: `white` Flat; `pink` −3 dB per octave: balanced; `brown` −6 dB per octave: deep; `blue` +3 dB per octave: hiss.
- Controls: `level` Level of the four outputs.


### Filters

**FILTER** (`svf`): Multimode filter, 12 dB per octave: low-pass, high-pass, band-pass and notch at once, with drive.

- Jacks: `in` The sound to filter; `cutoff` Moves the cutoff by MOD DEPTH octaves per unit; `track` Pitch: the cutoff follows the notes (KEY TRACK); `res` Adds to the resonance; `lp` Low-pass; `hp` High-pass; `bp` Band-pass; `notch` Notch.
- Controls: `cutoff` Cutoff frequency of the filter; `res` Resonance: emphasis around the cutoff (Q 0.5 to 25); `drive` Saturation before the filter; `mod` Octaves the CUTOFF input moves the cutoff per unit; `keytrack` How much the cutoff follows the pitch: 1 = one octave per octave.

**LADDER** (`ladder`): Four-pole low-pass, 24 dB per octave; from resonance 1 it whistles at its cutoff.

- Jacks: `in` The sound to filter; `cutoff` Moves the cutoff by MOD DEPTH octaves per unit; `track` Pitch: the cutoff follows the notes; `res` Adds to the resonance; `lp` Low-pass, 24 dB per octave.
- Controls: `cutoff` Cutoff frequency of the ladder; `res` Resonance; from 1 the filter oscillates at the cutoff (a sine you can play with KEY TRACK 1); `drive` Saturation into the filter; `mod` Octaves the CUTOFF input moves the cutoff per unit; `keytrack` How much the cutoff follows the pitch: 1 = one octave per octave.


### Modulation

**ADSR** (`adsr`): Envelope: attack, decay, sustain, release, started by a gate.

- Jacks: `gate` Starts the attack when it rises, the release when it falls; `retrig` Restarts the attack while the gate stays high; `env` The envelope, 0 to 1.
- Controls: `attack` Time to rise to full, linearly; `decay` Time to fall to the sustain level (to within −60 dB); `sustain` Level held while the gate stays high; `release` Time to fall to silence after the gate (to within −60 dB).

**LFO** (`lfo`): Slow oscillator for modulation: six shapes, free or locked to the transport's bars and beats.

- Jacks: `reset` Restarts the cycle; `rate` Changes the rate by RATE MOD octaves per unit; `sine` Sine; `tri` Triangle; `saw` Rising saw; `square` Square; `sh` A new random value each cycle; `smooth` Random values glided into each other.
- Controls: `rate` Cycles per second when SYNC is free; `sync` Free, or one cycle per this many bars or beats of the session tempo (locked to the transport while it plays); `phase` Where in its cycle the LFO starts; `spread` Spreads the phase of each voice's LFO over the cycle; `bipolar` On: −1 to 1. Off: 0 to 1; `ratemod` Octaves the RATE input changes the rate per unit.

**FOLLOWER** (`follower`): The level of a sound as a control signal.

- Jacks: `in` The sound to follow; `env` Its level.
- Controls: `attack` How fast the level rises; `release` How fast the level falls; `gain` Gain before following.

**S&H** (`sh`): Sample and hold: keeps its input (or a random value) at each trigger.

- Jacks: `in` What is sampled (unconnected: random); `trig` When it is sampled; `out` The held value.

**SLEW** (`slew`): Slows changes down: glides between values.

- Jacks: `in` The signal to slow; `out` The slowed signal.
- Controls: `rise` Time for a rise of 1 (0 = no limit); `fall` Time for a fall of 1 (0 = no limit).

**RANDOM** (`random`): Random values at a rate or at each trigger, stepped and smooth.

- Jacks: `trig` A new value at each rising edge (unconnected: at RATE); `step` The value, held; `smooth` Glides to each new value.
- Controls: `rate` New values per second when TRIG is unconnected; `bipolar` On: −1 to 1. Off: 0 to 1.


### Utilities

**MIXER** (`mixer`): Adds up to four signals, each with its level.

- Jacks: `a` First input; `b` Second input; `c` Third input; `d` Fourth input; `out` The sum.
- Controls: `l1` Level of input 1; `l2` Level of input 2; `l3` Level of input 3; `l4` Level of input 4.

**VCA** (`vca`): Amplifier controlled by a signal: an envelope on CV shapes the volume.

- Jacks: `in` The signal to amplify; `cv` The control: 0 silent, 1 full; `out` The result.
- Controls: `gain` Gain applied to the input; `amount` How much CV controls the gain: 0 ignores it, 1 is fully controlled; `response` Linear, or exponential (more natural for fades).

**ATTENUVERTER** (`atten`): Scales a signal, or turns it upside down with a negative amount.

- Jacks: `in` Input; `out` Input × AMOUNT.
- Controls: `amount` Multiplier, −1 to 1.

**OFFSET** (`offset`): Adds a constant: shifts a control, or a pitch in semitones.

- Jacks: `in` Input (unconnected: 0); `out` Input + OFFSET.
- Controls: `offset` Constant added (semitones when it goes to a pitch).

**MULTIPLE** (`mult`): Four copies of one signal.

- Jacks: `in` Input; `o1` Copy; `o2` Copy; `o3` Copy; `o4` Copy.

**INVERTER** (`invert`): The signal upside down.

- Jacks: `in` Input; `out` Minus the input.

**QUANTIZER** (`quant`): Snaps a pitch to the notes of a scale.

- Jacks: `in` Pitch to snap; `trig` Snaps only at rising edges (unconnected: always); `out` The snapped pitch; `changed` A pulse at each new note.
- Controls: `scale` The scale the pitch is snapped to; `root` The scale's first note.

**GATE TOOL** (`gatetool`): Turns any signal into triggers, gates of a set length, or its inverse.

- Jacks: `in` Any signal (high above 0.5); `trig` 1 ms trigger at each rising edge; `gate` A gate of LENGTH from each edge; `inv` High when the input is low.
- Controls: `length` Length of the gate output.


### Voice

**SUM** (`sum`): Adds all voices into one signal: put it before a filter shared by every voice (paraphonic).

- Jacks: `in` The voices to add; `out` Their sum.

**OUTPUT** (`output`): Where the patch is heard: left (or mono) and right.

- Jacks: `l` Left, or both sides when R is unconnected; `r` Right.
- Controls: `level` Level of the patch at its output.


### Sequencing

**CLOCK** (`clock`): Gates at a division of the session tempo, with the transport or free.

- Jacks: `clock` The clock gates.
- Controls: `div` Length of one clock cycle in bars or beats; `gate` Part of each cycle the gate stays high; `mode` auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.

**CLOCK DIV** (`clockdiv`): Divides or multiplies a clock.

- Jacks: `clock` The clock to divide or multiply; `reset` Starts the count again; `out` The new clock.
- Controls: `ratio` /N lets every Nth pulse through; xN gives N pulses per input period.

**STEP SEQ** (`seq`): Step sequencer: up to 16 steps of pitch, gate, velocity and ratchets.

- Jacks: `clock` Advances a step at each rising edge (unconnected: DIVISION with the transport); `reset` Back to the first step; `pitch` The step's pitch; `gate` The step's gate (ratchets repeat it); `vel` The step's velocity.
- Controls: `steps` Number of steps played; `div` Length of a step when CLOCK is unconnected; `gate` Part of each step (or ratchet) the gate stays high; `mode` auto: with the transport while it plays, free when stopped; transport: only while playing; free: always; `octave` Octave added to every step.
- Per step (1–16): pitch (semitones from C4), gate on/off, velocity, ratchet 1–4.

**EUCLID** (`euclid`): Euclidean rhythm: a number of pulses spread evenly over a number of steps.

- Jacks: `clock` Advances a step at each rising edge (unconnected: DIVISION); `reset` Back to the first step; `gate` High on the pulses; `accent` High on the empty steps.
- Controls: `steps` Length of the pattern; `pulses` Pulses spread over the steps; `rotate` Rotates the pattern by steps; `div` Length of a step when CLOCK is unconnected; `gate` Part of each step the gate stays high; `mode` auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.

**ARP** (`arp`): Arpeggiator: plays the held notes one after another in an order, over octaves.

- Jacks: `clock` Next note at each rising edge (unconnected: DIVISION); `reset` Back to the first note; `pitch` The note's pitch; `gate` The note's gate; `vel` The velocity of the held notes.
- Controls: `order` Up, down, up and down, random, or in the order played; `octaves` Octaves the pattern spans; `div` Length of a note when CLOCK is unconnected; `gate` Part of each note the gate stays high; `mode` auto: with the transport while it plays, free when stopped; transport: only while playing; free: always.


## Limits (0.28.0)

- Recorded notes of a patch track cannot be edited (the tracker is the way to write and edit notes).
- MIDI: notes and "all notes off" from every connected device, on all channels; no pitch bend, controllers or MIDI out.
- The triangle is the integrated band-limited square (its corners are not BLAMP-corrected); hard sync restarts the cycle
  without band-limiting the jump.
- Patches are kept in the session (presets included); patch files and a preset library are 1.x.
- Tracker: no loops of the song by jumps (a jump back ends it), no per-channel inserts (the track's inserts apply to all
  channels), no sample instruments other than SoundFonts, no MOD/XM/IT import.
- Render gives the instrument's own sound; the track's inserts stay on the instrument track (exports of the mix include
  them).
