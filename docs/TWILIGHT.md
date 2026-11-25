# TWILIGHT: editing and restoration

TWILIGHT is Kadavra's precise editor (phase F3 of `docs/MASTER_PLAN.md`, section 7). It opens with the **TWILIGHT** button of
the studio on the selected track, full screen, and closes with ✕ or the back gesture. The transport stays: play, pause,
stop and the position are the studio's.

## Layout (one-handed on a 6.6" phone, top to bottom)
1. **Header**: track, rate and channels; **L+R / L / R** (the channels rendering operations act on); **Ripple** (deleting or
   inserting moves what follows); ✕.
2. **Transport**: Play/Pause, ■, the position (or the preview's), the selection; during a preview the **A/B** key.
3. **Waveform**: tap = playhead, horizontal drag = selection. Regions show their edges, fades (diagonals) and envelopes
   (yellow line); markers are yellow lines. At about one frame per pixel or closer the samples themselves are drawn (dots
   when they are far apart). With **Spectrogram** on (page Spectrum) the same place shows the spectrogram of the view.
4. **Overview**: the whole track and the visible part; tap or drag to move the view.
5. **Zoom**: −, +, Fit, Sel (to the selection), 1:1 (single samples around the playhead), ◀ ▶.
6. **Selection**: START, END, LENGTH typed as `1:02.345`, `62.3 s`, `250 ms`, `12345 smp` or `b3.2` (bar 3, beat 2 of the
   session grid); **All**, **Region** (the one under the playhead), **S–E** (between the start and end markers), **+Sel**
   (each new range is added: several ranges at once; edits act on each), **Clear**.
7. **Pages**: Edit, Level, Dynamics, Time, Restore, Spectrum, Channels, Marks, History.
8. **Context line**: the last message, the last measurement, and what the chosen operation or the touched control does.

## Two kinds of operations
- **Region operations** change only regions (positions, cuts, gain, fades, envelopes, polarity, channel map, balance): no
  audio is written, they are instant and undo is instant. Edit page, Gain, Normalise, Fade, Envelope, Polarity, channel
  keys, Balance, Silences (shorten/remove), markers.
- **Rendering operations** write the selection (or the whole track when nothing is selected) into a **new file** through the
  job queue, and the track then plays that file for that range. The original file is never written; undo goes back at
  once. Each has **Preview** (up to 8 s rendered and played), **A/B** (switch between processed and original at the same
  position; **matched** plays the original at the loudness of the result) and **Apply**.

Every change is a step of the history under its own name ("cut", "noise reduction"); the History page lists them and goes
back to any of them.

## Operations and their limits
| Page | Operation | How | Limits |
|---|---|---|---|
| Edit | cut, copy, paste (insert, overwrite, mix), delete, silence, insert silence, crop, trim, split, join, duplicate, repeat (with crossfade), reverse, move to the playhead, start/end of a region to the playhead, crossfade at a cut, loop the selection | regions, exact to the frame | the clipboard holds regions, not audio: pasting into another project copies the files it needs |
| Level | gain, normalise (peak, true peak, RMS, LUFS), fades (equal power, linear, exponential, S-curve), envelope points, polarity, DC removal, soft clip, measurement | regions; DC and soft clip render | region gain at most +12 dB in total; LUFS needs at least 0.4 s |
| Dynamics | gate, expander, compressor, limiter | `dsp/Dynamics.kt` (DynamicsCore) | limiter: true-peak ceiling with 0.2 dB of safety inside it |
| Time | tempo (pitch kept), pitch (duration kept), speed and pitch (tape, optionally backwards), fit to a duration, BPM → BPM; quality fast / standard / high / speech | `dsp/Stretch.kt` (StretchCore): phase vocoder with identity phase locking and attack protection; WSOLA for speech; windowed-sinc resampling | channels are stretched independently (the stereo image may widen slightly on very large factors) |
| Restore | noise reduction (learnt or estimated profile), de-hum, de-click, de-pop and impulsive noise, de-clip, rumble filter, voice clean-up, silences (mark, shorten, remove) | `dsp/Restore.kt` | noise: steady noise only; de-hum: drift within ±0.6 Hz; de-click: clicks up to 5 ms, de-pop up to 13 ms; de-clip: rebuilt peaks go over the old clip level |
| Spectrum | spectrogram of the view (progressive), mean spectrum of the selection and its strongest frequency | `analysis/Spectrogram.kt` | read-only (spectral editing is planned for 1.x) |
| Channels | swap, mono sum, one side on both, normal, polarity per side, balance, split to two tracks, mono → stereo file, stereo → mono file | regions; the two files render | — |
| Marks | marker at the playhead, attacks → markers, beats → markers and session tempo, names of markers and regions | `analysis/Spectrogram.kt` (Beats), `OnsetDetector` | tempo 40–220 BPM, one tempo per selection |

## What the tests measure
`TwilightEditTest` (every edit sample by sample against arrays), `TwilightOpsTest` (every rendering operation runs; one-side
masks; a render replaces its range and ripples), `DynamicsAndStretchTest` (gain curves, attack/release within 10 %, limiter
never over its true-peak ceiling, durations exact, sine pitch within 1 cent, clicks within ±1 ms with attack protection,
speech period kept), `RestorationTest` (noise reduction ≥ 8 dB SNR gain, hum residual < −30 dB, clicks: ≥ 90 % repaired and
error −20 dB, de-clip error −10 dB, silence edges ±5 ms, normalisation within 0.1 LU), `SpectrumAndBeatsTest` (row ↔
frequency, sine row and level, attacks ±5 ms, tempo ±0.5 BPM), `TwilightSessionTest` (saving, typed times).
