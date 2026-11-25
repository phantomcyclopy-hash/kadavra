# TWILIGHT: editing and restoration

TWILIGHT is Kadavra's precise editor (phase F3 of `docs/MASTER_PLAN.md`, section 7). Since 0.25.1 it is the 10th module of
the carousel (arrows ‹ › at the top), like the other nine: its tools are in the module panel, its audio is the studio's
timeline.

## Layout
- **Module panel, one page per class**: EDIT (selection fields and keys · clipboard · arrangement · paste/repeat/crossfade/
  join), LEVEL (operations · measure, polarity, clear envelopes), DYNAMICS, TIME, RESTORE (operations · noise profile and
  silences), ANALYSIS (view, analyse, measure, before/after map, A/B matching), CHANNELS (keys · balance and files), MARKS,
  HISTORY. The page arrows (‹ 1/2 ›) move between the groups of a page.
- **OPERATION** chooses the operation of the page; its parameters follow; **Process** applies it to the selection (the whole
  track without one); **Preview** renders up to 8 s of it, and the result row then offers **A/B** and **Apply**.
- **Selection**: the timeline's (long press and drag on a track); START, END, LENGTH on page EDIT type it in seconds or nudge
  it by 10 ms; ALL, REGION, S–E, CLEAR.
- **Timeline** (while TWILIGHT is open): zoom down to single samples; **Wave / Spec / Freq** next to the zoom keys shows the
  selected track as a waveform, a spectrogram of the visible part, or the spectrum of the selection; **B/A** shows the
  before/after map in the lower right corner (original grey, result in colour; tap to switch A/B while the preview plays).
  Named markers are amber lines with their names on the ruler.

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
