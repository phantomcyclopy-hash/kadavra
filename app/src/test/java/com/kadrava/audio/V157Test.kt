package com.kadrava.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.5.7: ready for Google Play — Android 16 as the target, the app bundle signed in the release workflow, the store's art. */
class V157Test {
    /** A file from the repository's root (the tests run from the root here, from app/ under Gradle). */
    private fun root(rel: String): java.io.File {
        val top = listOf(java.io.File("."), java.io.File("..")).first { java.io.File(it, "settings.gradle.kts").exists() }
        return java.io.File(top, rel)
    }

    @Test fun targetsAndroid16() {
        val app = root("app/build.gradle.kts").readText()
        assertTrue(app.contains("compileSdk = 36"))
        assertTrue(app.contains("targetSdk = 36"))
        // a plugin that knows API 36, on the Gradle it asks for, everywhere the app is built
        assertTrue(root("build.gradle.kts").readText().contains("id(\"com.android.application\") version \"8.12.2\""))
        assertTrue(root("gradle/wrapper/gradle-wrapper.properties").readText().contains("gradle-8.13-bin.zip"))
        for (w in listOf("build.yml", "release.yml", "device-tests.yml"))
            assertTrue(w, root(".github/workflows/$w").readText().contains("gradle-version: 8.13"))
        // no native code: the 16 KB page rule of Android 15 does not concern the app
        assertFalse(app.contains("externalNativeBuild"))
        assertFalse(root("app/src/main/jniLibs").exists())
        // still nothing that goes out: no internet permission (the Data safety form says: nothing collected)
        assertFalse(root("app/src/main/AndroidManifest.xml").readText().contains("android.permission.INTERNET"))
    }

    @Test fun theReleaseWorkflowMakesTheBundle() {
        val r = root(".github/workflows/release.yml").readText()
        assertTrue(r.contains("gradle assembleRelease bundleRelease"))
        assertTrue(r.contains("jarsigner -verify -verbose -certs \"\$AAB\""))
        assertTrue(r.contains("bundle signed with a debug key"))
        assertTrue(r.contains("out/Kadavra-\${{ steps.v.outputs.name }}.aab"))
        val doc = root("docs/RELEASE.md").readText()
        assertTrue(doc.contains("## 6. Google Play (1.5.7)"))
        assertTrue(doc.contains("closed test with at least 12 testers"))
    }

    /** A PNG's width and height, from its header (the unit tests run on Android's classes: no javax.imageio). */
    private fun size(f: java.io.File): Pair<Int, Int> {
        val b = f.readBytes()
        assertEquals("${f.name} is a PNG", 0x89, b[0].toInt() and 0xFF)
        fun int(at: Int) = (0 until 4).fold(0) { a, i -> (a shl 8) or (b[at + i].toInt() and 0xFF) }
        return int(16) to int(20)
    }

    @Test fun theStoresArt() {
        val img = root("fastlane/metadata/android/en-US/images")
        assertEquals(512 to 512, size(java.io.File(img, "icon.png")))
        assertEquals(1024 to 500, size(java.io.File(img, "featureGraphic.png")))
        val shots = java.io.File(img, "phoneScreenshots").listFiles()!!.filter { it.name.endsWith(".png") }
        assertTrue(shots.size in 2..8)
        for (s in shots) {
            val (w, h) = size(s)
            // Google Play: the long side at most twice the short one, each side 320 to 3840 px
            assertTrue(s.name, maxOf(w, h) <= 2 * minOf(w, h))
            assertTrue(s.name, minOf(w, h) >= 320 && maxOf(w, h) <= 3840)
        }
        assertTrue(root("tools/store/make_art.py").readText().contains("ic_launcher_foreground.xml"))
        assertTrue(root("fastlane/metadata/android/en-US/short_description.txt").readText().trim().length <= 80)
        assertTrue(root("fastlane/metadata/android/en-US/title.txt").readText().trim().length <= 30)
    }
}
