package com.kadrava.audio

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 0.56.0: the on-phone diagnostic, run on the emulator with 15 s of real time. Its timings mean nothing here (the
 * emulator's processor is not the A55's); what it proves: the diagnostic runs to its end on Android (the silent player,
 * the readings), and the sound check finds Android's arithmetic giving the tests' sound. Its report is published with the
 * screenshots (diagnostic.txt).
 */
@RunWith(AndroidJUnit4::class)
class DiagnosticDeviceTest {
    @get:org.junit.Rule val limit: org.junit.rules.Timeout = org.junit.rules.Timeout.seconds(900)

    @Test fun theDiagnosticRunsToItsEnd() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val report = com.kadrava.audio.diag.DiagnosticRunner(ctx, 15, { _, _ -> }, { false }).run("device test")
        val f = File(ctx.getExternalFilesDir(null), "diagnostic.txt").apply { writeText(report) }
        val dev = androidx.test.uiautomator.UiDevice.getInstance(inst)
        dev.executeShellCommand("mkdir -p ${ScreensTest.SHOTS}")
        dev.executeShellCommand("cp ${f.path} ${ScreensTest.SHOTS}/diagnostic.txt")
        assertTrue(report, report.contains("REAL TIME, silent"))
        // three windows of five seconds
        assertTrue(report, Regex("""\n\s+0:15\s""").containsMatchIn(report))
        assertTrue(report, report.contains("sound check: all ${com.kadrava.audio.diag.Golden.cases.size} cases sound as the reference"))
    }
}
