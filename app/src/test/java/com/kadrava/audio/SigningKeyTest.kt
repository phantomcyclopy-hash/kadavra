package com.kadrava.audio

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyStore
import java.util.Base64

/**
 * The shared debug key that lets each APK install over the previous one travels as text (kadavra-debug.keystore.b64, decoded
 * by app/build.gradle.kts). If it goes missing the build still succeeds with the machine's own key, and then the update fails
 * on the phone; this test makes that visible in the build instead.
 */
class SigningKeyTest {
    @Test fun theSharedDebugKeyIsPresentAndReadable() {
        val f = listOf(File("kadavra-debug.keystore.b64"), File("app/kadavra-debug.keystore.b64")).firstOrNull { it.isFile }
        assertNotNull("app/kadavra-debug.keystore.b64 is missing: APKs would not install over the previous version", f)
        val bytes = Base64.getMimeDecoder().decode(f!!.readText())
        val ks = KeyStore.getInstance("PKCS12")
        ks.load(bytes.inputStream(), "android".toCharArray())
        assertTrue(ks.containsAlias("androiddebugkey"))
        assertTrue(ks.isKeyEntry("androiddebugkey"))
    }
}
