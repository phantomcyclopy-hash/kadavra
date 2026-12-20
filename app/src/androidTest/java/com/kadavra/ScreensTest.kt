package com.kadavra

import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 0.55.0: the app used as a person uses it, on an emulator (GitHub Actions) or a phone: from a clean install through the
 * start screen, a Sapphire track, a channel with an oscillator, a SoundFont and a sampler. Each screen is captured (screencap, as
 * the shell, into /data/local/tmp/kadavra-shots — the workflow collects them) and each step checks what must be on screen.
 * Driven through the accessibility tree (UI Automator), like TalkBack: the app's continuous drawing never has to settle.
 */
@RunWith(AndroidJUnit4::class)
class ScreensTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(inst)
    private val ctx = inst.targetContext
    private val density = ctx.resources.displayMetrics.density
    private var n = 0

    /** A step that hangs fails here, with what was on screen, instead of running into the job's limit. */
    // 0.66.0: the walk grew (Console, plucked string, the Tracker across); a slow emulator needs more than 15 minutes
    @get:org.junit.Rule val limit: org.junit.rules.Timeout = org.junit.rules.Timeout.seconds(1500)

    @Before fun clean() {
        device.executeShellCommand("mkdir -p $SHOTS")
        // 1.5.8: every word on screen without a translation goes to the log (KadavraWords)
        com.kadavra.ui.Lang.recordMisses = true
        // light effects: an emulator draws everything on its processor (the welcome still shows: not "welcomed")
        // 1.6.0: the Tracker starts down here (the default is across): the walk taps the down Tracker, then turns it
        File(ctx.filesDir, "app-prefs.json").writeText("{\"lightEffects\": true, \"horizontalTracker\": false}")
        // a sample and a SoundFont already in the app's bank, as if imported before
        val lib = File(ctx.filesDir, "library")
        File(lib, "soundfonts").apply { mkdirs() }.resolve("Test.sf2").writeBytes(TestFiles.sf2(44100))
        File(lib, "samples").apply { mkdirs() }.let { d -> com.kadavra.cindy.SampleEdit.writeWav16(File(d, "tone.wav"), 44100, 1, TestFiles.pluck(44100)) }
    }

    /** The lightness (0..255) of the screen's ground: a pixel at the left edge, halfway down. */
    private fun groundColour(): Int {
        val f = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "ground.png")
        device.takeScreenshot(f)
        val b = android.graphics.BitmapFactory.decodeFile(f.path) ?: return -1
        val c = b.getPixel(2, b.height / 2)
        return (android.graphics.Color.red(c) * 2126 + android.graphics.Color.green(c) * 7152 + android.graphics.Color.blue(c) * 722) / 10000
    }

    private fun shot(name: String) {
        SystemClock.sleep(700)
        val f = "%s/%02d-%s.png".format(SHOTS, ++n, name)
        device.executeShellCommand("screencap -p $f")
    }

    /** A system dialog ("… isn't responding", common on a busy emulator) is answered with Wait. */
    private fun dismissSystemDialogs() {
        device.findObject(By.textContains("isn't responding"))?.let { device.findObject(By.text("Wait"))?.click(); SystemClock.sleep(500) }
    }

    /**
     * Android's accessibility cache refreshed by hand (UiAutomation.clearCache, Android 14+; by reflection, absent before):
     * the cache follows the app's "content changed" events, and a stale cache shows a screen that is gone.
     */
    private fun clearCache(): Boolean = try { inst.uiAutomation.javaClass.getMethod("clearCache").invoke(inst.uiAutomation) as? Boolean ?: false } catch (_: Exception) { false }

    private fun find(sel: BySelector, what: String, timeout: Long = 10_000): UiObject2 {
        val until = SystemClock.uptimeMillis() + timeout
        var o: UiObject2? = null
        var cleared = false
        while (o == null && SystemClock.uptimeMillis() < until) {
            dismissSystemDialogs()
            // not found at once: maybe a stale cache (noted, then refreshed)
            if (cleared || SystemClock.uptimeMillis() > until - timeout + 1500) { if (!cleared) { dumpTree("stale-before-" + what.replace(Regex("[^A-Za-z0-9]+"), "-").take(24), 1) }; cleared = clearCache() || cleared }
            o = device.wait(Until.findObject(sel), 1_000)
        }
        if (o == null) shot("missing-" + what.replace(Regex("[^A-Za-z0-9]+"), "-").take(40))
        assertNotNull("not on screen: $what", o)
        return o!!
    }

    /**
     * Finds and taps where it is: its place is read the moment it is found and the tap goes there (a node replaced in
     * between — the screen just changed — is found again). If it keeps being replaced, the accessibility tree is saved
     * twice, a second apart (what keeps changing is a problem for TalkBack too), and the tap is made through the older
     * API, which looks the element up again at the moment of the tap.
     */
    private fun tap(sel: BySelector, what: String, legacy: androidx.test.uiautomator.UiSelector? = null) {
        for (attempt in 1..12) {
            val p = try { find(sel, what).visibleCenter } catch (e: androidx.test.uiautomator.StaleObjectException) { null }
            if (p != null) { device.click(p.x, p.y); SystemClock.sleep(600); return }
            // a screen redrawing all the time (a scope, a meter) makes what was found stale at once: the cache let go, again
            clearCache()
            SystemClock.sleep(150)
        }
        dumpTree("unstable-" + what.replace(Regex("[^A-Za-z0-9]+"), "-").take(30))
        if (legacy != null && device.findObject(legacy).click()) { SystemClock.sleep(600); return }
        throw AssertionError("could not tap: $what (it kept changing)")
    }

    private fun dumpTree(name: String, times: Int = 2) {
        for (k in 1..times) {
            // the app's external files: the shell can read them (not its private ones)
            val f = File(ctx.getExternalFilesDir(null), "tree.xml")
            try { device.dumpWindowHierarchy(f) } catch (_: Exception) { return }
            device.executeShellCommand("cp ${f.path} $SHOTS/$name-$k.xml")
            SystemClock.sleep(1000)
        }
    }

    private fun dp(v: Float) = (v * density).toInt()

    /** 1.3.0: Android's one-time note about full screen, over the app's top, dismissed when it shows. */
    private fun gotIt() {
        val sel = By.text(java.util.regex.Pattern.compile("(?i)got it"))
        if (device.wait(Until.hasObject(sel), 5_000) == true) { device.findObject(sel)?.click(); device.wait(Until.gone(sel), 3_000) }
    }

    @Test fun fromACleanInstallToAChannelWithThreeModules() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // 0.68.0: the boot — its wave caught mid-way if the emulator is quick enough, then over before any tap
            if (device.wait(Until.hasObject(By.desc("Kadavra is opening")), 20_000) == true) {
                SystemClock.sleep(900)
                shot("boot")
                device.wait(Until.gone(By.desc("Kadavra is opening")), 30_000)
            }
            // 1.3.0: the app is full screen — Android tells so once ("Viewing full screen … Got it") over the top of the app
            gotIt()
            // 0.75.0: no welcome — the app opens straight onto its screen (help is behind the ?)
            // 0.90.0: the header's three studios (Kadavra open first)
            find(By.desc("Open Sapphire"), "the screen", 20_000)
            shot("start")
            // 0.57.0: every Kadavra module, one after another — Process keeps its whole height (nothing squeezed into a line)
            everyModuleKeepsItsActions()
            // a Sapphire track
            // a Sapphire song: the header's Sapphire (its first place, made with an empty song)
            tap(By.desc("Open Sapphire"), "Sapphire in the header")
            shot("sapphire-open")
            find(By.descStartsWith("Tracker: "), "the Tracker", 15_000)
            // 0.87.0: a new song has no channels — two empty ones added with the Tracker's +
            // 0.89.0: the + after the last channel (in the heads)
            repeat(2) {
                tap(By.desc("New channel: after the last one"), "the Tracker's +", androidx.test.uiautomator.UiSelector().description("New channel: after the last one"))
                tap(By.text("Empty channel"), "Empty channel")
                SystemClock.sleep(500)
            }
            clearCache()
            val tracker = find(By.descStartsWith("Tracker: "), "the Tracker", 15_000)
            shot("tracker")
            // every channel of a new song is empty: channel 1's head opens its screen
            val b = tracker.visibleBounds
            // (0.81.0: on its name — the head's S and M keys are under it; 0.84.0: after the master's column, the first)
            device.click(b.left + dp(26f) + dp(70f) + dp(24f), b.top + dp(9f))
            SystemClock.sleep(800)
            find(By.text("Add"), "the empty channel's + Add")
            shot("channel-empty")
            // + Add: everything, in sections
            tap(By.text("Add"), "+ Add")
            find(By.text("Oscillator"), "the catalogue")
            shot("add-sheet")
            tap(By.text("Oscillator"), "Oscillator")
            find(By.desc("Module menu: automate, order, copy, reset, remove"), "the oscillator's box")
            shot("channel-oscillator")
            // 1.3.0: the envelope's picture (deep blue, a 2 × 4 grid, a near-white line) and LFO 1 under it
            tap(By.text("ENVELOPE"), "the ENVELOPE tab")
            SystemClock.sleep(800)
            shot("channel-envelope")
            // a SoundFont from the bank
            openAdd()
            tap(scrollTo(By.text("SoundFont"), "SoundFont"), "SoundFont")
            find(By.text("Test.sf2"), "the bank's SoundFont")
            shot("bank-soundfonts")
            tap(By.text("Test.sf2"), "Test.sf2")
            tap(By.text("000:000 Sine"), "its preset")
            SystemClock.sleep(1500)
            shot("channel-soundfont")
            // a sampler from the bank
            openAdd()
            tap(scrollTo(By.text("Sampler"), "Sampler"), "Sampler")
            find(By.text("tone.wav"), "the bank's sample")
            shot("bank-samples")
            tap(By.text("tone.wav"), "tone.wav")
            SystemClock.sleep(1500)
            // 1.3.0: the sampler opens alone over the studio on its SAMPLE section — its name at the top, no scrolling
            shot("channel-sampler")
            // the sampler's box, by its name (the sample's), and its SAMPLE section
            clearCache()
            find(By.text("tone"), "the sampler module")
            // 0.88.0's + Layer under the sound's name: the sections may be below, scrolled to
            scrollTo(By.desc("Section SAMPLE"), "the sampler's SAMPLE section")
            // 1.1.0: the channel's keyboard is in the mixer's place while the channel is open; 1.5.1: while an instrument is open (the sampler is)
            find(By.descStartsWith("Keyboard of channel"), "the keyboard")
            shot("channel-keys")
            // 0.58.0: a drum machine — its pads, a block, a step turned on in the grid
            openAdd()
            // 0.63.0: more instruments above it (Kadavra Console, plucked string): scrolled to
            tap(scrollTo(By.text("Drum machine"), "Drum machine"), "Drum machine")
            find(By.textContains("drum machine"), "the drum machine's box", 15_000)
            tap(scrollTo(By.descStartsWith("Pad 2:"), "the drum machine's pads"), "pad 2")
            shot("drums-pads")
            tap(scrollTo(By.desc("Section STEPS"), "the STEPS tab"), "STEPS")
            tap(scrollTo(By.desc("A new block of 1 bar on this channel"), "+ 1 bar"), "+ 1 bar")
            val grid = scrollTo(By.descStartsWith("Step grid"), "the step grid")
            val g = grid.visibleBounds
            device.click(g.left + g.width() / 32, g.top + dp(12f))
            SystemClock.sleep(1000)
            clearCache()
            find(By.descContains("steps, 1 on"), "a step on in the grid")
            shot("drums-steps")
            // 0.59.0: a break can be sliced from KIT
            tap(scrollTo(By.desc("Section KIT"), "the KIT tab"), "KIT")
            scrollTo(By.descStartsWith("Slice a break"), "Slice a break")
            shot("drums-kit")
            // 0.99.5: an effect of the new ones after the drums — the convolver (its response is made on the phone)
            openAdd()
            // found through the sheet's search (it is far down the list: the Space section)
            // the sheet may still be settling (its field redrawn): tried again on a stale field
            run {
                for (k in 0 until 4) {
                    try { find(By.clazz("android.widget.EditText"), "the Add sheet's search").text = "convol"; return@run }
                    catch (_: androidx.test.uiautomator.StaleObjectException) { SystemClock.sleep(600); clearCache() }
                }
                find(By.clazz("android.widget.EditText"), "the Add sheet's search").text = "convol"
            }
            SystemClock.sleep(800)
            clearCache()
            tap(By.text("Convolver"), "Convolver")
            SystemClock.sleep(1500)
            clearCache()
            scrollTo(By.textContains("space · mix"), "the convolver's box")
            shot("channel-convolver")
            // 1.7.0: an effect's MOD tab — a Chorus whose depth an LFO moves
            openAdd()
            run {
                for (k in 0 until 4) {
                    try { find(By.clazz("android.widget.EditText"), "the Add sheet's search").text = "chorus"; return@run }
                    catch (_: androidx.test.uiautomator.StaleObjectException) { SystemClock.sleep(600); clearCache() }
                }
                find(By.clazz("android.widget.EditText"), "the Add sheet's search").text = "chorus"
            }
            SystemClock.sleep(800)
            clearCache()
            tap(By.text("Chorus"), "Chorus")
            SystemClock.sleep(1500)
            scrollTo(By.text("MOD"), "a MOD tab")
            // the chorus is the last module: its MOD tab is the lowest
            tap(device.findObjects(By.text("MOD")).maxByOrNull { try { it.visibleBounds.top } catch (_: Exception) { -1 } } ?: throw AssertionError("no MOD tab"), "the chorus's MOD tab")
            tap(scrollTo(By.text("+ Modulation"), "+ Modulation"), "+ Modulation")
            tap(By.text("LFO: a wave that rises and falls"), "LFO")
            tap(By.text("DEPTH"), "DEPTH, what it moves")
            SystemClock.sleep(800)
            clearCache()
            scrollTo(By.text("→"), "the modulation's row")
            shot("chorus-mod")
            // 1.8.1: the channel's modulators — an LFO lowering its volume (a tremolo)
            openAdd()
            run {
                for (k in 0 until 4) {
                    try { find(By.clazz("android.widget.EditText"), "the Add sheet's search").text = "modulator"; return@run }
                    catch (_: androidx.test.uiautomator.StaleObjectException) { SystemClock.sleep(600); clearCache() }
                }
                find(By.clazz("android.widget.EditText"), "the Add sheet's search").text = "modulator"
            }
            SystemClock.sleep(800)
            clearCache()
            tap(By.text("Modulator"), "Modulator")
            tap(By.text("LFO: a wave that rises and falls"), "LFO")
            SystemClock.sleep(1000)
            clearCache()
            tap(scrollTo(By.text("+ VOLUME"), "+ VOLUME"), "+ VOLUME")
            SystemClock.sleep(800)
            clearCache()
            scrollTo(By.text("− VOLUME"), "the tremolo")
            shot("channel-modulators")
            // 0.60.0: channel 2 made an audio channel: its screen offers recording and importing
            unfocus(); tap(By.desc("Close: back to the Tracker"), "close the channel's screen")
            val tr = find(By.descStartsWith("Tracker: "), "the Tracker again", 15_000).visibleBounds
            device.click(tr.left + dp(26f) + dp(70f) + dp(70f) + dp(24f), tr.top + dp(9f))
            SystemClock.sleep(800)
            tap(By.text("Add"), "+ Add on channel 2")
            tap(scrollTo(By.text("Audio channel"), "Audio channel"), "Audio channel")
            find(By.descStartsWith("Record the microphone into this channel"), "the audio channel's Rec", 15_000)
            find(By.desc("Any audio file of the phone (WAV, MP3, FLAC, OGG…), straight in at the playhead"), "Import…")
            shot("audio-channel")
            // 0.66.0: the Tracker across (time to the right, channels in rows), and back down
            unfocus(); tap(By.desc("Close: back to the Tracker"), "close the audio channel's screen")
            find(By.descStartsWith("Tracker: "), "the Tracker", 15_000)
            // 1.2.0: Down/Across is in the gear (now on the studio bar)
            tap(By.descStartsWith("Settings: the song's tempo"), "⚙ on Sapphire's bar")
            // 1.5.3: the gear by pages; the way from a list
            tap(By.descStartsWith("Settings page: the Tracker"), "the Tracker's page")
            tap(By.descStartsWith("The Tracker down:"), "Direction")
            tap(By.desc("⇆ Left/Right"), "⇆ Left/Right")
            find(By.descStartsWith("The Tracker across:"), "⇆ Across")
            tap(By.desc("Close"), "close General")
            SystemClock.sleep(800)
            shot("tracker-across")
            // 0.99.0: Projects (.kdv songs in Documents/Kadavra/Projects) and the sample folders, as they first look
            tap(By.descStartsWith("Projects: "), "Projects")
            find(By.descStartsWith("Make Documents/Kadavra/Projects"), "Allow the Projects folder")
            shot("projects")
            tap(By.desc("Close"), "close Projects")
            tap(By.descStartsWith("Settings: the song's tempo"), "⚙ General")
            tap(By.descStartsWith("Settings page: sound in and out"), "the files' page")
            tap(By.desc("The sample banks: folders of sounds on the phone"), "Sample banks…")
            find(By.descStartsWith("A folder of the phone with sounds"), "+ Folder…")
            shot("sample-folders")
            tap(By.desc("Close"), "close the sample folders")
            // 1.5.5: the themes and the Safe area page; 1.5.6: Negative, White, Celeste, Dorfic, then Kadavra again
            tap(By.desc("Open Kadavra"), "the Kadavra studio")
            for ((theme, name) in listOf("Negative" to "theme-negative", "White" to "theme-white", "Celeste" to "theme-celeste",
                    "Dorfic" to "theme-dorfic", "Kadavra: the black design" to "theme-kadavra")) {
                tap(By.descStartsWith("Settings: export, scrubbing"), "Kadavra's ⚙ for the theme")
                tap(By.descStartsWith("Settings page: the screen"), "the screen's page")
                tap(By.descStartsWith("Theme:"), "Theme")
                // 1.5.7: the list's own item — the widest of those so named ("Kadavra" also names the small logo)
                find(By.desc(theme), theme)
                tap(device.findObjects(By.desc(theme)).maxByOrNull { it.visibleBounds.width() }!!, theme)
                tap(By.desc("Close"), "close the gear")
                SystemClock.sleep(1500)
                clearCache()
                if (name.isNotEmpty()) shot(name)
                // 1.5.7: the screen's own colour says the theme took (the ground at the left edge, halfway down)
                val ground = groundColour()
                val light = !theme.startsWith("Kadavra")
                if (light != (ground > 0x60)) throw AssertionError("theme $theme: the ground's lightness is $ground")
            }
            // 1.5.8: Lambda's screen too (its words go through the same check)
            tap(By.desc("Open Lambda"), "the Lambda studio")
            SystemClock.sleep(1500)
            clearCache()
            shot("lambda")
            tap(By.desc("Open Kadavra"), "back to Kadavra")
            SystemClock.sleep(800)
            clearCache()
            tap(By.descStartsWith("Settings: export, scrubbing"), "Kadavra's ⚙ for the safe area")
            tap(By.descStartsWith("Settings page: the safe area"), "the Safe area page")
            find(By.descStartsWith("Corners:"), "Corners")
            shot("safe-area")
            // 1.6.0: the About page — the rights and the fonts' and sounds' authors
            tap(By.descStartsWith("Settings page: about Kadavra"), "the About page")
            find(By.text("© 2026 Numinal. All rights reserved."), "the rights")
            find(By.textContains("Salamander Grand Piano"), "the piano's credit")
            shot("about")
            tap(By.desc("Close"), "close the gear")
            SystemClock.sleep(800)
            clearCache()
            // 1.2.0: landscape, chosen in the gear, then back to turning with the phone (the setting is kept on the phone);
            // 1.5.5: from the Rotation list
            tap(By.descStartsWith("Settings: export, scrubbing"), "Kadavra's ⚙")
            tap(By.descStartsWith("Settings page: the screen"), "the screen's page")
            tap(By.descStartsWith("Rotation:"), "Rotation")
            tap(By.desc("Sideways"), "Sideways")
            tap(By.desc("Close"), "close the gear")
            SystemClock.sleep(3000)
            clearCache()
            gotIt()
            shot("landscape")
            // 1.4.0: the window sideways in Sapphire too — its Tracker filling it, the mixer on its side at the right
            tap(By.desc("Open Sapphire"), "the Sapphire studio, sideways")
            SystemClock.sleep(2000)
            clearCache()
            shot("landscape-sapphire")
            tap(By.desc("Open Kadavra"), "back to Kadavra, sideways")
            SystemClock.sleep(1500)
            clearCache()
            tap(By.descStartsWith("Settings: export, scrubbing"), "Kadavra's ⚙, sideways")
            tap(By.descStartsWith("Settings page: the screen"), "the screen's page, sideways")
            tap(By.descStartsWith("Rotation:"), "Rotation, sideways")
            tap(By.descStartsWith("Automatic:"), "Automatic")
            tap(By.desc("Close"), "close the gear")
            SystemClock.sleep(3000)
            clearCache()
            // the walk ends here (on a slow emulator the last finds cost minutes)
        }
    }

    /**
     * The 8 modules of a Kadavra track, from the first: on each, Process is on screen at its full height (38 dp; a squeezed
     * panel made it a thin line), and Show more, where the module has more, opens it without squeezing anything either.
     */
    private fun everyModuleKeepsItsActions() {
        val squeezed = ArrayList<String>()
        for (k in 0 until 8) {
            clearCache()
            val name = "${k + 1}of8"
            val process = find(By.desc("Process"), "Process on $name")
            val h = try { process.visibleBounds.height() } catch (_: androidx.test.uiautomator.StaleObjectException) { find(By.desc("Process"), "Process on $name").visibleBounds.height() }
            if (h < dp(32f)) squeezed.add("$name: Process ${h / density} dp")
            shot("module-$name")
            // Show more sits under the controls: the panel's scrolling part (the scrollable just above Process) is scrolled to it
            if (k < 3) for (t in 0 until 4) {
                if (device.hasObject(By.descStartsWith("Show more"))) break
                val top = try { device.findObject(By.desc("Process"))?.visibleBounds?.top } catch (_: Exception) { null } ?: break
                val panel = device.findObjects(By.scrollable(true)).filter { o -> try { o.visibleBounds.bottom in (top - dp(40f))..(top + dp(4f)) } catch (_: Exception) { false } }
                    .maxByOrNull { try { it.visibleBounds.height() } catch (_: Exception) { 0 } } ?: break
                try { panel.scroll(androidx.test.uiautomator.Direction.DOWN, 1f) } catch (_: androidx.test.uiautomator.StaleObjectException) {}
                SystemClock.sleep(500); clearCache()
            }
            val more = device.findObject(By.descStartsWith("Show more"))
            if (more != null && k < 3) {
                shot("module-$name-scrolled")
                try { more.click() } catch (_: androidx.test.uiautomator.StaleObjectException) {}
                SystemClock.sleep(800)
                clearCache()
                val h2 = find(By.desc("Process"), "Process on $name, all controls").visibleBounds.height()
                if (h2 < dp(32f)) squeezed.add("$name (Show more): Process ${h2 / density} dp")
                shot("module-$name-more")
            }
            tap(By.desc("Next module of Kadavra"), "next module")
        }
        org.junit.Assert.assertTrue("squeezed: $squeezed", squeezed.isEmpty())
    }

    /** 1.2.0: a module open over the studio folds back (its ˅), so the channel's list, + Add and ✕ show again. */
    private fun unfocus() {
        val back = By.descStartsWith("Back: fold this module")
        // the tree may be stale after a sheet closed (the module just added opened by itself): cleared, then looked for
        clearCache()
        if (device.wait(Until.hasObject(back), 2_500) == true) {
            device.findObject(back)?.click()
            device.wait(Until.gone(back), 5_000)
            SystemClock.sleep(400)
        }
    }

    /** "+ Add" of a channel that already has modules: the open module folded back, then scrolled down to the Add row. */
    private fun openAdd() {
        unfocus()
        shot("before-add")
        dumpTree("tree-before-clear", 1); val c = clearCache(); dumpTree("tree-after-clear-$c", 1)
        for (k in 0 until 4) {
            val add = device.findObject(By.text("Add"))
            val h = try { add?.visibleBounds?.height() ?: 0 } catch (_: androidx.test.uiautomator.StaleObjectException) { 0 }
            if (h >= dp(16f)) break
            // the channel's list: the tallest scrollable on screen
            val list = device.findObjects(By.scrollable(true)).maxByOrNull { try { it.visibleBounds.height() } catch (_: Exception) { 0 } }
            try { list?.scroll(androidx.test.uiautomator.Direction.DOWN, 0.8f) ?: swipeUp() } catch (_: androidx.test.uiautomator.StaleObjectException) { swipeUp() }
            SystemClock.sleep(600)
        }
        tap(By.text("Add"), "+ Add", androidx.test.uiautomator.UiSelector().text("Add"))
    }

    /** Scrolls the tallest list down until [sel] is on screen (at least a sliver of 12 dp), then returns it. */
    private fun scrollTo(sel: BySelector, what: String): UiObject2 {
        for (k in 0 until 8) {
            clearCache()
            device.findObject(sel)?.let { o -> try { if (o.visibleBounds.height() >= dp(12f)) return o } catch (_: androidx.test.uiautomator.StaleObjectException) {} }
            val list = device.findObjects(By.scrollable(true)).maxByOrNull { try { it.visibleBounds.height() } catch (_: Exception) { 0 } }
            try { list?.scroll(androidx.test.uiautomator.Direction.DOWN, 0.5f) ?: swipeUp() } catch (_: androidx.test.uiautomator.StaleObjectException) { swipeUp() }
            SystemClock.sleep(500)
        }
        return find(sel, what)
    }

    /** Taps [o] where it is now. */
    private fun tap(o: UiObject2, what: String) {
        val p = try { o.visibleCenter } catch (_: androidx.test.uiautomator.StaleObjectException) { null } ?: throw AssertionError("could not tap: $what (gone)")
        device.click(p.x, p.y); SystemClock.sleep(600)
    }

    private fun swipeUp() {
        val w = device.displayWidth; val h = device.displayHeight
        device.swipe(w / 2, (h * 0.70).toInt(), w / 2, (h * 0.40).toInt(), 25)
        SystemClock.sleep(500)
    }

    companion object { const val SHOTS = "/data/local/tmp/kadavra-shots" }
}
