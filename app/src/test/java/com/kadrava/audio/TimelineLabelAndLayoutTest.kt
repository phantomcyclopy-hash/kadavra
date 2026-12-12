package com.kadrava.audio

import com.kadrava.audio.waveform.TimelineMath
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class TimelineLabelAndLayoutTest {
    @Test fun aLabelBeyondTheCanvasIsNeverLaidOutWithANegativeSize() {
        // the reported crash: a ruler mark at the right end, label 3 dp (about 7 px) past the edge -> maxWidth(-7)
        assertFalse(TimelineMath.labelFits(407f, 1f, 400f, 300f))
        assertFalse(TimelineMath.labelFits(400f, 1f, 400f, 300f))
        assertFalse(TimelineMath.labelFits(399.5f, 1f, 400f, 300f))
        assertTrue(TimelineMath.labelFits(398f, 1f, 400f, 300f))
        assertTrue(TimelineMath.labelFits(10f, 1f, 400f, 300f))
        assertTrue(TimelineMath.labelFits(-4f, 1f, 400f, 300f))
        // a row label on a row cut off at the bottom: maxHeight would be negative
        assertFalse(TimelineMath.labelFits(10f, 305f, 400f, 300f))
        assertFalse(TimelineMath.labelFits(10f, 299.5f, 400f, 300f))
        assertTrue(TimelineMath.labelFits(10f, 290f, 400f, 300f))
    }

    // ---- source-level guards for the layout (Compose cannot be run in a unit test): where each control lives

    private fun screen(): String? {
        val rel = "src/main/java/com/kadrava/audio/ui/WorkstationScreen.kt"
        val f = listOf(File(rel), File("app/$rel")).firstOrNull { it.exists() } ?: return null
        return f.readText()
    }

    private fun body(src: String, fn: String): String {
        val start = src.indexOf("private fun $fn(")
        assertTrue("$fn not found", start >= 0)
        val next = Regex("\n(private fun|@Composable)").find(src, start + 10)?.range?.first ?: src.length
        return src.substring(start, next)
    }

    @Test fun theMicrophoneControlsLiveInTheImportAreaAndTheTransportHasTheRedCircle() {
        // 0.98.0: the microphone moved to the transport, an icon beside the red circle; monitoring stays in the bar, as a signal
        val src = screen()
        assumeTrue("WorkstationScreen.kt not reachable from the test working directory", src != null)
        val transport = body(src!!, "TransportPanel")
        val tracks = body(src, "TrackBar")
        assertTrue("transport has the internal record key", transport.contains("AeroRecordButton"))
        assertTrue(transport.contains("startInternalRecording") && transport.contains("stopInternalRecording"))
        assertTrue("the microphone is in the transport, an icon", transport.contains("AeroIcon.MIC") && transport.contains("Record the microphone into the selected place"))
        assertTrue("right after the red circle", transport.indexOf("AeroIcon.MIC") > transport.indexOf("AeroRecordButton"))
        assertFalse("not in the bar any more", tracks.contains("Record the microphone into the selected place"))
        assertTrue("monitoring stays in the bar, as a signal", tracks.contains("AeroIcon.SIGNAL") && tracks.contains("hear the microphone through the output"))
        assertFalse("no Mon word", tracks.contains("\"Mon\""))
        assertTrue("the import button is still there", tracks.contains("Import audio into the selected place"))
    }

    @Test fun theRecordKeyShowsTheRecordersStateAndTheStatusBarReportsIt() {
        val src = screen()
        assumeTrue(src != null)
        val transport = body(src!!, "TransportPanel")
        assertTrue(transport.contains("recording = ui.irec is InternalRecState.On"))
        assertTrue(transport.contains("finishing = ui.irec is InternalRecState.Finishing"))
        assertTrue(body(src, "StatusBar").contains("REC output"))
    }
}
