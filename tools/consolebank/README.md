# Kadavra Console Bank — the generator

Builds `app/src/main/assets/soundfonts/kadavra-console.sf2`, the SoundFont Kadavra ships with (0.63.0). It is a General
MIDI bank in the spirit of a console-era bank: round, soft and warm. Samples are at 32 kHz (16 or 22.05 kHz for low
zones), loops are short and seamless, and levels are hot. A few recorded sources fill in where synthesis falls short.

**Bank 2 (0.82.0, `Kadavra_Console_2.sf2` in the app):** velocity layers — the piano four (Salamander layers 4, 6, 8,
10), the struck and plucked engines two (a softer strike under the program as it was), every recording its softest and
loudest dynamics; strings, brass and woodwinds recorded (VSCO 2 CE); 0:124 Telephone a bell telephone that rings while
held; bank 1 adds Upright Piano, Spiccato Strings and Console Chirp (Bank 1's telephone). Every program not replaced
plays, at full velocity, exactly Bank 1's samples (`identity.py` checks it).

**Bank 3 (0.96.0, `Kadavra_Console_3.sf2`):** Bank 2 kept sample for sample (`sf2load.py` reads it back; a round
trip writes the same bytes) plus six families of the bank's own, all synthesized (CC0) by `eras.py`:
- bank 2 **Experimental** (glass drones, spectral fog, circuit-bent FM, ring-modulated bells, bowed metal, granular
  haze, a tape choir, a detuned organ, a feedback pad, an alien pluck);
- bank 3 **Breakcore** (reese bass, hoover, rave stab, gabber lead, jungle sub, acid line, break bell, static pad);
- bank 4 **Hyperpop** (supersaw, bubble pluck, vox chop, boom bass, sparkle bell, pump pad, pitched lead, plastic keys);
- bank 5 **Dreamcore** (liminal pad, pool room, mall choir, underwater keys, music box, distant strings, glow bell, sleep
  flute);
- bank 6 **Console era** (pulses 12/25/50 %, 4-bit wave bass and organ, stepped triangle, metallic noise, arcade lead,
  disc-era piano, strings and choir at a sound chip's rate and dull interpolation, cheap FM bass and brass, a handheld
  bell);
- bank 7 **Nostalgia** (toy piano, cassette keys, VHS strings, ringtone, Sunday organ, old radio voice, lullaby bell,
  cartoon whistle);
- kits 128:3 Breakcore, 128:4 Hyperpop, 128:5 Chip, 128:6 Lo-fi.
```
python3 -I expand.py bank2.sf2 out.sf2 report.json     # seconds; Bank 2 must be the shipped 46 MB file
python3 -I identity.py bank2.sf2 out.sf2                # 0 presets differing
python3 -I inventory.py out.sf2 inventory_console3.json inv.md
```
In the inventory the detuned, inharmonic and noise-built presets (supersaw, hoover, glass drone, bowed metal, granular
haze, static pad) read as "out of tune" by design.

## What is in it
- **Bank 0, programs 0–127 (General MIDI).** Most are synthesized here:
  - FM: electric pianos, bells, pads;
  - extended Karplus-Strong: guitars, basses, harp-like plucks, sitar, banjo, koto;
  - subtractive: strings, brass, reeds, flutes, leads, pads;
  - drawbar organs, formant voices (choirs), modal bars and bells;
  - water drops and sound effects.
- **Bank 1, the bank's own voices ("Kadavra voices" in the app).** Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon,
  Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle,
  Console Chirp.
- **Bank 128, the kits** on the GM drum map, with the GS extras 82–87: shaker, jingle bell, bell tree, castanets,
  surdo. The kits are 0 Console, 1 Bossa (brushes, cross-stick, felt kick, surdo, pandeiro) and 2 Aero (round kick,
  glass snap, synthetic hats, water-drop toms, shimmer, bubbles). 40 "Brushes" plays the Bossa kit. Hi-hats, whistles,
  guiros, cuícas, triangles and surdos have exclusive classes.

## Sources and licences
- **Synthesized sounds**: made by these scripts — CC0.
- **Piano (programs 0, 1, 3)**: Salamander Grand Piano V3 by Alexander Holm — **CC-BY 3.0**. Credit is in the bank's
  INFO, in the app's manual and in the README.
  - Source: https://github.com/sfzinstruments/SalamanderGrandPiano
- **Recorded instruments from VCSL** (Versilian Community Sample Library) — **CC0 1.0**:
  - mallets: vibraphone, marimba, xylophone, glockenspiel, tubular bells;
  - harp, harpsichord, kalimba, tenor sax, timpani;
  - the kits' acoustic percussion.
  - Source: https://github.com/sgossner/VCSL
- **Recorded instruments from VSCO 2 Community Edition** (Versilian Studios Chamber Orchestra 2) — **CC0 1.0** (0.82.0):
  - strings: solo violin, viola, cello and contrabass sections, tremolo, pizzicato, spiccato, the string ensemble;
  - brass: trumpet (open and muted), tenor trombone, tuba, French horn;
  - woodwinds: oboe (and English horn from it), bassoon, clarinet, flute, piccolo;
  - the upright piano (bank 1).
  - Source: https://github.com/sgossner/VSCO-2-CE (the folders used can be sparse-checked-out). `vsco.py` measures
    each folder's octave and each recording's tuning (its strongest partials), and moves a file named a semitone off
    (the clarinet's "F#5" plays F5) to the note it plays.

## The reference profile
`reference_profile.json` holds measurements of a console-era General MIDI SoundFont, made by `profile.py`: per preset,
the envelope times, loop use, sample rate and length, brightness (spectral centroid relative to the note) and attack.
It holds no audio, and that SoundFont is not distributed or needed to build. `build.py` uses its numbers in two ways:
- **brightness**: it sets each program's console low-pass so the program sits at the reference brightness, or a little
  rounder;
- **release times**: it reuses the reference's release times.

## Building
```
# Salamander: decode the samples (name pattern C4v10.flac …) to raw float32 mono at 32 kHz into $SALAMANDER_DIR:
#   ffmpeg -i C4v10.flac -t 4 -ac 1 -ar 32000 -f f32le $SALAMANDER_DIR/C4v10.f32   (Bank 2: layers 4, 6, 8, 10)
export SALAMANDER_DIR=/path/to/f32  VCSL_DIR=/path/to/VCSL  VSCO_DIR=/path/to/VSCO-2-CE
python3 -I build.py out.sf2 report.json     # ~2 min; prints the size
python3 -I identity.py old.sf2 out.sf2      # the presets whose full-velocity samples changed
python3 -I qa.py out.sf2                    # loop seams (clicks) and tuning, without listening
python3 -I demo.py out.sf2 demo             # demo.f32: bossa nova, Frutiger Aero, a tour of the families
python3 -I inventory.py out.sf2 inv.json inv.md   # every preset: source, licence, zones, layers, loops, size, measured quality
```
Needs Python 3 with numpy and scipy. `sf2play.py` plays the bank the way Kadavra's SoundFont player does: zones,
linear interpolation, loops, envelope, attenuation.

A new version of the bank is a new file name in the app: `ConsoleBank.VERSION`. Songs keep the copy they were made
with.

**Reproducible randomness (0.82.0).** The engines draw phases and noise from one random stream, so adding or changing a
program would shift every program after it. `rng_console1.json` holds the state each program started from when Bank 1
was built; `build.py` starts each program from it (`--no-replay` turns this off). Unchanged programs therefore come out
sample for sample as in Bank 1, and new programs continue the stream.

## Inventory and quality criteria (0.80.0)
`inventory.py` reads a built bank and writes, per preset:
- where its sound comes from, and its licence;
- its zones, velocity layers, loops, rates and size;
- its quality measured without listening: worst loop seam, worst tuning, brightness, level.

`inventory_console1.json` is Bank 1's fingerprint; `inventory_console2.json` describes the shipped Bank 2 (0.82.0, with
a second tuning measure, `tune_partials_worst_cents`: the median of the strongest three partials, which a weak
fundamental cannot pull off). `docs/CONSOLE_BANK.md` holds the inventory, the quality
criteria (C1–C10) every new sound must meet, and the plan of three families (Console Original, Acoustic Natural,
Experimental Signature).

