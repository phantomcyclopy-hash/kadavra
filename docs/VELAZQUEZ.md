# Velazquez: image to sound

Velazquez reads a picture and turns it into sound with a fixed, documented correspondence between visual features and sound
parameters. It is not a random sound attached to a picture: the same picture, parameters and seed always give the same audio
(tested), and every mapping below is covered by a test in `VelazquezTest`.

Code: `app/src/main/java/com/kadrava/audio/velazquez/` (`ImageGrid`, `VelazquezParams`, `VelazquezEngine`). Pure Kotlin, no Android.

## How the picture is read

1. **Import.** The picture is opened through the system document picker (read access only) and decoded through an input
   stream. The original file is never opened for writing. The decoder keeps a copy of at most 1024 px on its longest side
   (power-of-two subsampling, then a filtered scale). Transparent pixels are composited over black. EXIF rotation is not applied:
   a phone photo may be read sideways.
2. **Scan direction (SCAN).** Time always runs along the x axis of an oriented copy:

   | SCAN | time runs | pitch axis (top row = highest) |
   |---|---|---|
   | L>R | left to right | the picture's top is high |
   | R>L | right to left | the picture's top is high |
   | T>B | top to bottom | the picture's left edge is high |
   | B>T | bottom to top | the picture's left edge is high |

3. **Grid.** The oriented picture is box-averaged to a grid of *time columns* x *pitch rows* (SPECTRAL: up to 512 columns and
   ROWS rows; GRAIN: up to 256 columns; HARMONY: up to 256 columns and 24 rows; STEP: STEPS columns and one row per note).
4. **Features of each cell:**

   | Feature | Definition |
   |---|---|
   | lightness *L* | Rec. 709 luma `0.2126 R + 0.7152 G + 0.0722 B` (0..1), inverted if INVERT is on, then raised to GAMMA |
   | hue *H* | HSV hue, 0..360 degrees |
   | saturation *S* | HSV saturation, 0..1 (greys are 0) |
   | colour position *P* | `S x cos(H)`: red +1, cyan -1, greys 0 |
   | contrast *E* | Sobel gradient of the (raw) lightness, 0..1: edges and textures |

## Shared controls

| Control | Effect |
|---|---|
| MODE | SPECTRAL, GRAIN, STEP or HARMONY (below) |
| SCAN | reading direction (above) |
| LENGTH | output length, 1 to 300 s (the picture is stretched over it; STEP repeats its pattern instead) |
| INVERT | dark becomes loud, light becomes silent |
| GAMMA | lightness response: above 1 only the brightest parts sound, below 1 mid-tones come up |
| SEED | every random choice (oscillator start phases, grain times and pitches, humanise) |
| LOW / HIGH / ROWS / AXIS | the pitch axis: lowest and highest frequency, number of rows, logarithmic (equal musical steps) or linear (equal Hz) |
| ROOT / OCTAVES | the root note and the range of STEP and HARMONY |
| WIDTH | how far the stereo positions spread (0 = mono) |
| TIMBRE | blends 2nd and 3rd harmonics into the sines (0 = pure sines) |
| LEVEL / FADE | output level and fade in/out; the output is limited by tanh and always 44.1 kHz stereo |

## The four modes

### SPECTRAL: the picture as a spectrogram
| Visual | Sound |
|---|---|
| horizontal position (time column) | time |
| vertical position (row) | frequency: row *r* of *N* is `LOW x (HIGH/LOW)^((N-1-r)/(N-1))` (log axis) |
| lightness *L* | amplitude of that row's sine |
| colour position *P* (hue x saturation) | stereo position: red right, cyan left, greys centred (constant-power pan, scaled by WIDTH) |

One sine per row, amplitudes interpolated between columns. Lightness is absolute loudness: a dark picture is quiet. The level is
only scaled **down**, when a column would hold more energy than one white row, so a bright, dense picture does not clip.
Use it for: drawings, gradients, text and shapes that should be heard as they look.

### GRAIN: a grain cloud shaped by the picture
| Visual | Sound |
|---|---|
| time column | when the grains start (spread at random inside the column) |
| row | grain pitch, with a random detune of up to JITTER cents |
| lightness x (1 + EDGES x contrast) | how many grains (share of DENSITY grains per second) and their loudness |
| saturation | grain length: vivid = short (0.5 x GRAIN), grey = long (2 x GRAIN) |
| colour position | stereo position |

DENSITY is the grain budget per second for a column whose total weight is at least 1; sparse columns get proportionally fewer.
Use it for: photographs and textures; EDGES makes outlines and detail sparkle.

### STEP: the picture as a step sequencer
| Visual | Sound |
|---|---|
| column (STEPS of them) | step; steps last `60 / (BPM x PER BEAT)` s, the pattern repeats until LENGTH |
| row (one per note of SCALE over OCTAVES, bottom = lowest) | the note: `ROOT x 2^(semitones/12)` |
| a cell's lightness above GATE | the note plays; lightness = velocity |
| saturation | decay: vivid = short pluck, grey = sustained |
| hue | brightness of the harmonics (scaled by TIMBRE) |
| row height | stereo position: low notes left, high notes right |

SWING delays every second step by a share of a step; HUMAN moves onsets by up to 10 ms at random (seeded).
Use it for: grids, pixel art, patterns with clear blocks.

### HARMONY: the colours are the chord
A window (WINDOW, as a share of the picture's width) travels across the picture over LENGTH.

| Visual | Sound |
|---|---|
| hue | the note: 30 degrees per semitone from ROOT (red = root, yellow = whole tone, green = major third, cyan = tritone, blue = minor sixth, magenta = minor seventh) |
| area of that hue x saturation x lightness in the window | the note's loudness (the strongest VOICES notes sound) |
| lightness of that hue | the octave, crossfading over OCTAVES: dark low, bright high |
| hue | stereo position (around the colour circle, scaled by WIDTH) |

Each note is two oscillators that start in phase and are spread by DETUNE cents (a chorus); GLIDE smooths changes. Greys carry
no harmony (saturation 0). Use it for: paintings and photos with distinct colour areas; slow pads.

## What is tested (`VelazquezTest`, `VelazquezResultFlowTest`)
Validation of every parameter; colour features (luma, HSV, alpha over black); the four scan orientations; box resampling;
every mode bounded, finite, stereo, of the requested length; a black picture (and inverted white) is silent in every mode;
determinism and seed dependence; the picture is never modified; progress and cancellation; fades; SPECTRAL row frequencies (log
and linear axis), time direction for L>R, R>L and T>B, pan by hue, loudness by lightness and gamma, the down-only level scaling;
GRAIN pitch by row, loudness by lightness, length by saturation; STEP onset time, note by row and scale, gate, swing and repeat;
HARMONY note by hue, octave by lightness, a two-colour chord following the window, seed-independent loudness without detune,
greys silent; the whole result flow (render, play in the mixer, become a GENERATED track, export).

## Limits
- EXIF orientation is ignored; pictures larger than 1024 px are read downsampled.
- The mapping reads colour, lightness and local contrast; it does not recognise objects or regions as such (regions and shapes
  are heard through where their light and colour sit).
- Cost (measured on a desktop JVM, 30 s of audio from a 1024x768 picture): SPECTRAL 0.25 to 0.5 s, HARMONY 0.25 s, GRAIN at the
  default density 0.2 s but 6.5 s at the maximum (2000 grains/s of 500 ms), STEP at the maximum (64 steps, 6 octaves chromatic,
  300 bpm, gate 0) 4.6 s. A phone is several times slower; extreme GRAIN or STEP settings can take longer than the audio lasts
  (it is offline, with progress and Cancel).
