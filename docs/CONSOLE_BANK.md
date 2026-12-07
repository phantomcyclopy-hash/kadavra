# Kadavra Console Bank — inventory, quality criteria and families (F10.E)

This is phase F10.E of `docs/MASTER_PLAN.md`: grow the bank without losing its identity. The plan was to take an
inventory first, write objective quality criteria, and only then build. Sections 1–5 (0.80.0) did the first two and
laid out three families. **Section 6 is what was built in 0.82.0** after your decisions: one bank, Bank 2, inside the
app, with no new families. Section 7 is its inventory.

- The inventory: `tools/consolebank/inventory.py`. It reads the shipped SoundFont itself, not the generator's settings.
- The data: `tools/consolebank/inventory_console1.json` (the baseline). `ConsoleBankTest` checks that it describes
  the shipped file.

## 1. What the bank is now (Console Original, `Kadavra_Console_1.sf2`, built in 0.63.0)

| | |
|---|---|
| File | 18.0 MB (`kadavra-console.sf2` in the app's assets, uncompressed in the APK) |
| Presets | 143: 128 General MIDI (bank 0), 11 own voices (bank 1), 3 kits and the Brushes alias (bank 128) |
| Samples | 573 (17.94 MB of 16-bit mono at 16, 22.05 and 32 kHz) |
| Recorded sources | 18 presets (piano: Salamander; harpsichord, mallets, tubular bells, harp, timpani, saxophones, kalimba, agogô, woodblock: VCSL); everything else is synthesized by the generator; the kits mix synthesis and VCSL percussion |
| Velocity layers | **none**: every preset has one layer. Velocity changes level, envelope and filter, not the sample |
| Articulations, round robin, release samples | one articulation per program; no round robin; no release samples |
| Loops | median seam excess 0.0 dB (no click); worst 20.1 dB, on 0:124 Telephone (its ring is a fast pulse the seam measure reads as an edge — to be checked by ear) |
| Tuning (pitched, harmonic programs) | median of each preset's worst sample 1.3 cents |
| Memory | the player maps the file (`Sf2.load`, `FileChannel.map`): only the pages a song plays are read in. On-demand loading exists already, at the system's level |

**Flags to check by ear** (above 20 cents at a zone's root, pitched programs): 0:0 Grand Piano (38.2 cents), 0:1 Bright Piano (38.2 cents), 0:3 Honky-tonk (38.2 cents), 0:5 E.Piano 2 (27.8 cents), 0:6 Harpsichord (25.9 cents), 0:46 Harp (94.9 cents), 0:49 Slow Strings (20.8 cents), 0:50 Syn Strings 1 (21.9 cents).

- **Range ends**: the piano's top zone (A7, root 105, +38 cents; pianos are stretch-tuned sharp at the top), the
  harpsichord's lowest zone (F1) and the harp's lowest (C1, +95 cents). Where the fundamental is weak, the measure can
  lock onto noise or a partial.
- **Detuned by design**: E.Piano 2 (operators detuned ±3 cents) and the two string pads (unison voices spread over
  ±14 cents). The strongest peak sits off the nominal pitch while the sound is centred.
- Until an ear says otherwise, these are measurement limits.
- A tuning error found by ear would be fixed in the Console Original; that is not a change of timbre.

Size by family (each sample counted once):

| Family | KB |
|---|---|
| Piano | 1501 |
| Chromatic percussion | 873 |
| Organ | 728 |
| Guitar | 723 |
| Bass | 647 |
| Strings | 946 |
| Ensemble | 821 |
| Brass | 1160 |
| Reed | 575 |
| Pipe | 847 |
| Synth lead | 584 |
| Synth pad | 1138 |
| Synth effects | 1084 |
| Ethnic | 586 |
| Percussive | 697 |
| Sound effects | 264 |
| Own voice | 1120 |
| Kit | 3172 |

Recorded presets and their licences:

| Preset | Source | Licence |
|---|---|---|
| 0:0 Grand Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) |
| 0:1 Bright Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) |
| 0:3 Honky-tonk | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) |
| 0:6 Harpsichord | VCSL harpsichord (recorded) | CC0 1.0, Versilian Studios |
| 0:9 Glockenspiel | VCSL glock (recorded) | CC0 1.0, Versilian Studios |
| 0:11 Vibraphone | VCSL vibes (recorded) | CC0 1.0, Versilian Studios |
| 0:12 Marimba | VCSL marimba (recorded) | CC0 1.0, Versilian Studios |
| 0:13 Xylophone | VCSL xylo (recorded) | CC0 1.0, Versilian Studios |
| 0:14 Tubular Bells | VCSL chimes (recorded) | CC0 1.0, Versilian Studios |
| 0:46 Harp | VCSL harp (recorded) | CC0 1.0, Versilian Studios |
| 0:47 Timpani | VCSL timpani (recorded) | CC0 1.0, Versilian Studios |
| 0:64 Soprano Sax | VCSL sax (recorded) | CC0 1.0, Versilian Studios |
| 0:65 Alto Sax | VCSL sax (recorded) | CC0 1.0, Versilian Studios |
| 0:66 Tenor Sax | VCSL sax (recorded) | CC0 1.0, Versilian Studios |
| 0:67 Baritone Sax | VCSL sax (recorded) | CC0 1.0, Versilian Studios |
| 0:108 Kalimba | VCSL kalimba (recorded) | CC0 1.0, Versilian Studios |
| 0:113 Agogo | VCSL agogo (recorded) | CC0 1.0, Versilian Studios |
| 0:115 Woodblock | VCSL woodblock (recorded) | CC0 1.0, Versilian Studios |

## 2. Quality criteria (checked before any sound ships)

Measured by `inventory.py` and `qa.py` without listening, except C10.

