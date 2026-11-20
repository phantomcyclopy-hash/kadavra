package com.kadrava.audio

import com.kadrava.audio.diag.CrashLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CrashLogTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var dir: File

    @Before fun setUp() {
        dir = tmp.newFolder("diag")
        CrashLog.configure(dir, "0.13.0 (17)", "TestPhone, Android 14 (API 34)")
        CrashLog.clearCrumbs()
    }

    @Test fun theReportNamesTheExceptionItsCauseAndTheLastActionsInOrder() {
        CrashLog.crumb("importAudio")
        CrashLog.crumb("startOffline engine=mouton preview=true")
        CrashLog.crumb("listenResult")
        val e = IllegalStateException("outer", ArithmeticException("inner cause"))
        val text = CrashLog.format("FATAL (the app closed)", "main", e, nowMillis = 0L)
        assertTrue(text.contains("FATAL (the app closed)"))
        assertTrue(text.contains("version: 0.13.0 (17)"))
        assertTrue(text.contains("device: TestPhone, Android 14 (API 34)"))
        assertTrue(text.contains("thread: main"))
        assertTrue(text.contains("java.lang.IllegalStateException: outer"))
        assertTrue(text.contains("Caused by: java.lang.ArithmeticException: inner cause"))
        val a = text.indexOf("importAudio"); val b = text.indexOf("startOffline"); val c = text.indexOf("listenResult")
        assertTrue(a in 0 until b && b < c)
        assertTrue(text.indexOf("last actions") < a && c < text.indexOf("exception:"))
    }

    @Test fun onlyTheMostRecentActionsAreKept() {
        repeat(100) { CrashLog.crumb("step $it") }
        val list = CrashLog.crumbList()
        assertEquals(60, list.size)
        assertTrue(list.first().endsWith("step 40"))
        assertTrue(list.last().endsWith("step 99"))
    }

    @Test fun anEmptyTrailIsStatedNotOmitted() {
        assertTrue(CrashLog.format("HANDLED", "t", RuntimeException("x"), 0L).contains("(none)"))
    }

    @Test fun aHandledErrorIsKeptAndClearRemovesEverything() {
        assertNull(CrashLog.pending()); assertNull(CrashLog.pendingHandled())
        CrashLog.recordHandled("the ticker", RuntimeException("recovered"))
        val handled = CrashLog.pendingHandled()
        assertNotNull(handled)
        assertTrue(handled!!.contains("HANDLED in the ticker") && handled.contains("recovered"))
        assertNull(CrashLog.pending())
        File(dir, "last-crash.txt").writeText("previous run report")
        assertEquals("previous run report", CrashLog.pending())
        CrashLog.clear()
        assertNull(CrashLog.pending()); assertNull(CrashLog.pendingHandled())
        assertFalse(File(dir, "last-crash.txt").exists())
    }
}
