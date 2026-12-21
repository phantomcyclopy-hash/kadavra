package com.kadavra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * 0.50.0 (F9.5): what a release promises, checked on the sources — no key in the repository, no internet permission (the
 * privacy statement says nothing can be sent), the release signed only from outside, the store texts within their limits.
 */
class ReleaseReadinessTest {
    /** The repository's root (where settings.gradle.kts is), from wherever the tests run. */
    private val root: File? = generateSequence(File(System.getProperty("user.dir") ?: ".").absoluteFile) { it.parentFile }
        .firstOrNull { File(it, "settings.gradle.kts").isFile && File(it, "app").isDirectory }

    private fun file(path: String): File { assumeTrue("repository root not found", root != null); return File(root, path) }

    @Test fun noKeyInTheRepository() {
        val r = file(".")
        val keys = r.walkTopDown().onEnter { it.name !in setOf("build", ".gradle", ".git") }
            .filter { it.isFile && (it.extension in setOf("jks", "keystore", "p12") || it.name.endsWith(".jks.b64")) }.toList()
        assertTrue("key files: $keys", keys.isEmpty())
        val gi = file(".gitignore").readText()
        assertTrue(gi.contains("*.jks") && gi.contains("*.keystore"))
    }

    @Test fun theManifestAsksForNoInternet() {
        val m = file("app/src/main/AndroidManifest.xml").readText()
        assertFalse(m.contains("android.permission.INTERNET"))
        assertFalse(m.contains("ACCESS_NETWORK_STATE"))
        assertTrue(m.contains("android.permission.RECORD_AUDIO"))
        val p = file("PRIVACY.md").readText()
        assertTrue(p.contains("collects nothing") && p.contains("No internet"))
    }

    @Test fun theReleaseIsSignedOnlyFromOutside() {
        val g = file("app/build.gradle.kts").readText()
        // 1.16.4: the release block alone (the "fast" test build after it is another build type)
        val end = g.indexOf("        create(\"fast\")").takeIf { it > 0 } ?: g.indexOf("    compileOptions")
        val release = g.substring(g.indexOf("        release {"), end)
        assertFalse("release must not use the debug key", release.contains("getByName(\"debug\")"))
        assertTrue(release.contains("signingConfigs.getByName(\"release\")"))
        // the fast build: the debug key (public: never for distribution), not debuggable — a test build, not a release
        val fast = g.substring(g.indexOf("        create(\"fast\")"), g.indexOf("    compileOptions"))
        assertTrue(fast.contains("signingConfigs.getByName(\"debug\")") && fast.contains("isDebuggable = false"))
        assertTrue(g.contains("System.getenv(name)"))
    }

    /**
     * The release workflow, when it is there: the hidden .github folder is copied into the repository separately (0.50.1:
     * this was part of the test above, which failed on a repository that does not have the workflow yet).
     */
    @Test fun theReleaseWorkflowVerifiesAndPublishesNothing() {
        val f = file(".github/workflows/release.yml")
        assumeTrue(".github/workflows/release.yml not in this copy of the repository", f.isFile)
        val wf = f.readText()
        assertTrue(wf.contains("secrets.KADAVRA_RELEASE_KEYSTORE_B64") && wf.contains("apksigner") && wf.contains("CN=Android Debug"))
        assertFalse("the workflow must not publish by itself", wf.contains("action-gh-release") || wf.contains("gh release create"))
    }

    @Test fun storeTextsFitTheirLimits() {
        val dir = "fastlane/metadata/android/en-US/"
        assertTrue(file(dir + "title.txt").readText().trim().length <= 50)
        assertTrue(file(dir + "short_description.txt").readText().trim().length <= 80)
        assertTrue(file(dir + "full_description.txt").readText().trim().length <= 4000)
        val code = Regex("versionCode = (\\d+)").find(file("app/build.gradle.kts").readText())!!.groupValues[1]
        val log = file(dir + "changelogs/$code.txt")
        assertTrue("changelog for versionCode $code", log.isFile)
        assertTrue(log.readText().trim().length <= 500)
        assertTrue(file(dir + "full_description.txt").readText().contains("without ads"))
    }
}
