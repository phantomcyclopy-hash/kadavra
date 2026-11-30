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

android {
    namespace = "com.kadrava.audio"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.kadrava.audio"
        minSdk = 26
        targetSdk = 34
        versionCode = 52
        versionName = "0.39.0"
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
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            // Signing: see README ("Release build"). No keystore is bundled.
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
}
