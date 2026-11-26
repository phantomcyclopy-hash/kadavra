# Flows between modules (F4.6)

Five recipes that use several parts of Kadavra together, done on the phone without leaving the app. Each one is also run
offline by `ModuleFlowsTest` (one test per flow), so a change that breaks a flow turns the build red.

Two pieces make the flows possible:

- **Routing** (MIXER → **Routing**): per track, bus or master, up to 4 **inserts** (CHARON, HEISENBERG, WAGNER, Compressor,
  Gate, Limiter) with bypass, order, mix and, for Compressor and Gate, a **sidechain key** (another track); a track's
  **output** (master or a bus) and **sends** (pre or post fader); up to 4 **buses**; **automation** lanes (mode OFF, READ,
  WRITE, LATCH, TOUCH; a point at the playhead; recording by moving the control while playing). The mixer compensates the
  latency of look-ahead inserts on every path, live and in the export.
- **To module / Put back** (edit bar, **To module**): the TWILIGHT selection (or the selected region, or the whole track)
  is copied to a new track and the last module used opens on it; after processing, the result row offers **Put back**,
  which renders the result into the original selection (what follows moves if the length changed) as one undo step.

## 1. Voice clean-up, normalise, export

1. Import the voice recording; choose TWILIGHT (arrows ‹ ›).
2. RESTORE → OPERATION **Voice clean-up**; REDUCE about 12–18 dB; **Preview**, A/B, then **Apply**.
3. LEVEL → OPERATION **Normalise**, target LUFS (for speech −16), **Process**.
4. Optional: MIXER → Routing → MST → add **Limiter** (CEILING −1 dB) as a safety on the export.
5. Export the mix (or the track).

*Test*: the hum falls by more than 10 dB, the cleaned voice measures −16 LUFS after the gain, the export stays below
−0.8 dBTP and keeps the loudness.

## 2. GUGLIELMO drone, CHARON insert, ducked by a voice

1. Select an empty track, choose GUGLIELMO, generate a drone; **Apply** (or **New track**).
2. Put the voice on another track.
3. MIXER → Routing → the drone's track → add **CHARON** (shape the drone) and **Compressor**.
4. On the Compressor: **Key** until it shows the voice's track; THRESHOLD around −40 dB, RATIO 8–10, RELEASE 200–300 ms.
5. Play: the drone dips while the voice speaks. The voice track can be muted: the key still hears it.

*Test*: with no voice the drone is unchanged (within 2 %); under the voice it is more than 6 dB lower.

## 3. TWILIGHT pitch, then a WAGNER bus

1. In TWILIGHT, TIME → OPERATION **Pitch (duration kept)**, +12 st (or any), **Process** on the selection.
2. MIXER → Routing → **+ Bus**; on the bus add **WAGNER** with MIX at 100 %.
3. Back on the track: **+ Send** (it goes to the bus), level to taste; **Pre** if the fader should not change the send.

*Test*: an octave up measures 440 Hz from 220 Hz with the same length; after the note ends the dry mix is silent and the
mix with the bus has the reverb tail.

## 4. Selection to a module and back (ripple)

1. In TWILIGHT select a part of the track (long press and drag on the timeline).
2. **To module** in the edit bar: the selection becomes a new track and the last module used opens on it (change module
   with the arrows if needed).
3. Process it (Preview, then the module's Process); in the result row press **Put back**.
4. The result replaces the selection; if it is longer (a reverb tail) or shorter (a tempo change), everything after it moves
   by the difference. **Undo** takes it back in one step. The helper track stays; remove it when done.

*Test*: before the selection nothing changes, the processed audio is in place sample for sample, and a mark after the
selection moves later by exactly the tail.

## 5. A bus with HEISENBERG, bus automation, a master limiter, aligned export

1. MIXER → Routing → **+ Bus**; add **HEISENBERG** on it; route a track to it (**Output: B1**) or send to it.
2. AUTOMATION on the bus: target **Gain**; with the transport at the start, **+ Point**; move to a later time, lower the bus
   gain, **+ Point** again (or set the mode to WRITE / LATCH / TOUCH and move the bus gain while playing).
3. Routing → MST → **Limiter**, CEILING −1 dB.
4. Export: the automation plays as it does live, the limiter holds the ceiling, and the look-ahead does not shift anything:
   the export lines up with the timeline sample for sample.

*Test*: the export stays below −0.8 dBTP, the bus fades to silence by its automation, and a click on another track comes
out exactly at its timeline frame.

## Limits (0.26.0)

- Inserts per chain and buses: 4 each. A send goes to a bus; a bus goes to the master or to another bus (no loops).
- Automatable: track gain and pan, bus gain, master gain, the mix of every insert, and Compressor threshold/ratio/makeup and
  Gate threshold/range. Other insert parameters change by hand only (not automated yet); CHARON, HEISENBERG and WAGNER
  take new values while running, the dynamics inserts restart with them.
- Points are added at the playhead or recorded; they are not dragged on the timeline yet (the timeline draws each track's
  gain and pan lanes).
- WRITE records from the first move of the control to Stop; nothing is written by just playing.
