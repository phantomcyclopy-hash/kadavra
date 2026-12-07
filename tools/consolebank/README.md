# Kadavra Console Bank — the generator

Builds `app/src/main/assets/soundfonts/kadavra-console.sf2`, the SoundFont Kadavra ships with (0.63.0). It is a General
MIDI bank in the spirit of a console-era bank: round, soft and warm. Samples are at 32 kHz (16 or 22.05 kHz for low
zones), loops are short and seamless, and levels are hot. A few recorded sources fill in where synthesis falls short.

## What is in it
- **Bank 0, programs 0–127 (General MIDI).** Most are synthesized here:
  - FM: electric pianos, bells, pads;
  - extended Karplus-Strong: guitars, basses, harp-like plucks, sitar, banjo, koto;
  - subtractive: strings, brass, reeds, flutes, leads, pads;
  - drawbar organs, formant voices (choirs), modal bars and bells;
  - water drops and sound effects.
- **Bank 1, the bank's own voices.** Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Breathy Flute, Aero Pad,
  Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle.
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
#   ffmpeg -i C4v10.flac -t 4 -ac 1 -ar 32000 -f f32le $SALAMANDER_DIR/C4v10.f32   (layers 8, 10, 13)
export SALAMANDER_DIR=/path/to/f32  VCSL_DIR=/path/to/VCSL
python3 -I build.py out.sf2 report.json     # ~20 s; prints the size
python3 -I qa.py out.sf2                    # loop seams (clicks) and tuning, without listening
python3 -I demo.py out.sf2 demo             # demo.f32: bossa nova, Frutiger Aero, a tour of the families
python3 -I inventory.py out.sf2 inv.json inv.md   # every preset: source, licence, zones, layers, loops, size, measured quality
```
Needs Python 3 with numpy and scipy. `sf2play.py` plays the bank the way Kadavra's SoundFont player does: zones,
linear interpolation, loops, envelope, attenuation.

A new version of the bank is a new file name in the app: `ConsoleBank.VERSION`. Songs keep the copy they were made
with.

## Inventory and quality criteria (0.80.0)
`inventory.py` reads a built bank and writes, per preset:
- where its sound comes from, and its licence;
- its zones, velocity layers, loops, rates and size;
- its quality measured without listening: worst loop seam, worst tuning, brightness, level.

`inventory_console1.json` is the shipped bank's baseline. `docs/CONSOLE_BANK.md` holds the inventory, the quality
criteria (C1–C10) every new sound must meet, and the plan of three families (Console Original, Acoustic Natural,
Experimental Signature).

