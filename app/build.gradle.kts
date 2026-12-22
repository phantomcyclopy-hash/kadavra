import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// (Base64 is imported above: inside this script "java" names Gradle's java extension, so "java.util.Base64" does not resolve.)
// The shared debug key travels as text (app/kadavra-debug.keystore.b64): a binary *.keystore can be left out by .gitignore or
// by copying, and then the build failed. It is decoded into build/signing at configuration time. Without it the build still
// works, signed with the machine's own debug key (but such an APK does not install over one signed with the shared key).
val sharedDebugKeystore: File? = run {
    val b64 = file("kadavra-debug.keystore.b64")
    if (!b64.isFile) {
        logger.warn("kadavra-debug.keystore.b64 not found: signing with this machine's default debug key")
        null
    } else {
        val bytes = Base64.getMimeDecoder().decode(b64.readText())
        val out = layout.buildDirectory.file("signing/kadavra-debug.keystore").get().asFile
        if (!out.isFile || !out.readBytes().contentEquals(bytes)) {
            out.parentFile.mkdirs()
            out.writeBytes(bytes)
        }
        out
    }
}

// F9.5 (0.50.0): the release key never lives in the repository. Its four values come from the environment (GitHub
// secrets, see .github/workflows/release.yml) or from ~/.gradle/gradle.properties on your own machine:
//   KADAVRA_RELEASE_KEYSTORE_B64 (the keystore as base64) or KADAVRA_RELEASE_KEYSTORE (a path to it),
//   KADAVRA_RELEASE_STORE_PASSWORD, KADAVRA_RELEASE_KEY_ALIAS, KADAVRA_RELEASE_KEY_PASSWORD (defaults to the store password).
// Without them a release build is left unsigned (and cannot be installed): nothing is ever signed with the debug key.
fun releaseSecret(name: String): String? = (findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: System.getenv(name)?.takeIf { it.isNotBlank() }
val releaseKeystore: File? = run {
    val path = releaseSecret("KADAVRA_RELEASE_KEYSTORE")
    val b64 = releaseSecret("KADAVRA_RELEASE_KEYSTORE_B64")
    when {
        path != null -> file(path).takeIf { it.isFile } ?: throw GradleException("KADAVRA_RELEASE_KEYSTORE: no file at $path")
        b64 != null -> {
            val out = layout.buildDirectory.file("signing/kadavra-release.keystore").get().asFile
            out.parentFile.mkdirs()
            out.writeBytes(Base64.getMimeDecoder().decode(b64))
            out
        }
        else -> null
    }
}

android {
    namespace = "com.kadavra"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kadavra"
        minSdk = 26
        targetSdk = 36
        versionCode = 180
        versionName = "1.18.0"
        // 0.55.0: device tests (app/src/androidTest), run on an emulator by .github/workflows/device-tests.yml
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // One fixed debug key (see sharedDebugKeystore above) so every APK built on GitHub Actions has the same signature and
    // installs over the previous one. Without it each runner made a new random debug key and Android refused the update.
    // It is a debug key, public by design: never use it to sign a release for distribution.
    signingConfigs {
        getByName("debug") {
            if (sharedDebugKeystore != null) {
                storeFile = sharedDebugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        if (releaseKeystore != null) create("release") {
            val storePass = releaseSecret("KADAVRA_RELEASE_STORE_PASSWORD") ?: throw GradleException("KADAVRA_RELEASE_STORE_PASSWORD is missing")
            storeFile = releaseKeystore
            storePassword = storePass
            keyAlias = releaseSecret("KADAVRA_RELEASE_KEY_ALIAS") ?: throw GradleException("KADAVRA_RELEASE_KEY_ALIAS is missing")
            keyPassword = releaseSecret("KADAVRA_RELEASE_KEY_PASSWORD") ?: storePass
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // no shrinking: projects and settings are read by reflection (ParamCodec), which R8 would break
            isMinifyEnabled = false
            isDebuggable = false
            // signed only with the release key from outside the repository (see releaseKeystore above, docs/RELEASE.md)
            if (releaseKeystore != null) signingConfig = signingConfigs.getByName("release")
        }
        // 1.16.4: the release build (not debuggable: the runtime compiles the audio code fully, as it will for users)
        // signed with the shared debug key, to install over the debug APK and test on a phone. Not for distribution: the
        // debug key is public. The A55's diagnostic on the debug APK ran several times slower than the same code on an
        // optimized runtime.
        create("fast") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    testOptions { unitTests.isReturnDefaultValues = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    // 0.63.0: the Console Bank (assets/soundfonts) is stored as it is: PCM hardly compresses, and an uncompressed asset is
    // copied into the sound library at full speed (its size known up front)
    androidResources { noCompress += "sf2" }
    // F9.3 (0.51.0): compatibility. Android lint checks only the API-level rules: a call to an API newer than minSdk 26
    // without a version check fails the build (NewApi), a newer constant is reported (InlinedApi)
    lint {
        checkOnly += setOf("NewApi", "InlinedApi")
        abortOnError = true
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")

    // 0.55.0: device tests only — never in the app (AndroidX Test and UI Automator, Apache-2.0)
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
