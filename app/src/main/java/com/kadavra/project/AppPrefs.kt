package com.kadavra.project

import java.io.File

/**
 * F9.6 (0.49.0): what the app remembers across projects. [more] lists the modules opened with Show more (0.57.0);
 * [welcomed]: the welcome was seen.
 * The file is app-prefs.json in the app's files (device tests write it before the app starts).
 */
data class AppPrefs(
    val welcomed: Boolean = false,
    /**
     * 0.57.0: the modules opened with **Show more** (every page, group and control); the others show their main controls.
     * Replaces 0.49's Simple / Full choice ("simple", "flipped" in an older file are read past and dropped).
     */
    val more: List<String> = emptyList(),
    /**
     * 0.55.0: light effects — the glass without what is behind it (no live refraction, blur or shadows): for phones whose
     * graphics struggle, and for emulators (device tests), where it is all drawn by the processor.
     */
    val lightEffects: Boolean = false,
    /**
     * 0.66.0: Sapphire's Tracker across — time left to right, the channels in rows (false: time downwards). 1.6.0: across
     * by default (a file that has the field keeps its choice).
     */
    val horizontalTracker: Boolean = true,
    /**
     * 1.6.1: the Tracker's and the piano roll's views keep the needle in view while the song plays — each its own choice,
     * off by default: the view stays where it was left (see cindy/ViewFollow).
     */
    val followTracker: Boolean = false,
    val followRoll: Boolean = false,
    /** 0.67.0: the boot sound when the app opens. */
    val bootSound: Boolean = true,
    /** 0.99.1: steady output — the 0.98 buffer sizes (more delay) for a phone that clicks with the small ones. */
    val steadyOutput: Boolean = false,
    /** 1.2.0: the whole app in landscape (portrait is the default). 1.5.5: read past — [orientation] took its place. */
    val landscape: Boolean = false,
    /**
     * 1.5.5: the screen's way — "auto" (the default: it turns with the phone, as the phone's own rotation setting allows),
     * "upright" or "sideways".
     */
    val orientation: String = "auto",
    /**
     * 1.5.5: the colours — "black" (the default, the app as designed; called Kadavra) or "light"; 1.5.6: "negative" (1.5.5's
     * light), "white", "celeste", "dorfic" (1.5.5's "grey" reads as black: see [com.kadavra.ui.DisplayMath.themeOf]).
     */
    val theme: String = "black",
    /** 1.5.6: the animations (the keys' light, the sliders' glide, the panels' movement); off, everything changes at once. */
    val animations: Boolean = true,
    /** 1.5.5: display scaling — the whole interface larger or smaller (1 = as designed). */
    val uiScale: Float = 1f,
    /**
     * 1.5.5: the rounding of the app's limits (the window, the panels) — "auto" (the screen's own corners, where the phone
     * tells them), "square", "slight", "rounded" (the default, as before) or "round".
     */
    val corners: String = "rounded",
    /** 1.5.5: the safe area — extra room kept clear at the top, the bottom and the sides, in dp. */
    val safeTop: Int = 0,
    val safeBottom: Int = 0,
    val safeSides: Int = 0,
    /** 1.5.5: the camera's hole — "auto" (kept clear upright, not sideways, as before), "clear" (always) or "ignore". */
    val cutout: String = "auto",
    /** 1.3.0: the phone's status bar (clock, battery) shown; off by default — the app takes the whole screen. */
    val statusBar: Boolean = false,
    /**
     * 1.4.0: landscape as islands — the 1.2.0 two columns of panels; off (the default): the window, the whole screen one
     * glass with the work filling it.
     */
    val landscapeIslands: Boolean = false,
    /** 1.4.0: the app's language — "en", "pt" (Brazil) or "es". */
    val language: String = "en",
    /** 1.3.0: in Sapphire's piano roll, two quick taps on a note delete it. */
    val tapTwiceDelete: Boolean = true,
    /** 1.3.0: … and two quick taps on marked notes delete them all ([tapTwiceDelete] on). */
    val tapTwiceGroups: Boolean = true,
    /** 1.3.0: a short buzz when a pinch takes a note's vibrato away. */
    val vibratoBuzz: Boolean = true,
    /** F10.C (0.79.1): a Sapphire channel's keyboard open (false: the slim bar that opens it). */
    val channelKeys: Boolean = false,
    /** 1.17.2: the landscape window's channel keyboard open (false: folded to its bar, the modules take the room). */
    val landscapeKeys: Boolean = true,
    /**
     * 0.81.0: how playback reads when the content ends — false: **forward** (it keeps going until stopped); true: **loop**
     * (it goes back to where play started).
     */
    val playLoop: Boolean = false,
    /**
     * 0.89.0: the user's **Kadavra folder** on the phone (a document tree Android lets the app keep writing to), where the
     * sample banks (and, from 0.90.0, Sapphire's projects) are kept. Empty until it is chosen.
     */
    val kadavraFolder: String = "",
    /** 0.95.0: what Sapphire's channel heads also show — any of "gain", "pan", "volume" (none by default). */
    val headMix: List<String> = emptyList(),
    /**
     * 0.99.0: the **sample folders** — folders of the phone the user chose (as many as wanted), each a bank of sounds: a
     * document tree, a folder inside it ([SampleFolder.doc], "" its top) and a colour.
     */
    val sampleFolders: List<SampleFolder> = emptyList(),
    /** 0.99.0: the banks of the old Kadavra folder ([kadavraFolder]) were brought into [sampleFolders] (once). */
    val foldersMigrated: Boolean = false,
    /** 0.99.0: the **Projects** folder — always Documents/Kadavra/Projects — as the tree Android lets the app use. */
    val projectsTree: String = "",
) {
    /** Does [module] show every control? */
    fun showsMore(module: String?): Boolean = module != null && module in more

    /** [module] with every control ([on]) or its main ones. */
    fun withMore(module: String, on: Boolean): AppPrefs = copy(more = if (on) (more - module) + module else more - module)

    /** The welcome seen. */
    fun welcome(): AppPrefs = copy(welcomed = true)
}

/** [AppPrefs] in a small JSON file, written whole (through a temporary file) so it is never left half-written. */
class AppPrefsStore(private val file: File) {
    fun load(): AppPrefs = try {
        if (!file.exists()) AppPrefs() else ParamCodec().decode(Json.parse(file.readText()), AppPrefs::class.java, AppPrefs())
    } catch (_: Exception) { AppPrefs() }

    fun save(p: AppPrefs) {
        try {
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            tmp.writeText(Json.write(ParamCodec().encode(p)))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        } catch (_: Exception) {}
    }
}

/** 0.99.0: a sample folder: [tree] (a document tree the app may use), [doc] a folder inside it ("" = its top), [color]. */
data class SampleFolder(val tree: String = "", val doc: String = "", val color: Int = -1)