| # | Criterion | Measure | Threshold | Applies to |
|---|---|---|---|---|
| C1 | **Provenance** | every sample: source URL, author, licence | CC0, or CC-BY with the credit in the bank's INFO, the manual and the README. No NC, ND or SA | all |
| C2 | **Loops** | seam excess (high-frequency energy at the seam against the loop's own, `qa.py`) | ≤ 6 dB at every loop | all looped samples |
| C3 | **Tuning** | f0 at the zone's root | worst ≤ 10 cents, median ≤ 3. Range extremes and inharmonic instruments (bells, timpani, stretch-tuned piano) are checked by ear and noted | pitched, harmonic programs |
| C4 | **Level** | median level of a program's samples | within ±3 dB of its family's median at the render velocity | all |
| C5 | **Identity** (Console Original) | brightness ×f0 and level against `inventory_console1.json` | within ±10 % and ±1 dB of the baseline: the Console Original cannot drift | Console Original |
| C6 | **Velocity** | layers per preset; brightness per layer | piano ≥ 4 layers, other acoustic instruments ≥ 2 where the source has them; brightness rises with each layer | Acoustic Natural |
| C7 | **Noise** | level before the attack and in the tail before the loop | ≤ −60 dBFS | recorded sources |
| C8 | **Size and memory** | file size; pages touched by a typical song | each family its own file. Console Original stays 18 MB, Acoustic Natural ≤ 40 MB, Experimental Signature ≤ 10 MB. A preset's samples contiguous, so a song reads only what it plays | all |
| C9 | **Coverage** | zones per key range, as `ConsoleBankTest` checks today | every melodic preset covers the keyboard; kits on the GM drum map | all |
| C10 | **Listening** | a demo render per family (`demo.py`), compared with the Console Original | your approval | every new family and every changed preset |

## 3. The three families

The Console Bank becomes three SoundFont files, so the Console Original never changes and a song keeps the copy it was
made with (`ConsoleBank.VERSION`).

1. **Console Original**: today's file, unchanged. `inventory_console1.json` is its fingerprint (C5). It stays the
   first instrument in + Add.
2. **Acoustic Natural** (new, e.g. `Kadavra_Acoustic_1.sf2`): acoustic instruments in more detail.
   - **Sources, all with free licences checked against their own pages**:
     - Salamander Grand Piano V3 (CC-BY 3.0, already credited) with more velocity layers;
     - **VSCO 2 Community Edition** (Versilian Studios, CC0 1.0, `github.com/sgossner/VSCO-2-CE`): strings, brass and
       woodwinds as sections and solos, orchestral percussion;
     - **VCSL** (CC0 1.0): guitars, harp, keyboards, mallets, percussion.
   - **Articulations** (sustain, staccato, pizzicato…) become separate presets: Kadavra's SoundFont player has no
     keyswitches.
   - **Round robin**: SoundFont has no round robin of its own, and the player plays the first sample. It would need a
     player change, which is evaluated, not assumed.
3. **Experimental Signature** (new, e.g. `Kadavra_Signature_1.sf2`): Kadavra's own textures, synthesizers, drones and
   pads.
   - Made by the generator's engines (FM, Karplus-Strong, modal, formant voices) and resampled from Kadavra's modules
     (Safo clouds, Guglielmo drones), all CC0.
   - Small, because the loops are short.

## 4. Your decisions before building

1. **Where Acoustic Natural lives.** Kadavra has no internet access, so it cannot download a bank. Either it ships
   inside the app (the APK grows by up to about 40 MB), or it is a file you import into the bank (+ Add → SoundFont →
   Import), built and published alongside the app's releases.
2. **Which family first.** Experimental Signature is cheap and fully ours; Acoustic Natural is the larger work.
3. **The flags above, by ear.** The piano's top zone, the harpsichord's and the harp's lowest. If one is out, it is
   fixed in the Console Original.

## 5. Inventory (every preset)

The KB column counts shared samples in each preset that uses them; the family table above counts them once.
Brightness is the spectral centroid of the first 0.3 s relative to the note's f0. Level is the RMS of the first 0.4 s.
Tuning on unpitched presets (kits, effects) is not meaningful.

| Bank:prog | Name | Family | Source | Licence | Samples | Vel. layers | Looped | Rates (Hz) | KB | Worst seam dB | Worst tune ¢ | Brightness ×f0 | Level dB |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 0:0 | Grand Piano | Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) | 15 | 1 | 0 | 16000, 22050, 32000 | 949.0 | — | 38.2 | 2.72 | -10.2 |
| 0:1 | Bright Piano | Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) | 15 | 1 | 0 | 16000, 22050, 32000 | 949.0 | — | 38.2 | 2.72 | -10.2 |
| 0:2 | Electric Grand | Piano | synthesized: fm | CC0 (own synthesis) | 6 | 1 | 6 | 16000, 22050, 32000 | 122.9 | 0.5 | 0.6 | 1.86 | -6.2 |
| 0:3 | Honky-tonk | Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) | 15 | 1 | 0 | 16000, 22050, 32000 | 949.0 | — | 38.2 | 2.72 | -10.2 |
| 0:4 | E.Piano 1 | Piano | synthesized: fm | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 103.9 | 0.2 | 2.7 | 1.43 | -6.5 |
| 0:5 | E.Piano 2 | Piano | synthesized: fm | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 103.9 | 0.6 | 27.8 | 4.52 | -8.2 |
| 0:6 | Harpsichord | Piano | VCSL harpsichord (recorded) | CC0 1.0, Versilian Studios | 6 | 1 | 6 | 16000, 22050, 32000 | 136.3 | 1.4 | 25.9 | 7.71 | -10.5 |
| 0:7 | Clavinet | Piano | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 85.4 | 1.7 | 0.9 | 8.19 | -16.1 |
| 0:8 | Celesta | Chromatic percussion | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 85.2 | 0.4 | 0.2 | 1.15 | -6.4 |
| 0:9 | Glockenspiel | Chromatic percussion | VCSL glock (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 32000 | 142.5 | 0.4 | 0.6 | 1.58 | -12.7 |
| 0:10 | Music Box | Chromatic percussion | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 80.6 | 0.7 | 0.2 | 1.13 | -6.4 |
| 0:11 | Vibraphone | Chromatic percussion | VCSL vibes (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 113.6 | 0.2 | 1.9 | 1.66 | -6.1 |
| 0:12 | Marimba | Chromatic percussion | VCSL marimba (recorded) | CC0 1.0, Versilian Studios | 6 | 1 | 6 | 16000, 22050, 32000 | 152.3 | 0.3 | 5.9 | 1.27 | -9.1 |
| 0:13 | Xylophone | Chromatic percussion | VCSL xylo (recorded) | CC0 1.0, Versilian Studios | 5 | 1 | 5 | 22050, 32000 | 123.1 | 0.4 | 5.1 | 1.04 | -14.0 |
| 0:14 | Tubular Bells | Chromatic percussion | VCSL chimes (recorded) | CC0 1.0, Versilian Studios | 2 | 1 | 2 | 22050, 32000 | 91.8 | 0.4 | 60.2 | 2.0 | -10.1 |
| 0:15 | Santur | Chromatic percussion | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 83.8 | -0.5 | 8.7 | 5.56 | -24.9 |
| 0:16 | Drawbar Organ | Organ | synthesized: organ | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 50.0 | 0.3 | 0.5 | 1.01 | -7.3 |
| 0:17 | Perc. Organ | Organ | synthesized: organ | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.8 | 0.8 | 0.6 | 1.2 | -7.7 |
| 0:18 | Rock Organ | Organ | synthesized: organ | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 50.0 | 0.5 | 0.5 | 1.22 | -6.1 |
| 0:19 | Church Organ | Organ | synthesized: organ | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 133.8 | 0.3 | 0.9 | 2.79 | -8.9 |
| 0:20 | Reed Organ | Organ | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 50.0 | 0.0 | 0.5 | 3.36 | -8.1 |
| 0:21 | Accordion | Organ | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.6 | 1.3 | 11.7 | 1.59 | -7.4 |
| 0:22 | Harmonica | Organ | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 0.4 | 0.2 | 2.43 | -5.3 |
| 0:23 | Bandoneon | Organ | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.6 | -0.2 | 1.3 | 2.68 | -8.9 |
| 0:24 | Nylon Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 131.3 | 0.7 | 0.4 | 2.88 | -8.8 |
| 0:25 | Steel Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 131.3 | 0.2 | 2.7 | 1.33 | -6.9 |
| 0:26 | Jazz Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 108.4 | 1.6 | 0.4 | 2.25 | -10.5 |
| 0:27 | Clean Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 93.8 | 2.0 | 0.6 | 2.98 | -12.7 |
| 0:28 | Muted Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 77.8 | 2.8 | 0.6 | 3.13 | -21.3 |
| 0:29 | Overdrive Gt | Guitar | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 49.9 | 5.1 | 0.6 | 7.55 | -6.6 |
| 0:30 | Distortion Gt | Guitar | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 49.9 | 1.7 | 0.6 | 9.62 | -6.1 |
| 0:31 | Gt Harmonics | Guitar | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 80.8 | 0.4 | 0.5 | 1.07 | -4.8 |
| 0:32 | Acoustic Bass | Bass | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 32000 | 80.7 | 0.0 | 2.4 | 1.64 | -8.8 |
| 0:33 | Fingered Bass | Bass | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 32000 | 80.7 | 0.9 | 2.8 | 8.14 | -10.5 |
| 0:34 | Picked Bass | Bass | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 32000 | 58.8 | 0.8 | 2.8 | 3.79 | -12.2 |
| 0:35 | Fretless Bass | Bass | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 32000 | 88.8 | 2.9 | 2.8 | 1.59 | -7.6 |
| 0:36 | Slap Bass 1 | Bass | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 32000 | 52.3 | 0.1 | 2.8 | 2.34 | -10.9 |
| 0:37 | Slap Bass 2 | Bass | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 32000 | 52.3 | 0.2 | 7.9 | 3.11 | -13.3 |
| 0:38 | Synth Bass 1 | Bass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 88.8 | 0.3 | 5.9 | 2.74 | -8.0 |
| 0:39 | Synth Bass 2 | Bass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 144.6 | -1.5 | 3.5 | 3.38 | -7.4 |
| 0:40 | Violin | Strings | synthesized: sub | CC0 (own synthesis) | 5 | 1 | 5 | 22050, 32000 | 158.7 | 0.2 | 0.8 | 3.38 | -6.1 |
| 0:41 | Viola | Strings | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.3 | 0.2 | 0.6 | 3.15 | -6.2 |
| 0:42 | Cello | Strings | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 97.4 | 3.0 | 1.0 | 3.64 | -6.1 |
| 0:43 | Contrabass | Strings | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 32000 | 67.0 | -0.0 | 2.8 | 4.14 | -7.8 |
| 0:44 | Tremolo Str | Strings | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.6 | -5.3 | 9.4 | 2.12 | -12.0 |
| 0:45 | Pizzicato Str | Strings | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 73.8 | 0.9 | 0.9 | 2.66 | -12.9 |
| 0:46 | Harp | Strings | VCSL harp (recorded) | CC0 1.0, Versilian Studios | 8 | 1 | 8 | 16000, 22050, 32000 | 258.4 | 2.0 | 94.9 | 1.38 | -9.8 |
| 0:47 | Timpani | Strings | VCSL timpani (recorded) | CC0 1.0, Versilian Studios | 3 | 1 | 3 | 16000, 32000 | 96.1 | 0.8 | 41.9 | 2.59 | -15.6 |
| 0:48 | Strings | Ensemble | synthesized: sub | CC0 (own synthesis) | 6 | 1 | 6 | 16000, 22050, 32000 | 169.9 | 1.0 | 12.4 | 3.23 | -10.8 |
| 0:49 | Slow Strings | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 1.0 | 20.8 | 2.55 | -9.9 |
| 0:50 | Syn Strings 1 | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 144.9 | -2.5 | 21.9 | 1.86 | -9.9 |
| 0:51 | Syn Strings 2 | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | -1.3 | 15.3 | 2.87 | -8.0 |
| 0:52 | Choir Aahs | Ensemble | synthesized: voice | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.5 | 0.2 | 12.4 | 2.1 | -10.3 |
| 0:53 | Voice Oohs | Ensemble | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | 0.5 | 10.3 | 1.79 | -9.6 |
| 0:54 | Synth Voice | Ensemble | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | -0.2 | 0.9 | 7.93 | -9.4 |
| 0:55 | Orchestra Hit | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 0 | 16000, 22050, 32000 | 109.5 | — | 13.5 | 3.07 | -17.0 |
| 0:56 | Trumpet | Brass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 147.5 | 0.4 | 0.4 | 3.2 | -8.0 |
| 0:57 | Trombone | Brass | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 116.3 | 0.2 | 0.6 | 1.81 | -6.0 |
| 0:58 | Tuba | Brass | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 32000 | 72.2 | 0.2 | 2.8 | 2.62 | -8.0 |
| 0:59 | Muted Trumpet | Brass | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 136.8 | 0.1 | 0.5 | 3.84 | -9.1 |
| 0:60 | French Horn | Brass | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 123.2 | 0.2 | 3.0 | 2.13 | -6.9 |
| 0:61 | Brass | Brass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 181.4 | 0.6 | 6.8 | 2.4 | -8.8 |
| 0:62 | Synth Brass 1 | Brass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 191.3 | 2.0 | 7.1 | 4.6 | -11.2 |
| 0:63 | Synth Brass 2 | Brass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 191.3 | 2.0 | 9.1 | 2.35 | -8.4 |
| 0:64 | Soprano Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 22050, 32000 | 57.6 | 0.7 | 9.1 | 3.22 | -7.7 |
| 0:65 | Alto Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 49.8 | 0.1 | 9.1 | 1.98 | -7.0 |
| 0:66 | Tenor Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 42.1 | 0.9 | 1.1 | 4.85 | -11.0 |
| 0:67 | Baritone Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 41.9 | 0.3 | 3.0 | 2.96 | -9.1 |
| 0:68 | Oboe | Reed | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 0.4 | 0.6 | 2.71 | -9.0 |
| 0:69 | English Horn | Reed | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.5 | 0.1 | 0.5 | 1.73 | -6.6 |
| 0:70 | Bassoon | Reed | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 73.3 | 0.1 | 1.3 | 2.43 | -7.4 |
| 0:71 | Clarinet | Reed | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.7 | 0.1 | 0.4 | 2.2 | -3.6 |
| 0:72 | Piccolo | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 32000 | 114.3 | 0.6 | 0.2 | 2.15 | -7.4 |
| 0:73 | Flute | Pipe | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 140.6 | 0.5 | 0.2 | 2.87 | -8.3 |
| 0:74 | Recorder | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.4 | 0.0 | 0.2 | 1.3 | -5.1 |
| 0:75 | Pan Flute | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.4 | 1.2 | 0.2 | 2.83 | -11.7 |
| 0:76 | Bottle Blow | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.4 | 0.6 | 0.2 | 2.59 | -6.9 |
| 0:77 | Shakuhachi | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.5 | 0.4 | 0.2 | 3.29 | -9.2 |
| 0:78 | Whistle | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 32000 | 84.9 | -0.0 | 1.1 | 1.0 | -3.5 |
| 0:79 | Ocarina | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 1.7 | 0.2 | 1.55 | -3.7 |
| 0:80 | Square Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 34.4 | 0.1 | 0.2 | 2.95 | -3.2 |
| 0:81 | Saw Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 2.5 | 3.8 | 3.88 | -7.8 |
| 0:82 | Calliope | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.5 | 0.0 | 1.3 | 2.51 | -6.5 |
| 0:83 | Chiff Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 47.1 | 0.0 | 0.9 | 1.73 | -6.6 |
| 0:84 | Charang | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 131.4 | 0.9 | 2.4 | 4.81 | -5.3 |
| 0:85 | Voice Lead | Synth lead | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 51.2 | 0.0 | 0.9 | 1.79 | -7.9 |
| 0:86 | Fifths | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 1.3 | 0.6 | 3.52 | -8.2 |
| 0:87 | Bass & Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 59.1 | 3.4 | 2.6 | 3.48 | -7.4 |
| 0:88 | New Age Pad | Synth pad | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 186.0 | -0.4 | 7.1 | 1.65 | -7.9 |
| 0:89 | Warm Pad | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.7 | 10.3 | 1.62 | -7.7 |
| 0:90 | Polysynth | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 172.3 | 1.6 | 8.7 | 4.16 | -10.9 |
| 0:91 | Choir Pad | Synth pad | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | -4.6 | 10.3 | 1.8 | -8.2 |
| 0:92 | Bowed Pad | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.6 | 8.7 | 1.42 | -7.3 |
| 0:93 | Metal Pad | Synth pad | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 172.3 | 1.6 | 5.8 | 2.61 | -8.1 |
| 0:94 | Halo Pad | Synth pad | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | 1.2 | 5.0 | 7.97 | -10.1 |
| 0:95 | Sweep Pad | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 327.0 | -4.1 | 5.9 | 1.93 | -11.1 |
| 0:96 | Ice Rain | Synth effects | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 228.6 | 0.0 | 8.7 | 2.26 | -11.6 |
| 0:97 | Soundtrack | Synth effects | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.1 | 15.6 | 1.34 | -7.1 |
| 0:98 | Crystal | Synth effects | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 79.1 | 1.2 | 0.2 | 2.19 | -9.8 |
| 0:99 | Atmosphere | Synth effects | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 91.7 | 0.2 | 3.3 | 1.5 | -8.7 |
| 0:100 | Brightness | Synth effects | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | -1.4 | 9.1 | 2.34 | -8.5 |
| 0:101 | Goblins | Synth effects | synthesized: voice | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.2 | 51.5 | 5.57 | -10.7 |
| 0:102 | Echo Drops | Synth effects | synthesized: drops | CC0 (own synthesis) | 3 | 1 | 0 | 22050, 32000 | 201.7 | — | 76.5 | 0.91 | -15.5 |
| 0:103 | Star Theme | Synth effects | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 245.4 | 0.8 | 3.1 | 1.85 | -8.2 |
| 0:104 | Sitar | Ethnic | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 91.7 | 1.2 | 0.6 | 8.93 | -12.0 |
| 0:105 | Banjo | Ethnic | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 53.4 | 0.3 | 0.6 | 4.55 | -11.1 |
| 0:106 | Shamisen | Ethnic | synthesized: ks | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 53.4 | 0.1 | 0.6 | 1.41 | -10.2 |
| 0:107 | Koto | Ethnic | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 83.8 | 1.5 | 1.1 | 3.74 | -17.3 |
| 0:108 | Kalimba | Ethnic | VCSL kalimba (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 103.7 | 0.1 | 4.2 | 2.93 | -15.0 |
| 0:109 | Bagpipe | Ethnic | synthesized: sub | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 26.4 | 0.3 | 0.2 | 3.71 | -8.2 |
| 0:110 | Fiddle | Ethnic | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 0.2 | 1.2 | 4.3 | -6.0 |
| 0:111 | Shanai | Ethnic | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 76.2 | -0.0 | 0.2 | 2.13 | -8.5 |
| 0:112 | Tinkle Bell | Percussive | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 3 | 32000 | 78.7 | 0.7 | 0.2 | 1.58 | -9.8 |
| 0:113 | Agogo | Percussive | VCSL agogo (recorded) | CC0 1.0, Versilian Studios | 3 | 1 | 3 | 22050, 32000 | 79.0 | 2.9 | 2.0 | 5.27 | -16.6 |
| 0:114 | Steel Drums | Percussive | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 83.8 | 0.2 | 0.6 | 1.45 | -9.4 |
| 0:115 | Woodblock | Percussive | VCSL woodblock (recorded) | CC0 1.0, Versilian Studios | 2 | 1 | 0 | 22050, 32000 | 36.9 | — | 82.4 | 1.4 | -17.6 |
| 0:116 | Taiko | Percussive | synthesized: modal | CC0 (own synthesis) | 2 | 1 | 0 | 16000, 32000 | 93.8 | — | 12.0 | 1.07 | -11.6 |
| 0:117 | Melodic Tom | Percussive | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 0 | 16000, 22050, 32000 | 109.5 | — | 28.7 | 1.1 | -13.1 |
| 0:118 | Synth Drum | Percussive | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 0 | 16000, 22050, 32000 | 95.8 | — | 74.1 | 1.3 | -13.9 |
| 0:119 | Reverse Cymbal | Percussive | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 120.0 | — | 22.1 | 37.25 | -73.9 |
| 0:120 | Fret Noise | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 21.9 | — | 35.8 | 19.07 | -17.2 |
| 0:121 | Breath Noise | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 50.0 | — | 77.0 | 15.95 | -14.8 |
| 0:122 | Seashore | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 15.6 | -1.2 | 27.9 | 8.18 | -10.8 |
| 0:123 | Bird Tweet | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 62.5 | — | 35.8 | 4.66 | -8.8 |
| 0:124 | Telephone | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 8.1 | 20.1 | — | 1.31 | -8.9 |
| 0:125 | Helicopter | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 15.6 | -10.2 | 59.4 | 3.52 | -7.7 |
| 0:126 | Applause | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 15.6 | -67.3 | 5.5 | 17.59 | -18.5 |
| 0:127 | Gunshot | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 75.0 | — | 81.1 | 8.95 | -16.9 |
| 1:4 | Glossy EP | Own voice | synthesized: fm | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 108.5 | 0.4 | 2.7 | 1.45 | -6.3 |
| 1:11 | Aqua Vibes | Own voice | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 219.2 | -0.0 | 0.6 | 1.25 | -8.1 |
| 1:24 | Bossa Nylon | Own voice | synthesized: ks | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 131.3 | 2.0 | 0.4 | 2.34 | -8.5 |
| 1:32 | Bossa Upright | Own voice | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 32000 | 80.7 | 0.1 | 2.4 | 1.76 | -9.6 |
| 1:73 | Breathy Flute | Own voice | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 140.6 | 1.1 | 0.2 | 3.1 | -9.3 |
| 1:88 | Aero Pad | Own voice | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.9 | 9.8 | 1.75 | -7.9 |
| 1:89 | Sky Choir | Own voice | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | -0.2 | 10.3 | 8.97 | -10.3 |
| 1:98 | Glass Bell | Own voice | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 79.1 | 0.5 | 0.2 | 2.97 | -7.6 |
| 1:102 | Bubbles | Own voice | synthesized: bubbles | CC0 (own synthesis) | 3 | 1 | 0 | 22050, 32000 | 67.2 | — | 100.0 | 0.86 | -16.1 |
| 1:108 | Water Kalimba | Own voice | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 83.8 | 0.0 | 0.6 | 1.07 | -8.0 |
| 1:112 | Sparkle | Own voice | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 3 | 32000 | 69.4 | 0.2 | 0.2 | 1.51 | -12.6 |
| 128:0 | Console Kit | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1804.0 | — | 99.9 | 7.39 | -18.8 |
| 128:1 | Bossa Kit | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1745.3 | — | 99.9 | 7.39 | -18.8 |
| 128:2 | Aero Kit | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1668.3 | — | 99.9 | 6.06 | -17.9 |
| 128:40 | Brushes | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1745.3 | — | 99.9 | 7.39 | -18.8 |

## 6. Bank 2 (0.82.0): what was built

**Your decisions** (after 0.80.0):
- One bank, inside the app.
- No new families ("modes"). The current instruments get more quality and depth.
- A Telephone that sounds like one.
So Acoustic Natural and Experimental Signature (section 3) were folded into a single file, `Kadavra_Console_2.sf2`.
Bank 1 stays as it was in every song made with it.

| | Bank 1 (0.63.0) | Bank 2 (0.82.0) |
|---|---|---|
| File | 18.0 MB | 46.3 MB |
| Presets | 143 | 146 (+ Upright Piano, Spiccato Strings, Console Chirp in bank 1) |
| Samples | 573 | 1239 |
| Recorded presets | 18 | 39 (+ 20 from VSCO 2 CE, + Upright Piano) |
| Presets with velocity layers | 0 | 55 (piano 4; the others 2) |
| Worst loop seam | 20.1 dB (Telephone) | 5.8 dB |
| Tuning: median of each pitched preset's worst sample | 1.3 cents | 3.0 cents (2.9 by partials). Recordings with vibrato read wider; over all samples the median is 2.4 (`qa.py`) |

**What changed, preset by preset**:
- **Piano (0:0, 0:1, 0:3)**: Salamander layers 4, 6, 8 and 10. Layer 10 is Bank 1's, at velocities 101–127. Roots
  every minor third, where Salamander sampled (every sixth before).
- **Recorded from VSCO 2 CE (CC0)**, two dynamics where the source has them:
  - Strings: 40 Violin, 41 Viola, 42 Cello, 43 Contrabass, 44 Tremolo, 45 Pizzicato, 48 Strings, 49 Slow Strings
    (48 with a slower attack).
  - Brass: 56 Trumpet, 57 Trombone, 58 Tuba, 59 Muted Trumpet, 60 French Horn, 61 Brass (an ensemble across the keys).
  - Woodwinds: 68 Oboe, 69 English Horn (the oboe, lower), 70 Bassoon, 71 Clarinet, 72 Piccolo and 73 Flute (one
    dynamic recorded).
- **Struck and plucked engines** (FM, Karplus-Strong, modal; 33 programs): a second layer for velocities 1–84. It is
  the engine struck at 0.55 of its velocity, low-passed to 0.8 of the loud layer's brightness.
- **0:124 Telephone**: a bell telephone. Two bells (partials 1, 2.32, 4.25, 6.63) are struck by a clapper at 20 Hz,
  looped, ringing while held.
- **1:124 Console Chirp**: Bank 1's Telephone, smoothed (a 20 Hz gate without hard edges) and looped.

**Identity (C5)**: the programs not listed above are identical to Bank 1 at full velocity, zone by zone.
- `identity.py` compares Bank 1 with the shipped file. Only the presets above differ.
- Within the piano, two zones keep Bank 1's recording at a lower sample rate, because they now cover fewer keys.
- Why the build can promise this: the generator draws phases and noise from one random stream. Each program now
  starts from the state it had when Bank 1 was built (`rng_console1.json`). Without that, every program after a
  changed one would have come out different. Measured before the fix: 49 presets drifted.

**The criteria (section 2), measured on the shipped file**:
- **C1 Provenance**: VSCO 2 CE is CC0 1.0. Its LICENSE in the repository was read. Credits are in the bank's INFO, the
  app's manual, `ConsoleBank.CREDIT` and the generator's README.
- **C2 Loops**: worst 5.8 dB, median −0.4 dB (threshold 6). **Met.**
- **C3 Tuning**: median 2.4 cents (threshold 3). **Met.**
  - The VSCO recordings are corrected by their measured tuning.
  - One file was named a semitone off (the clarinet's "F#5" plays F5); it is moved to the note it plays.
  - "Worst ≤ 10 cents" is not met at range ends and on inharmonic instruments. Flagged by the partials measure:
    - the pianos' top zones (stretch tuning);
    - glockenspiel, xylophone, kalimba and celesta, whose partials are not harmonic;
    - the drawbar organ (its drawbars are sub-octaves and fifths);
    - Tremolo (bow noise);
    - the Upright Piano's top.
  - Every one of these besides Tremolo and the Upright is unchanged from Bank 1, which you heard as in tune.
- **C4 Level**: the new presets sit within ±3 dB of their families' medians, except Telephone (+3.6 dB; sound effects
  vary). The outliers that remain are Bank 1's, unchanged.
- **C5 Identity**: **met**, as above.
- **C6 Velocity**: piano 4 layers, every acoustic source with its recorded dynamics, engines 2. Brightness rises with
  each layer in 51 of 52 layered presets. The exception is 0:44 Tremolo, whose soft recording carries more bow noise.
- **C7 Noise**: not measured in this delivery. The recordings are trimmed at their attack.
- **C8 Size**: 46.3 MB in one file, against the 58 MB the separate files would have taken (18 + up to 40). A song
  maps only the pages it plays. The APK grows by about 28 MB.
- **C9 Coverage**: every preset sounds on every key at seven velocities (`ConsoleBankTest`). **Met.**
- **C10 Listening**: a demo was sent with 0.82.0: the piano from pp to ff, a small orchestra, each instrument soft
  then loud, Telephone, Console Chirp and the new voices. **Waiting for your ears.**

**Left for later**: round robin and release samples (the player has neither); the VSCO organ (its file names are
unclear) and orchestral percussion (timpani stays VCSL); Tremolo's soft layer; C7.

## 7. Inventory of Bank 2 (every preset)

`tools/consolebank/inventory_console2.json`; the two tuning columns are `qa.py`'s strongest-peak measure and the
partials measure (0.82.0).

| Bank:prog | Name | Family | Source | Licence | Samples | Vel. layers | Looped | Rates (Hz) | KB | Worst seam dB | Worst tune ¢ | Worst tune ¢ (partials) | Brightness ×f0 | Level dB |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 0:0 | Grand Piano | Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) | 120 | 4 | 0 | 16000, 22050, 32000 | 7288.9 | — | 99.2 | 42.7 | 2.21 | -10.1 |
| 0:1 | Bright Piano | Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) | 120 | 4 | 0 | 16000, 22050, 32000 | 7288.9 | — | 99.2 | 42.7 | 2.21 | -10.1 |
| 0:2 | Electric Grand | Piano | synthesized: fm | CC0 (own synthesis) | 12 | 2 | 12 | 16000, 22050, 32000 | 245.8 | 0.5 | 0.6 | 3.7 | 1.69 | -6.0 |
| 0:3 | Honky-tonk | Piano | Salamander Grand Piano V3 (recorded) | CC-BY 3.0, Alexander Holm (credited) | 120 | 4 | 0 | 16000, 22050, 32000 | 7288.9 | — | 99.2 | 42.7 | 2.21 | -10.1 |
| 0:4 | E.Piano 1 | Piano | synthesized: fm | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 207.7 | 0.3 | 2.7 | 2.3 | 1.36 | -6.2 |
| 0:5 | E.Piano 2 | Piano | synthesized: fm | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 207.7 | 0.6 | 27.8 | 4.6 | 2.69 | -8.0 |
| 0:6 | Harpsichord | Piano | VCSL harpsichord (recorded) | CC0 1.0, Versilian Studios | 6 | 1 | 6 | 16000, 22050, 32000 | 136.3 | 1.4 | 25.9 | 7.1 | 7.71 | -10.5 |
| 0:7 | Clavinet | Piano | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 22050, 32000 | 170.8 | 1.7 | 0.9 | 0.7 | 4.37 | -15.1 |
| 0:8 | Celesta | Chromatic percussion | synthesized: modal | CC0 (own synthesis) | 8 | 2 | 8 | 22050, 32000 | 170.5 | 0.4 | 0.2 | 29.5 | 1.02 | -7.2 |
| 0:9 | Glockenspiel | Chromatic percussion | VCSL glock (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 32000 | 142.5 | 0.4 | 0.6 | 51.6 | 1.58 | -12.7 |
| 0:10 | Music Box | Chromatic percussion | synthesized: modal | CC0 (own synthesis) | 8 | 2 | 8 | 22050, 32000 | 161.3 | 0.7 | 0.2 | 0.0 | 1.03 | -7.1 |
| 0:11 | Vibraphone | Chromatic percussion | VCSL vibes (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 113.6 | 0.2 | 1.9 | 5.7 | 1.66 | -6.1 |
| 0:12 | Marimba | Chromatic percussion | VCSL marimba (recorded) | CC0 1.0, Versilian Studios | 6 | 1 | 6 | 16000, 22050, 32000 | 152.3 | 0.3 | 5.9 | 4.6 | 1.27 | -9.1 |
| 0:13 | Xylophone | Chromatic percussion | VCSL xylo (recorded) | CC0 1.0, Versilian Studios | 5 | 1 | 5 | 22050, 32000 | 123.1 | 0.4 | 5.1 | 50.9 | 1.04 | -14.0 |
| 0:14 | Tubular Bells | Chromatic percussion | VCSL chimes (recorded) | CC0 1.0, Versilian Studios | 2 | 1 | 2 | 22050, 32000 | 91.8 | 0.4 | 60.2 | 7.9 | 2.0 | -10.1 |
| 0:15 | Santur | Chromatic percussion | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 22050, 32000 | 167.5 | 1.1 | 8.7 | 7.7 | 4.61 | -23.0 |
| 0:16 | Drawbar Organ | Organ | synthesized: organ | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 50.0 | 0.3 | 0.5 | 49.8 | 1.01 | -7.3 |
| 0:17 | Perc. Organ | Organ | synthesized: organ | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.8 | 0.8 | 0.6 | 0.0 | 1.2 | -7.7 |
| 0:18 | Rock Organ | Organ | synthesized: organ | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 50.0 | 0.5 | 0.5 | 0.1 | 1.22 | -6.1 |
| 0:19 | Church Organ | Organ | synthesized: organ | CC0 (own synthesis) | 5 | 1 | 5 | 16000, 22050, 32000 | 133.8 | 0.3 | 0.9 | 0.1 | 2.79 | -8.9 |
| 0:20 | Reed Organ | Organ | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 50.0 | 0.0 | 0.5 | 0.0 | 3.36 | -8.1 |
| 0:21 | Accordion | Organ | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.6 | 1.3 | 11.7 | 3.5 | 1.59 | -7.4 |
| 0:22 | Harmonica | Organ | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 0.4 | 0.2 | 0.3 | 2.43 | -5.3 |
| 0:23 | Bandoneon | Organ | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.6 | -0.2 | 1.3 | 1.3 | 2.68 | -8.9 |
| 0:24 | Nylon Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 262.6 | 0.7 | 0.4 | 1.1 | 1.3 | -9.8 |
| 0:25 | Steel Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 262.6 | 0.2 | 2.7 | 2.6 | 1.17 | -8.4 |
| 0:26 | Jazz Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 216.8 | 1.6 | 0.4 | 0.9 | 1.35 | -9.6 |
| 0:27 | Clean Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 22050, 32000 | 187.6 | 2.0 | 0.6 | 1.6 | 2.37 | -11.3 |
| 0:28 | Muted Guitar | Guitar | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 22050, 32000 | 155.6 | 2.8 | 0.6 | 0.2 | 1.89 | -19.0 |
| 0:29 | Overdrive Gt | Guitar | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 49.9 | 5.1 | 0.6 | 0.6 | 7.55 | -6.6 |
| 0:30 | Distortion Gt | Guitar | synthesized: ks | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 49.9 | 1.7 | 0.6 | 0.7 | 9.62 | -6.1 |
| 0:31 | Gt Harmonics | Guitar | synthesized: modal | CC0 (own synthesis) | 8 | 2 | 8 | 22050, 32000 | 161.5 | 0.5 | 0.5 | 0.0 | 1.06 | -5.7 |
| 0:32 | Acoustic Bass | Bass | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 32000 | 161.4 | 0.0 | 2.4 | 1.7 | 1.25 | -8.8 |
| 0:33 | Fingered Bass | Bass | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 32000 | 161.4 | 0.9 | 2.8 | 1.5 | 2.45 | -9.4 |
| 0:34 | Picked Bass | Bass | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 32000 | 117.5 | 0.8 | 2.8 | 0.5 | 3.23 | -11.9 |
| 0:35 | Fretless Bass | Bass | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 32000 | 177.6 | 2.9 | 2.8 | 1.8 | 1.3 | -7.1 |
| 0:36 | Slap Bass 1 | Bass | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 32000 | 104.7 | 0.1 | 2.8 | 1.8 | 1.88 | -10.5 |
| 0:37 | Slap Bass 2 | Bass | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 32000 | 104.7 | 0.2 | 7.9 | 0.7 | 2.8 | -12.2 |
| 0:38 | Synth Bass 1 | Bass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 88.8 | 0.3 | 5.9 | 6.0 | 2.74 | -8.0 |
| 0:39 | Synth Bass 2 | Bass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 144.6 | -1.5 | 3.5 | 0.3 | 3.38 | -7.4 |
| 0:40 | Violin | Strings | VSCO 2 CE violin (recorded) | CC0 1.0, Versilian Studios | 30 | 2 | 30 | 16000, 22050, 32000 | 1493.4 | 1.8 | 45.4 | 6.1 | 4.38 | -12.5 |
| 0:41 | Viola | Strings | VSCO 2 CE viola (recorded) | CC0 1.0, Versilian Studios | 26 | 2 | 26 | 16000, 22050, 32000 | 1134.0 | 3.3 | 48.5 | 13.0 | 5.62 | -13.5 |
| 0:42 | Cello | Strings | VSCO 2 CE cello (recorded) | CC0 1.0, Versilian Studios | 26 | 2 | 26 | 16000, 22050, 32000 | 953.6 | 3.1 | 98.0 | 11.1 | 5.66 | -12.5 |
| 0:43 | Contrabass | Strings | VSCO 2 CE contrabass (recorded) | CC0 1.0, Versilian Studios | 26 | 2 | 26 | 16000, 32000 | 840.5 | 5.8 | 27.8 | 1.1 | 7.52 | -10.4 |
| 0:44 | Tremolo Str | Strings | VSCO 2 CE tremolo (recorded) | CC0 1.0, Versilian Studios | 38 | 2 | 38 | 16000, 22050, 32000 | 1259.5 | 3.5 | 93.4 | 32.3 | 6.67 | -11.5 |
| 0:45 | Pizzicato Str | Strings | VSCO 2 CE pizzicato (recorded) | CC0 1.0, Versilian Studios | 44 | 2 | 44 | 16000, 22050, 32000 | 1171.5 | 5.1 | 97.4 | 11.6 | 2.72 | -11.2 |
| 0:46 | Harp | Strings | VCSL harp (recorded) | CC0 1.0, Versilian Studios | 8 | 1 | 8 | 16000, 22050, 32000 | 258.4 | 2.0 | 94.9 | 4.2 | 1.38 | -9.8 |
| 0:47 | Timpani | Strings | VCSL timpani (recorded) | CC0 1.0, Versilian Studios | 3 | 1 | 3 | 16000, 32000 | 96.1 | 0.8 | 41.9 | 44.4 | 2.59 | -15.6 |
| 0:48 | Strings | Ensemble | VSCO 2 CE strings (recorded) | CC0 1.0, Versilian Studios | 40 | 2 | 40 | 16000, 22050, 32000 | 1635.3 | 1.4 | 27.8 | 4.8 | 6.43 | -13.1 |
| 0:49 | Slow Strings | Ensemble | VSCO 2 CE strings (recorded) | CC0 1.0, Versilian Studios | 40 | 2 | 40 | 16000, 22050, 32000 | 1635.3 | 1.4 | 27.8 | 4.8 | 6.43 | -13.1 |
| 0:50 | Syn Strings 1 | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 144.9 | -2.5 | 21.9 | 22.1 | 1.86 | -9.9 |
| 0:51 | Syn Strings 2 | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | -1.3 | 15.3 | 11.9 | 2.87 | -8.0 |
| 0:52 | Choir Aahs | Ensemble | synthesized: voice | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 115.5 | 0.2 | 12.4 | 9.8 | 2.1 | -10.3 |
| 0:53 | Voice Oohs | Ensemble | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | 0.5 | 10.3 | 2.6 | 1.79 | -9.6 |
| 0:54 | Synth Voice | Ensemble | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | -0.2 | 0.9 | 1.4 | 7.93 | -9.4 |
| 0:55 | Orchestra Hit | Ensemble | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 0 | 16000, 22050, 32000 | 109.5 | — | 13.5 | 8.0 | 3.07 | -17.0 |
| 0:56 | Trumpet | Brass | VSCO 2 CE trumpet (recorded) | CC0 1.0, Versilian Studios | 20 | 2 | 20 | 16000, 22050, 32000 | 847.1 | 0.8 | 13.3 | 7.3 | 2.59 | -10.5 |
| 0:57 | Trombone | Brass | VSCO 2 CE trombone (recorded) | CC0 1.0, Versilian Studios | 22 | 2 | 22 | 16000, 22050, 32000 | 747.2 | 1.3 | 4.9 | 0.5 | 2.56 | -9.7 |
| 0:58 | Tuba | Brass | VSCO 2 CE tuba (recorded) | CC0 1.0, Versilian Studios | 18 | 2 | 18 | 16000, 22050, 32000 | 590.9 | 2.8 | 17.6 | 7.1 | 4.32 | -10.1 |
| 0:59 | Muted Trumpet | Brass | VSCO 2 CE muted_trumpet (recorded) | CC0 1.0, Versilian Studios | 16 | 2 | 16 | 16000, 22050, 32000 | 676.2 | 2.0 | 12.5 | 15.9 | 6.44 | -12.7 |
| 0:60 | French Horn | Brass | VSCO 2 CE horn (recorded) | CC0 1.0, Versilian Studios | 22 | 2 | 22 | 16000, 22050, 32000 | 766.1 | 0.9 | 98.7 | 6.9 | 3.1 | -8.7 |
| 0:61 | Brass | Brass | VSCO 2 CE brass (recorded) | CC0 1.0, Versilian Studios | 28 | 2 | 28 | 16000, 22050, 32000 | 1053.7 | 2.8 | 17.6 | 7.3 | 3.98 | -10.9 |
| 0:62 | Synth Brass 1 | Brass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 191.3 | 2.0 | 7.1 | 5.0 | 4.6 | -11.2 |
| 0:63 | Synth Brass 2 | Brass | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 191.3 | 2.0 | 9.1 | 9.8 | 2.35 | -8.4 |
| 0:64 | Soprano Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 22050, 32000 | 57.6 | 0.7 | 9.1 | 2.9 | 3.22 | -7.7 |
| 0:65 | Alto Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 49.8 | 0.1 | 9.1 | 2.9 | 1.98 | -7.0 |
| 0:66 | Tenor Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 42.1 | 0.9 | 1.1 | 1.3 | 4.85 | -11.0 |
| 0:67 | Baritone Sax | Reed | VCSL sax (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 41.9 | 0.3 | 3.0 | 1.6 | 2.96 | -9.1 |
| 0:68 | Oboe | Reed | VSCO 2 CE oboe (recorded) | CC0 1.0, Versilian Studios | 18 | 2 | 18 | 22050, 32000 | 846.7 | 1.1 | 13.6 | 6.6 | 1.59 | -9.6 |
| 0:69 | English Horn | Reed | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.5 | 0.1 | 0.5 | 0.1 | 1.73 | -6.6 |
| 0:70 | Bassoon | Reed | VSCO 2 CE bassoon (recorded) | CC0 1.0, Versilian Studios | 20 | 2 | 20 | 16000, 22050, 32000 | 711.9 | 0.8 | 11.0 | 2.2 | 2.71 | -9.2 |
| 0:71 | Clarinet | Reed | VSCO 2 CE clarinet (recorded) | CC0 1.0, Versilian Studios | 22 | 2 | 22 | 16000, 22050, 32000 | 960.9 | 0.6 | 6.9 | 0.9 | 1.69 | -7.8 |
| 0:72 | Piccolo | Pipe | VSCO 2 CE piccolo (recorded) | CC0 1.0, Versilian Studios | 5 | 1 | 5 | 32000 | 284.3 | -0.4 | 7.1 | 3.6 | 2.07 | -7.7 |
| 0:73 | Flute | Pipe | VSCO 2 CE flute (recorded) | CC0 1.0, Versilian Studios | 10 | 1 | 10 | 22050, 32000 | 525.4 | -1.5 | 15.9 | 9.1 | 1.23 | -8.0 |
| 0:74 | Recorder | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.4 | 0.0 | 0.2 | 0.0 | 1.3 | -5.1 |
| 0:75 | Pan Flute | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.4 | 1.2 | 0.2 | 0.2 | 2.83 | -11.7 |
| 0:76 | Bottle Blow | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.4 | 0.6 | 0.2 | 30.6 | 2.59 | -6.9 |
| 0:77 | Shakuhachi | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.5 | 0.4 | 0.2 | 0.4 | 3.29 | -9.2 |
| 0:78 | Whistle | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 32000 | 84.9 | -0.0 | 1.1 | 36.6 | 1.0 | -3.5 |
| 0:79 | Ocarina | Pipe | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 1.7 | 0.2 | 0.3 | 1.55 | -3.7 |
| 0:80 | Square Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 34.4 | 0.1 | 0.2 | 0.0 | 2.95 | -3.2 |
| 0:81 | Saw Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 2.5 | 3.8 | 2.2 | 3.88 | -7.8 |
| 0:82 | Calliope | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 102.5 | 0.0 | 1.3 | 0.2 | 2.51 | -6.5 |
| 0:83 | Chiff Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 47.1 | 0.0 | 0.9 | 0.0 | 1.73 | -6.6 |
| 0:84 | Charang | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 131.4 | 0.9 | 2.4 | 1.6 | 4.81 | -5.3 |
| 0:85 | Voice Lead | Synth lead | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 51.2 | 0.0 | 0.9 | 0.8 | 1.79 | -7.9 |
| 0:86 | Fifths | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 1.3 | 0.6 | 0.0 | 3.52 | -8.2 |
| 0:87 | Bass & Lead | Synth lead | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 59.1 | 3.4 | 2.6 | 1.7 | 3.48 | -7.4 |
| 0:88 | New Age Pad | Synth pad | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 186.0 | -0.4 | 7.1 | 6.0 | 1.65 | -7.9 |
| 0:89 | Warm Pad | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.7 | 10.3 | 13.7 | 1.62 | -7.7 |
| 0:90 | Polysynth | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 172.3 | 1.6 | 8.7 | 6.8 | 4.16 | -10.9 |
| 0:91 | Choir Pad | Synth pad | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | -4.6 | 10.3 | 6.2 | 1.8 | -8.2 |
| 0:92 | Bowed Pad | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.6 | 8.7 | 0.1 | 1.42 | -7.3 |
| 0:93 | Metal Pad | Synth pad | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 172.3 | 1.6 | 5.8 | 5.0 | 2.61 | -8.1 |
| 0:94 | Halo Pad | Synth pad | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | 1.2 | 5.0 | 14.4 | 7.97 | -10.1 |
| 0:95 | Sweep Pad | Synth pad | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 327.0 | -4.1 | 5.9 | 4.5 | 1.93 | -11.1 |
| 0:96 | Ice Rain | Synth effects | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 228.6 | 0.0 | 8.7 | 7.3 | 2.26 | -11.6 |
| 0:97 | Soundtrack | Synth effects | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.1 | 15.6 | 4.9 | 1.34 | -7.1 |
| 0:98 | Crystal | Synth effects | synthesized: modal | CC0 (own synthesis) | 6 | 2 | 6 | 22050, 32000 | 158.1 | 1.2 | 0.2 | 0.1 | 1.45 | -8.3 |
| 0:99 | Atmosphere | Synth effects | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 22050, 32000 | 183.4 | 0.2 | 3.3 | 7.7 | 1.15 | -9.6 |
| 0:100 | Brightness | Synth effects | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | -1.4 | 9.1 | 4.0 | 2.34 | -8.5 |
| 0:101 | Goblins | Synth effects | synthesized: voice | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.2 | 51.5 | 9.6 | 5.57 | -10.7 |
| 0:102 | Echo Drops | Synth effects | synthesized: drops | CC0 (own synthesis) | 3 | 1 | 0 | 22050, 32000 | 201.7 | — | 76.5 | 54.1 | 0.91 | -15.5 |
| 0:103 | Star Theme | Synth effects | synthesized: fm | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 245.4 | 0.8 | 3.1 | 5.0 | 1.85 | -8.2 |
| 0:104 | Sitar | Ethnic | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 22050, 32000 | 183.3 | 1.2 | 0.6 | 0.3 | 8.63 | -12.2 |
| 0:105 | Banjo | Ethnic | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 22050, 32000 | 106.8 | 0.3 | 0.6 | 0.3 | 2.27 | -10.4 |
| 0:106 | Shamisen | Ethnic | synthesized: ks | CC0 (own synthesis) | 6 | 2 | 6 | 16000, 22050, 32000 | 106.8 | 0.4 | 0.6 | 0.2 | 1.32 | -10.6 |
| 0:107 | Koto | Ethnic | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 22050, 32000 | 167.5 | 1.5 | 1.1 | 11.5 | 2.4 | -16.6 |
| 0:108 | Kalimba | Ethnic | VCSL kalimba (recorded) | CC0 1.0, Versilian Studios | 4 | 1 | 4 | 16000, 22050, 32000 | 103.7 | 0.1 | 4.2 | 42.5 | 2.93 | -15.0 |
| 0:109 | Bagpipe | Ethnic | synthesized: sub | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 26.4 | 0.3 | 0.2 | 0.0 | 3.71 | -8.2 |
| 0:110 | Fiddle | Ethnic | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 97.4 | 0.2 | 1.2 | 5.4 | 4.3 | -6.0 |
| 0:111 | Shanai | Ethnic | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 22050, 32000 | 76.2 | -0.0 | 0.2 | 0.7 | 2.13 | -8.5 |
| 0:112 | Tinkle Bell | Percussive | synthesized: modal | CC0 (own synthesis) | 6 | 2 | 6 | 32000 | 157.4 | 0.7 | 0.2 | 0.3 | 1.22 | -12.5 |
| 0:113 | Agogo | Percussive | VCSL agogo (recorded) | CC0 1.0, Versilian Studios | 3 | 1 | 3 | 22050, 32000 | 79.0 | 2.9 | 2.0 | 9.5 | 5.27 | -16.6 |
| 0:114 | Steel Drums | Percussive | synthesized: modal | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 22050, 32000 | 167.6 | 0.2 | 0.6 | 0.0 | 1.28 | -9.1 |
| 0:115 | Woodblock | Percussive | VCSL woodblock (recorded) | CC0 1.0, Versilian Studios | 2 | 1 | 0 | 22050, 32000 | 36.9 | — | 82.4 | 49.7 | 1.4 | -17.6 |
| 0:116 | Taiko | Percussive | synthesized: modal | CC0 (own synthesis) | 2 | 1 | 0 | 16000, 32000 | 93.8 | — | 12.0 | 19.8 | 1.07 | -11.6 |
| 0:117 | Melodic Tom | Percussive | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 0 | 16000, 22050, 32000 | 109.5 | — | 28.7 | 48.1 | 1.1 | -13.1 |
| 0:118 | Synth Drum | Percussive | synthesized: modal | CC0 (own synthesis) | 3 | 1 | 0 | 16000, 22050, 32000 | 95.8 | — | 74.1 | 9.7 | 1.3 | -13.9 |
| 0:119 | Reverse Cymbal | Percussive | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 120.0 | — | 22.1 | 50.3 | 37.25 | -73.9 |
| 0:120 | Fret Noise | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 21.9 | — | 35.8 | 31.1 | 19.07 | -17.2 |
| 0:121 | Breath Noise | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 50.0 | — | 77.0 | 42.8 | 15.95 | -14.8 |
| 0:122 | Seashore | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 15.6 | -1.2 | 27.9 | 34.7 | 8.18 | -10.8 |
| 0:123 | Bird Tweet | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 62.5 | — | 35.8 | 38.4 | 4.66 | -8.8 |
| 0:124 | Telephone | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 50.6 | 3.6 | 10.7 | 10.8 | 4.36 | -9.2 |
| 0:125 | Helicopter | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 15.6 | -10.2 | 59.4 | 9.1 | 3.52 | -7.7 |
| 0:126 | Applause | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 15.6 | -67.3 | 5.5 | 48.7 | 17.59 | -18.5 |
| 0:127 | Gunshot | Sound effects | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 0 | 32000 | 75.0 | — | 81.1 | 11.2 | 8.95 | -16.9 |
| 1:0 | Upright Piano | Own voice | VSCO 2 CE upright (recorded) | CC0 1.0, Versilian Studios | 46 | 2 | 0 | 16000, 22050, 32000 | 3338.2 | — | 72.8 | 40.7 | 1.73 | -11.6 |
| 1:4 | Glossy EP | Own voice | synthesized: fm | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 216.9 | 0.7 | 2.7 | 3.2 | 1.37 | -6.3 |
| 1:11 | Aqua Vibes | Own voice | synthesized: modal | CC0 (own synthesis) | 4 | 1 | 4 | 16000, 22050, 32000 | 219.2 | -0.0 | 0.6 | 4.3 | 1.25 | -8.1 |
| 1:24 | Bossa Nylon | Own voice | synthesized: ks | CC0 (own synthesis) | 10 | 2 | 10 | 16000, 22050, 32000 | 262.6 | 2.0 | 0.4 | 0.9 | 1.15 | -9.6 |
| 1:32 | Bossa Upright | Own voice | synthesized: ks | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 32000 | 161.4 | 0.1 | 2.4 | 1.7 | 1.3 | -9.4 |
| 1:40 | Spiccato Strings | Own voice | VSCO 2 CE spiccato (recorded) | CC0 1.0, Versilian Studios | 22 | 2 | 22 | 16000, 22050, 32000 | 516.9 | 1.8 | 42.1 | 12.0 | 3.74 | -11.9 |
| 1:73 | Breathy Flute | Own voice | synthesized: sub | CC0 (own synthesis) | 4 | 1 | 4 | 22050, 32000 | 140.6 | 1.1 | 0.2 | 0.4 | 3.1 | -9.3 |
| 1:88 | Aero Pad | Own voice | synthesized: sub | CC0 (own synthesis) | 3 | 1 | 3 | 16000, 22050, 32000 | 79.2 | 0.9 | 9.8 | 4.0 | 1.75 | -7.9 |
| 1:89 | Sky Choir | Own voice | synthesized: voice | CC0 (own synthesis) | 2 | 1 | 2 | 22050, 32000 | 61.2 | -0.2 | 10.3 | 12.5 | 8.97 | -10.3 |
| 1:98 | Glass Bell | Own voice | synthesized: fm | CC0 (own synthesis) | 6 | 2 | 6 | 22050, 32000 | 158.1 | 0.5 | 0.2 | 0.0 | 2.09 | -7.6 |
| 1:102 | Bubbles | Own voice | synthesized: bubbles | CC0 (own synthesis) | 3 | 1 | 0 | 22050, 32000 | 67.2 | — | 100.0 | 36.4 | 0.86 | -16.1 |
| 1:108 | Water Kalimba | Own voice | synthesized: modal | CC0 (own synthesis) | 8 | 2 | 8 | 16000, 22050, 32000 | 167.6 | 0.5 | 0.6 | 0.0 | 1.02 | -9.0 |
| 1:112 | Sparkle | Own voice | synthesized: modal | CC0 (own synthesis) | 6 | 2 | 6 | 32000 | 138.8 | 0.2 | 0.2 | 0.0 | 1.26 | -14.8 |
| 1:124 | Console Chirp | Own voice | synthesized: fx | CC0 (own synthesis) | 1 | 1 | 1 | 32000 | 50.6 | -34.5 | 78.7 | 10.8 | 0.88 | -9.8 |
| 128:0 | Console Kit | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1804.0 | — | 99.9 | 67.8 | 7.39 | -18.8 |
| 128:1 | Bossa Kit | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1745.3 | — | 99.9 | 601.1 | 7.39 | -18.8 |
| 128:2 | Aero Kit | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1668.3 | — | 99.9 | 386.0 | 6.06 | -17.9 |
| 128:40 | Brushes | Kit | kit: synthesized + VCSL percussion | CC0 (own synthesis; VCSL CC0) | 53 | 1 | 0 | 16000, 22050, 32000 | 1745.3 | — | 99.9 | 601.1 | 7.39 | -18.8 |

