# Workstation layout

## Order (since 0.17.0)
1. **Header** — logo and title (unchanged), module carousel ‹ NAME ›.
2. **Tracks and import** — track slots, Import, Mic, Mon, Eject, Remove, exports and their range.
3. **Module panel** — the selected module (largest area: weight 1.3).
4. **Timeline** — waveforms, ruler, playhead, selection, loop (weight 0.9).
5. **Transport** — rewind, play/pause, stop, loop, internal record, selection to loop.
6. **Mixer** — per-track meters and M/S always; gain, pan and master can be hidden ("Less").
7. **Status** — progress, messages, load, version.

Why: the module panel is where the user spends most of the time setting up a sound; the timeline is mostly read (and tapped)
during playback, so it can be shorter without losing information. The identity (glass panels, Inter, optics, logo and title)
is unchanged.

## The module panel (implemented in 0.17.0)
Top to bottom, inside the panel:
1. **Picture header** when the module has one (Velazquez).
2. **Role line** — one to three lines that say what the module does (from `guide/ModuleGuide.kt`), with the **Expand / Timeline**
   key (0.17.1) that gives the panel the timeline's room.
3. **Page tabs** — the functional groups of the module; pages marked **ADV** hold advanced or specialised controls (dimmed until
   opened). Groups inside a page keep their ‹ › arrows.
4. **Context line** — the summary of the open page; as soon as a control is touched (slider tap or drag, button, number label,
   − / +) it shows that control's name and what it does, with its unit and range.
5. **Controls** — a grid of two columns on phones, three from 600 dp (0.17.1); this part scrolls on its own, so the tabs and the
   context line stay in view. Sliders move relatively, only with sideways movement, with a fine mode (0.17.1).
6. **Actions** — Process, Preview, Live; Listen, Apply, New track appear once there is a result (0.17.1).

The timeline (0.17.1) has a draggable playhead and start (cyan) / end (pink) markers with handles at the bottom; the mixer's
gain/pan/master row is folded by default.

Every value remains typeable (tap the number). Every page and control shown in the panels has a description; a unit test reads
the real panels and fails if a new control lacks one, or if a text is longer than 150 characters (three lines on a phone).

## Proposed next steps (not implemented)
- **Primary vs. advanced inside a page:** a "More" fold per page instead of only per-page tiers (needs the cell model to carry a
  tier; done together with the parameter model of phase 3, so that automation and presets can use the same parameter ids).
- **Parameter ids and a shared parameter model:** today a control is identified by its label; automation, presets, MIDI-style
  mapping and undo need stable ids, ranges and units in one place (`ParamSpec` exists but is used only by Mouton).
- **Response views inside panels:** EQ curve (Charon), spectrum (analysis phase), grain cloud position (Safo).
- **Compact timeline mode** for small phones (one lane per track, no amplitude labels) and a full-height timeline toggle.
- **Landscape layout** (the app is portrait-only today): panel and timeline side by side.

## What could not be checked here
The layout was not rendered: this environment cannot build the Android app. The structure is guarded by `WorkstationLayoutTest`
(source-level) and must be checked on the device: heights on the Galaxy A55, scrolling of the controls, the context line text.
